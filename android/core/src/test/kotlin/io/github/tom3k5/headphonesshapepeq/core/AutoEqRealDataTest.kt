package io.github.tom3k5.headphonesshapepeq.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The AUTOEQ "simulate another headphone" path on real AutoEq results (MIT, see resources/autoeq/zsn-pro-x-to-ew300/README.md):
 * KZ ZSN Pro X measured by oratory1990 simulated as the Simgot EW300 (silver) measured by Filk, on a MOONDROP Position.
 * Bounds come from the 14.12.2026 comparison with AutoEq's own optimiser on the raw measurements (app: RMS 0.17 dB / max 0.73 dB
 * against the desired curve; AutoEq 8 x PEAK with the Position's limits: 0.30 dB smoothed RMS), with margin.
 */
class AutoEqRealDataTest {
    private fun res(name: String): String =
        requireNotNull(javaClass.getResourceAsStream("/autoeq/zsn-pro-x-to-ew300/$name")) { "missing fixture $name" }.bufferedReader().readText()

    private fun original(entry: AutoEqCatalog.Entry, prefix: String): DoubleArray {
        val baseline = AutoEqTargets.baselineFor(entry)
        assertEquals("AutoEq in-ear.csv", baseline.csvFile)
        assertEquals(8.0, baseline.bassGainDb)
        return AutoEqTargets.reconstructOriginalCurve(
            AutoEqTargets.parseTargetCsv(res("autoeq-in-ear.csv")),
            baseline.bassGainDb,
            AutoEqTargets.parseGraphicEq(res("$prefix-GraphicEQ.txt")),
            ApoText.parseImport(res("$prefix-ParametricEQ.txt")),
            AutoEqTargets.TARGET_GRID,
            midrangeAlign = true,
        )
    }

    @Test fun `KZ ZSN Pro X oratory1990 simulated as EW300 silver Filk on MOONDROP Position fits closely with headroom`() {
        val src = original(AutoEqCatalog.Entry("KZ ZSN Pro X", "oratory1990", null, "in-ear", "oratory1990/in-ear/KZ ZSN Pro X"), "kz-zsn-pro-x-oratory1990")
        val tgt = original(AutoEqCatalog.Entry("Simgot Audio EW300 (silver)", "Filk", null, "in-ear", "Filk/in-ear/Simgot Audio EW300 (silver)"), "simgot-ew300-silver-filk")
        val pos = DeviceTarget.MOONDROP_POSITION
        val r = assertNotNull(AutoEqTargets.simulateHeadphone(src, tgt, pos, scale = 1.0))
        val bands = r.eq.bands
        println("REAL AutoEQ ZSN Pro X -> EW300 silver: rms ${r.rmsErrorDb} dB, max ${r.maxErrorDb} dB, preamp ${r.eq.preampDb} dB, bands $bands")
        assertTrue(bands.size <= pos.caps.bands, "too many bands: ${bands.size}")
        assertTrue(r.rmsErrorDb <= 0.3, "RMS against the desired curve ${r.rmsErrorDb} dB > 0.3 dB")
        assertTrue(r.maxErrorDb <= 1.0, "max error ${r.maxErrorDb} dB > 1.0 dB (the 5 kHz local minimum was 2.1 dB)")
        assertTrue(bands.none { abs(it.gainDb) < 0.05 }, "dead band in $bands")
        val pre = assertNotNull(r.eq.preampDb)
        assertEquals(Math.round(pre * 2.0) / 2.0, pre, 1e-9, "Position preamp off the 0.5 dB grid: $pre")
        val headroom = -(pre + Preamp.maxResponseDb(bands, pos.shelfForm))
        assertTrue(headroom >= 0.0, "headroom $headroom dB < 0 (clipping)")
        assertEquals(emptyList(), DeviceFit.block(pos, Profile("zsn", "ZSN->EW300", bands = bands, preampDb = pre, createdAt = 0, updatedAt = 0)).issues)
    }

    @Test fun `AEQ-8 through AEQ-15 real-data audit matrix across Position, TRN, KA15, DS3, and 5-band JM12`() {
        val src = original(AutoEqCatalog.Entry("KZ ZSN Pro X", "oratory1990", null, "in-ear", "oratory1990/in-ear/KZ ZSN Pro X"), "kz-zsn-pro-x-oratory1990")
        val tgt = original(AutoEqCatalog.Entry("Simgot Audio EW300 (silver)", "Filk", null, "in-ear", "Filk/in-ear/Simgot Audio EW300 (silver)"), "simgot-ew300-silver-filk")
        val grid = AutoEqTargets.TARGET_GRID
        val rawDesired = DoubleArray(grid.size) { i ->
            (tgt[i] - AutoEqTargets.midrangeMeanDb(grid, tgt)) - (src[i] - AutoEqTargets.midrangeMeanDb(grid, src))
        }

        val devices = listOf(
            "Position (8)" to DeviceTarget.MOONDROP_POSITION,
            "TRN (10)" to DeviceTarget.TRN,
            "KA15 (10)" to DeviceTarget.KA15,
            "DS3 (32->10)" to DeviceTarget.FOSI_DS3,
            "JM12 (5)" to DeviceTarget.JCALLY_JM12,
        )
        for ((label, dev) in devices) {
            val r = assertNotNull(AutoEqTargets.simulateHeadphone(src, tgt, dev, scale = 1.0), "$label returned null")
            val bands = r.eq.bands
            val resp = Dsp.responseDb(bands, dev.shelfForm, grid)
            var sq6 = 0.0; var n6 = 0; var max6 = 0.0; var maxF = 0.0; var maxE = 0.0
            for (i in grid.freqs.indices) {
                val e = abs(resp[i] - rawDesired[i])
                if (grid.freqs[i] <= 6_000.0) {
                    sq6 += e * e; n6++
                    if (e > max6) max6 = e
                }
                if (grid.freqs[i] <= 10_000.0 && e > maxE) { maxE = e; maxF = grid.freqs[i] }
            }
            val rms6 = kotlin.math.sqrt(sq6 / n6)
            println("AUDIT $label: bands=${bands.size} rms20-6k=${"%.3f".format(rms6)} max20-6k=${"%.3f".format(max6)} rms20-10k=${"%.3f".format(r.rmsErrorDb)} max20-10k=${"%.3f".format(r.maxErrorDb)}@${maxF.toInt()}Hz rms>10k=${"%.3f".format(r.rmsAbove10kDb)} preamp=${r.eq.preampDb}")
            bands.forEach { b -> println("   ${b.type} ${b.freqHz} Hz ${b.gainDb} dB Q=${b.q}") }

            assertTrue(bands.size <= minOf(dev.caps.bands, AutoEqTargets.AUTOEQ_MAX_BANDS), "$label exceeded AutoEQ band cap: ${bands.size}")
            // AEQ-8: no PEAK above 10 kHz
            assertTrue(bands.none { it.type == FilterType.PEAK && it.freqHz > 10_000.0 }, "$label had PEAK > 10 kHz: $bands")
            // AEQ-10: shelves stay within AutoEQ acoustic corner & Q ranges
            for (b in bands) {
                if (b.type == FilterType.LOW_SHELF) {
                    assertTrue(b.freqHz in 40.0..300.0, "$label LS out of 40..300 Hz: $b")
                    assertTrue(b.q in 0.40..0.76, "$label LS Q out of 0.40..0.75: $b")
                }
                if (b.type == FilterType.HIGH_SHELF) {
                    assertTrue(b.freqHz in 5_000.0..12_000.0, "$label HS out of 5..12 kHz: $b")
                    assertTrue(b.q in 0.40..0.76, "$label HS Q out of 0.40..0.75: $b")
                }
                if (b.type == FilterType.PEAK) {
                    assertTrue(b.q <= 6.01, "$label PEAK Q > 6.0: $b")
                }
            }
            // DeviceFit passes cleanly
            val pre = r.eq.preampDb
            assertEquals(emptyList(), DeviceFit.block(dev, Profile("audit", label, bands = bands, preampDb = pre, createdAt = 0, updatedAt = 0)).issues, "$label blocked by DeviceFit")
            // AEQ-14: 5-band JM12 eliminates the 2.083 dB @ 5.1 kHz local minimum (now <0.85 dB in 20-6 kHz, <1.2 dB in 20-10 kHz)
            if (dev == DeviceTarget.JCALLY_JM12) {
                assertTrue(rms6 < 0.30, "JM12 rms 20-6 kHz $rms6 dB >= 0.30 dB")
                assertTrue(max6 < 0.85, "JM12 max 20-6 kHz $max6 dB >= 0.85 dB (was 2.083 dB @ 5.1 kHz)")
                assertTrue(r.maxErrorDb < 1.2, "JM12 max 20-10 kHz error ${r.maxErrorDb} dB >= 1.2 dB")
            }
            // AEQ-15: DS3 capped to 10 bands
            if (dev == DeviceTarget.FOSI_DS3) {
                assertTrue(bands.size <= 10, "DS3 overfitted with ${bands.size} bands")
            }
        }
    }
}
