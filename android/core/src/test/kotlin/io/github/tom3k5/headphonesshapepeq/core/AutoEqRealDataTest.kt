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
}
