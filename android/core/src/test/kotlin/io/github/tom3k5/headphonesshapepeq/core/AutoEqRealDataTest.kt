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
        val csvFixture = when (baseline.csvFile) {
            "AutoEq in-ear.csv" -> "autoeq-in-ear.csv"
            "Harman over-ear 2018 without bass.csv" -> "harman-over-ear-2018-without-bass.csv"
            else -> error("unexpected baseline ${baseline.csvFile}")
        }
        return AutoEqTargets.reconstructOriginalCurve(
            AutoEqTargets.parseTargetCsv(res(csvFixture)),
            baseline.bassGainDb,
            AutoEqTargets.parseGraphicEq(res("$prefix-GraphicEQ.txt")),
            ApoText.parseImport(res("$prefix-ParametricEQ.txt")),
            AutoEqTargets.TARGET_GRID,
            midrangeAlign = true,
        )
    }

    private fun assertAcousticBoundsAndFit(label: String, dev: DeviceTarget, r: AutoEqTargets.RetargetResult) {
        val bands = r.eq.bands
        assertTrue(bands.size <= minOf(dev.caps.bands, AutoEqTargets.AUTOEQ_MAX_BANDS), "$label exceeded AutoEQ band cap: ${bands.size}")
        val hasHs = FilterType.HIGH_SHELF in dev.caps.types
        for (b in bands) {
            if (b.type == FilterType.PEAK) {
                if (hasHs) assertTrue(b.freqHz <= 9_000.0 + 1e-6, "$label had PEAK > 9 kHz with HS: $b")
                assertTrue(b.freqHz <= 10_000.0 + 1e-6, "$label had PEAK > 10 kHz: $b")
                assertTrue(b.q <= 6.01, "$label PEAK Q > 6.0: $b")
            }
            if (b.type == FilterType.LOW_SHELF) {
                assertTrue(b.freqHz in 40.0..300.0, "$label LS out of 40..300 Hz: $b")
                assertTrue(b.q in 0.40..0.76, "$label LS Q out of 0.40..0.75: $b")
            }
            if (b.type == FilterType.HIGH_SHELF) {
                assertTrue(b.freqHz in 5_000.0..12_000.0, "$label HS out of 5..12 kHz: $b")
                assertTrue(b.q in 0.40..0.76, "$label HS Q out of 0.40..0.75: $b")
            }
        }
        val pre = r.eq.preampDb
        if (dev == DeviceTarget.MOONDROP_POSITION) {
            val posPre = assertNotNull(pre, "$label missing Position preamp")
            assertEquals(Math.round(posPre * 2.0) / 2.0, posPre, 1e-9, "$label Position preamp off 0.5 dB grid: $posPre")
        }
        if (dev.hasPreamp && pre != null) {
            val headroom = -(pre + Preamp.maxResponseDb(bands, dev.shelfForm))
            assertTrue(headroom >= -1e-6, "$label headroom $headroom dB < 0 (clipping)")
        }
        assertEquals(
            emptyList(),
            DeviceFit.block(dev, Profile("audit", label, bands = bands, preampDb = pre, createdAt = 0, updatedAt = 0)).issues,
            "$label blocked by DeviceFit",
        )
    }

    private fun rmsInRange(a: DoubleArray, b: DoubleArray, freqs: DoubleArray, loHz: Double, hiHz: Double): Double {
        var sq = 0.0
        var n = 0
        for (i in freqs.indices) {
            if (freqs[i] in loHz..hiHz) {
                val e = a[i] - b[i]
                sq += e * e
                n++
            }
        }
        return kotlin.math.sqrt(sq / n)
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
        // Strict build-87 regression gate: build 87 regressed Position from 0.154 / 0.571 to 0.209 / 0.902.
        assertTrue(r.rmsErrorDb <= 0.154, "Position RMS 20-10 kHz regressed: ${r.rmsErrorDb} dB > 0.154 dB")
        assertTrue(r.maxErrorDb <= 0.571, "Position max 20-10 kHz regressed: ${r.maxErrorDb} dB > 0.571 dB")
        assertEquals(emptyList(), EqSimplify.opposingPeakPairs(bands), "Unexpected opposing PEAK pairs on Position: $bands")
        assertTrue(bands.none { abs(it.gainDb) < 0.05 }, "dead band in $bands")
        assertAcousticBoundsAndFit("Position ZSN->EW300", pos, r)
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

            assertAcousticBoundsAndFit(label, dev, r)
            when (dev) {
                DeviceTarget.MOONDROP_POSITION -> {
                    assertTrue(r.rmsErrorDb <= 0.154, "Position rms 20-10 kHz ${r.rmsErrorDb} dB > 0.154 dB")
                    assertTrue(r.maxErrorDb <= 0.571, "Position max 20-10 kHz ${r.maxErrorDb} dB > 0.571 dB")
                    assertEquals(emptyList(), EqSimplify.opposingPeakPairs(bands), "Position opposing PEAK pairs: $bands")
                }
                DeviceTarget.TRN, DeviceTarget.KA15 -> {
                    assertTrue(r.rmsErrorDb <= 0.118, "$label rms 20-10 kHz ${r.rmsErrorDb} dB > 0.118 dB")
                    assertTrue(r.maxErrorDb <= 0.417, "$label max 20-10 kHz ${r.maxErrorDb} dB > 0.417 dB")
                    assertEquals(emptyList(), EqSimplify.opposingPeakPairs(bands), "$label opposing PEAK pairs: $bands")
                }
                DeviceTarget.FOSI_DS3 -> {
                    assertTrue(bands.size <= 10, "DS3 overfitted with ${bands.size} bands")
                    assertTrue(r.rmsErrorDb <= 0.129, "DS3 rms 20-10 kHz ${r.rmsErrorDb} dB > 0.129 dB")
                    assertTrue(r.maxErrorDb <= 0.483, "DS3 max 20-10 kHz ${r.maxErrorDb} dB > 0.483 dB")
                    assertEquals(emptyList(), EqSimplify.opposingPeakPairs(bands), "DS3 opposing PEAK pairs: $bands")
                }
                DeviceTarget.JCALLY_JM12 -> {
                    assertTrue(rms6 < 0.30, "JM12 rms 20-6 kHz $rms6 dB >= 0.30 dB")
                    assertTrue(max6 < 0.85, "JM12 max 20-6 kHz $max6 dB >= 0.85 dB (was 2.083 dB @ 5.1 kHz)")
                    assertTrue(r.maxErrorDb <= 1.061, "JM12 max 20-10 kHz error ${r.maxErrorDb} dB > 1.061 dB")
                }
                else -> Unit
            }
        }
    }

    @Test fun `Sennheiser HD 600 retarget to Harman OE 2018 on MOONDROP Position guards 20-6 kHz and avoids opposing PEAK pairs`() {
        val grid = AutoEqTargets.TARGET_GRID
        val hd600Entry = AutoEqCatalog.Entry("Sennheiser HD 600", "oratory1990", null, "over-ear", "oratory1990/over-ear/Sennheiser HD 600")
        val orig = original(hd600Entry, "sennheiser-hd-600-oratory1990")
        val peq = ApoText.parseImport(res("sennheiser-hd-600-oratory1990-ParametricEQ.txt"))
        val harmanOe = AutoEqTargets.evaluateTargetOnGrid(AutoEqTargets.parseTargetCsv(res("harman-over-ear-2018.csv")), bassGainDb = 0.0, grid = grid)

        val pos = DeviceTarget.MOONDROP_POSITION
        val r = assertNotNull(AutoEqTargets.retargetFromOriginal(orig, harmanOe, peq.bands, pos))
        val bands = r.eq.bands
        val resp = Dsp.responseDb(bands, pos.shelfForm, grid)
        val rawDesired = DoubleArray(grid.size) { i ->
            (harmanOe[i] - AutoEqTargets.midrangeMeanDb(grid, harmanOe)) - (orig[i] - AutoEqTargets.midrangeMeanDb(grid, orig))
        }
        val rms6Raw = rmsInRange(resp, rawDesired, grid.freqs, 20.0, 6_000.0)
        val equalized = DoubleArray(grid.size) { i -> orig[i] + resp[i] }
        val rms6Acous = rmsInRange(
            AutoEqTargets.alignToMidrangeZero(grid, equalized),
            AutoEqTargets.alignToMidrangeZero(grid, harmanOe),
            grid.freqs,
            20.0,
            6_000.0,
        )
        println("HD 600 -> Harman OE Position: rms6Raw=$rms6Raw rms6Acous=$rms6Acous rms10=${r.rmsErrorDb} max10=${r.maxErrorDb} bands=$bands")

        assertAcousticBoundsAndFit("HD600->HarmanOE Position", pos, r)
        // Legal fit after the midband relocation. The dc221f0 0.098 dB result used a shelf above 12 kHz and a canceling pair.
        assertTrue(rms6Raw <= 0.150, "HD 600 Position raw RMS 20-6 kHz $rms6Raw dB > 0.150 dB")
        assertTrue(rms6Acous <= 0.150, "HD 600 Position acoustic RMS 20-6 kHz $rms6Acous dB > 0.150 dB")
        assertTrue(r.rmsErrorDb <= 0.19, "HD 600 Position RMS 20-10 kHz ${r.rmsErrorDb} dB > 0.19 dB")
        assertTrue(r.maxErrorDb <= 0.70, "HD 600 Position max 20-10 kHz ${r.maxErrorDb} dB > 0.70 dB")
        assertEquals(emptyList(), EqSimplify.opposingPeakPairs(bands), "HD 600 Position opposing PEAK pairs (build 87 had 5349/7231): $bands")
    }

    @Test fun `Harman IE 2019 retarget on MOONDROP Position and 5-band JM12 eliminates wide opposing PEAK pairs`() {
        val grid = AutoEqTargets.TARGET_GRID
        val basePts = AutoEqTargets.parseTargetCsv(res("autoeq-in-ear.csv"))
        val harmanIe = AutoEqTargets.evaluateTargetOnGrid(AutoEqTargets.parseTargetCsv(res("harman-in-ear-2019.csv")), bassGainDb = 0.0, grid = grid)
        val filkGeq = AutoEqTargets.parseGraphicEq(res("simgot-ew300-silver-filk-GraphicEQ.txt"))
        val filkPeq = ApoText.parseImport(res("simgot-ew300-silver-filk-ParametricEQ.txt"))
        val zsnGeq = AutoEqTargets.parseGraphicEq(res("kz-zsn-pro-x-oratory1990-GraphicEQ.txt"))
        val zsnPeq = ApoText.parseImport(res("kz-zsn-pro-x-oratory1990-ParametricEQ.txt"))

        // Both midrangeAlign=true (with PEQ) and midrangeAlign=false (without PEQ, which triggered 1499/1863 and 6110/8995 on build 87).
        val filkVariants = listOf(
            "Filk->HarmanIE Pos (aligned)" to AutoEqTargets.reconstructOriginalCurve(basePts, 8.0, filkGeq, filkPeq, grid, midrangeAlign = true),
            "Filk->HarmanIE Pos (unaligned)" to AutoEqTargets.reconstructOriginalCurve(basePts, 8.0, filkGeq, null, grid, midrangeAlign = false),
        )
        for ((label, filkOrig) in filkVariants) {
            val r = assertNotNull(AutoEqTargets.retargetFromOriginal(filkOrig, harmanIe, filkPeq.bands, DeviceTarget.MOONDROP_POSITION))
            assertAcousticBoundsAndFit(label, DeviceTarget.MOONDROP_POSITION, r)
            assertEquals(emptyList(), EqSimplify.opposingPeakPairs(r.eq.bands), "$label opposing PEAK pairs: ${r.eq.bands}")
            val resp = Dsp.responseDb(r.eq.bands, DeviceTarget.MOONDROP_POSITION.shelfForm, grid)
            val rawDes = DoubleArray(grid.size) { i ->
                (harmanIe[i] - AutoEqTargets.midrangeMeanDb(grid, harmanIe)) - (filkOrig[i] - AutoEqTargets.midrangeMeanDb(grid, filkOrig))
            }
            val rms6 = rmsInRange(resp, rawDes, grid.freqs, 20.0, 6_000.0)
            assertTrue(rms6 <= 0.12, "$label RMS 20-6 kHz $rms6 dB > 0.12 dB")
            assertTrue(r.rmsErrorDb <= 0.14, "$label RMS 20-10 kHz ${r.rmsErrorDb} dB > 0.14 dB")
        }

        // 5-band JM12 on Filk -> Harman IE 2019 (build 87 had 1417/-3.8 + 1437/+3.5 M-pair and max 1.272 dB).
        val filkOrig = AutoEqTargets.reconstructOriginalCurve(basePts, 8.0, filkGeq, filkPeq, grid, midrangeAlign = true)
        val rJmFilk = assertNotNull(AutoEqTargets.retargetFromOriginal(filkOrig, harmanIe, filkPeq.bands, DeviceTarget.JCALLY_JM12))
        assertAcousticBoundsAndFit("Filk->HarmanIE JM12", DeviceTarget.JCALLY_JM12, rJmFilk)
        assertEquals(emptyList(), EqSimplify.opposingPeakPairs(rJmFilk.eq.bands), "Filk->HarmanIE JM12 M-pair: ${rJmFilk.eq.bands}")
        assertTrue(rJmFilk.rmsErrorDb <= 0.26, "Filk->HarmanIE JM12 RMS 20-10 kHz ${rJmFilk.rmsErrorDb} dB > 0.26 dB")
        assertTrue(rJmFilk.maxErrorDb <= 1.18, "Filk->HarmanIE JM12 max 20-10 kHz ${rJmFilk.maxErrorDb} dB > 1.18 dB")

        // 5-band JM12 on ZSN -> Harman IE 2019 (AEQ-19 remains partially open on tight 5-band DACs; guard caps & reduced gain swing).
        val zsnOrig = AutoEqTargets.reconstructOriginalCurve(basePts, 8.0, zsnGeq, zsnPeq, grid, midrangeAlign = true)
        val rJmZsn = assertNotNull(AutoEqTargets.retargetFromOriginal(zsnOrig, harmanIe, zsnPeq.bands, DeviceTarget.JCALLY_JM12))
        assertAcousticBoundsAndFit("ZSN->HarmanIE JM12", DeviceTarget.JCALLY_JM12, rJmZsn)
        val maxPeakGain = rJmZsn.eq.bands.filter { it.type == FilterType.PEAK }.maxOf { abs(it.gainDb) }
        assertTrue(maxPeakGain <= 11.2, "ZSN->HarmanIE JM12 max PEAK gain $maxPeakGain dB > 11.2 dB (was 11.9 dB on build 87)")
    }

    @Test fun `retargetFromOriginal is invariant to a midrange shift or a constant target offset`() {
        val grid = AutoEqTargets.TARGET_GRID
        val basePts = AutoEqTargets.parseTargetCsv(res("autoeq-in-ear.csv"))
        val filkOrig = AutoEqTargets.reconstructOriginalCurve(
            basePts, 8.0,
            AutoEqTargets.parseGraphicEq(res("simgot-ew300-silver-filk-GraphicEQ.txt")),
            ApoText.parseImport(res("simgot-ew300-silver-filk-ParametricEQ.txt")),
            grid,
            midrangeAlign = true,
        )
        val filkPeq = ApoText.parseImport(res("simgot-ew300-silver-filk-ParametricEQ.txt")).bands
        val autoIe = AutoEqTargets.evaluateTargetOnGrid(basePts, bassGainDb = 8.0, grid = grid)
        val harmanIe = AutoEqTargets.evaluateTargetOnGrid(AutoEqTargets.parseTargetCsv(res("harman-in-ear-2019.csv")), bassGainDb = 0.0, grid = grid)
        val hdOrig = original(AutoEqCatalog.Entry("Sennheiser HD 600", "oratory1990", null, "over-ear", "oratory1990/over-ear/Sennheiser HD 600"), "sennheiser-hd-600-oratory1990")
        val hdPeq = ApoText.parseImport(res("sennheiser-hd-600-oratory1990-ParametricEQ.txt")).bands
        val harmanOe = AutoEqTargets.evaluateTargetOnGrid(AutoEqTargets.parseTargetCsv(res("harman-over-ear-2018.csv")), bassGainDb = 0.0, grid = grid)

        val cases = listOf(
            Triple("Filk->AutoEq IE Position", DeviceTarget.MOONDROP_POSITION, filkOrig to autoIe),
            Triple("Filk->Harman IE Position", DeviceTarget.MOONDROP_POSITION, filkOrig to harmanIe),
            Triple("Filk->Harman IE JM12", DeviceTarget.JCALLY_JM12, filkOrig to harmanIe),
            Triple("HD600->Harman OE Position", DeviceTarget.MOONDROP_POSITION, hdOrig to harmanOe),
        )
        for ((label, dev, curves) in cases) {
            val (orig, target) = curves
            val seed = if (label.startsWith("HD600")) hdPeq else filkPeq
            val gridFit = assertNotNull(AutoEqTargets.retargetFromOriginal(orig, target, seed, dev), "$label grid")
            val alignedTarget = AutoEqTargets.alignToMidrangeZero(grid, target)
            val shifted = DoubleArray(target.size) { i -> target[i] + 5.0 }
            val alignedFit = assertNotNull(AutoEqTargets.retargetFromOriginal(orig, alignedTarget, seed, dev), "$label aligned")
            val shiftedFit = assertNotNull(AutoEqTargets.retargetFromOriginal(orig, shifted, seed, dev), "$label +5 dB")
            assertEquals(gridFit.eq.bands, alignedFit.eq.bands, "$label bands differ for a pre-aligned target")
            assertEquals(gridFit.eq.bands, shiftedFit.eq.bands, "$label bands differ for target +5 dB")
            assertEquals(gridFit.rmsErrorDb, alignedFit.rmsErrorDb, 1e-12, "$label raw RMS differs for a pre-aligned target")
            assertEquals(gridFit.rmsErrorDb, shiftedFit.rmsErrorDb, 1e-12, "$label raw RMS differs for target +5 dB")
        }
    }
}
