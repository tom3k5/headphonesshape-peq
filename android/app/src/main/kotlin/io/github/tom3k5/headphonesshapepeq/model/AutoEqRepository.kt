package io.github.tom3k5.headphonesshapepeq.model

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import io.github.tom3k5.headphonesshapepeq.core.AutoEqCatalog
import io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.Dsp
import io.github.tom3k5.headphonesshapepeq.core.ImportedEq
import io.github.tom3k5.headphonesshapepeq.core.OpraCatalog
import io.github.tom3k5.headphonesshapepeq.core.ShelfForm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Headphone session prefs stay under `autoeq_dac_headphones`.
 * Catalog, preset, Original (`−EQ`) and A→B curves come from [OpraRepository] / [OpraCatalog].
 */
object AutoEqRepository {
    data class IndexState(
        val entries: List<AutoEqCatalog.Entry>,
        val fromCache: Boolean,
        val status: OpraRepository.RefreshStatus = OpraRepository.RefreshStatus.LOADED,
    )

    private val memoryOriginalCurves = ConcurrentHashMap<String, DoubleArray>()
    private val memoryOriginalTargetGridCurves = ConcurrentHashMap<String, DoubleArray>()
    private val prefsLock = Any()
    private val headphoneCache = ConcurrentHashMap<String, Any>()
    private val targetIdCache = ConcurrentHashMap<String, String>()
    private val simulatedModelCache = ConcurrentHashMap<String, Any>()
    private val morphPctCache = ConcurrentHashMap<String, Int>()
    private val nullHeadphone = Any()

    @Volatile
    private var recentHeadphonesCache: List<AutoEqCatalog.Entry>? = null

    @Volatile
    private var hiddenMyHeadphonesCache: Set<String>? = null

    /** Increments whenever the MRU recent headphones list changes so Compose consumers can re-read. */
    var recentVersion by mutableIntStateOf(0)
        private set

    fun cachedIndexEntries(): List<AutoEqCatalog.Entry> = OpraRepository.cachedEntries()

    @Volatile
    private var prefsWarmed = false

    suspend fun loadIndex(context: Context, forceRefresh: Boolean = false): Result<IndexState> =
        OpraRepository.load(context, forceRefresh).map { IndexState(it.entries, it.fromCache, it.status) }

    suspend fun fetchProfile(context: Context, entry: AutoEqCatalog.Entry): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val preset = OpraRepository.preset(context, entry)
            OpraCatalog.apoText(preset)
        }
    }

    /** Loads the parsed OPRA [ImportedEq] directly without lossy APO text round-tripping. */
    suspend fun loadPresetEq(context: Context, entry: AutoEqCatalog.Entry): Result<ImportedEq> = withContext(Dispatchers.IO) {
        runCatching { OpraRepository.preset(context, entry).eq }
    }

    suspend fun loadTargetDisplayCurve(
        context: Context,
        entry: AutoEqCatalog.Entry?,
        spec: AutoEqTargets.TargetSpec,
    ): Result<DoubleArray> = runCatching {
        val eqId = OpraCatalog.eqIdFromTarget(spec.id)
            ?: throw IOException("OPRA catalog has no Harman CSV target curves")
        loadOriginalDisplayCurve(context, entryForEqId(context, eqId), centerMidrange = true).getOrThrow()
    }

    private suspend fun entryForEqId(context: Context, eqId: String): AutoEqCatalog.Entry {
        val loaded = OpraRepository.load(context).getOrThrow()
        val preset = loaded.catalog.preset(eqId) ?: throw IOException("OPRA preset $eqId missing")
        return preset.toEntry()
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
        val preset = OpraRepository.preset(context, entry)
        val curve = withContext(Dispatchers.Default) {
            AutoEqTargets.reconstructOriginalFromPeq(preset.eq, targetCurveDb = null, grid = grid, form = ShelfForm.Q)
                ?: throw IOException("Could not build Original curve from OPRA preset")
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
        val source = runCatching { OpraRepository.preset(context, myHeadphone) }.getOrElse { return Result.failure(it) }
        val target = runCatching { OpraRepository.preset(context, targetModel) }.getOrElse { return Result.failure(it) }
        val delta = SimulationTargetStore.load(context, source.id, target.id)?.db?.toDoubleArray()
        return withContext(Dispatchers.Default) {
            runCatching {
                val fitted = AutoEqTargets.simulateFromPeq(source.eq, target.eq, targetDevice, targetDeltaDb = delta, form = ShelfForm.Q)
                    ?: throw IOException("Could not fit EQ filters to ${targetDevice.caps.name}")
                if (scale == 1.0) fitted
                else {
                    val scaledDesired = fitted.evaluationDesiredDb?.let { d -> DoubleArray(d.size) { i -> d[i] * scale } }
                    AutoEqTargets.withRealizedFit(
                        fitted.copy(evaluationDesiredDb = scaledDesired),
                        fitted.eq.copy(bands = AutoEqTargets.scaleBands(fitted.eq.bands, scale, targetDevice.caps)),
                        targetDevice,
                        include48kHeadroom = true,
                    )
                }
            }
        }
    }

    @Suppress("UNUSED_PARAMETER")
    suspend fun retargetProfile(
        context: Context,
        entry: AutoEqCatalog.Entry,
        baselineEq: ImportedEq,
        target: AutoEqTargets.TargetSpec,
        targetDevice: DeviceTarget,
    ): Result<AutoEqTargets.RetargetResult> {
        val eqId = OpraCatalog.eqIdFromTarget(target.id)
            ?: return Result.failure(IllegalArgumentException("Default OPRA profile requires no switch"))
        val sibling = runCatching { entryForEqId(context, eqId) }.getOrElse { return Result.failure(it) }
        val preset = runCatching { OpraRepository.preset(context, sibling) }.getOrElse { return Result.failure(it) }
        return Result.success(
            AutoEqTargets.RetargetResult(
                eq = preset.eq,
                maxErrorDb = 0.0,
                rmsErrorDb = 0.0,
                rmsAbove10kDb = 0.0,
                evaluationDesiredDb = Dsp.responseDb(preset.eq.bands, ShelfForm.Q, AutoEqTargets.EVALUATION_GRID),
            ),
        )
    }

    fun siblingTargets(entry: AutoEqCatalog.Entry?): List<AutoEqTargets.TargetSpec> =
        OpraRepository.siblingTargets(entry)

    private const val PREFS_NAME = "autoeq_dac_headphones"
    private const val KEY_PREFIX = "dac:"
    private const val LAST_HEADPHONE_KEY = "last_connected_headphone"
    private const val RECENT_HEADPHONES_KEY = "recent_headphones"
    private const val HIDDEN_MY_HEADPHONES_KEY = "hidden_my_headphones"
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

    private fun parseHiddenSet(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet(arr.length()) {
                for (i in 0 until arr.length()) {
                    val dir = arr.optString(i)
                    if (dir.isNotBlank()) add(dir)
                }
            }
        }.getOrDefault(emptySet())
    }

    private fun encodeHiddenSet(dirs: Set<String>): String {
        val arr = JSONArray()
        for (dir in dirs) arr.put(dir)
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
            if (hiddenMyHeadphonesCache == null) {
                hiddenMyHeadphonesCache = parseHiddenSet(snapshot[HIDDEN_MY_HEADPHONES_KEY] as? String)
            }
            if (recentHeadphonesCache == null) {
                val rawRecent = snapshot[RECENT_HEADPHONES_KEY] as? String
                val storedRecent = parseRecentList(rawRecent)
                recentHeadphonesCache = if (rawRecent != null) {
                    storedRecent
                } else {
                    val hidden = hiddenMyHeadphonesCache.orEmpty()
                    (listOfNotNull(lastHeadphone) + dacEntries)
                        .filterNot { it.relativeDir in hidden }
                        .distinctBy { it.relativeDir }
                        .take(MAX_RECENT_HEADPHONES)
                }
            }
            prefsWarmed = true
        }
    }

    fun getHiddenMyHeadphones(context: Context): Set<String> {
        return hiddenMyHeadphonesCache ?: run {
            warmPrefs(context)
            hiddenMyHeadphonesCache ?: emptySet()
        }
    }

    fun removeMyHeadphone(context: Context, relativeDir: String) {
        if (relativeDir.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        synchronized(prefsLock) {
            val existingRecent = recentHeadphonesCache ?: parseRecentList(prefs.getString(RECENT_HEADPHONES_KEY, null))
            val removedDirs = HashSet<String>().apply { add(relativeDir) }
            val updatedRecent = existingRecent.filterNot { entry ->
                val matches = entry.relativeDir == relativeDir || OpraRepository.presetId(entry) == relativeDir
                if (matches) removedDirs += entry.relativeDir
                matches
            }
            recentHeadphonesCache = updatedRecent

            val existingHidden = hiddenMyHeadphonesCache ?: parseHiddenSet(prefs.getString(HIDDEN_MY_HEADPHONES_KEY, null))
            val updatedHidden = existingHidden + removedDirs
            hiddenMyHeadphonesCache = updatedHidden

            val lastHp = (headphoneCache[LAST_HEADPHONE_KEY] as? AutoEqCatalog.Entry)
                ?: prefs.getString(LAST_HEADPHONE_KEY, null)?.let(::parseHeadphone)
            val clearLast = lastHp != null && (lastHp.relativeDir in removedDirs || OpraRepository.presetId(lastHp) == relativeDir)
            if (clearLast) headphoneCache.remove(LAST_HEADPHONE_KEY)

            prefs.edit {
                putString(RECENT_HEADPHONES_KEY, encodeRecentList(updatedRecent))
                    .putString(HIDDEN_MY_HEADPHONES_KEY, encodeHiddenSet(updatedHidden))
                if (clearLast) remove(LAST_HEADPHONE_KEY)
            }
        }
        recentVersion++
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
            val existingHidden = hiddenMyHeadphonesCache ?: parseHiddenSet(prefs.getString(HIDDEN_MY_HEADPHONES_KEY, null))
            val updatedHidden = existingHidden - entry.relativeDir
            hiddenMyHeadphonesCache = updatedHidden
            prefs.edit {
                putString("$KEY_PREFIX$dacKey", json)
                    .putString(LAST_HEADPHONE_KEY, json)
                    .putString(RECENT_HEADPHONES_KEY, encodeRecentList(updatedRecent))
                    .putString(HIDDEN_MY_HEADPHONES_KEY, encodeHiddenSet(updatedHidden))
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
