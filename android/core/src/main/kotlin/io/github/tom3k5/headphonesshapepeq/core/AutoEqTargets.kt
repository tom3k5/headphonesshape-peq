package io.github.tom3k5.headphonesshapepeq.core

import io.github.tom3k5.headphonesshapepeq.core.native.MoondropCodec
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Target-curve catalogue and client-side retargeting for jaakkopasanen/AutoEq (`targets` CSV files).
 * Uses [EqSimplify.fitCurve] to recompute DAC-bounded PEQ filters against any selected headphone target curve.
 */
object AutoEqTargets {
    const val BASE_TARGETS_URL = "https://raw.githubusercontent.com/jaakkopasanen/AutoEq/master/targets/"
    const val GRID_POINTS = 128
    val TARGET_GRID: Dsp.FreqGrid by lazy { Dsp.FreqGrid(Dsp.logFreqs(GRID_POINTS, Dsp.FMIN, Dsp.FMAX)) }

    fun targetCsvUrl(csvFile: String): String = BASE_TARGETS_URL + encodePathSegment(csvFile)

    data class TargetSpec(
        val id: String,
        val label: String,
        val shortLabel: String,
        val csvFile: String?,
        val bassGainDb: Double = 0.0,
    ) {
        val isDefault: Boolean get() = csvFile == null
        val csvUrl: String?
            get() = csvFile?.let(::targetCsvUrl)
    }

    data class BaselineSpec(
        val csvFile: String,
        val bassGainDb: Double,
    ) {
        val csvUrl: String
            get() = targetCsvUrl(csvFile)
    }

    data class RetargetResult(
        val eq: ImportedEq,
        val maxErrorDb: Double,
        val rmsErrorDb: Double,
    )

    val DEFAULT = TargetSpec("default", "AutoEq Default", "AutoEq", null)

    val HARMAN_IE_2019 = TargetSpec("harman-ie-2019", "Harman in-ear 2019", "Harman IE 19", "Harman in-ear 2019.csv")
    val HARMAN_IE_2019_NB = TargetSpec("harman-ie-2019-nb", "Harman in-ear 2019 (no bass)", "Harman IE NB", "Harman in-ear 2019 without bass.csv")
    val ORATORY_IE = TargetSpec("oratory-ie", "oratory1990 in-ear", "oratory IE", "oratory1990 in-ear.csv")
    val ORATORY_IE_NB = TargetSpec("oratory-ie-nb", "oratory1990 in-ear (no bass)", "oratory IE NB", "oratory1990 in-ear without bass.csv")
    val AUTOEQ_IE_NB = TargetSpec("autoeq-ie-nb", "AutoEq in-ear (no bass)", "AutoEq NB", "AutoEq in-ear.csv")
    val JM1_HARMAN = TargetSpec("jm1-harman", "JM-1 with Harman (+6.5 dB bass)", "JM-1 Harman", "JM-1 with Harman treble filter.csv", bassGainDb = 6.5)
    val JM1_HARMAN_NB = TargetSpec("jm1-harman-nb", "JM-1 with Harman (no bass)", "JM-1 NB", "JM-1 with Harman treble filter.csv")

    val HARMAN_OE_2018 = TargetSpec("harman-oe-2018", "Harman over-ear 2018", "Harman OE 18", "Harman over-ear 2018.csv")
    val HARMAN_OE_2018_NB = TargetSpec("harman-oe-2018-nb", "Harman over-ear 2018 (no bass)", "Harman OE NB", "Harman over-ear 2018 without bass.csv")
    val ORATORY_OE = TargetSpec("oratory-oe", "oratory1990 optimum HiFi", "oratory OE", "oratory1990 optimum hifi over-ear.csv")
    val HARMAN_OE_2015 = TargetSpec("harman-oe-2015", "Harman over-ear 2015", "Harman OE 15", "Harman over-ear 2015.csv")
    val HARMAN_OE_2013 = TargetSpec("harman-oe-2013", "Harman over-ear 2013", "Harman OE 13", "Harman over-ear 2013.csv")

    val DF_5128_TILT = TargetSpec("df-5128-tilt", "Diffuse Field 5128 (-1 dB/oct)", "DF -1dB/oct", "Diffuse field 5128 -1dB per octave.csv")
    val DF_5128 = TargetSpec("df-5128", "Diffuse Field 5128", "DF 5128", "Diffuse field 5128.csv")
    val DF_KEMAR = TargetSpec("df-kemar", "Diffuse Field GRAS KEMAR", "DF KEMAR", "Diffuse field GRAS KEMAR.csv")

    val HMS_HARMAN_IE = TargetSpec("hms-harman-ie", "HMS II.3 Harman in-ear 2019", "HMS Harman IE", "HMS II.3 Harman in-ear 2019 without bass.csv", bassGainDb = 9.5)
    val HMS_HARMAN_OE = TargetSpec("hms-harman-oe", "HMS II.3 Harman over-ear 2018", "HMS Harman OE", "HMS II.3 Harman over-ear 2018 without bass.csv", bassGainDb = 6.0)

    val FLAT = TargetSpec("flat", "Flat (0 dB reference)", "Flat", "zero.csv")

    val ALL_TARGETS: List<TargetSpec> = listOf(
        DEFAULT,
        HARMAN_IE_2019, HARMAN_IE_2019_NB, ORATORY_IE, ORATORY_IE_NB, AUTOEQ_IE_NB,
        JM1_HARMAN, JM1_HARMAN_NB,
        HARMAN_OE_2018, HARMAN_OE_2018_NB, ORATORY_OE, HARMAN_OE_2015, HARMAN_OE_2013,
        DF_5128_TILT, DF_5128, DF_KEMAR,
        HMS_HARMAN_IE, HMS_HARMAN_OE,
        FLAT,
    )

    fun findById(id: String?): TargetSpec = ALL_TARGETS.firstOrNull { it.id == id } ?: DEFAULT

    /**
     * Returns the baseline target curve and bass shelf that `jaakkopasanen/AutoEq/results/` used for [entry].
     * Derived from AutoEq's `dbtools/create_webapp_data.py` target compatibility mapping.
     */
    fun baselineFor(entry: AutoEqCatalog.Entry): BaselineSpec {
        val src = entry.source.lowercase()
        val rig = entry.rig?.lowercase().orEmpty()
        val form = entry.formFactor?.lowercase().orEmpty()
        val hmsLegacy = src == "innerfidelity" || src == "headphone.com legacy" || (src == "rtings" && "hms" in rig)
        val bk5128Or4620 = "5128" in rig || "4620" in rig

        return when {
            form == "over-ear" || form == "on-ear" -> when {
                hmsLegacy -> BaselineSpec("HMS II.3 Harman over-ear 2018 without bass.csv", 6.0)
                src == "crinacle" && "ears" in rig -> BaselineSpec("crinacle EARS + 711 Harman over-ear 2018 without bass.csv", 6.0)
                bk5128Or4620 || (src == "hypethesonics" && form == "over-ear") -> BaselineSpec("LMG 5128 0.6 without bass.csv", 6.0)
                else -> BaselineSpec("Harman over-ear 2018 without bass.csv", 6.0)
            }
            hmsLegacy -> BaselineSpec("HMS II.3 AutoEq in-ear.csv", 8.0)
            bk5128Or4620 -> BaselineSpec("JM-1 with Harman treble filter.csv", 6.5)
            else -> BaselineSpec("AutoEq in-ear.csv", 8.0)
        }
    }

    /** Returns the list of AutoEQ target options compatible with [entry]'s measurement rig and form factor. */
    fun compatibleTargets(entry: AutoEqCatalog.Entry): List<TargetSpec> {
        val src = entry.source.lowercase()
        val rig = entry.rig?.lowercase().orEmpty()
        val form = entry.formFactor?.lowercase().orEmpty()
        val hmsLegacy = src == "innerfidelity" || src == "headphone.com legacy" || (src == "rtings" && "hms" in rig)
        val bk5128Or4620 = "5128" in rig || "4620" in rig

        return when {
            form == "over-ear" || form == "on-ear" -> when {
                hmsLegacy -> listOf(DEFAULT, HMS_HARMAN_OE, FLAT)
                else -> listOf(DEFAULT, HARMAN_OE_2018_NB, ORATORY_OE, HARMAN_OE_2015, HARMAN_OE_2013, DF_KEMAR, DF_5128_TILT, FLAT)
            }
            hmsLegacy -> listOf(DEFAULT, HMS_HARMAN_IE, DF_5128_TILT, FLAT)
            bk5128Or4620 -> listOf(DEFAULT, JM1_HARMAN_NB, DF_5128_TILT, DF_5128, FLAT)
            else -> listOf(DEFAULT, HARMAN_IE_2019, HARMAN_IE_2019_NB, ORATORY_IE, ORATORY_IE_NB, AUTOEQ_IE_NB, DF_5128_TILT, FLAT)
        }
    }

    /**
     * Returns all target curves with [entry]-compatible curves prioritized first (keeping [DEFAULT] at the top and [FLAT] at the end).
     */
    fun availableTargets(entry: AutoEqCatalog.Entry?): List<TargetSpec> {
        if (entry == null) return ALL_TARGETS
        val recommended = compatibleTargets(entry).filter { it != FLAT }
        return (recommended + ALL_TARGETS).distinct()
    }

    /** Parses an AutoEq `targets` CSV file (`frequency,raw`) into sorted `(freqHz, db)` points. */
    fun parseTargetCsv(csv: String): List<Pair<Double, Double>> {
        val out = ArrayList<Pair<Double, Double>>(720)
        for (rawLine in csv.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("frequency", ignoreCase = true)) continue
            val comma = line.indexOf(',')
            if (comma <= 0) continue
            val f = line.substring(0, comma).toDoubleOrNull() ?: continue
            val db = line.substring(comma + 1).substringBefore(',').toDoubleOrNull() ?: continue
            if (f > 0.0 && f.isFinite() && db.isFinite()) out += f to db
        }
        out.sortBy { it.first }
        return out
    }

    /** Parses an AutoEq `GraphicEQ.txt` line (`GraphicEQ: f1 db1; f2 db2; ...`) into sorted `(freqHz, db)` points. */
    fun parseGraphicEq(text: String): List<Pair<Double, Double>> {
        val body = text.substringAfter("GraphicEQ:", text)
        val out = ArrayList<Pair<Double, Double>>(140)
        for (rawPart in body.split(';')) {
            val trimmed = rawPart.trim()
            if (trimmed.isEmpty()) continue
            val space = trimmed.indexOfFirst { it.isWhitespace() }
            if (space <= 0) continue
            val f = trimmed.substring(0, space).toDoubleOrNull() ?: continue
            val db = trimmed.substring(space + 1).trim().toDoubleOrNull() ?: continue
            if (f > 0.0 && f.isFinite() && db.isFinite()) out += f to db
        }
        out.sortBy { it.first }
        return out
    }

    /** Evaluates a target CSV curve (+ optional bass shelf) on [grid] and aligns 1 kHz to 0 dB. */
    fun evaluateCurveAt1kAligned(
        points: List<Pair<Double, Double>>,
        bassGainDb: Double = 0.0,
        grid: Dsp.FreqGrid = Dsp.DISPLAY_GRID,
    ): DoubleArray {
        val curve = evaluateTargetOnGrid(points, bassGainDb, grid)
        val ref1k = interpolateArrayAt(grid.freqs, curve, 1000.0)
        if (ref1k != 0.0) {
            for (i in curve.indices) curve[i] -= ref1k
        }
        return curve
    }

    /** Mean dB level across the midrange band ([fLo]..[fHi] Hz) on a log-spaced [grid]. */
    fun midrangeMeanDb(
        grid: Dsp.FreqGrid,
        curve: DoubleArray,
        fLo: Double = 300.0,
        fHi: Double = 2000.0,
    ): Double {
        var sum = 0.0
        var count = 0
        for (i in grid.freqs.indices) {
            val f = grid.freqs[i]
            if (f in fLo..fHi && curve[i].isFinite()) {
                sum += curve[i]
                count++
            }
        }
        return if (count > 0) sum / count else interpolateArrayAt(grid.freqs, curve, 1000.0)
    }

    /** Evaluates a target CSV curve (+ optional bass shelf) on [grid] and aligns the 300 Hz – 2 kHz midrange average to 0 dB. */
    fun evaluateCurveMidrangeAligned(
        points: List<Pair<Double, Double>>,
        bassGainDb: Double = 0.0,
        grid: Dsp.FreqGrid = Dsp.DISPLAY_GRID,
    ): DoubleArray = alignToMidrangeZero(grid, evaluateTargetOnGrid(points, bassGainDb, grid))

    /** Shifts [curve] so its 300 Hz – 2 kHz midrange average on [grid] equals 0 dB. */
    fun alignToMidrangeZero(
        grid: Dsp.FreqGrid,
        curve: DoubleArray,
    ): DoubleArray {
        val ref = midrangeMeanDb(grid, curve)
        return if (ref == 0.0) curve.copyOf() else DoubleArray(curve.size) { i -> curve[i] - ref }
    }

    /**
     * Reconstructs the un-equalized ("Original") headphone response curve on [grid] from the headphone's
     * AutoEQ [baselinePoints] + [baselineBassGainDb], its `GraphicEQ.txt` [graphicEqPoints], and optionally its
     * `ParametricEQ.txt` [baselineEq] (used to undo AutoEQ's headroom offset cleanly so `Original + EQ == Target`).
     */
    fun reconstructOriginalCurve(
        baselinePoints: List<Pair<Double, Double>>,
        baselineBassGainDb: Double,
        graphicEqPoints: List<Pair<Double, Double>>,
        baselineEq: ImportedEq?,
        grid: Dsp.FreqGrid = Dsp.DISPLAY_GRID,
        midrangeAlign: Boolean = false,
    ): DoubleArray {
        require(graphicEqPoints.isNotEmpty()) { "Empty GraphicEQ curve" }
        val base = if (midrangeAlign) evaluateCurveMidrangeAligned(baselinePoints, baselineBassGainDb, grid)
        else evaluateCurveAt1kAligned(baselinePoints, baselineBassGainDb, grid)
        val geq = DoubleArray(grid.size) { i -> interpolateLog(graphicEqPoints, grid.freqs[i]) }
        val offsetDb = if (baselineEq != null && baselineEq.bands.isNotEmpty()) {
            val peq = Dsp.responseDb(baselineEq.bands, ShelfForm.Q, grid)
            val diffs = DoubleArray(grid.size) { i -> peq[i] - geq[i] }.apply { sort() }
            diffs[diffs.size / 2]
        } else {
            -(geq.max())
        }
        return DoubleArray(grid.size) { i -> base[i] - (geq[i] + offsetDb) }
    }

    /** Evaluates a target CSV curve (+ optional AutoEQ 105 Hz Q 0.7 bass shelf) on a frequency grid. */
    fun evaluateTargetOnGrid(
        points: List<Pair<Double, Double>>,
        bassGainDb: Double = 0.0,
        grid: Dsp.FreqGrid = TARGET_GRID,
    ): DoubleArray {
        require(points.isNotEmpty()) { "Empty target curve" }
        val out = DoubleArray(grid.size) { i -> interpolateLog(points, grid.freqs[i]) }
        if (bassGainDb != 0.0) {
            Dsp.addBandDb(Band("bass", FilterType.LOW_SHELF, 105.0, bassGainDb, 0.7, enabled = true), ShelfForm.Q, grid, out)
        }
        return out
    }

    private fun interpolateLog(points: List<Pair<Double, Double>>, f: Double): Double {
        if (f <= points.first().first) return points.first().second
        if (f >= points.last().first) return points.last().second
        val lnF = ln(f)
        var lo = 0
        var hi = points.lastIndex
        while (hi - lo > 1) {
            val mid = (lo + hi) ushr 1
            if (points[mid].first <= f) lo = mid else hi = mid
        }
        val (f0, y0) = points[lo]
        val (f1, y1) = points[hi]
        if (f1 <= f0) return y0
        val t = (lnF - ln(f0)) / (ln(f1) - ln(f0))
        return y0 + t * (y1 - y0)
    }

    /**
     * Shifts [baselineEq] (from `results/.../ParametricEQ.txt`) from [baselineCurveDb] to [targetCurveDb]
     * and fits up to [caps.bands] hardware filters within [caps].
     */
    fun retarget(
        baselineEq: ImportedEq,
        baselineCurveDb: DoubleArray,
        targetCurveDb: DoubleArray,
        caps: DeviceCapabilities,
    ): RetargetResult? {
        val eq1 = retargetDesiredDb(baselineEq, baselineCurveDb, targetCurveDb) ?: return null
        return fitCurveForCaps(eq1, baselineEq.bands, caps)
    }

    /**
     * Shifts [baselineEq] from [baselineCurveDb] to [targetCurveDb] and fits hardware filters validated
     * against [target]'s full device constraints (bands, Q30/codec limits, preamp range, shelf rules).
     */
    fun retarget(
        baselineEq: ImportedEq,
        baselineCurveDb: DoubleArray,
        targetCurveDb: DoubleArray,
        target: DeviceTarget,
    ): RetargetResult? {
        val eq1 = retargetDesiredDb(baselineEq, baselineCurveDb, targetCurveDb) ?: return null
        return fitCurveForTarget(eq1, baselineEq.bands, target)
    }

    /**
     * Simulates [targetOriginalDb] using headphones whose measured un-equalized response is [sourceOriginalDb]
     * (both evaluated on [TARGET_GRID]), fitting up to [caps.bands] hardware filters within [caps].
     */
    fun simulateHeadphone(
        sourceOriginalDb: DoubleArray,
        targetOriginalDb: DoubleArray,
        caps: DeviceCapabilities,
        scale: Double = 1.0,
    ): RetargetResult? {
        val eqDesired = simulateDesiredDb(sourceOriginalDb, targetOriginalDb, scale) ?: return null
        return fitCurveForCaps(eqDesired, emptyList(), caps)
    }

    /**
     * Simulates [targetOriginalDb] from [sourceOriginalDb] and fits hardware filters validated
     * against [target]'s full device constraints.
     */
    fun simulateHeadphone(
        sourceOriginalDb: DoubleArray,
        targetOriginalDb: DoubleArray,
        target: DeviceTarget,
        scale: Double = 1.0,
    ): RetargetResult? {
        val eqDesired = simulateDesiredDb(sourceOriginalDb, targetOriginalDb, scale) ?: return null
        return fitCurveForTarget(eqDesired, emptyList(), target)
    }

    private fun retargetDesiredDb(
        baselineEq: ImportedEq,
        baselineCurveDb: DoubleArray,
        targetCurveDb: DoubleArray,
    ): DoubleArray? {
        if (baselineCurveDb.size != GRID_POINTS || targetCurveDb.size != GRID_POINTS) return null
        val grid = TARGET_GRID
        val eq0 = Dsp.responseDb(baselineEq.bands, ShelfForm.Q, grid)
        // Keep 1 kHz level aligned across target curves that use different 1 kHz normalization offsets (e.g. JM-1 vs Diffuse Field).
        val base1k = interpolateArrayAt(grid.freqs, baselineCurveDb, 1000.0)
        val targ1k = interpolateArrayAt(grid.freqs, targetCurveDb, 1000.0)
        val refShift = targ1k - base1k
        return DoubleArray(GRID_POINTS) { i ->
            eq0[i] + (targetCurveDb[i] - baselineCurveDb[i]) - refShift
        }
    }

    private fun simulateDesiredDb(
        sourceOriginalDb: DoubleArray,
        targetOriginalDb: DoubleArray,
        scale: Double,
    ): DoubleArray? {
        if (sourceOriginalDb.size != GRID_POINTS || targetOriginalDb.size != GRID_POINTS) return null
        val grid = TARGET_GRID
        val srcMid = midrangeMeanDb(grid, sourceOriginalDb)
        val tgtMid = midrangeMeanDb(grid, targetOriginalDb)
        val k = scale.coerceIn(0.0, 1.0)
        return DoubleArray(GRID_POINTS) { i ->
            ((targetOriginalDb[i] - tgtMid) - (sourceOriginalDb[i] - srcMid)) * k
        }
    }

    private fun fitCurveForCaps(
        desiredDb: DoubleArray,
        initial: List<Band>,
        caps: DeviceCapabilities,
    ): RetargetResult? {
        val fitted = EqSimplify.fitCurve(desiredDb, initial, caps.bands, caps, caps.shelfForm) ?: return null
        val maxBoost = Preamp.maxResponseDb(fitted.bands, caps.shelfForm).coerceAtLeast(0.0)
        var preampDb = Preamp.floorTo(-maxBoost, 0.1).coerceIn(Preamp.FLOOR_DB, 0.0)
        if (preampDb + maxBoost > 1e-9 && preampDb > Preamp.FLOOR_DB) {
            preampDb = Preamp.floorTo(preampDb - 0.1 + 1e-9, 0.1).coerceIn(Preamp.FLOOR_DB, 0.0)
        }
        return RetargetResult(ImportedEq(fitted.bands, preampDb), fitted.maxErrorDb, fitted.rmsErrorDb)
    }

    private const val MAX_TARGET_FIT_TRIES = 14
    private val bandNumberPattern = Regex("""(?:^Band | band )(\d+)\b""")

    private fun fitCurveForTarget(
        desiredDb: DoubleArray,
        initial: List<Band>,
        target: DeviceTarget,
    ): RetargetResult? {
        val caps = target.caps
        val limits = HashMap<String, EqSimplify.BandLimit>()
        var tries = 0
        while (tries++ < MAX_TARGET_FIT_TRIES) {
            val fitted = EqSimplify.fitCurve(desiredDb, initial, caps.bands, caps, caps.shelfForm, limits) ?: return null
            val bands = normalizeFittedBands(fitted.bands, target)
            val preampDb = preampForTarget(bands, target)
            if (target.readOnly) {
                val (maxErr, rmsErr) = curveErrors(desiredDb, bands, target.shelfForm)
                return RetargetResult(ImportedEq(bands, preampDb), maxErr, rmsErr)
            }
            val probe = Profile("fit", "fit", bands = bands, preampDb = preampDb, createdAt = 0, updatedAt = 0)
            val issues = DeviceFit.block(target, probe).issues
            if (issues.isEmpty()) {
                val (maxErr, rmsErr) = curveErrors(desiredDb, bands, target.shelfForm)
                return RetargetResult(ImportedEq(bands, preampDb), maxErr, rmsErr)
            }
            if (!tightenTargetLimits(bands, issues, caps, limits)) break
        }
        return null
    }

    private fun normalizeFittedBands(bands: List<Band>, target: DeviceTarget): List<Band> {
        val caps = target.caps
        val shelfStep = target.highShelfStepDb
        return bands.map { b ->
            val f = if (target.usesWalkPlayRules) Math.round(b.freqHz).toDouble().coerceIn(caps.freqMinHz, caps.freqMaxHz)
            else b.freqHz.coerceIn(caps.freqMinHz, caps.freqMaxHz)
            val rawGain = if (b.type.isPass) 0.0 else b.gainDb.coerceIn(caps.gainRange(b.type))
            val g = when {
                b.type.isPass -> 0.0
                b.type == FilterType.HIGH_SHELF && shelfStep != null ->
                    (Math.round(rawGain / shelfStep) * shelfStep).coerceIn(caps.gainRange(b.type))
                target.usesWalkPlayRules -> Preamp.floorTo(rawGain, 0.1).coerceIn(caps.gainRange(b.type))
                else -> rawGain
            }
            val q = b.q.coerceIn(target.qRange(b.type))
            b.copy(freqHz = f, gainDb = g, q = q)
        }
    }

    private fun preampForTarget(bands: List<Band>, target: DeviceTarget): Double {
        if (!target.hasPreamp || target.walkplay == DeviceProtocol.EPZ_TP65) return 0.0
        val maxBoost = Preamp.maxResponseDb(bands, target.shelfForm).coerceAtLeast(0.0)
        val step = target.preampStep
        var pre = Preamp.floorTo(-maxBoost, step).coerceIn(target.preampMin, target.preampMax)
        // Guard against Preamp.floorTo's 1e-6 grid tolerance or Q8.8 quantization rounding UP into clipping.
        if (pre + maxBoost > 1e-9 && pre > target.preampMin) {
            pre = Preamp.floorTo(pre - step + 1e-9, step).coerceIn(target.preampMin, target.preampMax)
        }
        target.moondrop?.takeIf { !it.preGainHalfDbFallback && step == 0.1 }?.let { model ->
            val q8Db = MoondropCodec.gainRawQ8(model, MoondropCodec.GainRegister.PRE, pre) / 256.0
            if (q8Db + maxBoost > 0.0 && pre > target.preampMin) {
                pre = Preamp.floorTo(pre - step + 1e-9, step).coerceIn(target.preampMin, target.preampMax)
            }
        }
        if (target.emulatesHighShelf) {
            val hs = ProtocolMicro.highShelfGainSum(bands)
            if (pre + hs > target.preampMax) {
                pre = Preamp.floorTo(target.preampMax - hs, step).coerceIn(target.preampMin, target.preampMax)
            }
            if (pre + hs < target.preampMin) {
                val needed = target.preampMin - hs
                pre = (ceil(needed / step - 1e-6) * step).coerceIn(target.preampMin, target.preampMax)
            }
        }
        return pre
    }

    private fun tightenTargetLimits(
        bands: List<Band>,
        issues: List<String>,
        caps: DeviceCapabilities,
        limits: MutableMap<String, EqSimplify.BandLimit>,
    ): Boolean {
        var changed = false
        for (issue in issues) {
            val row = bandNumberPattern.find(issue)?.groupValues?.get(1)?.toIntOrNull() ?: continue
            val b = bands.getOrNull(row - 1) ?: continue
            val cur = limits[b.id] ?: EqSimplify.BandLimit()
            val qr = caps.qRange(b.type)
            val qLo = qr.start
            val qHi = qr.endInclusive
            val next = when {
                b.type == FilterType.HIGH_SHELF && ("plays its corner" in issue || b.q <= 1.0) -> {
                    val moved = cur.copy(fLo = max(cur.fLo, min(caps.freqMaxHz, b.freqHz * 1.3)))
                    if (moved != cur) moved else shrinkBandGain(cur, b)
                }
                b.type == FilterType.HIGH_SHELF ->
                    cur.copy(fLo = max(cur.fLo, min(caps.freqMaxHz, b.freqHz * 1.3)), qHi = min(cur.qHi, max(qLo, b.q / 1.25)))
                b.type == FilterType.LOW_SHELF && ("plays its corner" in issue || b.q <= 1.0) -> {
                    val moved = cur.copy(fHi = min(cur.fHi, max(caps.freqMinHz, b.freqHz / 1.3)))
                    if (moved != cur) moved else shrinkBandGain(cur, b)
                }
                b.type == FilterType.LOW_SHELF ->
                    cur.copy(fHi = min(cur.fHi, max(caps.freqMinHz, b.freqHz / 1.3)), qHi = min(cur.qHi, max(qLo, b.q / 1.25)))
                b.type == FilterType.PEAK && ("would need Q" in issue || "outside" in issue) ->
                    cur.copy(qHi = min(cur.qHi, max(qLo, b.q / 1.25)))
                b.type == FilterType.PEAK -> {
                    // Positive-gain RBJ PEAK overflows signed Q30 when Q is too low (large alpha) or gain > +6 dB.
                    val raisedQ = min(qHi, max(b.q * 1.35, b.q + 0.15))
                    if (b.q < 1.2 && raisedQ > cur.qLo + 1e-6) cur.copy(qLo = max(cur.qLo, raisedQ))
                    else shrinkBandGain(cur, b)
                }
                else -> cur
            }
            if (next != cur) {
                limits[b.id] = next
                changed = true
            }
        }
        return changed
    }

    private fun shrinkBandGain(cur: EqSimplify.BandLimit, b: Band): EqSimplify.BandLimit =
        if (b.gainDb >= 0.0) cur.copy(gHi = min(cur.gHi, max(0.0, b.gainDb - 1.0)))
        else cur.copy(gLo = max(cur.gLo, min(0.0, b.gainDb + 1.0)))

    private fun curveErrors(desiredDb: DoubleArray, bands: List<Band>, form: ShelfForm): Pair<Double, Double> {
        val resp = Dsp.responseDb(bands, form, TARGET_GRID)
        var maxErr = 0.0
        var sq = 0.0
        for (i in desiredDb.indices) {
            val e = abs(resp[i] - desiredDb[i])
            if (e > maxErr) maxErr = e
            sq += e * e
        }
        return maxErr to sqrt(sq / desiredDb.size)
    }

    /** Scales non-pass filter gains of [baseBands] by [factor] (0.0..1.0), quantized to 0.1 dB within [caps]. */
    fun scaleBands(baseBands: List<Band>, factor: Double, caps: DeviceCapabilities): List<Band> {
        val k = factor.coerceIn(0.0, 1.0)
        return baseBands.map { b ->
            if (b.type.isPass) b
            else {
                val gr = caps.gainRange(b.type)
                val g = (Math.round(b.gainDb * k * 10.0) / 10.0).coerceIn(gr.start, gr.endInclusive)
                b.copy(gainDb = g)
            }
        }
    }

    private fun interpolateArrayAt(freqs: DoubleArray, values: DoubleArray, f: Double): Double {
        for (i in 0 until freqs.lastIndex) {
            if (freqs[i] <= f && f <= freqs[i + 1]) {
                val t = (ln(f) - ln(freqs[i])) / (ln(freqs[i + 1]) - ln(freqs[i]))
                return values[i] + t * (values[i + 1] - values[i])
            }
        }
        return values.last()
    }

    private fun encodePathSegment(s: String): String {
        val sb = StringBuilder(s.length + 12)
        for (b in s.toByteArray(Charsets.UTF_8)) {
            val c = b.toInt() and 0xFF
            val unreserved = c in 'a'.code..'z'.code || c in 'A'.code..'Z'.code || c in '0'.code..'9'.code || c == '-'.code || c == '_'.code || c == '.'.code || c == '~'.code
            if (unreserved) sb.append(c.toChar())
            else sb.append('%').append("0123456789ABCDEF"[c ushr 4]).append("0123456789ABCDEF"[c and 0x0F])
        }
        return sb.toString()
    }
}
