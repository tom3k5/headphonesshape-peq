package io.github.tom3k5.headphonesshapepeq.model

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import io.github.tom3k5.headphonesshapepeq.BuildConfig
import io.github.tom3k5.headphonesshapepeq.core.AutoEqCatalog
import io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.Dsp
import io.github.tom3k5.headphonesshapepeq.core.ImportedEq
import io.github.tom3k5.headphonesshapepeq.core.TextCodecs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Fetches and caches the jaakkopasanen/AutoEq headphone index and ParametricEQ.txt profiles on demand.
 * Network I/O runs strictly on [Dispatchers.IO]; parsed entries are cached in memory and on disk in `cacheDir/autoeq/`.
 */
object AutoEqRepository {
    private const val INDEX_TTL_MS = 24L * 60L * 60L * 1000L
    private const val MAX_INDEX_BYTES = 4 * 1024 * 1024
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000

    data class IndexState(
        val entries: List<AutoEqCatalog.Entry>,
        val fromCache: Boolean,
    )

    @Volatile
    private var memoryEntries: List<AutoEqCatalog.Entry>? = null

    private val memoryTargetCsvs = ConcurrentHashMap<String, List<Pair<Double, Double>>>()
    private val memoryOriginalCurves = ConcurrentHashMap<String, DoubleArray>()
    private val memoryOriginalTargetGridCurves = ConcurrentHashMap<String, DoubleArray>()
    private val indexMutex = Mutex()
    private val writeLock = Any()
    private val prefsLock = Any()
    private val headphoneCache = ConcurrentHashMap<String, Any>()
    private val targetIdCache = ConcurrentHashMap<String, String>()
    private val simulatedModelCache = ConcurrentHashMap<String, Any>()
    private val morphPctCache = ConcurrentHashMap<String, Int>()
    private val nullHeadphone = Any()

    @Volatile
    private var recentHeadphonesCache: List<AutoEqCatalog.Entry>? = null

    /** Increments whenever the MRU recent headphones list changes so Compose consumers can re-read. */
    var recentVersion by mutableIntStateOf(0)
        private set

    fun cachedIndexEntries(): List<AutoEqCatalog.Entry> = memoryEntries.orEmpty()

    @Volatile
    private var prefsWarmed = false

    private fun cacheDir(context: Context): File = File(context.cacheDir, "autoeq").apply { mkdirs() }
    private fun indexFile(context: Context): File = File(cacheDir(context), "index.md")
    private fun hashKey(s: String): String =
        TextCodecs.hexLower(MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8))).take(24)

    private fun profileFile(context: Context, relativeDir: String): File =
        File(File(cacheDir(context), "profiles").apply { mkdirs() }, "${hashKey(relativeDir)}.txt")

    private fun graphicEqFile(context: Context, relativeDir: String): File =
        File(File(cacheDir(context), "geq").apply { mkdirs() }, "${hashKey(relativeDir)}.txt")

    private fun targetFile(context: Context, csvFile: String): File =
        File(File(cacheDir(context), "targets").apply { mkdirs() }, "${hashKey(csvFile)}.csv")

    suspend fun loadIndex(context: Context, forceRefresh: Boolean = false): Result<IndexState> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            memoryEntries?.takeIf { it.isNotEmpty() }?.let {
                return@withContext Result.success(IndexState(it, fromCache = true))
            }
        }
        indexMutex.withLock {
            if (!forceRefresh) {
                memoryEntries?.takeIf { it.isNotEmpty() }?.let {
                    return@withLock Result.success(IndexState(it, fromCache = true))
                }
                val disk = indexFile(context)
                if (disk.isFile && System.currentTimeMillis() - disk.lastModified() < INDEX_TTL_MS) {
                    val parsed = runCatching { AutoEqCatalog.parseIndex(disk.readText(Charsets.UTF_8)) }.getOrNull()
                    if (!parsed.isNullOrEmpty()) {
                        memoryEntries = parsed
                        return@withLock Result.success(IndexState(parsed, fromCache = true))
                    }
                }
            }
            runCatching {
                val md = downloadText(AutoEqCatalog.INDEX_URL, MAX_INDEX_BYTES)
                val entries = AutoEqCatalog.parseIndex(md)
                if (entries.isEmpty()) throw IOException("AutoEQ index contained no profiles")
                writeAtomic(indexFile(context), md)
                memoryEntries = entries
                IndexState(entries, fromCache = false)
            }.recoverCatching { netError ->
                if (!forceRefresh) {
                    val disk = indexFile(context)
                    if (disk.isFile) {
                        val fallback = AutoEqCatalog.parseIndex(disk.readText(Charsets.UTF_8))
                        if (fallback.isNotEmpty()) {
                            memoryEntries = fallback
                            return@recoverCatching IndexState(fallback, fromCache = true)
                        }
                    }
                }
                throw netError
            }
        }
    }

    suspend fun fetchProfile(context: Context, entry: AutoEqCatalog.Entry): Result<String> = withContext(Dispatchers.IO) {
        val file = profileFile(context, entry.relativeDir)
        if (file.isFile) {
            val cached = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
            if (!cached.isNullOrBlank() && Importer.parse(cached)?.bands?.isNotEmpty() == true) {
                return@withContext Result.success(cached)
            }
        }
        runCatching {
            val text = downloadText(entry.parametricEqUrl, ImportFile.MAX_BYTES)
            val parsed = Importer.parse(text)
            if (parsed == null || parsed.bands.isEmpty()) throw IOException("No EQ filters found in profile")
            writeAtomic(file, text)
            text
        }
    }

    private suspend fun loadTargetCsvPoints(context: Context, csvFile: String): List<Pair<Double, Double>> = withContext(Dispatchers.IO) {
        memoryTargetCsvs[csvFile] ?: run {
            val disk = targetFile(context, csvFile)
            val cached = if (disk.isFile) runCatching { AutoEqTargets.parseTargetCsv(disk.readText(Charsets.UTF_8)) }.getOrNull()?.takeIf { it.isNotEmpty() } else null
            (cached ?: run {
                val url = AutoEqTargets.targetCsvUrl(csvFile)
                val text = downloadText(url, ImportFile.MAX_BYTES)
                val parsed = AutoEqTargets.parseTargetCsv(text)
                if (parsed.isEmpty()) throw IOException("Target curve CSV was empty")
                writeAtomic(disk, text)
                parsed
            }).also { memoryTargetCsvs[csvFile] = it }
        }
    }

    suspend fun loadTargetCurve(context: Context, csvFile: String, bassGainDb: Double = 0.0): Result<DoubleArray> = runCatching {
        val points = loadTargetCsvPoints(context, csvFile)
        AutoEqTargets.evaluateTargetOnGrid(points, bassGainDb)
    }

    suspend fun loadTargetDisplayCurve(
        context: Context,
        entry: AutoEqCatalog.Entry?,
        spec: AutoEqTargets.TargetSpec,
    ): Result<DoubleArray> = runCatching {
        val (csvFile, bassDb) = when {
            !spec.isDefault && spec.csvFile != null -> spec.csvFile!! to spec.bassGainDb
            entry != null -> AutoEqTargets.baselineFor(entry).let { it.csvFile to it.bassGainDb }
            else -> AutoEqTargets.HARMAN_IE_2019.csvFile!! to AutoEqTargets.HARMAN_IE_2019.bassGainDb
        }
        val points = loadTargetCsvPoints(context, csvFile)
        withContext(Dispatchers.Default) {
            AutoEqTargets.evaluateCurveMidrangeAligned(points, bassDb, Dsp.DISPLAY_GRID)
        }
    }

    private suspend fun fetchGraphicEq(context: Context, entry: AutoEqCatalog.Entry): List<Pair<Double, Double>> = withContext(Dispatchers.IO) {
        val file = graphicEqFile(context, entry.relativeDir)
        if (file.isFile) {
            val cached = runCatching { AutoEqTargets.parseGraphicEq(file.readText(Charsets.UTF_8)) }.getOrNull()
            if (!cached.isNullOrEmpty()) return@withContext cached
        }
        val text = downloadText(entry.graphicEqUrl, ImportFile.MAX_BYTES)
        val parsed = AutoEqTargets.parseGraphicEq(text)
        if (parsed.isEmpty()) throw IOException("GraphicEQ curve was empty")
        writeAtomic(file, text)
        parsed
    }

    suspend fun loadOriginalDisplayCurve(
        context: Context,
        entry: AutoEqCatalog.Entry,
        centerMidrange: Boolean = false,
    ): Result<DoubleArray> = loadOriginalCurve(context, entry, Dsp.DISPLAY_GRID, memoryOriginalCurves)
        .map { if (centerMidrange) AutoEqTargets.alignToMidrangeZero(Dsp.DISPLAY_GRID, it) else it }

    suspend fun loadOriginalTargetGridCurve(context: Context, entry: AutoEqCatalog.Entry): Result<DoubleArray> =
        loadOriginalCurve(context, entry, AutoEqTargets.TARGET_GRID, memoryOriginalTargetGridCurves)

    private suspend fun loadOriginalCurve(
        context: Context,
        entry: AutoEqCatalog.Entry,
        grid: Dsp.FreqGrid,
        cache: ConcurrentHashMap<String, DoubleArray>,
    ): Result<DoubleArray> = runCatching {
        cache[entry.relativeDir]?.let { return@runCatching it.copyOf() }
        val baselineSpec = AutoEqTargets.baselineFor(entry)
        val basePoints = loadTargetCsvPoints(context, baselineSpec.csvFile)
        val geqPoints = fetchGraphicEq(context, entry)
        val baselineEq = fetchProfile(context, entry).getOrNull()?.let { txt ->
            withContext(Dispatchers.Default) { Importer.parse(txt) }
        }
        val curve = withContext(Dispatchers.Default) {
            AutoEqTargets.reconstructOriginalCurve(basePoints, baselineSpec.bassGainDb, geqPoints, baselineEq, grid, midrangeAlign = true)
        }
        cache[entry.relativeDir] = curve
        curve.copyOf()
    }

    suspend fun simulateHeadphoneModel(
        context: Context,
        myHeadphone: AutoEqCatalog.Entry,
        targetModel: AutoEqCatalog.Entry,
        targetDevice: DeviceTarget,
        scale: Double = 1.0,
    ): Result<AutoEqTargets.RetargetResult> {
        val src = loadOriginalTargetGridCurve(context, myHeadphone).getOrElse { return Result.failure(it) }
        val tgt = loadOriginalTargetGridCurve(context, targetModel).getOrElse { return Result.failure(it) }
        val sameRig = AutoEqTargets.rigGroup(myHeadphone) == AutoEqTargets.rigGroup(targetModel)
        if (!sameRig) {
            val srcBaseSpec = AutoEqTargets.baselineFor(myHeadphone)
            val tgtBaseSpec = AutoEqTargets.baselineFor(targetModel)
            val srcBase = loadTargetCurve(context, srcBaseSpec.csvFile, srcBaseSpec.bassGainDb).getOrNull()
            val tgtBase = loadTargetCurve(context, tgtBaseSpec.csvFile, tgtBaseSpec.bassGainDb).getOrNull()
            if (srcBase != null && tgtBase != null) {
                return withContext(Dispatchers.Default) {
                    runCatching {
                        AutoEqTargets.simulateHeadphoneCrossRig(src, srcBase, tgt, tgtBase, targetDevice, scale)
                            ?: throw IOException("Could not fit EQ filters to ${targetDevice.caps.name}")
                    }
                }
            }
        }
        return withContext(Dispatchers.Default) {
            runCatching {
                AutoEqTargets.simulateHeadphone(src, tgt, targetDevice, scale)
                    ?: throw IOException("Could not fit EQ filters to ${targetDevice.caps.name}")
            }
        }
    }

    suspend fun retargetProfile(
        context: Context,
        entry: AutoEqCatalog.Entry,
        baselineEq: ImportedEq,
        target: AutoEqTargets.TargetSpec,
        targetDevice: DeviceTarget,
    ): Result<AutoEqTargets.RetargetResult> {
        val targetCsv = target.csvFile ?: return Result.failure(IllegalArgumentException("Default target requires no retargeting"))
        val newCurve = loadTargetCurve(context, targetCsv, target.bassGainDb).getOrElse { return Result.failure(it) }
        val originalCurve = loadOriginalTargetGridCurve(context, entry).getOrNull()
        if (originalCurve != null) {
            return withContext(Dispatchers.Default) {
                runCatching {
                    AutoEqTargets.retargetFromOriginal(originalCurve, newCurve, baselineEq.bands, targetDevice)
                        ?: throw IOException("Could not fit EQ filters to ${targetDevice.caps.name}")
                }
            }
        }
        val baselineSpec = AutoEqTargets.baselineFor(entry)
        val baseCurve = loadTargetCurve(context, baselineSpec.csvFile, baselineSpec.bassGainDb).getOrElse { return Result.failure(it) }
        return withContext(Dispatchers.Default) {
            runCatching {
                AutoEqTargets.retarget(baselineEq, baseCurve, newCurve, targetDevice)
                    ?: throw IOException("Could not fit EQ filters to ${targetDevice.caps.name}")
            }
        }
    }

    private fun downloadText(urlString: String, maxBytes: Int): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "HeadphonesShapePEQ/${BuildConfig.VERSION_NAME}")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    if (out.size() + n > maxBytes) throw IOException("Response exceeds size limit")
                    out.write(buf, 0, n)
                }
                return ImportFile.decode(out.toByteArray())
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun writeAtomic(target: File, content: String) {
        val parent = target.parentFile?.apply { mkdirs() }
        val tmp = File.createTempFile("${target.name}.", ".tmp", parent)
        try {
            tmp.writeText(content, Charsets.UTF_8)
            synchronized(writeLock) {
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                }
            }
        } finally {
            tmp.delete()
        }
    }

    private const val PREFS_NAME = "autoeq_dac_headphones"
    private const val KEY_PREFIX = "dac:"
    private const val LAST_HEADPHONE_KEY = "last_connected_headphone"
    private const val RECENT_HEADPHONES_KEY = "recent_headphones"
    private const val MAX_RECENT_HEADPHONES = 12
    private const val CLEARED_SENTINEL = "__cleared__"
    private const val TARGET_PREFIX = "target:"
    private const val SIM_MODEL_PREFIX = "sim_model:"
    private const val MORPH_PREFIX = "morph:"

    private fun entryToJsonObj(entry: AutoEqCatalog.Entry): JSONObject = JSONObject().apply {
        put("name", entry.name)
        put("source", entry.source)
        put("rig", entry.rig ?: "")
        put("formFactor", entry.formFactor ?: "")
        put("relativeDir", entry.relativeDir)
    }

    private fun entryToJson(entry: AutoEqCatalog.Entry): String = entryToJsonObj(entry).toString()

    private fun parseHeadphoneObj(o: JSONObject): AutoEqCatalog.Entry? {
        val name = o.optString("name")
        val source = o.optString("source")
        val rel = o.optString("relativeDir")
        return if (name.isBlank() || source.isBlank() || rel.isBlank()) null
        else AutoEqCatalog.Entry(
            name = name,
            source = source,
            rig = o.optString("rig").ifBlank { null },
            formFactor = o.optString("formFactor").ifBlank { null },
            relativeDir = rel,
        )
    }

    private fun parseHeadphone(raw: String): AutoEqCatalog.Entry? {
        if (raw == CLEARED_SENTINEL) return null
        return runCatching { parseHeadphoneObj(JSONObject(raw)) }.getOrNull()
    }

    private fun parseRecentList(raw: String?): List<AutoEqCatalog.Entry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                val seen = HashSet<String>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val entry = parseHeadphoneObj(obj) ?: continue
                    if (seen.add(entry.relativeDir)) add(entry)
                }
            }.take(MAX_RECENT_HEADPHONES)
        }.getOrDefault(emptyList())
    }

    private fun encodeRecentList(entries: List<AutoEqCatalog.Entry>): String {
        val arr = JSONArray()
        for (entry in entries.take(MAX_RECENT_HEADPHONES)) {
            arr.put(entryToJsonObj(entry))
        }
        return arr.toString()
    }

    fun warmPrefs(context: Context) {
        if (prefsWarmed) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        synchronized(prefsLock) {
            if (prefsWarmed) return
            val snapshot = prefs.all
            val lastHeadphone = (snapshot[LAST_HEADPHONE_KEY] as? String)?.let(::parseHeadphone)
            if (lastHeadphone != null) headphoneCache.putIfAbsent(LAST_HEADPHONE_KEY, lastHeadphone)
            val dacEntries = ArrayList<AutoEqCatalog.Entry>()
            for ((key, value) in snapshot) {
                if (key.startsWith(MORPH_PREFIX)) {
                    val v = (value as? Number)?.toInt() ?: (value as? String)?.toIntOrNull()
                    if (v != null) morphPctCache.putIfAbsent(key.removePrefix(MORPH_PREFIX), v.coerceIn(0, 100))
                    continue
                }
                val raw = value as? String ?: continue
                when {
                    key.startsWith(KEY_PREFIX) -> {
                        val dacKey = key.removePrefix(KEY_PREFIX)
                        val parsed = parseHeadphone(raw)
                        if (parsed != null) dacEntries += parsed
                        headphoneCache.putIfAbsent(dacKey, parsed ?: nullHeadphone)
                    }
                    key.startsWith(TARGET_PREFIX) -> {
                        targetIdCache.putIfAbsent(key.removePrefix(TARGET_PREFIX), raw)
                    }
                    key.startsWith(SIM_MODEL_PREFIX) -> {
                        val dacKey = key.removePrefix(SIM_MODEL_PREFIX)
                        simulatedModelCache.putIfAbsent(dacKey, parseHeadphone(raw) ?: nullHeadphone)
                    }
                }
            }
            if (recentHeadphonesCache == null) {
                val storedRecent = parseRecentList(snapshot[RECENT_HEADPHONES_KEY] as? String)
                recentHeadphonesCache = if (storedRecent.isNotEmpty()) {
                    storedRecent
                } else {
                    (listOfNotNull(lastHeadphone) + dacEntries)
                        .distinctBy { it.relativeDir }
                        .take(MAX_RECENT_HEADPHONES)
                }
            }
            prefsWarmed = true
        }
    }

    fun getRecentHeadphones(context: Context, limit: Int? = null): List<AutoEqCatalog.Entry> {
        val list = recentHeadphonesCache ?: run {
            warmPrefs(context)
            recentHeadphonesCache ?: emptyList()
        }
        return if (limit != null) list.take(limit.coerceAtLeast(0)) else list
    }

    fun getConnectedHeadphone(context: Context, dacKey: String): AutoEqCatalog.Entry? {
        headphoneCache[dacKey]?.let { cached ->
            return if (cached === nullHeadphone) null else cached as AutoEqCatalog.Entry
        }
        synchronized(prefsLock) {
            headphoneCache[dacKey]?.let { cached ->
                return if (cached === nullHeadphone) null else cached as AutoEqCatalog.Entry
            }
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString("$KEY_PREFIX$dacKey", null)
            if (raw == CLEARED_SENTINEL) {
                headphoneCache[dacKey] = nullHeadphone
                return null
            }
            val direct = raw?.let(::parseHeadphone)
            if (direct != null) {
                headphoneCache[dacKey] = direct
                return direct
            }
            // Inherit the last explicitly chosen headphone when a DAC connects for the first time
            // (e.g. chosen during onboarding or offline mode before this USB DAC key existed).
            val inherited = (headphoneCache[LAST_HEADPHONE_KEY] as? AutoEqCatalog.Entry)
                ?: prefs.getString(LAST_HEADPHONE_KEY, null)?.let(::parseHeadphone)
            headphoneCache[dacKey] = inherited ?: nullHeadphone
            return inherited
        }
    }

    fun setConnectedHeadphone(context: Context, dacKey: String, entry: AutoEqCatalog.Entry?) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        synchronized(prefsLock) {
            headphoneCache[dacKey] = entry ?: nullHeadphone
            if (entry == null) {
                prefs.edit { putString("$KEY_PREFIX$dacKey", CLEARED_SENTINEL) }
                return
            }
            val json = entryToJson(entry)
            headphoneCache[LAST_HEADPHONE_KEY] = entry
            val existingRecent = recentHeadphonesCache ?: parseRecentList(prefs.getString(RECENT_HEADPHONES_KEY, null))
            val updatedRecent = (listOf(entry) + existingRecent.filterNot { it.relativeDir == entry.relativeDir })
                .take(MAX_RECENT_HEADPHONES)
            recentHeadphonesCache = updatedRecent
            prefs.edit {
                putString("$KEY_PREFIX$dacKey", json)
                    .putString(LAST_HEADPHONE_KEY, json)
                    .putString(RECENT_HEADPHONES_KEY, encodeRecentList(updatedRecent))
            }
        }
        recentVersion++
    }

    fun getSelectedTargetId(context: Context, dacKey: String): String {
        targetIdCache[dacKey]?.let { return it }
        if (prefsWarmed) return AutoEqTargets.DEFAULT.id
        val stored = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$TARGET_PREFIX$dacKey", null) ?: AutoEqTargets.DEFAULT.id
        return targetIdCache.putIfAbsent(dacKey, stored) ?: stored
    }

    fun setSelectedTargetId(context: Context, dacKey: String, targetId: String) {
        targetIdCache[dacKey] = targetId
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit { putString("$TARGET_PREFIX$dacKey", targetId) }
    }

    fun getSimulatedModel(context: Context, dacKey: String): AutoEqCatalog.Entry? {
        simulatedModelCache[dacKey]?.let { cached ->
            return if (cached === nullHeadphone) null else cached as AutoEqCatalog.Entry
        }
        if (prefsWarmed) return null
        val raw = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$SIM_MODEL_PREFIX$dacKey", null)
        val parsed = raw?.let(::parseHeadphone)
        val stored = simulatedModelCache.putIfAbsent(dacKey, parsed ?: nullHeadphone) ?: (parsed ?: nullHeadphone)
        return if (stored === nullHeadphone) null else stored as AutoEqCatalog.Entry
    }

    fun setSimulatedModel(context: Context, dacKey: String, entry: AutoEqCatalog.Entry?) {
        simulatedModelCache[dacKey] = entry ?: nullHeadphone
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (entry == null) {
            prefs.edit { remove("$SIM_MODEL_PREFIX$dacKey") }
            return
        }
        val json = JSONObject().apply {
            put("name", entry.name)
            put("source", entry.source)
            put("rig", entry.rig ?: "")
            put("formFactor", entry.formFactor ?: "")
            put("relativeDir", entry.relativeDir)
        }.toString()
        prefs.edit { putString("$SIM_MODEL_PREFIX$dacKey", json) }
    }

    fun getMorphPct(context: Context, dacKey: String): Int {
        morphPctCache[dacKey]?.let { return it }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val v = if (prefs.contains("$MORPH_PREFIX$dacKey")) prefs.getInt("$MORPH_PREFIX$dacKey", 100).coerceIn(0, 100) else 100
        return morphPctCache.putIfAbsent(dacKey, v) ?: v
    }

    fun setMorphPct(context: Context, dacKey: String, pct: Int) {
        val clamped = pct.coerceIn(0, 100)
        morphPctCache[dacKey] = clamped
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit { putInt("$MORPH_PREFIX$dacKey", clamped) }
    }
}
