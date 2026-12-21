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
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/**
 * Downloads and caches the OPRA JSONL catalog.
 *
 * Primary URL is the innovibe.pl gzip mirror. Until that file is published, the official
 * OPRA host is used so a test build can still load the catalog. The snapshot bundled in
 * assets is the offline fallback. Runtime never fetches jaakkopasanen/AutoEq.
 */
object OpraRepository {
    const val MIRROR_GZ_URL = "https://innovibe.pl/opra/database_v1.jsonl.gz"
    const val OFFICIAL_JSONL_URL = "https://opra.roonlabs.net/database_v1.jsonl"
    private const val ASSET_GZ = "opra/database_v1.jsonl.gz"
    /** AGP unpacks a `.gz` asset and stores it as `database_v1.jsonl` inside the APK. */
    private const val ASSET_JSONL = "opra/database_v1.jsonl"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 60_000
    private const val MAX_JSONL_BYTES = 20 * 1024 * 1024
    private const val MAX_GZ_BYTES = 4 * 1024 * 1024

    data class Loaded(
        val catalog: OpraCatalog.Catalog,
        val entries: List<AutoEqCatalog.Entry>,
        val fromCache: Boolean,
    )

    @Volatile
    private var memory: Loaded? = null

    private val mutex = Mutex()
    private val writeLock = Any()

    fun cachedCatalog(): OpraCatalog.Catalog? = memory?.catalog

    fun cachedEntries(): List<AutoEqCatalog.Entry> = memory?.entries.orEmpty()

    suspend fun load(context: Context, forceRefresh: Boolean = false): Result<Loaded> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            memory?.let { return@withContext Result.success(it.copy(fromCache = true)) }
        }
        mutex.withLock {
            if (!forceRefresh) {
                memory?.let { return@withLock Result.success(it.copy(fromCache = true)) }
                readDisk(context)?.let {
                    memory = it
                    return@withLock Result.success(it)
                }
            }
            val refreshed = runCatching { refreshFromNetwork(context) }
            refreshed.getOrNull()?.let {
                memory = it
                return@withLock Result.success(it)
            }
            readDisk(context)?.let {
                memory = it
                return@withLock Result.success(it)
            }
            runCatching { loadBundled(context) }.fold(
                onSuccess = {
                    memory = it
                    Result.success(it)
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
        val jsonl = readBundledJsonl(context)
        val catalog = OpraCatalog.parse(jsonl)
        if (catalog.presets.isEmpty()) throw IOException("Bundled OPRA catalog contained no presets")
        writeAtomic(jsonlFile(context), jsonl)
        writeAtomic(sourceFile(context), "bundled")
        return Loaded(catalog, catalog.presets.map { it.toEntry() }, fromCache = true)
    }

    private fun readBundledJsonl(context: Context): String {
        val names = context.assets.list("opra")?.toSet().orEmpty()
        if (ASSET_GZ.substringAfterLast('/') in names) {
            return context.assets.open(ASSET_GZ).use { raw ->
                GZIPInputStream(raw).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
        }
        if (ASSET_JSONL.substringAfterLast('/') in names) {
            return context.assets.open(ASSET_JSONL).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        throw IOException("Bundled OPRA catalog is missing")
    }

    private fun refreshFromNetwork(context: Context): Loaded {
        val etag = etagFile(context).takeIf { it.isFile }?.readText()?.trim()?.ifBlank { null }
        val mirror = runCatching { download(MIRROR_GZ_URL, MAX_GZ_BYTES, etag, gzip = true) }
        val payload = mirror.getOrNull() ?: download(OFFICIAL_JSONL_URL, MAX_JSONL_BYTES, etag = null, gzip = false)
        if (payload.notModified) {
            return readDisk(context) ?: throw IOException("OPRA catalog not modified and cache is empty")
        }
        val jsonl = payload.text ?: throw IOException("OPRA catalog download was empty")
        val catalog = OpraCatalog.parse(jsonl.lineSequence())
        if (catalog.presets.isEmpty()) throw IOException("OPRA catalog contained no presets")
        writeAtomic(jsonlFile(context), jsonl)
        payload.etag?.let { writeAtomic(etagFile(context), it) }
        writeAtomic(sourceFile(context), payload.url)
        return Loaded(catalog, catalog.presets.map { it.toEntry() }, fromCache = false)
    }

    private data class Download(val url: String, val text: String?, val etag: String?, val notModified: Boolean)

    private fun download(urlString: String, maxBytes: Int, etag: String?, gzip: Boolean): Download {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "HeadphonesShapePEQ/${BuildConfig.VERSION_NAME}")
            setRequestProperty("Accept-Encoding", "identity")
            if (!etag.isNullOrBlank()) setRequestProperty("If-None-Match", etag)
        }
        try {
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_MODIFIED) {
                return Download(urlString, null, etag, notModified = true)
            }
            if (code !in 200..299) throw IOException("HTTP $code for $urlString")
            val bytes = conn.inputStream.use { input ->
                val stream = if (gzip) GZIPInputStream(input) else input
                stream.readBytesLimited(maxBytes)
            }
            val text = ImportFile.decode(bytes)
            return Download(urlString, text, conn.getHeaderField("ETag"), notModified = false)
        } finally {
            conn.disconnect()
        }
    }

    private fun java.io.InputStream.readBytesLimited(maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (true) {
            val n = read(buf)
            if (n < 0) break
            if (out.size() + n > maxBytes) throw IOException("OPRA catalog exceeds size limit")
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
