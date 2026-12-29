package io.github.tom3k5.headphonesshapepeq.core

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * OPRA A→B, catalog preamp headroom, and DeviceFit clipping.
 * AutoEq fixtures stay the GraphicEQ reference; this file does not reuse AutoEqRealDataTest thresholds.
 */
class OpraSimulationTest {
    private fun opra(): OpraCatalog.Catalog =
        OpraCatalog.parse(
            requireNotNull(javaClass.getResourceAsStream("/opra/catalog-slice.jsonl")) { "missing OPRA slice" }
                .bufferedReader().readText(),
        )

    private fun autoeq(name: String): String =
        requireNotNull(javaClass.getResourceAsStream("/autoeq/zsn-pro-x-to-ew300/$name")) { "missing AutoEq fixture $name" }
            .bufferedReader().readText()

    private fun original(prefix: String, csv: String, bassGainDb: Double): DoubleArray =
        AutoEqTargets.reconstructOriginalCurve(
            AutoEqTargets.parseTargetCsv(autoeq(csv)),
            bassGainDb,
            AutoEqTargets.parseGraphicEq(autoeq("$prefix-GraphicEQ.txt")),
            ApoText.parseImport(autoeq("$prefix-ParametricEQ.txt")),
            AutoEqTargets.TARGET_GRID,
            midrangeAlign = true,
        )

    private fun rmsAndMax(
        a: DoubleArray,
        b: DoubleArray,
        freqs: DoubleArray,
        loHz: Double,
        hiHz: Double,
        hiInclusive: Boolean,
    ): Pair<Double, Double> {
        var sq = 0.0
        var n = 0
        var max = 0.0
        for (i in freqs.indices) {
            val f = freqs[i]
            val inBand = if (hiInclusive) f in loHz..hiHz else f > loHz && f <= hiHz
            if (!inBand) continue
            val e = abs(a[i] - b[i])
            sq += e * e
            n++
            if (e > max) max = e
        }
        return sqrt(sq / n) to max
    }

    @Test fun `EQ_A minus EQ_B is not simulateHeadphone at 96 kHz Q`() {
        val catalog = opra()
        val a = assertNotNull(catalog.preset("kz:zsn_pro_x::autoeq_oratory1990"))
        val b = assertNotNull(catalog.preset("simgot_audio:ew300::autoeq_filk_silver"))
        val desiredOpra = assertNotNull(AutoEqTargets.peqSimulationDesiredDb(a.eq, b.eq, ShelfForm.Q))
        val src = original("kz-zsn-pro-x-oratory1990", "autoeq-in-ear.csv", 8.0)
        val tgt = original("simgot-ew300-silver-filk", "autoeq-in-ear.csv", 8.0)
        val grid = AutoEqTargets.TARGET_GRID
        val desiredAutoEq = DoubleArray(grid.size) { i ->
            (tgt[i] - AutoEqTargets.midrangeMeanDb(grid, tgt)) - (src[i] - AutoEqTargets.midrangeMeanDb(grid, src))
        }
        val freqs = grid.freqs
        val (rms20to10k, max20to10k) = rmsAndMax(desiredOpra, desiredAutoEq, freqs, 20.0, 10_000.0, hiInclusive = true)
        val (rmsAbove10k, maxAbove10k) = rmsAndMax(desiredOpra, desiredAutoEq, freqs, 10_000.0, 20_000.0, hiInclusive = false)
        assertEquals(0.436, rms20to10k, 0.01, "96 kHz Q 20 Hz-10 kHz RMS $rms20to10k")
        assertEquals(2.223, max20to10k, 0.02, "96 kHz Q 20 Hz-10 kHz max $max20to10k")
        assertEquals(2.884, rmsAbove10k, 0.02, "96 kHz Q >10 kHz RMS $rmsAbove10k")
        assertEquals(6.276, maxAbove10k, 0.05, "96 kHz Q >10 kHz max $maxAbove10k")
        assertTrue(rms20to10k > 0.40, "48 kHz plan RMS 0.39 must not be treated as the 96 kHz TARGET_GRID result")
        val withGain = AutoEqTargets.peqSimulationDesiredDb(
            a.eq.copy(preampDb = (a.eq.preampDb ?: 0.0)),
            b.eq.copy(preampDb = (b.eq.preampDb ?: 0.0)),
        )
        assertNotNull(withGain)
        for (i in desiredOpra.indices) assertEquals(desiredOpra[i], withGain[i], 1e-12)
        val fit = assertNotNull(AutoEqTargets.simulateFromPeq(a.eq, b.eq, DeviceTarget.MOONDROP_POSITION))
        val fitPre = assertNotNull(fit.eq.preampDb)
        assertTrue(fitPre != a.eq.preampDb && fitPre != b.eq.preampDb, "fit preamp must come from the fitted peak, not catalog gain_db")
        val headroom = -(fitPre + Preamp.maxResponseDb(fit.eq.bands, DeviceTarget.MOONDROP_POSITION.shelfForm))
        assertTrue(headroom >= -1e-6, "fitted OPRA A→B headroom $headroom dB")
    }

    @Test fun `EW300 catalog gain_db in SLOPE form leaves positive peak until headroom is applied`() {
        val ew = assertNotNull(opra().preset("simgot_audio:ew300::autoeq_filk_silver"))
        assertEquals(-3.7, ew.eq.preampDb)
        val slope = OpraCatalog.applyCatalogPreset(ew.eq, ShelfForm.SLOPE)
        assertEquals(3.860, slope.maxResponseDb, 0.01)
        assertEquals(-0.160, slope.catalogHeadroomDb, 0.01)
        assertTrue(slope.catalogHeadroomDb < 0.0)
        assertTrue(slope.appliedPreampDb + slope.maxResponseDb <= 1e-9)
        val q = OpraCatalog.applyCatalogPreset(ew.eq, ShelfForm.Q)
        assertEquals(3.751, q.maxResponseDb, 0.01)
        assertEquals(-0.051, q.catalogHeadroomDb, 0.01)
    }

    @Test fun `clipping the 8_5 Hz Ultrasone peak to 20 Hz changes the bass curve`() {
        val preset = assertNotNull(opra().preset("ultrasone:edition_15::oratory1990_harman_target"))
        val peak = preset.eq.bands.single { abs(it.freqHz - 8.5) < 1e-9 }
        assertEquals(10.0, peak.gainDb)
        assertEquals(0.5, peak.q)
        val grid = AutoEqTargets.TARGET_GRID
        val before = Dsp.responseDb(preset.eq.bands, ShelfForm.Q, grid)
        val moved = preset.eq.bands.map { if (it.id == peak.id) it.copy(freqHz = 20.0) else it }
        val after = Dsp.responseDb(moved, ShelfForm.Q, grid)
        assertEquals(3.711, before[0], 0.01)
        assertEquals(8.546, after[0], 0.01)
        assertEquals(4.834, after[0] - before[0], 0.02)
        val freqs = grid.freqs
        var sq = 0.0
        var n = 0
        var max = 0.0
        for (i in freqs.indices) {
            if (freqs[i] > 10_000.0) continue
            val e = abs(after[i] - before[i])
            sq += e * e
            n++
            if (e > max) max = e
        }
        assertEquals(2.103, sqrt(sq / n), 0.02)
        assertEquals(5.594, max, 0.03)
        val profile = Profile("u", "Ultrasone", bands = preset.eq.bands, preampDb = preset.eq.preampDb, createdAt = 0, updatedAt = 0)
        val sent = DeviceFit.forSend(DeviceTarget.MOONDROP_POSITION, profile)
        val sentBands = when (sent) {
            is DeviceFit.Out.Simplified -> sent.profile.bands
            is DeviceFit.Out.AsIs -> error("8.5 Hz peak must not send as-is on Position")
            is DeviceFit.Out.EnabledOnly -> error("unexpected EnabledOnly")
            is DeviceFit.Out.Refused -> error("Ultrasone send refused: ${sent.issues}")
        }
        assertTrue(sentBands.all { it.freqHz >= DeviceTarget.MOONDROP_POSITION.caps.freqMinHz - 1e-9 })
        val sentCurve = Dsp.responseDb(sentBands, ShelfForm.Q, grid)
        var sendSq = 0.0
        var sendN = 0
        for (i in freqs.indices) {
            if (freqs[i] > 10_000.0) continue
            val e = sentCurve[i] - before[i]
            sendSq += e * e
            sendN++
        }
        val sendRms = sqrt(sendSq / sendN)
        val sendDelta20 = sentCurve[0] - before[0]
        assertTrue(sendRms.isFinite() && sendDelta20.isFinite())
        assertTrue(sentBands.none { abs(it.freqHz - 8.5) < 1e-9 }, "DeviceFit must not keep 8.5 Hz on Position")
        // Isolated 8.5 -> 20 Hz is the bass-change measurement above. DeviceFit may refit other bands.
        assertTrue(preset.warnings.any { it.code == "PEAK_ABOVE_9KHZ" })
        assertTrue(preset.eq.bands.any { it.type == FilterType.PEAK && it.freqHz > 9_000.0 })
    }

    @Test fun `raw 10-band OPRA preset is simplified for Position and LP is refused without LOW_PASS`() {
        val zsn = assertNotNull(opra().preset("kz:zsn_pro_x::autoeq_oratory1990"))
        assertEquals(10, zsn.eq.bands.size)
        val profile = Profile("z", "ZSN", bands = zsn.eq.bands, preampDb = zsn.eq.preampDb, createdAt = 0, updatedAt = 0)
        val position = DeviceTarget.MOONDROP_POSITION
        assertEquals(8, position.caps.bands)
        when (val out = DeviceFit.forSend(position, profile)) {
            is DeviceFit.Out.Simplified -> assertTrue(out.profile.bands.size <= 8)
            is DeviceFit.Out.AsIs -> error("10-band catalog preset must not send as-is on 8-band Position")
            is DeviceFit.Out.EnabledOnly -> error("unexpected EnabledOnly")
            is DeviceFit.Out.Refused -> error("ZSN refused on Position: ${out.issues}")
        }
        val lp = assertNotNull(opra().preset("tin_hifi:p1::oratory1990_harman_target"))
        assertTrue(FilterType.LOW_PASS in lp.eq.bands.map { it.type })
        val ka15 = DeviceTarget.KA15
        if (FilterType.LOW_PASS !in ka15.caps.types) {
            val lpProfile = Profile("lp", "P1", bands = lp.eq.bands, preampDb = lp.eq.preampDb, createdAt = 0, updatedAt = 0)
            val blocked = DeviceFit.blockIssues(ka15, lpProfile)
            assertTrue(blocked.isNotEmpty(), "KA15 must not accept a raw LOW_PASS catalog preset")
        }
    }
}
