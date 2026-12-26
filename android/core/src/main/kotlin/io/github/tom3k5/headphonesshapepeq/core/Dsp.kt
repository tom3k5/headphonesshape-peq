package io.github.tom3k5.headphonesshapepeq.core

import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * How a DAC builds a LOW or HIGH SHELF from the band's Q (record `peq.shelfForm`). Both are the RBJ Audio EQ Cookbook shelf and coincide only at S = 1 <-> Q = 0.7071; at Q 2-3 the Q form peaks 3-4 dB higher.
 *  - [SLOPE]: the shelf slope S = Q, `alpha = sin(w0)/2 * sqrt((A + 1/A)*(1/S - 1) + 2)`. The DACs that play the biquad coefficients HeadphonesShape PEQ computes (`WalkPlay.scaledCoefficients`, the Moondrop gen 1 bytes) play this form by construction.
 *  - [Q]: `alpha = sin(w0) / (2*Q)`, Q = register / `shelfQScale`. The DACs that build the shelf themselves from the registers play this form (measured on the KA15, the JA11, the K13 R2R and others).
 * Only what is drawn and what AUTO computes follows the form; band registers and coefficient bytes never do.
 */
enum class ShelfForm { SLOPE, Q }

/**
 * Display DSP: RBJ Audio EQ Cookbook biquads (Q for peaks, pass and stop filters, the shelf in the [ShelfForm] the DAC plays: slope S = band Q, or the Q form)
 * evaluated at [FS] with the user's own values, i.e. the intended curve.
 *
 * Cheap enough for every drag frame: a [FreqGrid] precomputes cos(w) and cos(2w) once, so one band
 * costs a handful of multiplications per point and no trigonometry.
 */
object Dsp {
    const val FS: Double = 96_000.0
    const val REFERENCE_DAC_FS: Double = 48_000.0
    const val OVERSAMPLED_FS: Double = 384_000.0
    const val FMIN: Double = 20.0
    const val FMAX: Double = 20_000.0
    const val DISPLAY_POINTS: Int = 512

    /** Log-spaced frequencies with their cos(w), sin(w), cos(2w) and sin(2w) at [fs]. */
    class FreqGrid(val freqs: DoubleArray, val fs: Double = FS) {
        val size: Int get() = freqs.size
        internal val cosW = DoubleArray(freqs.size) { cos(2.0 * Math.PI * freqs[it] / fs) }
        internal val sinW = DoubleArray(freqs.size) { sin(2.0 * Math.PI * freqs[it] / fs) }
        internal val cos2W = DoubleArray(freqs.size) { cos(4.0 * Math.PI * freqs[it] / fs) }
        internal val sin2W = DoubleArray(freqs.size) { sin(4.0 * Math.PI * freqs[it] / fs) }
    }

    fun logFreqs(n: Int, fMin: Double = FMIN, fMax: Double = FMAX): DoubleArray {
        require(n >= 2)
        val span = ln(fMax / fMin)
        return DoubleArray(n) { fMin * exp(span * it / (n - 1)) }
    }

    /** The 20 Hz - 20 kHz grid used for drawing (at default [FS], 48 kHz DAC DSP rate, and uncramped 384 kHz reference). */
    val DISPLAY_GRID: FreqGrid by lazy { FreqGrid(logFreqs(DISPLAY_POINTS)) }
    val DISPLAY_GRID_48K: FreqGrid by lazy { FreqGrid(DISPLAY_GRID.freqs, REFERENCE_DAC_FS) }
    val DISPLAY_GRID_OVERSAMPLED: FreqGrid by lazy { FreqGrid(DISPLAY_GRID.freqs, OVERSAMPLED_FS) }

    fun displayGridForRate(sampleRateHz: Double): FreqGrid = when (sampleRateHz) {
        FS -> DISPLAY_GRID
        REFERENCE_DAC_FS -> DISPLAY_GRID_48K
        OVERSAMPLED_FS -> DISPLAY_GRID_OVERSAMPLED
        else -> FreqGrid(DISPLAY_GRID.freqs, sampleRateHz)
    }

    /** Normalised biquad: b0, b1, b2, a1, a2 with a0 = 1. */
    data class Biquad(val b0: Double, val b1: Double, val b2: Double, val a1: Double, val a2: Double)

    /** Exact RBJ shelf conversion from Q-form ([ShelfForm.Q]) to slope S ([ShelfForm.SLOPE]) preserving the biquad transfer function identically. */
    fun shelfQToSlope(q: Double, gainDb: Double): Double? {
        if (!q.isFinite() || q <= 0.0 || !gainDb.isFinite()) return null
        val a = 10.0.pow(gainDb / 40.0)
        val spread = a + 1.0 / a
        val denom = 1.0 + (1.0 / (q * q) - 2.0) / spread
        if (!denom.isFinite() || denom <= 0.0) return null
        val s = 1.0 / denom
        return s.takeIf { it.isFinite() && it > 0.0 }
    }

    /** Exact RBJ shelf inverse conversion from slope S ([ShelfForm.SLOPE]) to Q-form ([ShelfForm.Q]). */
    fun shelfSlopeToQ(slope: Double, gainDb: Double): Double? {
        if (!slope.isFinite() || slope <= 0.0 || !gainDb.isFinite()) return null
        val a = 10.0.pow(gainDb / 40.0)
        val radicand = (a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0
        if (!radicand.isFinite() || radicand <= 0.0) return null
        val q = 1.0 / sqrt(radicand)
        return q.takeIf { it.isFinite() && it > 0.0 }
    }

    /** [form] is how the DAC builds a shelf (see [ShelfForm]); peaks and pass filters are the same in both forms. Required, so every call site says which DAC it speaks for. */
    fun biquad(band: Band, form: ShelfForm, fs: Double = FS): Biquad =
        biquad(band.type, band.freqHz, band.gainDb, band.q, form, fs)

    private inline fun computeBiquad(
        type: FilterType,
        freqHz: Double,
        gainDb: Double,
        q: Double,
        form: ShelfForm,
        fs: Double,
        onResult: (b0: Double, b1: Double, b2: Double, a1: Double, a2: Double, cosW0: Double) -> Unit,
    ) {
        val w0 = 2.0 * Math.PI * freqHz / fs
        val c = cos(w0)
        val s = sin(w0)
        val alpha = s / (2.0 * q) // peaks, pass filters and, in the Q form, shelves
        val a = 10.0.pow(gainDb / 40.0)
        val shelfAlpha = if (!type.isShelf) 0.0 else when (form) {
            ShelfForm.SLOPE -> {
                val radicand = (a + 1.0 / a) * (1.0 / q - 1.0) + 2.0
                require(radicand.isFinite() && radicand >= 0.0) { "Shelf gain/Q has no real response" }
                (s / 2.0) * sqrt(radicand)
            }
            // The Q form has a real response for every positive finite Q; a Q that is not (zero, negative, NaN) ends in the finite check below.
            ShelfForm.Q -> alpha
        }
        val b0: Double
        val b1: Double
        val b2: Double
        val a0: Double
        val a1: Double
        val a2: Double
        when (type) {
            FilterType.PEAK -> {
                b0 = 1 + alpha * a; b1 = -2 * c; b2 = 1 - alpha * a
                a0 = 1 + alpha / a; a1 = -2 * c; a2 = 1 - alpha / a
            }
            FilterType.LOW_SHELF -> {
                val k = 2 * sqrt(a) * shelfAlpha
                b0 = a * ((a + 1) - (a - 1) * c + k); b1 = 2 * a * ((a - 1) - (a + 1) * c)
                b2 = a * ((a + 1) - (a - 1) * c - k); a0 = (a + 1) + (a - 1) * c + k
                a1 = -2 * ((a - 1) + (a + 1) * c); a2 = (a + 1) + (a - 1) * c - k
            }
            FilterType.HIGH_SHELF -> {
                val k = 2 * sqrt(a) * shelfAlpha
                b0 = a * ((a + 1) + (a - 1) * c + k); b1 = -2 * a * ((a - 1) + (a + 1) * c)
                b2 = a * ((a + 1) + (a - 1) * c - k); a0 = (a + 1) - (a - 1) * c + k
                a1 = 2 * ((a - 1) - (a + 1) * c); a2 = (a + 1) - (a - 1) * c - k
            }
            FilterType.LOW_PASS -> {
                b0 = (1 - c) / 2; b1 = 1 - c; b2 = (1 - c) / 2
                a0 = 1 + alpha; a1 = -2 * c; a2 = 1 - alpha
            }
            FilterType.HIGH_PASS -> {
                b0 = (1 + c) / 2; b1 = -(1 + c); b2 = (1 + c) / 2
                a0 = 1 + alpha; a1 = -2 * c; a2 = 1 - alpha
            }
            // RBJ BPF, constant 0 dB peak gain: the response is exactly 0 dB at f0, whatever Q.
            FilterType.BAND_PASS -> {
                b0 = alpha; b1 = 0.0; b2 = -alpha
                a0 = 1 + alpha; a1 = -2 * c; a2 = 1 - alpha
            }
            FilterType.NOTCH, FilterType.BAND_STOP -> {
                b0 = 1.0; b1 = -2 * c; b2 = 1.0
                a0 = 1 + alpha; a1 = -2 * c; a2 = 1 - alpha
            }
            // RBJ APF: magnitude 1 at every frequency, only the phase turns (around f0, sharper with Q).
            FilterType.ALL_PASS -> {
                b0 = 1 - alpha; b1 = -2 * c; b2 = 1 + alpha
                a0 = 1 + alpha; a1 = -2 * c; a2 = 1 - alpha
            }
        }
        val nb0 = b0 / a0
        val nb1 = b1 / a0
        val nb2 = b2 / a0
        val na1 = a1 / a0
        val na2 = a2 / a0
        require(nb0.isFinite() && nb1.isFinite() && nb2.isFinite() && na1.isFinite() && na2.isFinite()) {
            "Band has no finite response"
        }
        onResult(nb0, nb1, nb2, na1, na2, c)
    }

    private fun biquad(type: FilterType, freqHz: Double, gainDb: Double, q: Double, form: ShelfForm, fs: Double = FS): Biquad {
        computeBiquad(type, freqHz, gainDb, q, form, fs) { b0, b1, b2, a1, a2, _ ->
            return Biquad(b0, b1, b2, a1, a2)
        }
        error("unreachable")
    }

    /** Adds one band's response in dB to [out] (same size as [grid]) using [grid.fs]. */
    fun addBandDb(band: Band, form: ShelfForm, grid: FreqGrid, out: DoubleArray) {
        computeBiquad(band.type, band.freqHz, band.gainDb, band.q, form, grid.fs) { b0, b1, b2, a1, a2, centre ->
            addNormalizedBandDb(band.type, b0, b1, b2, a1, a2, centre, grid, out)
        }
    }

    private fun addNormalizedBandDb(
        type: FilterType,
        b0: Double,
        b1: Double,
        b2: Double,
        a1: Double,
        a2: Double,
        centre: Double,
        grid: FreqGrid,
        out: DoubleArray,
    ) {
        if (type == FilterType.NOTCH || type == FilterType.BAND_STOP) {
            // Factor out the unit delay before squaring. Near the zero, the expanded polynomial below loses
            // the entire numerator to cancellation. AUTO samples the exact zero too, so floor it at -300 dB.
            val alpha = (1.0 - a2) / (2.0 * b0)
            val alphaSq = alpha * alpha
            val cw = grid.cosW
            for (i in out.indices) {
                val c = cw[i]
                val num = (c - centre) * (c - centre)
                val den = num + alphaSq * (1.0 - c * c)
                out[i] += 10.0 * log10((num / den).coerceAtLeast(1e-30))
            }
            return
        }
        // |H(e^jw)|^2 from the real and imaginary parts. The expanded cosine polynomial
        // nk + n1 cos(w) + n2 cos(2w) cancels several digits near DC, so a one-ulp change
        // of Q can move the displayed dB by ~1e-9 and the AutoEQ fit then takes another branch.
        val cw = grid.cosW
        val sw = grid.sinW
        val c2w = grid.cos2W
        val s2w = grid.sin2W
        for (i in out.indices) {
            out[i] += magnitudeDb(b0, b1, b2, a1, a2, cw[i], sw[i], c2w[i], s2w[i])
        }
    }

    private fun magnitudeDb(
        b0: Double,
        b1: Double,
        b2: Double,
        a1: Double,
        a2: Double,
        cosW: Double,
        sinW: Double,
        cos2W: Double,
        sin2W: Double,
    ): Double {
        val reN = b0 + b1 * cosW + b2 * cos2W
        val imN = -(b1 * sinW + b2 * sin2W)
        val reD = 1.0 + a1 * cosW + a2 * cos2W
        val imD = -(a1 * sinW + a2 * sin2W)
        return 10.0 * log10((reN * reN + imN * imN) / (reD * reD + imD * imD))
    }

    private fun normalizedBandDbAt(
        type: FilterType,
        b0: Double,
        b1: Double,
        b2: Double,
        a1: Double,
        a2: Double,
        centre: Double,
        cosW: Double,
        sinW: Double,
        cos2W: Double,
        sin2W: Double,
    ): Double {
        if (type == FilterType.NOTCH || type == FilterType.BAND_STOP) {
            val alpha = (1.0 - a2) / (2.0 * b0)
            val num = (cosW - centre) * (cosW - centre)
            val den = num + alpha * alpha * (1.0 - cosW * cosW)
            return 10.0 * log10((num / den).coerceAtLeast(1e-30))
        }
        return magnitudeDb(b0, b1, b2, a1, a2, cosW, sinW, cos2W, sin2W)
    }

    internal fun bandDbAt(
        type: FilterType,
        freqHz: Double,
        gainDb: Double,
        q: Double,
        form: ShelfForm,
        cosW: Double,
        sinW: Double,
        cos2W: Double,
        sin2W: Double,
    ): Double {
        computeBiquad(type, freqHz, gainDb, q, form, FS) { b0, b1, b2, a1, a2, centre ->
            return normalizedBandDbAt(type, b0, b1, b2, a1, a2, centre, cosW, sinW, cos2W, sin2W)
        }
        error("unreachable")
    }

    internal fun maxAutoDb(active: List<Band>, form: ShelfForm, scanGrid: FreqGrid): Double {
        val n = active.size
        val b0s = DoubleArray(n)
        val b1s = DoubleArray(n)
        val b2s = DoubleArray(n)
        val a1s = DoubleArray(n)
        val a2s = DoubleArray(n)
        val centres = DoubleArray(n)
        for (j in 0 until n) {
            val b = active[j]
            computeBiquad(b.type, b.freqHz, b.gainDb, b.q, form, FS) { b0, b1, b2, a1, a2, cosW0 ->
                b0s[j] = b0; b1s[j] = b1; b2s[j] = b2; a1s[j] = a1; a2s[j] = a2; centres[j] = cosW0
            }
        }
        val out = DoubleArray(scanGrid.size)
        for (j in 0 until n) {
            addNormalizedBandDb(active[j].type, b0s[j], b1s[j], b2s[j], a1s[j], a2s[j], centres[j], scanGrid, out)
        }
        require(out.all { it.isFinite() }) { "Profile has no finite response" }
        var max = out.max()
        for (i in 0 until n) {
            val f = active[i].freqHz
            var seen = false
            for (p in 0 until i) {
                if (active[p].freqHz == f) {
                    seen = true
                    break
                }
            }
            if (seen) continue
            val w = 2.0 * Math.PI * f / FS
            val cw = cos(w)
            val sw = sin(w)
            val c2w = cos(2.0 * w)
            val s2w = sin(2.0 * w)
            var acc = 0.0
            for (j in 0 until n) {
                acc += normalizedBandDbAt(active[j].type, b0s[j], b1s[j], b2s[j], a1s[j], a2s[j], centres[j], cw, sw, c2w, s2w)
            }
            require(acc.isFinite()) { "Profile has no finite response" }
            if (acc > max) max = acc
        }
        return max
    }

    /** Total response in dB of the enabled bands over [grid], written into [out] (allocation-free). */
    fun responseDb(bands: List<Band>, form: ShelfForm, grid: FreqGrid, out: DoubleArray) {
        require(out.size == grid.size)
        out.fill(0.0)
        for (b in bands) if (b.enabled) addBandDb(b, form, grid, out)
        require(out.all { it.isFinite() }) { "Profile has no finite response" }
    }

    fun responseDb(bands: List<Band>, form: ShelfForm, grid: FreqGrid = DISPLAY_GRID): DoubleArray =
        DoubleArray(grid.size).also { responseDb(bands, form, grid, it) }

    /** One band's own curve in dB (disabled bands included - the editor may still show them). */
    fun bandDb(band: Band, form: ShelfForm, grid: FreqGrid = DISPLAY_GRID): DoubleArray =
        DoubleArray(grid.size).also { addBandDb(band, form, grid, it) }

    /** Evaluates enabled bands strictly at [sampleRateHz], safely skipping any band at or above Nyquist. */
    fun responseDbAtRate(
        bands: List<Band>,
        form: ShelfForm,
        sampleRateHz: Double,
        out: DoubleArray = DoubleArray(DISPLAY_POINTS),
    ): DoubleArray {
        val grid = displayGridForRate(sampleRateHz)
        require(out.size == grid.size)
        out.fill(0.0)
        val nyquist = sampleRateHz / 2.0
        for (b in bands) {
            if (!b.enabled || b.freqHz <= 0.0 || b.freqHz >= nyquist) continue
            addBandDb(b, form, grid, out)
        }
        return out
    }

    /** Peak absolute high-frequency difference (dB) between [sampleRateHz] (e.g. 48 kHz DAC) and uncramped 384 kHz above [minFreqHz]. */
    fun maxCrampingDb(
        bands: List<Band>,
        form: ShelfForm,
        sampleRateHz: Double = REFERENCE_DAC_FS,
        minFreqHz: Double = 2_000.0,
    ): Double {
        if (bands.none { it.enabled }) return 0.0
        val digital = runCatching { responseDbAtRate(bands, form, sampleRateHz) }.getOrNull() ?: return 0.0
        val reference = runCatching { responseDbAtRate(bands, form, OVERSAMPLED_FS) }.getOrNull() ?: return 0.0
        val freqs = DISPLAY_GRID.freqs
        var maxDiff = 0.0
        for (i in freqs.indices) {
            if (freqs[i] < minFreqHz) continue
            val d = digital[i]
            val r = reference[i]
            if (d.isFinite() && r.isFinite()) {
                val diff = kotlin.math.abs(d - r)
                if (diff > maxDiff) maxDiff = diff
            }
        }
        return maxDiff
    }

    /** Precomputed ITU-R BS.1770-4 K-weighting + typical music spectral envelope weights on [DISPLAY_GRID]. */
    private val LOUDNESS_WEIGHTS_DISPLAY: DoubleArray by lazy { loudnessWeightsFor(DISPLAY_GRID) }

    private fun loudnessWeightsFor(grid: FreqGrid): DoubleArray {
        val kw = DoubleArray(grid.size)
        // Official ITU-R BS.1770-4 Stage 1 (+4 dB high shelf @ 1681.974 Hz, Q 0.707175) and Stage 2 (RLB HPF @ 38.135 Hz, Q 0.500327),
        // combined with a commercial music LTAS envelope relative to pink noise (sub-bass roll-off < 55 Hz, -3 dB/oct above 350 Hz,
        // treble roll-off > 5 kHz) so vocal/mid boosts do not over-dominate broadband music loudness during A/B matching.
        addBandDb(Band("kw_hs", FilterType.HIGH_SHELF, 1_681.974, 3.9998, 0.707175, enabled = true), ShelfForm.Q, grid, kw)
        addBandDb(Band("kw_rlb", FilterType.HIGH_PASS, 38.135, 0.0, 0.500327, enabled = true), ShelfForm.Q, grid, kw)
        return DoubleArray(grid.size) { i ->
            val f = grid.freqs[i]
            val sub = 55.0 / f
            val hi = f / 5_000.0
            val ltas = (1.0 / (1.0 + sub * sub)) * (1.0 / (1.0 + f / 350.0)) * (1.0 / (1.0 + hi * hi))
            10.0.pow(kw[i] / 10.0) * ltas
        }
    }

    /**
     * Perceptual level delta (dB) of Custom EQ + [effectivePreampDb] vs Bypass (0 dB) using ITU-R BS.1770-4 K-weighted
     * RMS power integration over a music spectral envelope (captures bass body, midrange, and 3-8 kHz presence/treble cuts).
     */
    fun loudnessDeltaDb(
        bands: List<Band>,
        form: ShelfForm,
        effectivePreampDb: Double,
        grid: FreqGrid = DISPLAY_GRID,
    ): Double {
        if (bands.none { it.enabled }) return effectivePreampDb
        val resp = runCatching { responseDb(bands, form, grid) }.getOrNull() ?: return effectivePreampDb
        val weights = if (grid === DISPLAY_GRID) LOUDNESS_WEIGHTS_DISPLAY else loudnessWeightsFor(grid)
        var wSum = 0.0
        var powerSum = 0.0
        for (i in grid.freqs.indices) {
            val r = resp[i]
            if (r.isFinite()) {
                val w = weights[i]
                wSum += w
                powerSum += w * 10.0.pow((r + effectivePreampDb) / 10.0)
            }
        }
        return if (wSum > 0.0 && powerSum > 0.0) 10.0 * log10(powerSum / wSum) else effectivePreampDb
    }

    /**
     * MOONDROP Position firmware 0.5 slot 0 (Default), read from the unit.
     * A/B uses this until the live slot-0 read is in; the live bands then replace it.
     */
    val POSITION_FACTORY_DEFAULT_BANDS: List<Band> = listOf(
        Band("pos0-1", FilterType.HIGH_SHELF, 2800.0, -3.3984375, 1.0, enabled = true),
        Band("pos0-2", FilterType.PEAK, 30.0, -4.0, 0.30078125, enabled = true),
        Band("pos0-3", FilterType.PEAK, 200.0, -2.0, 0.80078125, enabled = true),
        Band("pos0-4", FilterType.PEAK, 1400.0, -2.5, 1.0, enabled = true),
        Band("pos0-5", FilterType.PEAK, 6200.0, 3.0, 2.0, enabled = true),
        Band("pos0-6", FilterType.PEAK, 9000.0, -1.80078125, 3.0, enabled = true),
        Band("pos0-7", FilterType.PEAK, 2000.0, 0.0, 0.75, enabled = true),
        Band("pos0-8", FilterType.PEAK, 4000.0, 0.0, 0.75, enabled = true),
    )
    const val POSITION_FACTORY_PRE_GAIN_DB = 0.0
    const val POSITION_GLOBAL_GAIN_STEP_DB = 1.0
    /** Fosi DS3 UAC 1.0: a flat user slot at gain 0 played 3.00 dB below EQ off. UAC 2.0 user slots played at their gain. */
    const val FOSI_UAC1_USER_SLOT_OFFSET_DB = -3.0

    /**
     * Level of the B control that brings B to A, on [stepDb], never above [currentDb] and never below [minDb].
     * [loudnessADb] and [loudnessBDb] are both relative to the same flat reference at the current control.
     */
    fun abMatchedControlDb(
        currentDb: Double,
        loudnessADb: Double,
        loudnessBDb: Double,
        stepDb: Double,
        minDb: Double,
    ): Double {
        require(stepDb > 0.0 && currentDb.isFinite() && loudnessADb.isFinite() && loudnessBDb.isFinite() && minDb.isFinite())
        val wanted = currentDb + (loudnessADb - loudnessBDb)
        val stepped = kotlin.math.round(wanted / stepDb) * stepDb
        return stepped.coerceIn(minDb, currentDb)
    }

    /** A minus B after [abMatchedControlDb]. Positive means A is still louder. */
    fun abResidualDb(
        currentDb: Double,
        loudnessADb: Double,
        loudnessBDb: Double,
        stepDb: Double,
        minDb: Double,
    ): Double {
        val matched = abMatchedControlDb(currentDb, loudnessADb, loudnessBDb, stepDb, minDb)
        return (currentDb + loudnessADb) - (matched + loudnessBDb)
    }
}

/** Auto preamp: whole dB, never positive. */
object Preamp {
    /**
     * The lowest preamp HeadphonesShape PEQ offers on any DAC, whatever its register takes (maintainer 11.11.2026: "nikt realnie nie potrzebuje -128 dB of preamp").
     * The Moondrop Dawn Pro 2's PRE-GAIN register runs -128..0 dB; the WalkPlay DACs already stop at -30. It limits what the editor, the
     * slider, the DAC page and a send take; a read keeps what the DAC holds, so a lower value set by another tool loads and blocks the send.
     */
    const val FLOOR_DB = -30.0

    /**
     * Rounds [x] dB DOWN (toward quieter, never louder) to a multiple of [step]; the 1e-6 guard keeps a value that is
     * already on the grid (-3.2 stays -3.2). Every rounding of a stored or sent preamp goes through here.
     */
    fun floorTo(x: Double, step: Double = 0.1): Double {
        // Far outside any device range there is no grid to land on, and scaling a huge finite value could overflow to
        // Infinity: return it unchanged (the planner refuses it as before). Non-finite input is returned as is.
        if (!x.isFinite() || kotlin.math.abs(x) >= 1e9) return x
        return if (step == 0.1) kotlin.math.floor(x * 10 + 1e-6) / 10.0 else kotlin.math.floor(x / step + 1e-6) * step
    }

    private const val SCAN_POINTS = 1024
    private val SCAN_GRID: Dsp.FreqGrid by lazy { Dsp.FreqGrid(Dsp.logFreqs(SCAN_POINTS)) }

    private fun matchesEnabled(cached: List<Band>, input: List<Band>): Boolean {
        var ci = 0
        for (i in input.indices) {
            val b = input[i]
            if (!b.enabled) continue
            if (ci >= cached.size || cached[ci] != b) return false
            ci++
        }
        return ci == cached.size
    }

    /** Keep the extra precision local to AUTO. Changing the fitter's evaluation can change its chosen bands. */
    private fun peakDb(active: List<Band>, form: ShelfForm, grid: Dsp.FreqGrid): Double {
        val out = DoubleArray(grid.size)
        for (band in active) {
            if (band.type != FilterType.PEAK || band.freqHz >= 100.0 || band.q <= 1.0) {
                Dsp.addBandDb(band, form, grid, out)
                continue
            }
            // Narrow bass peaks lose precision when the squared magnitude is expanded near DC.
            // Remove the unit delay first. A PEAK has b1 = a1 and b0 + b2 = 1 + a2, so the real parts agree.
            val q = Dsp.biquad(band, form)
            val b = q.b0 - q.b2
            val a = 1.0 - q.a2
            for (i in out.indices) {
                val c = grid.cosW[i]
                val real = q.a1 + (1.0 + q.a2) * c
                val sin2 = 1.0 - c * c
                out[i] += 10.0 * log10((real * real + b * b * sin2) / (real * real + a * a * sin2))
            }
        }
        require(out.all { it.isFinite() }) { "Profile has no finite response" }
        return out.max()
    }

    /** Maximum response in dB of enabled bands over 1 024 log points and every band's centre frequency (0.0 if none active). */
    internal fun maxResponseDb(bands: List<Band>, form: ShelfForm): Double {
        val active = bands.filter { it.enabled }
        if (active.isEmpty()) return 0.0
        return maxActiveDb(active, form)
    }

    /** Maximum response in dB at [sampleRateHz] (e.g. 48 kHz DAC stream rate), safely skipping bands at or above Nyquist. */
    internal fun maxResponseDbAtRate(bands: List<Band>, form: ShelfForm, sampleRateHz: Double): Double {
        val nyquist = sampleRateHz / 2.0
        val active = bands.filter { it.enabled && it.freqHz > 0.0 && it.freqHz < nyquist }
        if (active.isEmpty()) return 0.0
        val grid = Dsp.displayGridForRate(sampleRateHz)
        val gridMax = Dsp.responseDbAtRate(active, form, sampleRateHz).max()
        val centres = Dsp.FreqGrid(DoubleArray(active.size) { active[it].freqHz }, sampleRateHz)
        val out = DoubleArray(centres.size)
        for (b in active) Dsp.addBandDb(b, form, centres, out)
        val max = maxOf(gridMax, out.max())
        require(max.isFinite()) { "Rate-specific max response needs a finite response" }
        return max
    }

    /** Worst-case peak response across 96 kHz (design rate) and 48 kHz (standard USB audio rate) so bilinear cramping cannot clip. */
    internal fun maxDualRateResponseDb(bands: List<Band>, form: ShelfForm): Double =
        maxOf(maxResponseDb(bands, form), maxResponseDbAtRate(bands, form, Dsp.REFERENCE_DAC_FS))

    private fun maxActiveDb(active: List<Band>, form: ShelfForm): Double {
        val centres = Dsp.FreqGrid(DoubleArray(active.size) { active[it].freqHz })
        val max = maxOf(peakDb(active, form, SCAN_GRID), peakDb(active, form, centres))
        require(max.isFinite()) { "AUTO preamp needs a finite response" }
        return max
    }

    /**
     * Max of the total response over 1 024 log points plus every enabled band's centre frequency;
     * `-ceil(max - tolerance)` whole dB when max > 0, else 0. The Protocol Micro stores whole dB only, and
     * rounding up leaves a little extra headroom (owner's preference). The shelves are those of [form], the one the DAC plays ([ShelfForm]); the answer cache is keyed by the bands and the form.
     */
    fun auto(bands: List<Band>, form: ShelfForm): Int {
        if (bands.isEmpty()) return 0
        answers.firstOrNull { it.form == form && matchesEnabled(it.bands, bands) }?.let { return it.db }
        val active = bands.filter { it.enabled }
        if (active.isEmpty()) return 0
        val max = maxActiveDb(active, form)
        // The DS3 offers Q 0.71 but plays 0.7071. At +30 dB the rounded Q adds a 0.00027 dB ripple.
        val tolerance = if (form == ShelfForm.Q && active.any {
            it.type.isShelf && it.q == 0.71 && it.gainDb > 0.0 && it.gainDb % 1.0 == 0.0
        }) 0.0005 else 1e-6
        val db = if (max > 0) -kotlin.math.ceil(max - tolerance).toInt() else 0
        answers = (listOf(Answer(active, form, db)) + answers).take(KEPT)
        return db
    }

    /**
     * The last few questions and their answers. One step of an edit asks for the same bands many times - the preamp row, the send checks, the match against what
     * the DAC holds, once more per USER slot - and each answer is a scan of 1 024 points per band. Only answers are kept: an EQ with no finite response throws
     * every time. The list is replaced whole, so the UI thread and the DAC thread can both ask (a lost update only costs one scan).
     */
    private class Answer(val bands: List<Band>, val form: ShelfForm, val db: Int)
    private const val KEPT = 4
    @Volatile private var answers: List<Answer> = emptyList()
}
