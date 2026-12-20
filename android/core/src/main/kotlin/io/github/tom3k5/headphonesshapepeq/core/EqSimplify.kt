package io.github.tom3k5.headphonesshapepeq.core

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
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
     * Optional per-frequency [weights] (size 128, non-negative) prioritize perceptually critical bands (e.g. <= 6 kHz).
     */
    fun fitCurve(
        targetDb: DoubleArray,
        initial: List<Band>,
        maxBands: Int,
        caps: DeviceCapabilities,
        form: ShelfForm = caps.shelfForm,
        limits: Map<String, BandLimit> = emptyMap(),
        weights: DoubleArray? = null,
    ): Result? {
        if (targetDb.size != GRID_POINTS || maxBands <= 0) return null
        if (weights != null && weights.size != GRID_POINTS) return null
        val fLo = max(Dsp.FMIN, caps.freqMinHz)
        val fHi = min(Dsp.FMAX, caps.freqMaxHz)
        if (!(fHi > fLo)) return null
        val seedSets = ArrayList<List<Band>>(4)
        if (initial.isNotEmpty()) {
            buildInitialSeed(initial, maxBands, caps, fLo, fHi)?.let { seedSets += it }
        }
        uniformPeakSeeds(maxBands, caps, fLo, fHi)?.let { seedSets += it }
        residualPeakSeeds(targetDb, maxBands, caps, fLo, fHi, form, includeShelves = false, weights = weights)?.let { seedSets += it }
        if (FilterType.LOW_SHELF in caps.types && FilterType.HIGH_SHELF in caps.types && maxBands >= 4) {
            residualPeakSeeds(targetDb, maxBands, caps, fLo, fHi, form, includeShelves = true, weights = weights)?.let { seedSets += it }
        }
        var best: Result? = null
        var bestScore = Double.POSITIVE_INFINITY
        for (seed in seedSets) {
            val res = fitToTargetGrid(seed.withIndex().toList(), targetDb, DoubleArray(GRID_POINTS), maxBands, caps, form, limits, weights = weights) ?: continue
            val score = if (weights != null) weightedRms(res.bands, targetDb, form, weights) else res.rmsErrorDb
            if (best == null || score < bestScore - 1e-6 ||
                (abs(score - bestScore) <= 1e-6 && res.maxErrorDb < best.maxErrorDb)
            ) {
                best = res
                bestScore = score
            }
        }
        return best
    }

    private fun weightedRms(bands: List<Band>, targetDb: DoubleArray, form: ShelfForm, weights: DoubleArray): Double {
        val resp = DoubleArray(GRID_POINTS)
        runCatching {
            for (b in bands) if (b.enabled) Dsp.addBandDb(b, form, SIMPLIFY_GRID, resp)
        }.onFailure { return Double.POSITIVE_INFINITY }
        var wSum = 0.0
        var sq = 0.0
        for (i in 0 until GRID_POINTS) {
            val w = weights[i].coerceAtLeast(0.0)
            val e = resp[i] - targetDb[i]
            if (!e.isFinite()) return Double.POSITIVE_INFINITY
            wSum += w
            sq += w * e * e
        }
        return if (wSum > 0.0) sqrt(sq / wSum) else Double.POSITIVE_INFINITY
    }

    private fun buildInitialSeed(
        initial: List<Band>,
        maxBands: Int,
        caps: DeviceCapabilities,
        fLo: Double,
        fHi: Double,
    ): List<Band>? {
        val seeded = ArrayList<Band>(maxOf(initial.size, maxBands))
        for ((i, b) in initial.withIndex()) {
            if (!b.enabled || b.type.isPass) continue
            val t = if (b.type in caps.types) b.type else if (FilterType.PEAK in caps.types) FilterType.PEAK else continue
            val gr = caps.gainRange(t)
            val qr = caps.qRange(t)
            seeded += Band(
                id = b.id.ifBlank { "b${i + 1}" },
                type = t,
                freqHz = b.freqHz.takeIf { it.isFinite() && it > 0.0 }?.coerceIn(fLo, fHi) ?: 1000.0,
                gainDb = b.gainDb.takeIf { it.isFinite() }?.coerceIn(gr.start, gr.endInclusive) ?: 0.0,
                q = b.q.takeIf { it.isFinite() && it > 0.0 }?.coerceIn(qr.start, qr.endInclusive) ?: 1.0,
                enabled = true,
            )
        }
        if (FilterType.PEAK in caps.types && seeded.size < maxBands) {
            val qr = caps.qRange(FilterType.PEAK)
            val qSeed = 1.4.coerceIn(qr.start, qr.endInclusive)
            val need = maxBands - seeded.size
            for (k in 0 until need) {
                val frac = (k + 1.0) / (need + 1.0)
                val f = fLo * (fHi / fLo).pow(frac)
                seeded += Band("b${seeded.size + 1}", FilterType.PEAK, f, 0.0, qSeed, enabled = true)
            }
        }
        return seeded.ifEmpty { null }
    }

    private fun uniformPeakSeeds(maxBands: Int, caps: DeviceCapabilities, fLo: Double, fHi: Double): List<Band>? {
        if (FilterType.PEAK !in caps.types) return null
        val qr = caps.qRange(FilterType.PEAK)
        val qSeed = 1.4.coerceIn(qr.start, qr.endInclusive)
        return List(maxBands) { k ->
            val frac = (k + 1.0) / (maxBands + 1.0)
            Band("b${k + 1}", FilterType.PEAK, fLo * (fHi / fLo).pow(frac), 0.0, qSeed, enabled = true)
        }
    }

    /** Seeds filters greedily on residual extrema (optionally starting with LS/HS shelves) to avoid local minima. */
    private fun residualPeakSeeds(
        targetDb: DoubleArray,
        maxBands: Int,
        caps: DeviceCapabilities,
        fLo: Double,
        fHi: Double,
        form: ShelfForm,
        includeShelves: Boolean,
        weights: DoubleArray? = null,
    ): List<Band>? {
        if (FilterType.PEAK !in caps.types) return null
        val grid = SIMPLIFY_GRID
        val rem = targetDb.copyOf()
        val seeded = ArrayList<Band>(maxBands)
        val peakHi = min(fHi, 10_000.0).coerceAtLeast(fLo)
        fun addSeed(type: FilterType, freq: Double, gain: Double, q: Double) {
            val gr = caps.gainRange(type)
            val qr = caps.qRange(type)
            val band = Band(
                id = "b${seeded.size + 1}",
                type = type,
                freqHz = freq.coerceIn(fLo, fHi),
                gainDb = gain.coerceIn(gr.start, gr.endInclusive),
                q = q.coerceIn(qr.start, qr.endInclusive),
                enabled = true,
            )
            seeded += band
            val resp = DoubleArray(grid.size)
            runCatching { Dsp.addBandDb(band, form, grid, resp) }
            for (i in rem.indices) rem[i] -= resp[i]
        }
        if (includeShelves && maxBands >= 4) {
            val lowMean = meanInRange(grid.freqs, rem, fLo, 160.0)
            val highMean = meanInRange(grid.freqs, rem, 6_000.0, min(fHi, 16_000.0))
            addSeed(FilterType.LOW_SHELF, 105.0, lowMean, 0.7)
            addSeed(FilterType.HIGH_SHELF, 10_000.0, highMean, 0.7)
        }
        val qrPeak = caps.qRange(FilterType.PEAK)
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
            val qEst = estimatePeakQ(grid.freqs, rem, bestIdx, qrPeak.start, qrPeak.endInclusive)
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
        return (1.0 / bwOct).coerceIn(max(0.4, qLo), min(6.0, qHi))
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
    ): Result? {
        val grid = SIMPLIFY_GRID
        val n = grid.size
        val fLo = max(Dsp.FMIN, caps.freqMinHz)
        val fHi = min(Dsp.FMAX, caps.freqMaxHz)
        val passCount = enabled.count { it.value.type.isPass }
        if (!target.all { it.isFinite() }) return null
        val residual = DoubleArray(n) { target[it] - fixed[it] } // what the reducible bands have to add up to

        val reducible = enabled.filter { !it.value.type.isPass }
        val fitter = Fitter(caps, form, grid, residual, fLo, fHi, reducible.size, limits, weights)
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
            rescueDeadAndCancelingBands(state, fitter, target, fLo, fHi, caps, limits, weights, finalCost)
        }

        // Round: frequency 1 Hz, gain 0.1 dB, Q 0.01, kept inside the limits.
        val rounded = ArrayList<Pair<Int, Band>>(maxBands)
        for ((i, b) in enabled) if (b.type.isPass) rounded += i to b
        val probe = DoubleArray(n)
        for (j in 0 until state.size) {
            val type = state.types[j]
            val gr = caps.gainRange(type)
            val qr = caps.qRange(type)
            val lim = limits[state.ids[j]]
            val jLo = max(fLo, lim?.fLo ?: 0.0)
            val jHi = max(jLo, min(fHi, lim?.fHi ?: Double.POSITIVE_INFINITY))
            val gLo = max(gr.start, lim?.gLo ?: Double.NEGATIVE_INFINITY)
            val gHi = max(gLo, min(gr.endInclusive, lim?.gHi ?: Double.POSITIVE_INFINITY))
            val qLo = max(qr.start, lim?.qLo ?: 0.0)
            val qHi = max(qLo, min(qr.endInclusive, lim?.qHi ?: Double.POSITIVE_INFINITY))
            var f = roundInto(exp(state.p[3 * j]), 1.0, jLo, jHi)
            var g = roundInto(state.p[3 * j + 1], 10.0, gLo, gHi)
            var q = roundInto(exp(state.p[3 * j + 2]), 100.0, qLo, qHi)
            if (!fitter.curveInto(type, f, g, q, probe)) { // a rounded shelf with no real response: keep the fitted values
                f = exp(state.p[3 * j]).coerceIn(fLo, fHi); g = state.p[3 * j + 1]; q = exp(state.p[3 * j + 2])
            }
            rounded += state.keys[j] to Band(state.ids[j], type, f, g, q, true)
        }
        val out = rounded.sortedBy { it.first }.map { it.second }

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
        initialCost: Double,
    ) {
        val grid = SIMPLIFY_GRID
        val searchHi = min(fHi, 10_000.0).coerceAtLeast(fLo)
        val bandCurve = DoubleArray(grid.size)
        val err = DoubleArray(grid.size)
        val gr = caps.gainRange(FilterType.PEAK)
        val qr = caps.qRange(FilterType.PEAK)

        fun worstResidualIndex(jLo: Double, jHi: Double): Int {
            var worstIdx = -1
            var worstScore = 0.35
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

        var currentCost = initialCost
        repeat(2) {
            val deadIdx = (0 until state.size).firstOrNull { j ->
                state.types[j] == FilterType.PEAK && abs(state.p[3 * j + 1]) < 0.08
            } ?: return@repeat
            for (i in err.indices) err[i] = target[i]
            for (j in 0 until state.size) {
                if (j == deadIdx) continue
                if (!fitter.curveInto(state.types[j], exp(state.p[3 * j]), state.p[3 * j + 1], exp(state.p[3 * j + 2]), bandCurve)) return@repeat
                for (i in err.indices) err[i] -= bandCurve[i]
            }
            val lim = limits[state.ids[deadIdx]]
            val jLo = max(fLo, lim?.fLo ?: 0.0)
            val jHi = max(jLo, min(searchHi, lim?.fHi ?: Double.POSITIVE_INFINITY))
            val worstIdx = worstResidualIndex(jLo, jHi)
            if (worstIdx < 0) return@repeat
            val gLo = max(gr.start, lim?.gLo ?: Double.NEGATIVE_INFINITY)
            val gHi = max(gLo, min(gr.endInclusive, lim?.gHi ?: Double.POSITIVE_INFINITY))
            val qLo = max(qr.start, lim?.qLo ?: 0.0)
            val qHi = max(qLo, min(qr.endInclusive, lim?.qHi ?: Double.POSITIVE_INFINITY))
            state.p[3 * deadIdx] = ln(grid.freqs[worstIdx])
            state.p[3 * deadIdx + 1] = err[worstIdx].coerceIn(gLo, gHi)
            state.p[3 * deadIdx + 2] = ln(2.0.coerceIn(qLo, qHi))
            currentCost = fitter.fit(state.types, state.ids, state.p, FINAL_ITERS, FINAL_TOL)
        }

        // Rescue canceling opposite-sign adjacent PEAK pairs (e.g. +10 dB and -8 dB within ~1/3 octave).
        repeat(2) {
            var pairA = -1
            var pairB = -1
            var worstConflict = 0.0
            for (a in 0 until state.size) {
                if (state.types[a] != FilterType.PEAK) continue
                val ga = state.p[3 * a + 1]
                for (b in a + 1 until state.size) {
                    if (state.types[b] != FilterType.PEAK) continue
                    val gb = state.p[3 * b + 1]
                    if (ga * gb >= 0.0) continue
                    val minG = min(abs(ga), abs(gb))
                    val maxG = max(abs(ga), abs(gb))
                    if (minG < 2.0 || abs(ga + gb) >= 0.65 * maxG) continue
                    if (abs(state.p[3 * a] - state.p[3 * b]) < 0.22 && minG > worstConflict) {
                        worstConflict = minG
                        pairA = a
                        pairB = b
                    }
                }
            }
            if (pairA < 0) return@repeat
            val savedP = state.p.copyOf()
            val ga = state.p[3 * pairA + 1]
            val gb = state.p[3 * pairB + 1]
            val w = abs(ga) + abs(gb)
            val mergedLnF = (abs(ga) * state.p[3 * pairA] + abs(gb) * state.p[3 * pairB]) / w
            val mergedG = (ga + gb).coerceIn(gr.start, gr.endInclusive)
            val mergedQ = (min(exp(state.p[3 * pairA + 2]), exp(state.p[3 * pairB + 2])) * 0.9).coerceIn(qr.start, qr.endInclusive)
            state.p[3 * pairA] = mergedLnF
            state.p[3 * pairA + 1] = mergedG
            state.p[3 * pairA + 2] = ln(mergedQ)

            for (i in err.indices) err[i] = target[i]
            for (j in 0 until state.size) {
                if (j == pairB) continue
                if (!fitter.curveInto(state.types[j], exp(state.p[3 * j]), state.p[3 * j + 1], exp(state.p[3 * j + 2]), bandCurve)) {
                    System.arraycopy(savedP, 0, state.p, 0, savedP.size)
                    return@repeat
                }
                for (i in err.indices) err[i] -= bandCurve[i]
            }
            val limB = limits[state.ids[pairB]]
            val jLo = max(fLo, limB?.fLo ?: 0.0)
            val jHi = max(jLo, min(searchHi, limB?.fHi ?: Double.POSITIVE_INFINITY))
            val worstIdx = worstResidualIndex(jLo, jHi)
            if (worstIdx >= 0) {
                val gLo = max(gr.start, limB?.gLo ?: Double.NEGATIVE_INFINITY)
                val gHi = max(gLo, min(gr.endInclusive, limB?.gHi ?: Double.POSITIVE_INFINITY))
                val qLo = max(qr.start, limB?.qLo ?: 0.0)
                val qHi = max(qLo, min(qr.endInclusive, limB?.qHi ?: Double.POSITIVE_INFINITY))
                state.p[3 * pairB] = ln(grid.freqs[worstIdx])
                state.p[3 * pairB + 1] = err[worstIdx].coerceIn(gLo, gHi)
                state.p[3 * pairB + 2] = ln(2.0.coerceIn(qLo, qHi))
            } else {
                state.p[3 * pairB + 1] = 0.0
            }
            val nextCost = fitter.fit(state.types, state.ids, state.p, FINAL_ITERS, FINAL_TOL)
            if (nextCost <= currentCost * 1.03 + 1e-6) {
                currentCost = nextCost
            } else {
                System.arraycopy(savedP, 0, state.p, 0, savedP.size)
                return@repeat
            }
        }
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
                    val cw = cos(2.0 * Math.PI * f / Dsp.FS)
                    val c2w = cos(4.0 * Math.PI * f / Dsp.FS)
                    val sum = Dsp.bandDbAt(type, exp(s.p[3 * a]), s.p[3 * a + 1], exp(s.p[3 * a + 2]), form, cw, c2w) +
                        Dsp.bandDbAt(type, exp(s.p[3 * b]), s.p[3 * b + 1], exp(s.p[3 * b + 2]), form, cw, c2w)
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
        fLo: Double,
        fHi: Double,
        maxK: Int,
        val limits: Map<String, BandLimit>,
        val weights: DoubleArray? = null,
    ) {
        private val n = grid.size
        private val lnFLo = ln(fLo)
        private val lnFHi = ln(fHi)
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
                val lim = limits[ids[j]]
                lo[3 * j] = if (lim != null && lim.fLo > 0.0) max(lnFLo, ln(lim.fLo)) else lnFLo
                hi[3 * j] = max(lo[3 * j], if (lim != null && lim.fHi.isFinite()) min(lnFHi, ln(lim.fHi)) else lnFHi)
                val gr = caps.gainRange(types[j])
                lo[3 * j + 1] = max(gr.start, lim?.gLo ?: Double.NEGATIVE_INFINITY)
                hi[3 * j + 1] = max(lo[3 * j + 1], min(gr.endInclusive, lim?.gHi ?: Double.POSITIVE_INFINITY))
                val qr = caps.qRange(types[j])
                lo[3 * j + 2] = ln(max(max(qr.start, lim?.qLo ?: 0.0), 1e-3))
                hi[3 * j + 2] = max(lo[3 * j + 2], if (lim != null && lim.qHi.isFinite()) min(ln(qr.endInclusive), ln(lim.qHi)) else ln(qr.endInclusive))
            }
            for (a in 0 until m) p[a] = p[a].coerceIn(lo[a], hi[a])
            for (i in 0 until n) res[i] = -target[i]
            for (j in 0 until k) {
                if (!curveOf(types, p, j, curves[j])) return Double.POSITIVE_INFINITY
                val c = curves[j]
                for (i in 0 until n) res[i] += c[i]
            }
            var cost = dot(res, res)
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
                    } else {
                        java.util.Arrays.fill(col, 0.0)
                    }
                }
                for (a in 0 until m) {
                    grad[a] = dot(jac[a], res)
                    for (b in 0..a) jtj[a][b] = dot(jac[a], jac[b])
                }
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
                        newCost = dot(resTrial, resTrial)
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
