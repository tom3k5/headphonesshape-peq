package io.github.tom3k5.headphonesshapepeq.core

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * "EQ simplified": the closest curve on fewer bands. A profile may have more enabled bands than the DAC has (10 on an 8-band Hi-MAX); [simplify] computes the bands the DAC can take, a pure function
 * with no side effects, so the caller keeps the library profile as it is and sends the result.
 *
 * The target is the response in dB of all enabled input bands on a 128-point log grid, always 20 Hz - 20 kHz ([Dsp] in [ShelfForm] `form`, the formula the editor graph draws). Bands are removed one at a time, greedily:
 * each step tries to remove every reducible band and to merge every two neighbours of the same type, fits all the remaining reducible bands to the target (Levenberg-Marquardt on ln f, gain and ln Q,
 * projected onto the DAC's limits), and keeps the candidate with the least squared error. Pass filters are never touched. Deterministic: fixed candidate order, fixed iteration counts, ties go to the
 * lower candidate, no randomness.
 */
object EqSimplify {
    /** [bands] are the bands to send (enabled; pass filters unchanged). [curveError] measures the errors after rounding. */
    data class Result(val bands: List<Band>, val maxErrorDb: Double, val rmsErrorDb: Double, val fromBands: Int, val toBands: Int)

    /**
     * What a retry may take away from one band (by its id): the frequency range and the highest Q the fit may give it. [DeviceFit.forSend] sets it for a band the DAC's own checks refused ("cannot be represented safely") and fits again.
     */
    data class BandLimit(
        val fLo: Double = 0.0,
        val fHi: Double = Double.POSITIVE_INFINITY,
        val qLo: Double = 0.0,
        val qHi: Double = Double.POSITIVE_INFINITY,
        val gLo: Double = Double.NEGATIVE_INFINITY,
        val gHi: Double = Double.POSITIVE_INFINITY,
    )

    /**
     * Optional psychoacoustic constraints for AutoEQ curve fitting ([fitCurve]).
     * Leaves [simplify] (exact curve matching of an existing user profile) untouched when null.
     */
    data class FitConfig(
        /** Hard upper corner frequency for PEAK filters when HIGH_SHELF is available (treble air uses HIGH_SHELF). */
        val peakMaxFreqHz: Double = 9_000.0,
        /** Upper corner frequency for PEAK filters on PEAK-only DACs that lack HIGH_SHELF. */
        val peakOnlyMaxFreqHz: Double = 10_000.0,
        /** Acoustic Q bounds for PEAK filters (min 0.45 prevents 5-octave fake-shelf PEAKs; max 6.0 matches AutoEq). */
        val peakQMin: Double = 0.45,
        val peakQMax: Double = 6.0,
        /** Acoustic corner & Q bounds for LOW_SHELF filters (AutoEq standard: ~105 Hz, Q 0.40..0.75). */
        val lowShelfFreqMinHz: Double = 40.0,
        val lowShelfFreqMaxHz: Double = 300.0,
        val shelfQMin: Double = 0.40,
        val shelfQMax: Double = 0.75,
        /** Acoustic corner & Q bounds for HIGH_SHELF filters (AutoEq standard: 5–12 kHz, Q 0.40..0.75). */
        val highShelfFreqMinHz: Double = 5_000.0,
        val highShelfFreqMaxHz: Double = 12_000.0,
        /** Collapses residuals above this frequency to a single mean-energy term (matching AutoEq `_optimizer_loss` >10 kHz). */
        val collapseAboveHz: Double = 10_000.0,
        /** Mild hinge penalty on excessive band gains (|gain| > 7.5 dB) to suppress canceling +/- pairs without splitting clean filters. */
        val gainPenalty: Double = 0.03,
        val gainPenaltyThresholdDb: Double = 7.5,
        /** Mild sharpness penalty on high-Q PEAK gain (`gain * max(0, Q - 2.5)`) to avoid ringing spikes. */
        val sharpnessPenalty: Double = 0.015,
        /** Bandwidth-aware penalty on overlapping opposite-sign PEAK pairs (M-shaping / wide-vs-narrow cancel fight). */
        val cancelPairPenalty: Double = 1.20,
        /** One-way Lorentzian cross-bleed fraction above which opposite-sign PEAK pairs incur [cancelPairPenalty]. */
        val cancelPairBleedThreshold: Double = 0.72,
        /** Mutual cross-bleed product (bleedA * bleedB) above which closely overlapping M-shaping PEAK pairs incur a stronger penalty. */
        val cancelPairMutualThreshold: Double = 0.62,
        /** Multiplier on [cancelPairPenalty] for mutual M-shaping overlap ([cancelPairMutualThreshold]). */
        val cancelPairMutualMultiplier: Double = 5.0,
        /** Prune negligible (< pruneGainDb) bands at the end of AutoEQ fitting when dropping them barely changes 20–10 kHz RMS. */
        val pruneGainDb: Double = 0.25,
    )

    /** Log-frequency span inside which any opposite-sign PEAK pair >= 1.5 dB is treated as overlapping. */
    const val OPPOSING_STRICT_LN = 0.16
    /** Log-frequency span (~0.65 oct, > half an octave) inside which wide-Q bleeding opposite-sign PEAK pairs >= 1.5 dB are flagged. */
    const val OPPOSING_WIDE_LN = 0.45
    /** Cross-bleed threshold at the opposing band's center frequency for wide-window (up to 0.45) opposing PEAK detection. */
    const val OPPOSING_BLEED_THRESHOLD = 0.78

    /** Approximate Lorentzian amplitude fraction (0..1) of a PEAK filter with [sourceQ] at log-frequency distance [lnDiff]. */
    fun peakBleed(sourceQ: Double, lnDiff: Double): Double {
        val u = 2.0 * sourceQ * lnDiff
        return 1.0 / (1.0 + u * u)
    }

    /** True when two enabled PEAK bands have opposite gains and substantially overlap/cancel each other. */
    fun isOpposingPeakPair(a: Band, b: Band): Boolean {
        if (!a.enabled || !b.enabled || a.type != FilterType.PEAK || b.type != FilterType.PEAK) return false
        if (a.gainDb * b.gainDb >= 0.0) return false
        val lnDiff = abs(ln(a.freqHz / b.freqHz))
        val minG = min(abs(a.gainDb), abs(b.gainDb))
        if (minG < 1.5) return false
        if (lnDiff < OPPOSING_STRICT_LN) return true
        if (lnDiff < OPPOSING_WIDE_LN) {
            val maxBleed = max(peakBleed(a.q, lnDiff), peakBleed(b.q, lnDiff))
            if (maxBleed >= OPPOSING_BLEED_THRESHOLD) return true
        }
        return false
    }

    /** Lists all overlapping opposite-sign PEAK band pairs matching [isOpposingPeakPair]. */
    fun opposingPeakPairs(bands: List<Band>): List<Pair<Band, Band>> {
        val out = ArrayList<Pair<Band, Band>>()
        for (a in bands.indices) {
            for (b in a + 1 until bands.size) {
                if (isOpposingPeakPair(bands[a], bands[b])) out += bands[a] to bands[b]
            }
        }
        return out
    }

    private data class EffectiveBounds(
        val fLo: Double,
        val fHi: Double,
        val gLo: Double,
        val gHi: Double,
        val qLo: Double,
        val qHi: Double,
    )

    private fun effectiveBounds(
        type: FilterType,
        id: String,
        caps: DeviceCapabilities,
        fLo: Double,
        fHi: Double,
        limits: Map<String, BandLimit>,
        config: FitConfig?,
    ): EffectiveBounds {
        val gr = caps.gainRange(type)
        val qr = caps.qRange(type)
        var tFLo = fLo
        var tFHi = fHi
        var tQLo = qr.start
        var tQHi = qr.endInclusive
        if (config != null) {
            when (type) {
                FilterType.PEAK -> {
                    val peakCap = if (FilterType.HIGH_SHELF in caps.types) config.peakMaxFreqHz else config.peakOnlyMaxFreqHz
                    tFHi = min(fHi, peakCap).coerceAtLeast(fLo)
                    if (qr.start < qr.endInclusive) {
                        val cLo = max(qr.start, config.peakQMin)
                        val cHi = min(qr.endInclusive, config.peakQMax)
                        if (cHi >= cLo) { tQLo = cLo; tQHi = cHi }
                    }
                }
                FilterType.LOW_SHELF -> {
                    tFLo = max(fLo, config.lowShelfFreqMinHz).coerceAtMost(fHi)
                    tFHi = min(fHi, config.lowShelfFreqMaxHz).coerceAtLeast(tFLo)
                    if (qr.start < qr.endInclusive) {
                        val cLo = max(qr.start, config.shelfQMin)
                        val cHi = min(qr.endInclusive, config.shelfQMax)
                        if (cHi >= cLo) { tQLo = cLo; tQHi = cHi }
                    }
                }
                FilterType.HIGH_SHELF -> {
                    tFLo = max(fLo, config.highShelfFreqMinHz).coerceAtMost(fHi)
                    tFHi = min(fHi, config.highShelfFreqMaxHz).coerceAtLeast(tFLo)
                    if (qr.start < qr.endInclusive) {
                        val cLo = max(qr.start, config.shelfQMin)
                        val cHi = min(qr.endInclusive, config.shelfQMax)
                        if (cHi >= cLo) { tQLo = cLo; tQHi = cHi }
                    }
                }
                else -> Unit
            }
        }
        val lim = limits[id]
        val jLo = max(tFLo, lim?.fLo ?: 0.0).coerceAtMost(fHi)
        val jHi = max(jLo, min(tFHi, lim?.fHi ?: Double.POSITIVE_INFINITY))
        val gLo = max(gr.start, lim?.gLo ?: Double.NEGATIVE_INFINITY)
        val gHi = max(gLo, min(gr.endInclusive, lim?.gHi ?: Double.POSITIVE_INFINITY))
        val qLo = max(tQLo, lim?.qLo ?: 0.0)
        val qHi = max(qLo, min(tQHi, lim?.qHi ?: Double.POSITIVE_INFINITY))
        return EffectiveBounds(jLo, jHi, gLo, gHi, qLo, qHi)
    }

    private const val GRID_POINTS = 128
    private val SIMPLIFY_GRID: Dsp.FreqGrid by lazy { Dsp.FreqGrid(Dsp.logFreqs(GRID_POINTS, Dsp.FMIN, Dsp.FMAX)) }
    private val errorFrequencies by lazy { Dsp.logFreqs(GRID_POINTS) + Dsp.DISPLAY_GRID.freqs }

    /**
     * RMS on the fit's 128-point grid. For the maximum also sample the graph grid and both curves' band
     * centres in the displayed range, where a narrow peak can fall between samples. Null for an invalid curve.
     */
    fun curveError(original: List<Band>, simplified: List<Band>, form: ShelfForm): Pair<Double, Double>? {
        val centres = (original + simplified).filter { it.enabled && it.freqHz in Dsp.FMIN..Dsp.FMAX }.map { it.freqHz }
        val grid = Dsp.FreqGrid(errorFrequencies + centres)
        val a = DoubleArray(grid.size)
        val b = DoubleArray(grid.size)
        try {
            for (x in original) if (x.enabled) Dsp.addBandDb(x, form, grid, a)
            for (x in simplified) if (x.enabled) Dsp.addBandDb(x, form, grid, b)
        } catch (e: IllegalArgumentException) {
            return null
        }
        var maxErr = 0.0
        var sum = 0.0
        for (i in 0 until grid.size) {
            val e = abs(b[i] - a[i])
            if (!e.isFinite()) return null
            if (e > maxErr) maxErr = e
            if (i < GRID_POINTS) sum += e * e
        }
        return maxErr to sqrt(sum / GRID_POINTS)
    }

    private const val SHORT_ITERS = 12
    private const val LONG_ITERS = 60
    private const val FINAL_ITERS = 80

    /** A fit stops when an accepted step gains less than this share of the error (the short runs only rank candidates, so they stop early). */
    private const val SHORT_TOL = 1e-3
    private const val LONG_TOL = 1e-7
    private const val FINAL_TOL = 1e-10

    /** A candidate whose squared error is below this cannot be beaten (the first such one wins): a band at 0 dB left out. */
    private const val EXACT = 1e-14
    private const val FINALISTS = 3
    private const val MERGE_Q_FACTOR = 0.8

    /** The Q a shelf that is fitted as a PEAK starts from. */
    private const val SWAP_Q = 0.5

    /**
     * The enabled [bands] on at most [maxBands] bands within [caps], or null when there is nothing to do (at most [maxBands] enabled, every type offered, every frequency inside the DAC's range) or it cannot be done (an enabled band with a type, gain or Q outside [caps], or the pass filters
     * alone fill [maxBands]); such a profile stays as it is and the ordinary checks speak for it. A shelf the DAC does not offer, on a DAC that offers PEAK, is fitted as a PEAK (the target is still the shelf), and a band whose frequency is outside what the DAC takes is moved into it, also when the band count already fits (gain and Q outside the limits stay a refusal). Disabled bands are not in the result. Band order follows the input; a merged band takes the place and id of the first of the two.
     */
    fun simplify(bands: List<Band>, maxBands: Int, caps: DeviceCapabilities, form: ShelfForm = caps.shelfForm, limits: Map<String, BandLimit> = emptyMap()): Result? {
        val enabled = bands.withIndex().filter { it.value.enabled }
        // the bands the result may have sit in the DAC's frequency range inside 20 Hz - 20 kHz; the target and the error are always on 20 Hz - 20 kHz (a bass the DAC cannot reach is still in the target)
        val fLo = max(Dsp.FMIN, caps.freqMinHz)
        val fHi = min(Dsp.FMAX, caps.freqMaxHz)
        if (!(fHi > fLo)) return null
        val adjusted = enabled.count { needsAdjusting(it.value, caps, fLo, fHi) }
        if (enabled.size <= maxBands && adjusted == 0) return null
        val passCount = enabled.count { it.value.type.isPass }
        if (passCount >= maxBands) return null
        if (enabled.any { !fits(it.value, caps) || it.value.exceedsShelfCeiling(form) }) return null

        val grid = SIMPLIFY_GRID
        val n = grid.size
        val target = DoubleArray(n)
        val fixed = DoubleArray(n) // the pass filters' share
        try {
            for ((_, b) in enabled) {
                Dsp.addBandDb(b, form, grid, target)
                if (b.type.isPass) Dsp.addBandDb(b, form, grid, fixed)
            }
        } catch (e: IllegalArgumentException) {
            return null
        }
        return fitToTargetGrid(enabled, target, fixed, maxBands, caps, form, limits, originalBands = bands)
    }

    /**
     * Fits up to [maxBands] filters (seeded from [initial] and multi-start residual/shelf candidates within [caps])
     * onto an arbitrary 128-point log frequency curve [targetDb] (20 Hz - 20 kHz) using [form].
     * Optional per-frequency [weights] (size 128, non-negative) prioritize perceptually critical bands (e.g. <= 6 kHz),
     * and optional [config] enforces AutoEQ psychoacoustic filter bounds & loss regularization.
     */
    fun fitCurve(
        targetDb: DoubleArray,
        initial: List<Band>,
        maxBands: Int,
        caps: DeviceCapabilities,
        form: ShelfForm = caps.shelfForm,
        limits: Map<String, BandLimit> = emptyMap(),
        weights: DoubleArray? = null,
        config: FitConfig? = null,
    ): Result? {
        if (targetDb.size != GRID_POINTS || maxBands <= 0) return null
        if (weights != null && weights.size != GRID_POINTS) return null
        val fLo = max(Dsp.FMIN, caps.freqMinHz)
        val fHi = min(Dsp.FMAX, caps.freqMaxHz)
        if (!(fHi > fLo)) return null
        val seedSets = ArrayList<List<Band>>(6)
        val hasLs = FilterType.LOW_SHELF in caps.types
        val hasHs = FilterType.HIGH_SHELF in caps.types
        if (initial.isNotEmpty()) {
            buildInitialSeed(initial, maxBands, caps, fLo, fHi, limits, config)?.let { seedSets += it }
        }
        if (hasLs && hasHs && maxBands >= 3) {
            residualPeakSeeds(targetDb, maxBands, caps, fLo, fHi, form, includeLowShelf = true, includeHighShelf = true, weights = weights, config = config)?.let { seedSets += it }
        }
        if (hasHs && maxBands >= 2) {
            residualPeakSeeds(targetDb, maxBands, caps, fLo, fHi, form, includeLowShelf = false, includeHighShelf = true, weights = weights, config = config)?.let { seedSets += it }
        }
        if (hasLs && maxBands >= 2) {
            residualPeakSeeds(targetDb, maxBands, caps, fLo, fHi, form, includeLowShelf = true, includeHighShelf = false, weights = weights, config = config)?.let { seedSets += it }
        }
        residualPeakSeeds(targetDb, maxBands, caps, fLo, fHi, form, includeLowShelf = false, includeHighShelf = false, weights = weights, config = config)?.let { seedSets += it }
        uniformPeakSeeds(maxBands, caps, fLo, fHi, config)?.let { seedSets += it }
        var best: Result? = null
        var bestScore = Double.POSITIVE_INFINITY
        for (seed in seedSets) {
            val res = fitToTargetGrid(seed.withIndex().toList(), targetDb, DoubleArray(GRID_POINTS), maxBands, caps, form, limits, weights = weights, config = config) ?: continue
            val score = candidateObjective(res.bands, targetDb, form, weights, config)
            if (best == null || score < bestScore - 1e-6 ||
                (abs(score - bestScore) <= 1e-6 && res.maxErrorDb < best.maxErrorDb)
            ) {
                best = res
                bestScore = score
            }
        }
        return best
    }

    private fun candidateObjective(
        bands: List<Band>,
        targetDb: DoubleArray,
        form: ShelfForm,
        weights: DoubleArray?,
        config: FitConfig?,
    ): Double {
        val resp = DoubleArray(GRID_POINTS)
        runCatching {
            for (b in bands) if (b.enabled) Dsp.addBandDb(b, form, SIMPLIFY_GRID, resp)
        }.onFailure { return Double.POSITIVE_INFINITY }
        val res = DoubleArray(GRID_POINTS) { i -> resp[i] - targetDb[i] }
        if (!res.all { it.isFinite() }) return Double.POSITIVE_INFINITY
        if (config != null && config.collapseAboveHz.isFinite()) {
            val hiIdx = SIMPLIFY_GRID.freqs.indexOfFirst { it > config.collapseAboveHz }
            if (hiIdx in 0 until GRID_POINTS) {
                var sum = 0.0
                val count = GRID_POINTS - hiIdx
                for (i in hiIdx until GRID_POINTS) sum += res[i]
                val mean = sum / count
                for (i in hiIdx until GRID_POINTS) res[i] = mean
            }
        }
        var sq = 0.0
        for (i in 0 until GRID_POINTS) {
            val w = weights?.get(i)?.coerceAtLeast(0.0) ?: 1.0
            sq += w * res[i] * res[i]
        }
        if (config != null) {
            for (b in bands) {
                if (!b.enabled || b.type.isPass) continue
                val excess = abs(b.gainDb) - config.gainPenaltyThresholdDb
                if (excess > 0.0) sq += config.gainPenalty * excess * excess
                if (b.type == FilterType.PEAK && b.q > 2.5) {
                    val u = (b.q - 2.5) / 3.5
                    sq += config.sharpnessPenalty * b.gainDb * b.gainDb * u * u
                }
            }
            if (config.cancelPairPenalty > 0.0) {
                val bleedThresh = config.cancelPairBleedThreshold
                val mutThresh = config.cancelPairMutualThreshold
                val mutLam = config.cancelPairPenalty * config.cancelPairMutualMultiplier
                for (a in bands.indices) {
                    val ba = bands[a]
                    if (!ba.enabled || ba.type != FilterType.PEAK || ba.gainDb == 0.0) continue
                    val lna = ln(ba.freqHz)
                    for (b in a + 1 until bands.size) {
                        val bb = bands[b]
                        if (!bb.enabled || bb.type != FilterType.PEAK || ba.gainDb * bb.gainDb >= 0.0) continue
                        val d = abs(lna - ln(bb.freqHz))
                        val betaB = peakBleed(bb.q, d)
                        val betaA = peakBleed(ba.q, d)
                        val hb = betaB - bleedThresh
                        val ha = betaA - bleedThresh
                        val hm = betaA * betaB - mutThresh
                        if (hb <= 0.0 && ha <= 0.0 && hm <= 0.0) continue
                        val gTerm = (-ba.gainDb * bb.gainDb) / sqrt(ba.gainDb * ba.gainDb + bb.gainDb * bb.gainDb + 1.0)
                        if (hb > 0.0) { val r = hb * gTerm; sq += config.cancelPairPenalty * r * r }
                        if (ha > 0.0) { val r = ha * gTerm; sq += config.cancelPairPenalty * r * r }
                        if (hm > 0.0) { val r = hm * gTerm; sq += mutLam * r * r }
                    }
                }
            }
        }
        return sq
    }

    private fun buildInitialSeed(
        initial: List<Band>,
        maxBands: Int,
        caps: DeviceCapabilities,
        fLo: Double,
        fHi: Double,
        limits: Map<String, BandLimit>,
        config: FitConfig?,
    ): List<Band>? {
        val seeded = ArrayList<Band>(maxOf(initial.size, maxBands))
        for ((i, b) in initial.withIndex()) {
            if (!b.enabled || b.type.isPass) continue
            val t = if (b.type in caps.types) b.type else if (FilterType.PEAK in caps.types) FilterType.PEAK else continue
            val id = b.id.ifBlank { "b${i + 1}" }
            val bounds = effectiveBounds(t, id, caps, fLo, fHi, limits, config)
            seeded += Band(
                id = id,
                type = t,
                freqHz = b.freqHz.takeIf { it.isFinite() && it > 0.0 }?.coerceIn(bounds.fLo, bounds.fHi) ?: 1000.0.coerceIn(bounds.fLo, bounds.fHi),
                gainDb = b.gainDb.takeIf { it.isFinite() }?.coerceIn(bounds.gLo, bounds.gHi) ?: 0.0,
                q = b.q.takeIf { it.isFinite() && it > 0.0 }?.coerceIn(bounds.qLo, bounds.qHi) ?: 1.0.coerceIn(bounds.qLo, bounds.qHi),
                enabled = true,
            )
        }
        if (FilterType.PEAK in caps.types && seeded.size < maxBands) {
            val peakCap = if (config != null) (if (FilterType.HIGH_SHELF in caps.types) config.peakMaxFreqHz else config.peakOnlyMaxFreqHz) else fHi
            val peakHi = min(fHi, peakCap).coerceAtLeast(fLo)
            val qr = caps.qRange(FilterType.PEAK)
            val qSeed = 1.4.coerceIn(qr.start, qr.endInclusive)
            val need = maxBands - seeded.size
            for (k in 0 until need) {
                val frac = (k + 1.0) / (need + 1.0)
                val f = fLo * (peakHi / fLo).pow(frac)
                seeded += Band("b${seeded.size + 1}", FilterType.PEAK, f, 0.0, qSeed, enabled = true)
            }
        }
        return seeded.ifEmpty { null }
    }

    private fun uniformPeakSeeds(maxBands: Int, caps: DeviceCapabilities, fLo: Double, fHi: Double, config: FitConfig?): List<Band>? {
        if (FilterType.PEAK !in caps.types) return null
        val peakCap = if (config != null) (if (FilterType.HIGH_SHELF in caps.types) config.peakMaxFreqHz else config.peakOnlyMaxFreqHz) else fHi
        val peakHi = min(fHi, peakCap).coerceAtLeast(fLo)
        val qr = caps.qRange(FilterType.PEAK)
        val qSeed = 1.4.coerceIn(qr.start, qr.endInclusive)
        return List(maxBands) { k ->
            val frac = (k + 1.0) / (maxBands + 1.0)
            Band("b${k + 1}", FilterType.PEAK, fLo * (peakHi / fLo).pow(frac), 0.0, qSeed, enabled = true)
        }
    }

    /** Seeds filters greedily on residual extrema (optionally starting with LS and/or HS shelves) to avoid local minima. */
    private fun residualPeakSeeds(
        targetDb: DoubleArray,
        maxBands: Int,
        caps: DeviceCapabilities,
        fLo: Double,
        fHi: Double,
        form: ShelfForm,
        includeLowShelf: Boolean,
        includeHighShelf: Boolean,
        weights: DoubleArray? = null,
        config: FitConfig? = null,
    ): List<Band>? {
        if (FilterType.PEAK !in caps.types) return null
        val grid = SIMPLIFY_GRID
        val rem = targetDb.copyOf()
        val seeded = ArrayList<Band>(maxBands)
        val peakCap = if (config != null) (if (FilterType.HIGH_SHELF in caps.types) config.peakMaxFreqHz else config.peakOnlyMaxFreqHz) else 10_000.0
        val peakHi = min(fHi, peakCap).coerceAtLeast(fLo)
        fun addSeed(type: FilterType, freq: Double, gain: Double, q: Double) {
            val id = "b${seeded.size + 1}"
            val bounds = effectiveBounds(type, id, caps, fLo, fHi, emptyMap(), config)
            val band = Band(
                id = id,
                type = type,
                freqHz = freq.coerceIn(bounds.fLo, bounds.fHi),
                gainDb = gain.coerceIn(bounds.gLo, bounds.gHi),
                q = q.coerceIn(bounds.qLo, bounds.qHi),
                enabled = true,
            )
            seeded += band
            val resp = DoubleArray(grid.size)
            val _ = runCatching { Dsp.addBandDb(band, form, grid, resp) }
            for (i in rem.indices) rem[i] -= resp[i]
        }
        if (includeLowShelf && seeded.size < maxBands) {
            val lowMean = meanInRange(grid.freqs, rem, fLo, 160.0)
            addSeed(FilterType.LOW_SHELF, 105.0, lowMean, 0.7)
        }
        if (includeHighShelf && seeded.size < maxBands) {
            val highMean = meanInRange(grid.freqs, rem, 8_000.0, min(fHi, 18_000.0))
            addSeed(FilterType.HIGH_SHELF, 9_500.0, highMean, 0.7)
        }
        val qrPeak = caps.qRange(FilterType.PEAK)
        val qPeakLo = if (config != null && qrPeak.start < qrPeak.endInclusive) max(qrPeak.start, config.peakQMin) else qrPeak.start
        val qPeakHi = if (config != null && qrPeak.start < qrPeak.endInclusive) min(qrPeak.endInclusive, config.peakQMax).coerceAtLeast(qPeakLo) else qrPeak.endInclusive
        while (seeded.size < maxBands) {
            var bestIdx = -1
            var bestScore = -1.0
            for (i in grid.freqs.indices) {
                val f = grid.freqs[i]
                if (f !in fLo..peakHi) continue
                val w = weights?.get(i)?.let(::sqrt) ?: 1.0
                val score = abs(rem[i]) * w
                if (score > bestScore) { bestScore = score; bestIdx = i }
            }
            if (bestIdx < 0) bestIdx = grid.freqs.indices.maxByOrNull { abs(rem[it]) } ?: 0
            val f = grid.freqs[bestIdx]
            val gain = rem[bestIdx]
            val qEst = estimatePeakQ(grid.freqs, rem, bestIdx, qPeakLo, qPeakHi)
            addSeed(FilterType.PEAK, f, gain, qEst)
        }
        return seeded
    }

    private fun meanInRange(freqs: DoubleArray, values: DoubleArray, lo: Double, hi: Double): Double {
        var sum = 0.0
        var count = 0
        for (i in freqs.indices) {
            if (freqs[i] in lo..hi && values[i].isFinite()) {
                sum += values[i]
                count++
            }
        }
        return if (count > 0) sum / count else 0.0
    }

    private fun estimatePeakQ(freqs: DoubleArray, values: DoubleArray, peakIdx: Int, qLo: Double, qHi: Double): Double {
        val peak = abs(values[peakIdx])
        if (peak < 0.25) return 1.4.coerceIn(qLo, qHi)
        val sign = if (values[peakIdx] >= 0.0) 1.0 else -1.0
        val half = 0.5 * peak
        var loIdx = peakIdx
        while (loIdx > 0 && values[loIdx - 1] * sign > half) loIdx--
        var hiIdx = peakIdx
        while (hiIdx < freqs.lastIndex && values[hiIdx + 1] * sign > half) hiIdx++
        val bwOct = ln(freqs[hiIdx] / freqs[loIdx]).coerceAtLeast(0.15) / ln(2.0)
        val estimate = 1.0 / bwOct
        val preferredLo = max(0.4, qLo)
        val preferredHi = min(6.0, qHi)
        // AutoEQ Q 0.45..6.0 still meets 0.4..6.0. A band whose Q range misses that window stays inside its own bounds.
        return if (preferredLo <= preferredHi) estimate.coerceIn(preferredLo, preferredHi)
        else estimate.coerceIn(min(qLo, qHi), max(qLo, qHi))
    }

    private fun fitToTargetGrid(
        enabled: List<IndexedValue<Band>>,
        target: DoubleArray,
        fixed: DoubleArray,
        maxBands: Int,
        caps: DeviceCapabilities,
        form: ShelfForm,
        limits: Map<String, BandLimit>,
        originalBands: List<Band>? = null,
        weights: DoubleArray? = null,
        config: FitConfig? = null,
    ): Result? {
        val grid = SIMPLIFY_GRID
        val n = grid.size
        val fLo = max(Dsp.FMIN, caps.freqMinHz)
        val fHi = min(Dsp.FMAX, caps.freqMaxHz)
        val passCount = enabled.count { it.value.type.isPass }
        if (!target.all { it.isFinite() }) return null
        val residual = DoubleArray(n) { target[it] - fixed[it] } // what the reducible bands have to add up to

        val reducible = enabled.filter { !it.value.type.isPass }
        val fitter = Fitter(caps, form, grid, residual, fLo, fHi, reducible.size, limits, weights, config)
        val wanted = maxBands - passCount

        var state = Slots(
            Array(reducible.size) { if (isSwapped(reducible[it].value, caps)) FilterType.PEAK else reducible[it].value.type },
            IntArray(reducible.size) { reducible[it].index },
            Array(reducible.size) { reducible[it].value.id },
            DoubleArray(3 * reducible.size),
        )
        for ((j, r) in reducible.withIndex()) {
            val b = r.value
            if (isSwapped(b, caps)) {
                // a shelf the DAC cannot play becomes a PEAK on the shelf's side of its corner; the fit moves it from there
                val f = (if (b.type == FilterType.LOW_SHELF) b.freqHz / 2 else b.freqHz * 2).coerceIn(fLo, fHi)
                val qr = caps.qRange(FilterType.PEAK)
                state.p[3 * j] = ln(f)
                state.p[3 * j + 1] = b.gainDb.coerceIn(caps.gainRange(FilterType.PEAK).start, caps.gainRange(FilterType.PEAK).endInclusive)
                state.p[3 * j + 2] = ln(SWAP_Q.coerceIn(qr.start, qr.endInclusive))
            } else {
                state.p[3 * j] = ln(b.freqHz)
                state.p[3 * j + 1] = b.gainDb
                state.p[3 * j + 2] = ln(b.q)
            }
        }

        while (state.size > wanted) {
            val candidates = candidatesOf(state, form)
            val costs = DoubleArray(candidates.size) { Double.POSITIVE_INFINITY }
            for (c in candidates.indices) {
                costs[c] = fitter.fit(candidates[c].types, candidates[c].ids, candidates[c].p, SHORT_ITERS, SHORT_TOL)
                if (costs[c] < EXACT) break
            }
            val order = candidates.indices.sortedWith(compareBy<Int> { costs[it] }.thenBy { it })
            var best = -1
            var bestCost = Double.POSITIVE_INFINITY
            for (c in order.take(if (costs[order[0]] < EXACT) 1 else FINALISTS)) {
                val cost = if (costs[c] < EXACT) costs[c] else fitter.fit(candidates[c].types, candidates[c].ids, candidates[c].p, LONG_ITERS, LONG_TOL)
                if (best < 0 || cost < bestCost) { best = c; bestCost = cost }
            }
            state = candidates[best]
        }
        val finalCost = fitter.fit(state.types, state.ids, state.p, FINAL_ITERS, FINAL_TOL)
        if (originalBands == null) {
            rescueDeadAndCancelingBands(state, fitter, target, fLo, fHi, caps, limits, weights, config, finalCost)
            if (config != null) {
                relocatePeakOntoMidResidual(state, fitter, target, fLo, fHi, caps, limits, weights, config)
            }
        }

        // Round: frequency 1 Hz, gain 0.1 dB, Q 0.01, kept inside the limits.
        val rounded = ArrayList<Pair<Int, Band>>(maxBands)
        for ((i, b) in enabled) if (b.type.isPass) rounded += i to b
        val probe = DoubleArray(n)
        for (j in 0 until state.size) {
            val type = state.types[j]
            val bounds = effectiveBounds(type, state.ids[j], caps, fLo, fHi, limits, config)
            var f = roundInto(exp(state.p[3 * j]), 1.0, bounds.fLo, bounds.fHi)
            var g = roundInto(state.p[3 * j + 1], 10.0, bounds.gLo, bounds.gHi)
            var q = roundInto(exp(state.p[3 * j + 2]), 100.0, bounds.qLo, bounds.qHi)
            if (!fitter.curveInto(type, f, g, q, probe)) { // a rounded shelf with no real response: keep the fitted values
                f = exp(state.p[3 * j]).coerceIn(bounds.fLo, bounds.fHi); g = state.p[3 * j + 1]; q = exp(state.p[3 * j + 2])
            }
            rounded += state.keys[j] to Band(state.ids[j], type, f, g, q, true)
        }
        var out = rounded.sortedBy { it.first }.map { it.second }
        if (originalBands == null && config != null && config.pruneGainDb > 0.0 && out.size > 1) {
            out = pruneNegligibleBands(out, target, form, config.pruneGainDb)
        }

        if (out.any { it.exceedsShelfCeiling(form) }) return null
        val (maxErr, rms) = if (originalBands != null) {
            curveError(originalBands, out, form) ?: return null
        } else {
            val check = DoubleArray(n)
            try {
                for (b in out) Dsp.addBandDb(b, form, grid, check)
            } catch (e: IllegalArgumentException) {
                return null
            }
            var mErr = 0.0
            var s = 0.0
            for (i in 0 until n) {
                val e = abs(check[i] - target[i])
                if (e > mErr) mErr = e
                s += e * e
            }
            mErr to sqrt(s / n)
        }
        return Result(out, maxErr, rms, enabled.size, out.size)
    }

    /** Drops negligible near-0 dB AutoEQ bands when removing them barely alters 20 Hz–10 kHz RMS or >10 kHz mean energy. */
    private fun pruneNegligibleBands(
        bands: List<Band>,
        target: DoubleArray,
        form: ShelfForm,
        thresholdDb: Double,
    ): List<Band> {
        val grid = SIMPLIFY_GRID
        val hiIdx = grid.freqs.indexOfFirst { it > 10_000.0 }.let { if (it < 0) grid.size else it }
        fun eval(list: List<Band>): Pair<Double, Double> {
            val resp = DoubleArray(grid.size)
            for (b in list) Dsp.addBandDb(b, form, grid, resp)
            var sq = 0.0
            for (i in 0 until hiIdx) {
                val e = resp[i] - target[i]
                sq += e * e
            }
            var hiSum = 0.0
            val hiCount = grid.size - hiIdx
            for (i in hiIdx until grid.size) hiSum += (resp[i] - target[i])
            return sqrt(sq / hiIdx.coerceAtLeast(1)) to (if (hiCount > 0) abs(hiSum / hiCount) else 0.0)
        }
        val kept = bands.toMutableList()
        while (kept.size > 1) {
            val idx = kept.indices
                .filter { !kept[it].type.isPass && abs(kept[it].gainDb) < thresholdDb }
                .minByOrNull { abs(kept[it].gainDb) } ?: break
            val (baseRms, baseHi) = eval(kept)
            val without = kept.filterIndexed { i, _ -> i != idx }
            val (nextRms, nextHi) = eval(without)
            if (nextRms <= baseRms + 0.03 && nextHi <= baseHi + 0.15) {
                kept.removeAt(idx)
            } else {
                break
            }
        }
        return kept
    }

    /**
     * Moves negligible (~0 dB) PEAK slots onto the largest remaining weighted residual peak (up to 2 passes),
     * then checks for canceling opposite-sign adjacent PEAK pairs and merges + redeploys the freed slot when it maintains or improves fit quality.
     */
    private fun rescueDeadAndCancelingBands(
        state: Slots,
        fitter: Fitter,
        target: DoubleArray,
        fLo: Double,
        fHi: Double,
        caps: DeviceCapabilities,
        limits: Map<String, BandLimit>,
        weights: DoubleArray?,
        config: FitConfig?,
        initialCost: Double,
    ) {
        val grid = SIMPLIFY_GRID
        val peakCap = if (config != null) (if (FilterType.HIGH_SHELF in caps.types) config.peakMaxFreqHz else config.peakOnlyMaxFreqHz) else 10_000.0
        val searchHi = min(fHi, peakCap).coerceAtLeast(fLo)
        val bandCurve = DoubleArray(grid.size)
        val err = DoubleArray(grid.size)
        val deadThresh = if (config != null) 0.25 else 0.08
        val cancelLnSpan = if (config != null) OPPOSING_WIDE_LN else 0.22

        fun worstResidualIndex(jLo: Double, jHi: Double, minScore: Double = 0.35): Int {
            var worstIdx = -1
            var worstScore = minScore
            for (i in grid.freqs.indices) {
                if (grid.freqs[i] in jLo..jHi) {
                    val w = weights?.get(i)?.let(::sqrt) ?: 1.0
                    val score = abs(err[i]) * w
                    if (score > worstScore) {
                        worstScore = score
                        worstIdx = i
                    }
                }
            }
            return worstIdx
        }

        fun fillResidualExcluding(skipIdx: Int): Boolean {
            for (i in err.indices) err[i] = target[i]
            for (j in 0 until state.size) {
                if (j == skipIdx) continue
                if (!fitter.curveInto(state.types[j], exp(state.p[3 * j]), state.p[3 * j + 1], exp(state.p[3 * j + 2]), bandCurve)) return false
                for (i in err.indices) err[i] -= bandCurve[i]
            }
            return true
        }

        var currentCost = initialCost
        repeat(2) {
            val deadIdx = (0 until state.size).firstOrNull { j ->
                state.types[j] == FilterType.PEAK && abs(state.p[3 * j + 1]) < deadThresh
            } ?: return@repeat
            if (!fillResidualExcluding(deadIdx)) return@repeat
            val bounds = effectiveBounds(FilterType.PEAK, state.ids[deadIdx], caps, fLo, fHi, limits, config)
            val jHi = min(searchHi, bounds.fHi).coerceAtLeast(bounds.fLo)
            val worstIdx = worstResidualIndex(bounds.fLo, jHi)
            if (worstIdx < 0) return@repeat
            val savedP = state.p.copyOf()
            val qEst = estimatePeakQ(grid.freqs, err, worstIdx, bounds.qLo, bounds.qHi)
            state.p[3 * deadIdx] = ln(grid.freqs[worstIdx])
            state.p[3 * deadIdx + 1] = err[worstIdx].coerceIn(bounds.gLo, bounds.gHi)
            state.p[3 * deadIdx + 2] = ln(qEst.coerceIn(bounds.qLo, bounds.qHi))
            val nextCost = fitter.fit(state.types, state.ids, state.p, FINAL_ITERS, FINAL_TOL)
            if (nextCost < currentCost) {
                currentCost = nextCost
            } else {
                System.arraycopy(savedP, 0, state.p, 0, savedP.size)
                return@repeat
            }
        }

        // Redeploy a weak low-impact PEAK (< 1.0 dB) if a larger weighted residual remains elsewhere in 20 Hz - peakCap.
        if (config != null && state.size >= 4) {
            repeat(2) {
                val weakIdx = (0 until state.size)
                    .filter { j -> state.types[j] == FilterType.PEAK && abs(state.p[3 * j + 1]) < 1.0 }
                    .minByOrNull { j -> abs(state.p[3 * j + 1]) } ?: return@repeat
                // Measure the CURRENT residual (with weakIdx included) so we find an uncovered region, not weakIdx's own fc.
                if (!fillResidualExcluding(-1)) return@repeat
                val bounds = effectiveBounds(FilterType.PEAK, state.ids[weakIdx], caps, fLo, fHi, limits, config)
                val jHi = min(searchHi, bounds.fHi).coerceAtLeast(bounds.fLo)
                val worstIdx = worstResidualIndex(bounds.fLo, jHi, minScore = 0.35)
                if (worstIdx < 0) return@repeat
                val savedP = state.p.copyOf()
                val qEst = estimatePeakQ(grid.freqs, err, worstIdx, bounds.qLo, bounds.qHi)
                state.p[3 * weakIdx] = ln(grid.freqs[worstIdx])
                state.p[3 * weakIdx + 1] = err[worstIdx].coerceIn(bounds.gLo, bounds.gHi)
                state.p[3 * weakIdx + 2] = ln(qEst.coerceIn(bounds.qLo, bounds.qHi))
                val nextCost = fitter.fit(state.types, state.ids, state.p, FINAL_ITERS, FINAL_TOL)
                if (nextCost < currentCost - 1e-4) {
                    currentCost = nextCost
                } else {
                    System.arraycopy(savedP, 0, state.p, 0, savedP.size)
                    return@repeat
                }
            }

            // Collapse near-duplicate same-sign PEAK pairs (e.g. two stacked bands at the same fc) and redeploy the freed slot.
            var dupA = -1
            var dupB = -1
            var minLn = 0.08
            for (a in 0 until state.size) {
                if (state.types[a] != FilterType.PEAK) continue
                val ga = state.p[3 * a + 1]
                for (b in a + 1 until state.size) {
                    if (state.types[b] != FilterType.PEAK) continue
                    val gb = state.p[3 * b + 1]
                    if (ga * gb <= 0.0) continue
                    val lnDiff = abs(state.p[3 * a] - state.p[3 * b])
                    if (lnDiff < minLn) {
                        minLn = lnDiff
                        dupA = a
                        dupB = b
                    }
                }
            }
            if (dupA >= 0 && fillResidualExcluding(-1)) {
                val boundsB = effectiveBounds(FilterType.PEAK, state.ids[dupB], caps, fLo, fHi, limits, config)
                val jHi = min(searchHi, boundsB.fHi).coerceAtLeast(boundsB.fLo)
                val worstIdx = worstResidualIndex(boundsB.fLo, jHi, minScore = 0.35)
                if (worstIdx >= 0) {
                    val savedP = state.p.copyOf()
                    val ga = state.p[3 * dupA + 1]
                    val gb = state.p[3 * dupB + 1]
                    val wSum = abs(ga) + abs(gb)
                    val boundsA = effectiveBounds(FilterType.PEAK, state.ids[dupA], caps, fLo, fHi, limits, config)
                    state.p[3 * dupA] = ((abs(ga) * state.p[3 * dupA] + abs(gb) * state.p[3 * dupB]) / wSum)
                        .coerceIn(ln(boundsA.fLo), ln(boundsA.fHi))
                    state.p[3 * dupA + 1] = (ga + gb).coerceIn(boundsA.gLo, boundsA.gHi)
                    state.p[3 * dupA + 2] = ln(
                        min(exp(state.p[3 * dupA + 2]), exp(state.p[3 * dupB + 2])).coerceIn(boundsA.qLo, boundsA.qHi),
                    )
                    val qEst = estimatePeakQ(grid.freqs, err, worstIdx, boundsB.qLo, boundsB.qHi)
                    state.p[3 * dupB] = ln(grid.freqs[worstIdx])
                    state.p[3 * dupB + 1] = err[worstIdx].coerceIn(boundsB.gLo, boundsB.gHi)
                    state.p[3 * dupB + 2] = ln(qEst.coerceIn(boundsB.qLo, boundsB.qHi))
                    val nextCost = fitter.fit(state.types, state.ids, state.p, FINAL_ITERS, FINAL_TOL)
                    if (nextCost < currentCost - 1e-4) {
                        currentCost = nextCost
                    } else {
                        System.arraycopy(savedP, 0, state.p, 0, savedP.size)
                    }
                }
            }
        }

        // Rescue overlapping opposite-sign PEAK pairs (close < 0.25 ln-freq or wide-Q bleed within ~0.65 oct).
        repeat(3) {
            var pairA = -1
            var pairB = -1
            var worstConflict = 0.0
            for (a in 0 until state.size) {
                if (state.types[a] != FilterType.PEAK) continue
                val ga = state.p[3 * a + 1]
                val qa = exp(state.p[3 * a + 2])
                for (b in a + 1 until state.size) {
                    if (state.types[b] != FilterType.PEAK) continue
                    val gb = state.p[3 * b + 1]
                    if (ga * gb >= 0.0) continue
                    val qb = exp(state.p[3 * b + 2])
                    val minG = min(abs(ga), abs(gb))
                    val lnDiff = abs(state.p[3 * a] - state.p[3 * b])
                    val bleedBtoA = peakBleed(qb, lnDiff)
                    val bleedAtoB = peakBleed(qa, lnDiff)
                    val maxBleed = max(bleedBtoA, bleedAtoB)
                    val closeOverlap = config != null && lnDiff < OPPOSING_STRICT_LN && minG >= 1.5
                    val wideCancel = lnDiff < cancelLnSpan &&
                        (if (config != null) minG >= 1.5 && maxBleed >= OPPOSING_BLEED_THRESHOLD
                        else minG >= 2.0 && abs(ga + gb) < 0.75 * max(abs(ga), abs(gb)))
                    if (closeOverlap || wideCancel) {
                        val cancelDb = max(min(abs(ga), abs(gb) * bleedBtoA), min(abs(gb), abs(ga) * bleedAtoB))
                        if (cancelDb > worstConflict) {
                            worstConflict = cancelDb
                            pairA = a
                            pairB = b
                        }
                    }
                }
            }
            if (pairA < 0) return@repeat
            val savedP = state.p.copyOf()
            val ga = state.p[3 * pairA + 1]
            val gb = state.p[3 * pairB + 1]
            val qa = exp(state.p[3 * pairA + 2])
            val qb = exp(state.p[3 * pairB + 2])
            val w = abs(ga) + abs(gb)
            val narrowIdx = if (qa >= qb) pairA else pairB
            val wideIdx = if (qa >= qb) pairB else pairA

            var bestTrialP: DoubleArray? = null
            var bestTrialCost = Double.POSITIVE_INFINITY
            for (strategy in 0..1) {
                System.arraycopy(savedP, 0, state.p, 0, savedP.size)
                val keepSlot = if (strategy == 0) narrowIdx else pairA
                val freeSlot = if (strategy == 0) wideIdx else pairB
                val boundsKeep = effectiveBounds(FilterType.PEAK, state.ids[keepSlot], caps, fLo, fHi, limits, config)
                if (strategy == 0) {
                    // Keep the narrower band's center/Q with the net gain, freeing the wide band.
                    state.p[3 * keepSlot + 1] = (ga + gb).coerceIn(boundsKeep.gLo, boundsKeep.gHi)
                    state.p[3 * keepSlot + 2] = ln(max(qa, qb).coerceAtLeast(1.2).coerceIn(boundsKeep.qLo, boundsKeep.qHi))
                } else {
                    // Weighted-average merge with geometric-mean Q.
                    val mergedLnF = ((abs(ga) * savedP[3 * pairA] + abs(gb) * savedP[3 * pairB]) / w)
                        .coerceIn(ln(boundsKeep.fLo), ln(boundsKeep.fHi))
                    state.p[3 * keepSlot] = mergedLnF
                    state.p[3 * keepSlot + 1] = (ga + gb).coerceIn(boundsKeep.gLo, boundsKeep.gHi)
                    state.p[3 * keepSlot + 2] = ln(sqrt(qa * qb).coerceIn(boundsKeep.qLo, boundsKeep.qHi))
                }
                if (!fillResidualExcluding(freeSlot)) continue
                val boundsFree = effectiveBounds(FilterType.PEAK, state.ids[freeSlot], caps, fLo, fHi, limits, config)
                val jHi = min(searchHi, boundsFree.fHi).coerceAtLeast(boundsFree.fLo)
                val worstIdx = worstResidualIndex(boundsFree.fLo, jHi)
                if (worstIdx >= 0) {
                    val qEst = estimatePeakQ(grid.freqs, err, worstIdx, boundsFree.qLo, boundsFree.qHi)
                    state.p[3 * freeSlot] = ln(grid.freqs[worstIdx])
                    state.p[3 * freeSlot + 1] = err[worstIdx].coerceIn(boundsFree.gLo, boundsFree.gHi)
                    state.p[3 * freeSlot + 2] = ln(qEst.coerceIn(boundsFree.qLo, boundsFree.qHi))
                } else {
                    state.p[3 * freeSlot + 1] = 0.0
                }
                val trialCost = fitter.fit(state.types, state.ids, state.p, FINAL_ITERS, FINAL_TOL)
                if (trialCost < bestTrialCost) {
                    bestTrialCost = trialCost
                    bestTrialP = state.p.copyOf()
                }
            }
            if (bestTrialP != null && bestTrialCost <= currentCost * 1.05 + 1e-6) {
                System.arraycopy(bestTrialP, 0, state.p, 0, state.p.size)
                currentCost = bestTrialCost
            } else {
                System.arraycopy(savedP, 0, state.p, 0, savedP.size)
                return@repeat
            }
        }
    }

    private fun fillFitResidual(
        state: Slots,
        fitter: Fitter,
        target: DoubleArray,
        err: DoubleArray,
        bandCurve: DoubleArray,
        skipIdx: Int,
    ): Boolean {
        for (i in err.indices) err[i] = target[i]
        for (j in 0 until state.size) {
            if (j == skipIdx) continue
            if (!fitter.curveInto(state.types[j], exp(state.p[3 * j]), state.p[3 * j + 1], exp(state.p[3 * j + 2]), bandCurve)) return false
            for (i in err.indices) err[i] -= bandCurve[i]
        }
        return true
    }

    /**
     * Moves one PEAK onto the largest remaining 20 Hz–6 kHz residual when that cuts the midband error
     * and the full fit cost rises by at most 3%.
     */
    private fun relocatePeakOntoMidResidual(
        state: Slots,
        fitter: Fitter,
        target: DoubleArray,
        fLo: Double,
        fHi: Double,
        caps: DeviceCapabilities,
        limits: Map<String, BandLimit>,
        weights: DoubleArray?,
        config: FitConfig,
    ) {
        val grid = SIMPLIFY_GRID
        val bandCurve = DoubleArray(grid.size)
        val err = DoubleArray(grid.size)
        var currentCost = fitter.fit(state.types, state.ids, state.p, 0, 0.0)
        repeat(2) {
            if (!fillFitResidual(state, fitter, target, err, bandCurve, -1)) return
            var worstIdx = -1
            var worstScore = 0.40
            for (i in grid.freqs.indices) {
                val f = grid.freqs[i]
                if (f < 20.0 || f > 6_000.0) continue
                val w = weights?.get(i)?.let(::sqrt) ?: 1.0
                val score = abs(err[i]) * w
                if (score > worstScore) {
                    worstScore = score
                    worstIdx = i
                }
            }
            if (worstIdx < 0) return
            val savedP = state.p.copyOf()
            val currentMid = midbandSse(state, fitter, target, weights)
            var bestP: DoubleArray? = null
            var bestCost = currentCost
            var bestMid = currentMid
            for (j in 0 until state.size) {
                if (state.types[j] != FilterType.PEAK) continue
                System.arraycopy(savedP, 0, state.p, 0, savedP.size)
                val bounds = effectiveBounds(FilterType.PEAK, state.ids[j], caps, fLo, fHi, limits, config)
                if (grid.freqs[worstIdx] !in bounds.fLo..bounds.fHi) continue
                if (!fillFitResidual(state, fitter, target, err, bandCurve, j)) continue
                val qEst = estimatePeakQ(grid.freqs, err, worstIdx, bounds.qLo, bounds.qHi)
                state.p[3 * j] = ln(grid.freqs[worstIdx])
                state.p[3 * j + 1] = err[worstIdx].coerceIn(bounds.gLo, bounds.gHi)
                state.p[3 * j + 2] = ln(qEst.coerceIn(bounds.qLo, bounds.qHi))
                val trialCost = fitter.fit(state.types, state.ids, state.p, FINAL_ITERS, FINAL_TOL)
                val trialMid = midbandSse(state, fitter, target, weights)
                val midBetter = trialMid < bestMid * 0.97
                val costOk = trialCost <= currentCost * 1.03 + 1e-6
                if (midBetter && costOk && (bestP == null || trialMid < bestMid)) {
                    bestCost = trialCost
                    bestMid = trialMid
                    bestP = state.p.copyOf()
                }
            }
            System.arraycopy(savedP, 0, state.p, 0, savedP.size)
            if (bestP == null) return
            System.arraycopy(bestP, 0, state.p, 0, state.p.size)
            currentCost = bestCost
        }
    }

    private fun midbandSse(state: Slots, fitter: Fitter, target: DoubleArray, weights: DoubleArray?): Double {
        val grid = SIMPLIFY_GRID
        val curve = DoubleArray(grid.size)
        val resp = DoubleArray(grid.size)
        for (j in 0 until state.size) {
            if (!fitter.curveInto(state.types[j], exp(state.p[3 * j]), state.p[3 * j + 1], exp(state.p[3 * j + 2]), curve)) {
                return Double.POSITIVE_INFINITY
            }
            for (i in resp.indices) resp[i] += curve[i]
        }
        var sq = 0.0
        for (i in grid.freqs.indices) {
            val f = grid.freqs[i]
            if (f < 20.0 || f > 6_000.0) continue
            val w = weights?.get(i)?.coerceAtLeast(0.0) ?: 1.0
            val e = resp[i] - target[i]
            sq += w * e * e
        }
        return sq
    }

    /** A shelf the DAC does not offer on a DAC that offers PEAK: it is fitted as a PEAK. */
    private fun isSwapped(b: Band, caps: DeviceCapabilities): Boolean =
        b.type.isShelf && b.type !in caps.types && FilterType.PEAK in caps.types

    /** A band the send has to change although the count fits: a shelf the DAC lacks, or a frequency outside what the DAC takes (not a pass filter: those are never touched). */
    private fun needsAdjusting(b: Band, caps: DeviceCapabilities, fLo: Double, fHi: Double): Boolean =
        isSwapped(b, caps) || (!b.type.isPass && validFrequency(b.freqHz) && b.freqHz !in fLo..fHi)

    /** The target is evaluated at [Dsp.FS]. Keep its input below Nyquist so it cannot alias into the fit. */
    internal const val MAX_REFERENCE_HZ = 0.45 * Dsp.FS
    internal fun validFrequency(hz: Double): Boolean = hz > 0.0 && hz <= MAX_REFERENCE_HZ

    /** A non-pass band may be outside the DAC's range if the target response is still meaningful. */
    private fun fits(b: Band, caps: DeviceCapabilities): Boolean {
        val swapped = isSwapped(b, caps)
        if (b.type !in caps.types && !swapped) return false
        if (!validFrequency(b.freqHz)) return false
        if (b.type.isPass && b.freqHz !in caps.freqMinHz..caps.freqMaxHz) return false
        if (!b.q.isFinite() || (!swapped && !caps.acceptsQ(b.type, b.q))) return false
        // the limits that count are those of the type the band is played as
        val played = if (swapped) FilterType.PEAK else b.type
        if (!played.isPass && (!b.gainDb.isFinite() || b.gainDb !in caps.gainRange(played))) return false
        return true
    }

    /**
     * [x] rounded to 1/[scale], moved to the nearest grid value inside [lo]..[hi] when the rounding left it outside (the bound itself when no grid value fits). A value that lands exactly ON a bound is moved one step
     * (1/[scale]) towards the middle: a DAC reads its registers back a hair off, and a value exactly on the limit then reads as outside it (the DUSK-SP: Q 0.20 of 0.20-10 read back as a blocked band).
     */
    private fun roundInto(x: Double, scale: Double, lo: Double, hi: Double): Double {
        val c = x.coerceIn(lo, hi)
        var r = Math.round(c * scale) / scale
        if (r < lo) r = ceil(lo * scale - 1e-9).let { up -> (up / scale).takeIf { it <= hi } ?: lo }
        else if (r > hi) r = floor(hi * scale + 1e-9).let { down -> (down / scale).takeIf { it >= lo } ?: hi }
        val step = 1.0 / scale
        if (r - lo < step * 1e-6 && lo + step <= hi - step * 1e-6) r = Math.round((lo + step) * scale) / scale
        else if (hi - r < step * 1e-6 && hi - step >= lo + step * 1e-6) r = Math.round((hi - step) * scale) / scale
        return r
    }

    /** The reducible bands of a state: [keys] are the input indices (the order of the result), [p] holds ln f, gain, ln Q per band. */
    private class Slots(val types: Array<FilterType>, val keys: IntArray, val ids: Array<String>, val p: DoubleArray) {
        val size: Int get() = types.size
    }

    /** Every way to lose one band: removing each, then merging each pair of same-type neighbours in frequency order; fixed order. */
    private fun candidatesOf(s: Slots, form: ShelfForm): List<Slots> {
        val out = ArrayList<Slots>()
        for (j in 0 until s.size) out += without(s, j, null)
        for (type in FilterType.entries) {
            val idx = (0 until s.size).filter { s.types[it] == type }.sortedWith(compareBy<Int> { s.p[3 * it] }.thenBy { s.keys[it] })
            for (m in 0 until idx.size - 1) {
                val a = idx[m]
                val b = idx[m + 1]
                val ga = abs(s.p[3 * a + 1])
                val gb = abs(s.p[3 * b + 1])
                val w = ga + gb
                val lnF = if (w < 1e-9) (s.p[3 * a] + s.p[3 * b]) / 2 else (ga * s.p[3 * a] + gb * s.p[3 * b]) / w
                val f = exp(lnF)
                var gain = s.p[3 * a + 1] + s.p[3 * b + 1]
                try {
                    val w = 2.0 * Math.PI * f / Dsp.FS
                    val cw = cos(w)
                    val sw = sin(w)
                    val c2w = cos(2.0 * w)
                    val s2w = sin(2.0 * w)
                    val sum = Dsp.bandDbAt(type, exp(s.p[3 * a]), s.p[3 * a + 1], exp(s.p[3 * a + 2]), form, cw, sw, c2w, s2w) +
                        Dsp.bandDbAt(type, exp(s.p[3 * b]), s.p[3 * b + 1], exp(s.p[3 * b + 2]), form, cw, sw, c2w, s2w)
                    if (sum.isFinite()) gain = sum
                } catch (e: IllegalArgumentException) {
                    // the plain sum of the gains stays
                }
                val q = min(exp(s.p[3 * a + 2]), exp(s.p[3 * b + 2])) * MERGE_Q_FACTOR
                val merged = doubleArrayOf(lnF, gain, ln(q))
                out += without(s, b, Triple(a, merged, if (s.keys[a] <= s.keys[b]) s.ids[a] else s.ids[b]))
            }
        }
        return out
    }

    /** [s] without band [drop]; with [into] = (slot, params, id) the band in that slot is replaced by the merged one (key: the lower of the two). */
    private fun without(s: Slots, drop: Int, into: Triple<Int, DoubleArray, String>?): Slots {
        val k = s.size - 1
        val types = ArrayList<FilterType>(k)
        val keys = IntArray(k)
        val ids = ArrayList<String>(k)
        val p = DoubleArray(3 * k)
        var o = 0
        for (j in 0 until s.size) {
            if (j == drop) continue
            types += s.types[j]
            keys[o] = s.keys[j]
            ids += s.ids[j]
            if (into != null && j == into.first) {
                keys[o] = min(s.keys[j], s.keys[drop])
                ids[o] = into.third
                System.arraycopy(into.second, 0, p, 3 * o, 3)
            } else {
                System.arraycopy(s.p, 3 * j, p, 3 * o, 3)
            }
            o++
        }
        return Slots(types.toTypedArray(), keys, ids.toTypedArray(), p)
    }

    /**
     * Levenberg-Marquardt over the reducible bands (ln f, gain, ln Q each), all work arrays allocated once. The Jacobian is numeric and per band (a band's parameters move only its own curve), parameters
     * are projected onto the DAC's limits after every step and a parameter that sits on a limit with the gradient pushing outward is held for that iteration.
     */
    private class Fitter(
        val caps: DeviceCapabilities,
        val form: ShelfForm,
        val grid: Dsp.FreqGrid,
        val target: DoubleArray,
        val fLo: Double,
        val fHi: Double,
        maxK: Int,
        val limits: Map<String, BandLimit>,
        val weights: DoubleArray? = null,
        val config: FitConfig? = null,
    ) {
        private val n = grid.size
        private val collapseIdx = if (config != null && config.collapseAboveHz.isFinite()) {
            grid.freqs.indexOfFirst { it > config.collapseAboveHz }
        } else -1
        private var curves = Array(maxK) { DoubleArray(n) }
        private var trial = Array(maxK) { DoubleArray(n) }
        private val jac = Array(3 * maxK) { DoubleArray(n) }
        private val tmp = DoubleArray(n)
        private var res = DoubleArray(n)
        private var resTrial = DoubleArray(n)
        private val jtj = Array(3 * maxK) { DoubleArray(3 * maxK) }
        private val mat = Array(3 * maxK) { DoubleArray(3 * maxK) }
        private val grad = DoubleArray(3 * maxK)
        private val rhs = DoubleArray(3 * maxK)
        private val tmpVec = DoubleArray(3 * maxK)
        private val step = DoubleArray(3 * maxK)
        private val newP = DoubleArray(3 * maxK)
        private val lo = DoubleArray(3 * maxK)
        private val hi = DoubleArray(3 * maxK)
        private val frozen = BooleanArray(3 * maxK)
        private val changed = BooleanArray(maxK)

        private fun collapseTail(v: DoubleArray) {
            if (collapseIdx !in 0 until n) return
            var sum = 0.0
            val count = n - collapseIdx
            for (i in collapseIdx until n) sum += v[i]
            val mean = sum / count
            for (i in collapseIdx until n) v[i] = mean
        }

        private fun penaltyCost(types: Array<FilterType>, p: DoubleArray, k: Int): Double {
            val cfg = config ?: return 0.0
            var acc = 0.0
            for (j in 0 until k) {
                val g = p[3 * j + 1]
                val excess = abs(g) - cfg.gainPenaltyThresholdDb
                if (excess > 0.0 && cfg.gainPenalty > 0.0) {
                    acc += cfg.gainPenalty * excess * excess
                }
                if (types[j] == FilterType.PEAK && cfg.sharpnessPenalty > 0.0) {
                    val q = exp(p[3 * j + 2])
                    if (q > 2.5) {
                        val u = (q - 2.5) / 3.5
                        acc += cfg.sharpnessPenalty * g * g * u * u
                    }
                }
            }
            if (cfg.cancelPairPenalty > 0.0) {
                val bleedThresh = cfg.cancelPairBleedThreshold
                val mutThresh = cfg.cancelPairMutualThreshold
                val mutLam = cfg.cancelPairPenalty * cfg.cancelPairMutualMultiplier
                for (a in 0 until k) {
                    if (types[a] != FilterType.PEAK) continue
                    val ga = p[3 * a + 1]
                    if (ga == 0.0) continue
                    val fa = p[3 * a]
                    val qa = exp(p[3 * a + 2])
                    for (b in a + 1 until k) {
                        if (types[b] != FilterType.PEAK) continue
                        val gb = p[3 * b + 1]
                        if (ga * gb >= 0.0) continue
                        val qb = exp(p[3 * b + 2])
                        val d = abs(fa - p[3 * b])
                        val betaB = peakBleed(qb, d)
                        val betaA = peakBleed(qa, d)
                        val hb = betaB - bleedThresh
                        val ha = betaA - bleedThresh
                        val hm = betaA * betaB - mutThresh
                        if (hb <= 0.0 && ha <= 0.0 && hm <= 0.0) continue
                        val gTerm = (-ga * gb) / sqrt(ga * ga + gb * gb + 1.0)
                        if (hb > 0.0) { val r = hb * gTerm; acc += cfg.cancelPairPenalty * r * r }
                        if (ha > 0.0) { val r = ha * gTerm; acc += cfg.cancelPairPenalty * r * r }
                        if (hm > 0.0) { val r = hm * gTerm; acc += mutLam * r * r }
                    }
                }
            }
            return acc
        }

        private fun addPenaltyToNormalEquations(types: Array<FilterType>, p: DoubleArray, k: Int) {
            val cfg = config ?: return
            for (j in 0 until k) {
                val ig = 3 * j + 1
                val iq = 3 * j + 2
                val g = p[ig]
                val excess = abs(g) - cfg.gainPenaltyThresholdDb
                if (excess > 0.0 && cfg.gainPenalty > 0.0) {
                    val sign = if (g >= 0.0) 1.0 else -1.0
                    grad[ig] += cfg.gainPenalty * excess * sign
                    jtj[ig][ig] += cfg.gainPenalty
                }
                if (types[j] == FilterType.PEAK && cfg.sharpnessPenalty > 0.0) {
                    val q = exp(p[iq])
                    if (q > 2.5) {
                        val u = (q - 2.5) / 3.5
                        val r = g * u
                        val drDg = u
                        val drDq = g * (q / 3.5)
                        val lam = cfg.sharpnessPenalty
                        grad[ig] += lam * r * drDg
                        grad[iq] += lam * r * drDq
                        jtj[ig][ig] += lam * drDg * drDg
                        jtj[iq][iq] += lam * drDq * drDq
                        jtj[iq][ig] += lam * drDq * drDg
                    }
                }
            }
            if (cfg.cancelPairPenalty > 0.0) {
                val bleedThresh = cfg.cancelPairBleedThreshold
                val mutThresh = cfg.cancelPairMutualThreshold
                val lam = cfg.cancelPairPenalty
                val mutLam = lam * cfg.cancelPairMutualMultiplier
                val idxs = IntArray(6)
                val dr = DoubleArray(6)
                for (a in 0 until k) {
                    if (types[a] != FilterType.PEAK) continue
                    val ga = p[3 * a + 1]
                    if (ga == 0.0) continue
                    val fa = p[3 * a]
                    val qa = exp(p[3 * a + 2])
                    for (b in a + 1 until k) {
                        if (types[b] != FilterType.PEAK) continue
                        val gb = p[3 * b + 1]
                        if (ga * gb >= 0.0) continue
                        val qb = exp(p[3 * b + 2])
                        val d = fa - p[3 * b]
                        val ub = 2.0 * qb * d
                        val betaB = 1.0 / (1.0 + ub * ub)
                        val hb = betaB - bleedThresh
                        val ua = 2.0 * qa * d
                        val betaA = 1.0 / (1.0 + ua * ua)
                        val ha = betaA - bleedThresh
                        val prod = betaA * betaB
                        val hm = prod - mutThresh
                        if (hb <= 0.0 && ha <= 0.0 && hm <= 0.0) continue
                        val denom2 = ga * ga + gb * gb + 1.0
                        val denom = sqrt(denom2)
                        val denom3 = denom2 * denom
                        val gTerm = (-ga * gb) / denom
                        val dGdGa = (-gb * (gb * gb + 1.0)) / denom3
                        val dGdGb = (-ga * (ga * ga + 1.0)) / denom3
                        if (hb > 0.0) {
                            val r = hb * gTerm
                            val drDfa = -4.0 * qb * ub * betaB * betaB * gTerm
                            // b > a guarantees 3*a < 3*a+1 < 3*b < 3*b+1 < 3*b+2 (lower triangle).
                            idxs[0] = 3 * a; dr[0] = drDfa
                            idxs[1] = 3 * a + 1; dr[1] = hb * dGdGa
                            idxs[2] = 3 * b; dr[2] = -drDfa
                            idxs[3] = 3 * b + 1; dr[3] = hb * dGdGb
                            idxs[4] = 3 * b + 2; dr[4] = -2.0 * ub * ub * betaB * betaB * gTerm
                            for (u in 0..4) {
                                val iu = idxs[u]
                                grad[iu] += lam * r * dr[u]
                                for (v in 0..u) jtj[iu][idxs[v]] += lam * dr[u] * dr[v]
                            }
                        }
                        if (ha > 0.0) {
                            val r = ha * gTerm
                            val drDfa = -4.0 * qa * ua * betaA * betaA * gTerm
                            // b > a guarantees 3*a < 3*a+1 < 3*a+2 < 3*b < 3*b+1 (lower triangle).
                            idxs[0] = 3 * a; dr[0] = drDfa
                            idxs[1] = 3 * a + 1; dr[1] = ha * dGdGa
                            idxs[2] = 3 * a + 2; dr[2] = -2.0 * ua * ua * betaA * betaA * gTerm
                            idxs[3] = 3 * b; dr[3] = -drDfa
                            idxs[4] = 3 * b + 1; dr[4] = ha * dGdGb
                            for (u in 0..4) {
                                val iu = idxs[u]
                                grad[iu] += lam * r * dr[u]
                                for (v in 0..u) jtj[iu][idxs[v]] += lam * dr[u] * dr[v]
                            }
                        }
                        if (hm > 0.0) {
                            val r = hm * gTerm
                            val dProdDfa = -4.0 * prod * (qa * ua * betaA + qb * ub * betaB)
                            // b > a guarantees 3*a < 3*a+1 < 3*a+2 < 3*b < 3*b+1 < 3*b+2 (lower triangle).
                            idxs[0] = 3 * a; dr[0] = dProdDfa * gTerm
                            idxs[1] = 3 * a + 1; dr[1] = hm * dGdGa
                            idxs[2] = 3 * a + 2; dr[2] = -2.0 * prod * ua * ua * betaA * gTerm
                            idxs[3] = 3 * b; dr[3] = -dr[0]
                            idxs[4] = 3 * b + 1; dr[4] = hm * dGdGb
                            idxs[5] = 3 * b + 2; dr[5] = -2.0 * prod * ub * ub * betaB * gTerm
                            for (u in 0..5) {
                                val iu = idxs[u]
                                grad[iu] += mutLam * r * dr[u]
                                for (v in 0..u) jtj[iu][idxs[v]] += mutLam * dr[u] * dr[v]
                            }
                        }
                    }
                }
            }
        }

        /** One band's curve in dB into [out] (overwritten); false when the band has no real response (a slope-form shelf whose radicand is negative, a non-finite value). */
        fun curveInto(type: FilterType, f: Double, gain: Double, q: Double, out: DoubleArray): Boolean {
            java.util.Arrays.fill(out, 0.0)
            if (!(f > 0.0) || !(q > 0.0) || !f.isFinite() || !q.isFinite() || !gain.isFinite()) return false
            if (type.isShelf && form == ShelfForm.SLOPE) {
                val a = 10.0.pow(gain / 40.0)
                val radicand = (a + 1.0 / a) * (1.0 / q - 1.0) + 2.0
                if (!(radicand >= 0.0) || !radicand.isFinite()) return false
            }
            try {
                Dsp.addBandDb(Band("", type, f, gain, q, true), form, grid, out)
            } catch (e: IllegalArgumentException) {
                return false
            }
            for (v in out) if (!v.isFinite()) return false
            return true
        }

        private fun curveOf(types: Array<FilterType>, p: DoubleArray, j: Int, out: DoubleArray): Boolean =
            curveInto(types[j], exp(p[3 * j]), p[3 * j + 1], exp(p[3 * j + 2]), out)

        /** Fits the bands (params [p], changed in place) to the target for at most [iters] iterations (fewer when a step gains less than [tol] of the error); returns the sum of squared errors (infinity when a start is not a real filter). */
        fun fit(types: Array<FilterType>, ids: Array<String>, p: DoubleArray, iters: Int, tol: Double): Double {
            val k = types.size
            val m = 3 * k
            for (j in 0 until k) {
                val bounds = effectiveBounds(types[j], ids[j], caps, fLo, fHi, limits, config)
                lo[3 * j] = ln(bounds.fLo)
                hi[3 * j] = max(lo[3 * j], ln(bounds.fHi))
                lo[3 * j + 1] = bounds.gLo
                hi[3 * j + 1] = bounds.gHi
                lo[3 * j + 2] = ln(max(bounds.qLo, 1e-3))
                hi[3 * j + 2] = max(lo[3 * j + 2], ln(max(bounds.qHi, 1e-3)))
            }
            for (a in 0 until m) p[a] = p[a].coerceIn(lo[a], hi[a])
            for (i in 0 until n) res[i] = -target[i]
            for (j in 0 until k) {
                if (!curveOf(types, p, j, curves[j])) return Double.POSITIVE_INFINITY
                val c = curves[j]
                for (i in 0 until n) res[i] += c[i]
            }
            collapseTail(res)
            var cost = dot(res, res) + penaltyCost(types, p, k)
            var lambda = 1e-3
            var it = 0
            while (it < iters && cost > 1e-16) {
                it++
                // numeric Jacobian, one band at a time
                for (j in 0 until k) for (d in 0..2) {
                    val a = 3 * j + d
                    val col = jac[a]
                    if (hi[a] <= lo[a]) { java.util.Arrays.fill(col, 0.0); continue }
                    val x = p[a]
                    val h = if (d == 1) 1e-4 else 1e-5
                    val xs = if (x + h > hi[a]) x - h else x + h
                    p[a] = xs
                    val ok = curveOf(types, p, j, tmp)
                    p[a] = x
                    if (ok) {
                        val inv = 1.0 / (xs - x)
                        val c = curves[j]
                        for (i in 0 until n) col[i] = (tmp[i] - c[i]) * inv
                        collapseTail(col)
                    } else {
                        java.util.Arrays.fill(col, 0.0)
                    }
                }
                for (a in 0 until m) {
                    grad[a] = dot(jac[a], res)
                    for (b in 0..a) jtj[a][b] = dot(jac[a], jac[b])
                }
                addPenaltyToNormalEquations(types, p, k)
                for (a in 0 until m) {
                    frozen[a] = hi[a] <= lo[a] || (p[a] <= lo[a] + 1e-12 && grad[a] > 0.0) || (p[a] >= hi[a] - 1e-12 && grad[a] < 0.0)
                }
                var accepted = false
                var improvement = 0.0
                var attempts = 0
                while (attempts < 12) {
                    attempts++
                    for (a in 0 until m) {
                        for (b in 0..a) mat[a][b] = if (frozen[a] || frozen[b]) (if (a == b) 1.0 else 0.0) else jtj[a][b]
                        if (!frozen[a]) mat[a][a] += lambda * max(jtj[a][a], 1e-3)
                        rhs[a] = if (frozen[a]) 0.0 else -grad[a]
                    }
                    if (!solve(m)) { lambda *= 4.0; continue }
                    for (j in 0 until k) {
                        var any = false
                        for (d in 0..2) {
                            val a = 3 * j + d
                            newP[a] = (p[a] + step[a]).coerceIn(lo[a], hi[a])
                            if (newP[a] != p[a]) any = true
                        }
                        changed[j] = any
                    }
                    var feasible = true
                    for (j in 0 until k) if (changed[j] && !curveOf(types, newP, j, trial[j])) { feasible = false; break }
                    var newCost = Double.POSITIVE_INFINITY
                    if (feasible) {
                        for (i in 0 until n) {
                            var s = -target[i]
                            for (j in 0 until k) s += if (changed[j]) trial[j][i] else curves[j][i]
                            resTrial[i] = s
                        }
                        collapseTail(resTrial)
                        newCost = dot(resTrial, resTrial) + penaltyCost(types, newP, k)
                    }
                    if (newCost < cost) {
                        for (j in 0 until k) if (changed[j]) { val t = curves[j]; curves[j] = trial[j]; trial[j] = t }
                        for (a in 0 until m) p[a] = newP[a]
                        val t = res; res = resTrial; resTrial = t
                        improvement = cost - newCost
                        cost = newCost
                        lambda = max(lambda / 3.0, 1e-9)
                        accepted = true
                        break
                    }
                    lambda *= 4.0
                }
                if (!accepted || improvement <= tol * cost + 1e-14) break
            }
            return cost
        }

        private fun dot(a: DoubleArray, b: DoubleArray): Double {
            var s = 0.0
            val w = weights
            if (w == null) {
                for (i in 0 until n) s += a[i] * b[i]
            } else {
                for (i in 0 until n) s += w[i] * a[i] * b[i]
            }
            return s
        }

        /** Solves mat (lower triangle, symmetric positive definite) * step = rhs by Cholesky; false when it is not positive definite. */
        private fun solve(m: Int): Boolean {
            for (i in 0 until m) {
                for (j in 0..i) {
                    var s = mat[i][j]
                    for (c in 0 until j) s -= mat[i][c] * mat[j][c]
                    if (i == j) {
                        if (!(s > 1e-300)) return false
                        mat[i][i] = sqrt(s)
                    } else {
                        mat[i][j] = s / mat[j][j]
                    }
                }
            }
            for (i in 0 until m) {
                var s = rhs[i]
                for (c in 0 until i) s -= mat[i][c] * tmpVec[c]
                tmpVec[i] = s / mat[i][i]
            }
            for (i in m - 1 downTo 0) {
                var s = tmpVec[i]
                for (c in i + 1 until m) s -= mat[c][i] * step[c]
                step[i] = s / mat[i][i]
            }
            return true
        }
    }
}
