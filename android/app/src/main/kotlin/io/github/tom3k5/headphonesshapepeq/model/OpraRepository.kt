package io.github.tom3k5.headphonesshapepeq.model

import android.content.Context
import io.github.tom3k5.headphonesshapepeq.BuildConfig
import io.github.tom3k5.headphonesshapepeq.core.AutoEqCatalog
import io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets
import io.github.tom3k5.headphonesshapepeq.core.OpraCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/**
 * Loads the OPRA JSONL catalog offline-first (memory -> disk cache -> bundled APK asset)
 * and refreshes on demand from the innovibe.pl gzip mirror when `forceRefresh = true`.
 *
 * Play and FOSS builds both refresh exclusively from [MIRROR_GZ_URL] using conditional
 * `ETag`/`If-None-Match` and `Last-Modified`/`If-Modified-Since` revalidation. The snapshot
 * bundled in assets serves as the instant offline catalog on first launch without
 * duplicating the 12 MB JSONL on disk or opening a network connection until requested.
 * Runtime never fetches jaakkopasanen/AutoEq or the non-commercial opra.roonlabs.net host.
 */
object OpraRepository {
    const val MIRROR_GZ_URL = "https://innovibe.pl/opra/database_v1.jsonl.gz"
    private const val ASSET_GZ = "opra/database_v1.jsonl.gz"
    /** AGP unpacks a `.gz` asset and stores it as `database_v1.jsonl` inside the APK. */
    private const val ASSET_JSONL = "opra/database_v1.jsonl"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 60_000
    internal const val MAX_GZ_BYTES = 4 * 1024 * 1024
    internal const val MAX_JSONL_BYTES = 20 * 1024 * 1024

    enum class RefreshStatus { LOADED, UPDATED, UP_TO_DATE, OFFLINE_FALLBACK }

    data class Loaded(
        val catalog: OpraCatalog.Catalog,
        val entries: List<AutoEqCatalog.Entry>,
        val fromCache: Boolean,
        val status: RefreshStatus = if (fromCache) RefreshStatus.LOADED else RefreshStatus.UPDATED,
    )

    @Volatile
    private var memory: Loaded? = null

    private val mutex = Mutex()
    private val writeLock = Any()

    fun cachedCatalog(): OpraCatalog.Catalog? = memory?.catalog

    fun cachedEntries(): List<AutoEqCatalog.Entry> = memory?.entries.orEmpty()

    fun presetId(entry: AutoEqCatalog.Entry): String = memory?.catalog?.let {
        OpraCatalog.lookup(it, entry.relativeDir, entry.name, entry.source, entry.rig)?.id
    } ?: entry.relativeDir

    fun canonicalEntry(entry: AutoEqCatalog.Entry): AutoEqCatalog.Entry = memory?.catalog?.let {
        OpraCatalog.lookup(it, entry.relativeDir, entry.name, entry.source, entry.rig)?.toEntry()
    } ?: entry

    fun samePreset(a: AutoEqCatalog.Entry?, b: AutoEqCatalog.Entry?): Boolean {
        if (a == null || b == null) return false
        if (a.relativeDir == b.relativeDir) return true
        return presetId(a) == presetId(b)
    }

    suspend fun load(context: Context, forceRefresh: Boolean = false): Result<Loaded> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            memory?.let { return@withContext Result.success(it.copy(fromCache = true, status = RefreshStatus.LOADED)) }
        }
        mutex.withLock {
            if (!forceRefresh) {
                memory?.let { return@withLock Result.success(it.copy(fromCache = true, status = RefreshStatus.LOADED)) }
                readDisk(context)?.let {
                    memory = it
                    return@withLock Result.success(it)
                }
                runCatching { loadBundled(context) }.getOrNull()?.let {
                    memory = it
                    return@withLock Result.success(it)
                }
            }
            val refreshed = runCatching { refreshFromNetwork(context) }
            refreshed.getOrNull()?.let {
                memory = it
                return@withLock Result.success(it)
            }
            val fallbackStatus = if (forceRefresh) RefreshStatus.OFFLINE_FALLBACK else RefreshStatus.LOADED
            readDisk(context)?.let {
                val out = it.copy(status = fallbackStatus)
                memory = out
                return@withLock Result.success(out)
            }
            runCatching { loadBundled(context) }.fold(
                onSuccess = {
                    val out = it.copy(status = fallbackStatus)
                    memory = out
                    Result.success(out)
                },
                onFailure = { bundledError ->
                    Result.failure(refreshed.exceptionOrNull() ?: bundledError)
                },
            )
        }
    }

    suspend fun preset(context: Context, entry: AutoEqCatalog.Entry): OpraCatalog.Preset {
        val catalog = load(context).getOrThrow().catalog
        return OpraCatalog.lookup(catalog, entry.relativeDir, entry.name, entry.source, entry.rig)
            ?: throw IOException("OPRA preset not found for ${entry.relativeDir}")
    }

    fun siblingTargets(entry: AutoEqCatalog.Entry?): List<AutoEqTargets.TargetSpec> {
        val catalog = memory?.catalog ?: return listOf(AutoEqTargets.DEFAULT)
        val preset = entry?.let {
            OpraCatalog.lookup(catalog, it.relativeDir, it.name, it.source, it.rig)
        } ?: return listOf(AutoEqTargets.DEFAULT)
        val siblings = catalog.presetsForProduct(preset.productId)
            .sortedWith(
                compareBy<OpraCatalog.Preset>(
                    { if (it.targetFamily == preset.targetFamily) 0 else 1 },
                    { it.author.lowercase() },
                    { it.details.lowercase() },
                ),
            )
        val specs = ArrayList<AutoEqTargets.TargetSpec>(siblings.size + 1)
        specs += AutoEqTargets.DEFAULT
        for (sib in siblings) {
            if (sib.id == preset.id) continue
            val label = listOf(sib.author, sib.details).filter { it.isNotBlank() }.joinToString(" · ")
            val short = sib.details.ifBlank { sib.author }.take(18)
            specs += AutoEqTargets.TargetSpec(
                id = OpraCatalog.targetId(sib.id),
                label = label.ifBlank { sib.id },
                shortLabel = short.ifBlank { sib.author },
                csvFile = sib.id,
            )
        }
        return specs
    }

    private fun cacheDir(context: Context): File = File(context.cacheDir, "opra").apply { mkdirs() }
    private fun jsonlFile(context: Context): File = File(cacheDir(context), "database_v1.jsonl")
    private fun etagFile(context: Context): File = File(cacheDir(context), "etag.txt")
    private fun lastModifiedFile(context: Context): File = File(cacheDir(context), "last_modified.txt")
    private fun sourceFile(context: Context): File = File(cacheDir(context), "source.txt")

    private fun readDisk(context: Context): Loaded? {
        val file = jsonlFile(context)
        if (!file.isFile || file.length() < 32L) return null
        val catalog = runCatching { file.bufferedReader(Charsets.UTF_8).use { OpraCatalog.parse(it.lineSequence()) } }.getOrNull()
            ?: return null
        if (catalog.presets.isEmpty()) return null
        return Loaded(catalog, catalog.presets.map { it.toEntry() }, fromCache = true)
    }

    private fun loadBundled(context: Context): Loaded {
        val catalog = parseBundled(context)
        if (catalog.presets.isEmpty()) throw IOException("Bundled OPRA catalog contained no presets")
        return Loaded(catalog, catalog.presets.map { it.toEntry() }, fromCache = true)
    }

    private fun parseBundled(context: Context): OpraCatalog.Catalog {
        val names = context.assets.list("opra")?.toSet().orEmpty()
        if (ASSET_GZ.substringAfterLast('/') in names) {
            return context.assets.open(ASSET_GZ).use { raw ->
                GZIPInputStream(raw).bufferedReader(Charsets.UTF_8).use { OpraCatalog.parse(it.lineSequence()) }
            }
        }
        if (ASSET_JSONL.substringAfterLast('/') in names) {
            return context.assets.open(ASSET_JSONL).use { raw ->
                raw.bufferedReader(Charsets.UTF_8).use { OpraCatalog.parse(it.lineSequence()) }
            }
        }
        throw IOException("Bundled OPRA catalog is missing")
    }

    private fun refreshFromNetwork(context: Context): Loaded {
        val hasCachedJsonl = jsonlFile(context).let { it.isFile && it.length() >= 32L }
        val etag = if (hasCachedJsonl) etagFile(context).takeIf { it.isFile }?.readText()?.trim()?.ifBlank { null } else null
        val lastModified = if (hasCachedJsonl) lastModifiedFile(context).takeIf { it.isFile }?.readText()?.trim()?.ifBlank { null } else null
        val payload = downloadGzipMirror(MIRROR_GZ_URL, etag = etag, lastModified = lastModified)
        if (payload.notModified) {
            jsonlFile(context).takeIf { it.isFile }?.setLastModified(System.currentTimeMillis())
            payload.etag?.let { writeAtomic(etagFile(context), it) }
            payload.lastModified?.let { writeAtomic(lastModifiedFile(context), it) }
            return readDisk(context)?.copy(status = RefreshStatus.UP_TO_DATE)
                ?: throw IOException("OPRA catalog not modified and cache is empty")
        }
        val jsonl = payload.text ?: throw IOException("OPRA catalog download was empty")
        val catalog = OpraCatalog.parse(jsonl.lineSequence())
        if (catalog.presets.isEmpty()) throw IOException("OPRA catalog contained no presets")
        writeAtomic(jsonlFile(context), jsonl)
        payload.etag?.let { writeAtomic(etagFile(context), it) }
        payload.lastModified?.let { writeAtomic(lastModifiedFile(context), it) }
        writeAtomic(sourceFile(context), payload.url)
        return Loaded(catalog, catalog.presets.map { it.toEntry() }, fromCache = false, status = RefreshStatus.UPDATED)
    }

    internal data class Download(
        val url: String,
        val text: String?,
        val etag: String?,
        val lastModified: String?,
        val notModified: Boolean,
    )

    internal fun downloadGzipMirror(
        urlString: String,
        etag: String? = null,
        lastModified: String? = null,
    ): Download {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "HeadphonesShapePEQ/${BuildConfig.VERSION_NAME}")
            setRequestProperty("Accept-Encoding", "identity")
            if (!etag.isNullOrBlank()) setRequestProperty("If-None-Match", etag)
            if (!lastModified.isNullOrBlank()) setRequestProperty("If-Modified-Since", lastModified)
        }
        try {
            val code = conn.responseCode
            val responseEtag = conn.getHeaderField("ETag")?.trim()?.ifBlank { null }
            val responseLastModified = conn.getHeaderField("Last-Modified")?.trim()?.ifBlank { null }
            if (code == HttpURLConnection.HTTP_NOT_MODIFIED) {
                return Download(
                    url = urlString,
                    text = null,
                    etag = responseEtag ?: etag,
                    lastModified = responseLastModified ?: lastModified,
                    notModified = true,
                )
            }
            if (code !in 200..299) throw IOException("HTTP $code for $urlString")
            val text = conn.inputStream.use { input ->
                decodeGzipLimited(input, MAX_GZ_BYTES, MAX_JSONL_BYTES)
            }
            return Download(
                url = urlString,
                text = text,
                etag = responseEtag,
                lastModified = responseLastModified,
                notModified = false,
            )
        } finally {
            conn.disconnect()
        }
    }

    internal fun decodeGzipLimited(
        input: InputStream,
        maxCompressedBytes: Int = MAX_GZ_BYTES,
        maxDecompressedBytes: Int = MAX_JSONL_BYTES,
    ): String {
        val gzBytes = input.readBytesLimited(maxCompressedBytes, "Compressed OPRA catalog exceeds size limit")
        val jsonlBytes = GZIPInputStream(ByteArrayInputStream(gzBytes)).use { gz ->
            gz.readBytesLimited(maxDecompressedBytes, "Decompressed OPRA catalog exceeds size limit")
        }
        return ImportFile.decode(jsonlBytes)
    }

    private fun InputStream.readBytesLimited(maxBytes: Int, message: String): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (true) {
            val n = read(buf)
            if (n < 0) break
            if (out.size() + n > maxBytes) throw IOException(message)
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun writeAtomic(target: File, content: String) {
        val parent = target.parentFile?.apply { mkdirs() }
        val tmp = File.createTempFile("${target.name}.", ".tmp", parent)
        try {
            tmp.writeText(content, Charsets.UTF_8)
            synchronized(writeLock) {
                if (!tmp.renameTo(target)) tmp.copyTo(target, overwrite = true)
            }
        } finally {
            tmp.delete()
        }
    }
}
