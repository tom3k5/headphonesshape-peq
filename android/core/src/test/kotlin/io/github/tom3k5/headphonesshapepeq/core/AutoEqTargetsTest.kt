package io.github.tom3k5.headphonesshapepeq.core

import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlayProfiles
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AutoEqTargetsTest {
    private val kzZsnProX = """
        Preamp: -4.0 dB
        Filter 1: ON LSC Fc 105 Hz Gain 0.5 dB Q 0.70
        Filter 2: ON PK Fc 159 Hz Gain -3.5 dB Q 0.70
        Filter 3: ON PK Fc 828 Hz Gain 4.2 dB Q 0.92
        Filter 4: ON PK Fc 2251 Hz Gain -2.9 dB Q 1.09
        Filter 5: ON PK Fc 3425 Hz Gain 5.0 dB Q 3.70
        Filter 6: ON PK Fc 4059 Hz Gain 1.7 dB Q 6.00
        Filter 7: ON PK Fc 5036 Hz Gain -4.1 dB Q 5.22
        Filter 8: ON PK Fc 6582 Hz Gain 3.3 dB Q 5.82
        Filter 9: ON PK Fc 9134 Hz Gain 3.4 dB Q 3.15
        Filter 10: ON HSC Fc 10000 Hz Gain -5.2 dB Q 0.70
    """.trimIndent()

    @Test fun `compatibleTargets and baselineFor map in-ear 711 vs 5128 vs over-ear accurately`() {
        val kzEntry = AutoEqCatalog.Entry("KZ ZSN Pro X", "crinacle", "711", "in-ear", "crinacle/711%20in-ear/KZ%20ZSN%20Pro%20X")
        val kzBase = AutoEqTargets.baselineFor(kzEntry)
        assertEquals("AutoEq in-ear.csv", kzBase.csvFile)
        assertEquals(8.0, kzBase.bassGainDb)
        val kzTargets = AutoEqTargets.compatibleTargets(kzEntry)
        assertTrue(AutoEqTargets.HARMAN_IE_2019 in kzTargets)
        assertTrue(AutoEqTargets.ORATORY_IE in kzTargets)
        assertTrue(AutoEqTargets.FLAT in kzTargets)

        val aria5128 = AutoEqCatalog.Entry("Moondrop Aria", "crinacle", "Bruel & Kjaer 4620", "in-ear", "crinacle/Bruel%20&%20Kjaer%204620%20in-ear/Moondrop%20Aria")
        assertEquals("JM-1 with Harman treble filter.csv", AutoEqTargets.baselineFor(aria5128).csvFile)
        assertEquals(6.5, AutoEqTargets.baselineFor(aria5128).bassGainDb)

        val hd600 = AutoEqCatalog.Entry("Sennheiser HD 600", "oratory1990", null, "over-ear", "oratory1990/over-ear/Sennheiser%20HD%20600")
        assertEquals("Harman over-ear 2018 without bass.csv", AutoEqTargets.baselineFor(hd600).csvFile)
        assertEquals(6.0, AutoEqTargets.baselineFor(hd600).bassGainDb)
        assertTrue(AutoEqTargets.ORATORY_OE in AutoEqTargets.compatibleTargets(hd600))
    }

    @Test fun `availableTargets lists only rig-compatible curves until other rigs are requested`() {
        assertEquals(AutoEqTargets.ALL_TARGETS, AutoEqTargets.availableTargets(null))

        val aria5128 = AutoEqCatalog.Entry("Moondrop Aria", "crinacle", "Bruel & Kjaer 4620", "in-ear", "crinacle/Bruel%20&%20Kjaer%204620%20in-ear/Moondrop%20Aria")
        val ariaTargets = AutoEqTargets.availableTargets(aria5128)
        assertEquals(AutoEqTargets.compatibleTargets(aria5128), ariaTargets)
        assertFalse(AutoEqTargets.HARMAN_IE_2019 in ariaTargets)
        assertTrue(AutoEqTargets.JM1_HARMAN in ariaTargets)
        val ariaAll = AutoEqTargets.availableTargets(aria5128, includeOtherRigs = true)
        assertEquals(AutoEqTargets.ALL_TARGETS.toSet(), ariaAll.toSet())
        assertTrue(ariaAll.indexOf(AutoEqTargets.JM1_HARMAN_NB) < ariaAll.indexOf(AutoEqTargets.HARMAN_IE_2019))

        val hd600 = AutoEqCatalog.Entry("Sennheiser HD 600", "oratory1990", null, "over-ear", "oratory1990/over-ear/Sennheiser%20HD%20600")
        val hd600Targets = AutoEqTargets.availableTargets(hd600)
        assertEquals(AutoEqTargets.compatibleTargets(hd600), hd600Targets)
        assertFalse(AutoEqTargets.HARMAN_IE_2019 in hd600Targets)
        assertTrue(AutoEqTargets.ORATORY_OE in hd600Targets)
        val hd600All = AutoEqTargets.availableTargets(hd600, includeOtherRigs = true)
        assertEquals(AutoEqTargets.ALL_TARGETS.toSet(), hd600All.toSet())
        assertTrue(hd600All.indexOf(AutoEqTargets.ORATORY_OE) < hd600All.indexOf(AutoEqTargets.HARMAN_IE_2019))
    }

    @Test fun `retarget fits KZ ZSN Pro X onto 8 bands of MOONDROP Position with low RMS error and non-positive preamp`() {
        val eq0 = ApoText.parseImport(kzZsnProX)
        assertEquals(10, eq0.bands.size)

        val grid = Dsp.FreqGrid(Dsp.logFreqs(128, Dsp.FMIN, Dsp.FMAX))
        val baseCsv = """
            frequency,raw
            20,-1.60
            100,-1.60
            1000,0.00
            3000,7.80
            10000,3.00
            20000,0.00
        """.trimIndent()
        val harmanCsv = """
            frequency,raw
            20,7.60
            100,2.80
            1000,0.00
            3000,9.30
            10000,3.50
            20000,0.00
        """.trimIndent()

        val baseCurve = AutoEqTargets.evaluateTargetOnGrid(AutoEqTargets.parseTargetCsv(baseCsv), bassGainDb = 8.0, grid = grid)
        val harmanCurve = AutoEqTargets.evaluateTargetOnGrid(AutoEqTargets.parseTargetCsv(harmanCsv), bassGainDb = 0.0, grid = grid)

        val caps = DeviceTarget.MOONDROP_POSITION.caps
        val result = assertNotNull(AutoEqTargets.retarget(eq0, baseCurve, harmanCurve, caps))
        assertEquals(8, result.eq.bands.size)
        assertTrue(result.rmsErrorDb < 0.75, "Unexpectedly high RMS error: ${result.rmsErrorDb}")
        val pre = assertNotNull(result.eq.preampDb)
        assertTrue(pre <= 0.0)

        // Switching to a higher 3 kHz target should match the midrange-aligned 3 kHz shift closely.
        val eq0Db = Dsp.responseDb(eq0.bands, ShelfForm.Q, grid)
        val newDb = Dsp.responseDb(result.eq.bands, caps.shelfForm, grid)
        val idx3k = grid.freqs.indices.minBy { abs(grid.freqs[it] - 3000.0) }
        val eq0Rel3k = eq0Db[idx3k] - AutoEqTargets.midrangeMeanDb(grid, eq0Db)
        val newRel3k = newDb[idx3k] - AutoEqTargets.midrangeMeanDb(grid, newDb)
        val expectedShift3k = (harmanCurve[idx3k] - AutoEqTargets.midrangeMeanDb(grid, harmanCurve)) -
            (baseCurve[idx3k] - AutoEqTargets.midrangeMeanDb(grid, baseCurve))
        assertTrue(abs((newRel3k - eq0Rel3k) - expectedShift3k) < 0.35, "Expected 3 kHz shift ~$expectedShift3k dB, got ${newRel3k - eq0Rel3k}")
        assertTrue((newDb.max() + pre) <= 0.1, "Preamp $pre does not cover peak ${newDb.max()}")
    }

    @Test fun `parseGraphicEq and reconstructOriginalCurve satisfy Original plus EQ approximates Target`() {
        val kzEntry = AutoEqCatalog.Entry("KZ ZSN Pro X", "crinacle", "711", "in-ear", "crinacle/711%20in-ear/KZ%20ZSN%20Pro%20X")
        assertEquals(
            "${AutoEqCatalog.BASE_RESULTS_URL}crinacle/711%20in-ear/KZ%20ZSN%20Pro%20X/KZ%20ZSN%20Pro%20X%20GraphicEQ.txt",
            kzEntry.graphicEqUrl,
        )

        val eq0 = ApoText.parseImport(kzZsnProX)
        val grid = Dsp.DISPLAY_GRID
        val basePoints = listOf(20.0 to -1.60, 100.0 to -1.60, 1000.0 to 1.20, 3000.0 to 9.00, 10000.0 to 4.20, 20000.0 to 1.20)
        val alignedTarget = AutoEqTargets.evaluateCurveAt1kAligned(basePoints, bassGainDb = 0.0, grid = grid)
        val idx1k = grid.freqs.indices.minBy { abs(grid.freqs[it] - 1000.0) }
        assertTrue(abs(alignedTarget[idx1k]) < 0.05)

        // Build synthetic GraphicEQ.txt matching eq0 shifted down by max boost (exactly as AutoEq writes GraphicEQ.txt)
        val peqDb = Dsp.responseDb(eq0.bands, ShelfForm.Q, grid)
        val shift = (peqDb.max() + 0.2)
        val geqText = "GraphicEQ: " + grid.freqs.indices.step(2).joinToString("; ") { i ->
            "${grid.freqs[i].toInt()} ${"%.2f".format(java.util.Locale.ROOT, peqDb[i] - shift)}"
        }
        val parsedGeq = AutoEqTargets.parseGraphicEq(geqText)
        assertTrue(parsedGeq.size >= 100)

        val original = AutoEqTargets.reconstructOriginalCurve(basePoints, 0.0, parsedGeq, eq0, grid)
        assertEquals(grid.size, original.size)
        for (i in 0 until grid.size) {
            val equalized = original[i] + peqDb[i]
            assertTrue(abs(equalized - alignedTarget[i]) < 0.15, "Mismatch at ${grid.freqs[i]} Hz: $equalized vs ${alignedTarget[i]}")
        }
    }

    @Test fun `simulateHeadphone matches target headphone delta and scaleBands scales proportionally`() {
        val grid = AutoEqTargets.TARGET_GRID
        val caps = DeviceTarget.MOONDROP_POSITION.caps
        // Source headphone flat (0 dB); target headphone has +4 dB bass bump around 80 Hz and -3 dB dip around 4 kHz
        val src = DoubleArray(grid.size) { 0.0 }
        val tgt = DoubleArray(grid.size) { i ->
            val f = grid.freqs[i]
            val bassDist = kotlin.math.ln(f / 80.0) / 0.8
            val dipDist = kotlin.math.ln(f / 4000.0) / 0.4
            val bass = 4.0 * kotlin.math.exp(-(bassDist * bassDist))
            val dip = -3.0 * kotlin.math.exp(-(dipDist * dipDist))
            bass + dip
        }
        val res = assertNotNull(AutoEqTargets.simulateHeadphone(src, tgt, caps, scale = 1.0))
        assertTrue(res.eq.bands.size in 2..caps.bands, "Expected 2..${caps.bands} active bands (dead bands pruned), got ${res.eq.bands.size}")
        assertTrue(res.eq.bands.none { abs(it.gainDb) < 0.25 }, "Expected dead bands to be pruned: ${res.eq.bands}")
        val simDb = Dsp.responseDb(res.eq.bands, caps.shelfForm, grid)
        val idx80 = grid.freqs.indices.minBy { abs(grid.freqs[it] - 80.0) }
        val idx4k = grid.freqs.indices.minBy { abs(grid.freqs[it] - 4000.0) }
        assertTrue(simDb[idx80] > 2.5, "Expected bass boost near 80 Hz, got ${simDb[idx80]}")
        assertTrue(simDb[idx4k] < -1.5, "Expected dip near 4 kHz, got ${simDb[idx4k]}")

        val half = AutoEqTargets.scaleBands(res.eq.bands, 0.5, caps)
        for (i in res.eq.bands.indices) {
            assertEquals(Math.round(res.eq.bands[i].gainDb * 5.0) / 10.0, half[i].gainDb, 0.06)
        }
    }

    @Test fun `simulateHeadphone aligns curves by midrange mean so Original plus EQ matches Target without 1kHz offset bias`() {
        val grid = AutoEqTargets.TARGET_GRID
        // Replicate KZ ZSN Pro X (-1.4 dB midrange mean, -3.2 dB dip at 1 kHz) -> EW300 Silver (-0.2 dB midrange, -0.5 dB @ 1 kHz)
        val src = DoubleArray(grid.size) { i ->
            val f = grid.freqs[i]
            val dip1k = -2.2 * kotlin.math.exp(-((kotlin.math.ln(f / 1000.0) / 0.35).let { it * it }))
            -1.1 + dip1k
        }
        val tgt = DoubleArray(grid.size) { i ->
            val f = grid.freqs[i]
            val tilt = 1.5 * kotlin.math.exp(-((kotlin.math.ln(f / 3000.0) / 0.6).let { it * it }))
            -0.3 + tilt
        }
        val res = assertNotNull(AutoEqTargets.simulateHeadphone(src, tgt, DeviceTarget.MOONDROP_POSITION, scale = 1.0))
        val eqDb = Dsp.responseDb(res.eq.bands, DeviceTarget.MOONDROP_POSITION.shelfForm, grid)
        val srcAligned = AutoEqTargets.alignToMidrangeZero(grid, src)
        val tgtAligned = AutoEqTargets.alignToMidrangeZero(grid, tgt)
        val equalized = DoubleArray(grid.size) { i -> srcAligned[i] + eqDb[i] }
        val midMeanErr = AutoEqTargets.midrangeMeanDb(grid, DoubleArray(grid.size) { i -> equalized[i] - tgtAligned[i] })
        assertTrue(abs(midMeanErr) < 0.35, "Expected midrange-aligned Original + EQ to match Target, got offset $midMeanErr dB")
        val idx100 = grid.freqs.indices.minBy { abs(grid.freqs[it] - 100.0) }
        assertTrue(abs(equalized[idx100] - tgtAligned[idx100]) < 0.6, "Expected 100 Hz alignment within 0.6 dB, got ${equalized[idx100]} vs ${tgtAligned[idx100]}")
    }

    @Test fun `evaluateCurveMidrangeAligned zeros mean over 300-2000 Hz and preserves Original plus EQ match`() {
        val grid = Dsp.DISPLAY_GRID
        val basePoints = listOf(20.0 to 2.0, 200.0 to 1.0, 1000.0 to 0.0, 3000.0 to 9.0, 10000.0 to 4.0)
        val aligned = AutoEqTargets.evaluateCurveMidrangeAligned(basePoints, bassGainDb = 4.0, grid = grid)
        val mean = AutoEqTargets.midrangeMeanDb(grid, aligned)
        assertTrue(abs(mean) < 1e-6, "Expected 300-2000 Hz mean near 0 dB, got $mean")

        val eq0 = ApoText.parseImport(kzZsnProX)
        val peqDb = Dsp.responseDb(eq0.bands, ShelfForm.Q, grid)
        val geqText = "GraphicEQ: " + grid.freqs.indices.step(2).joinToString("; ") { i ->
            "${grid.freqs[i].toInt()} ${"%.2f".format(java.util.Locale.ROOT, peqDb[i] - 8.0)}"
        }
        val original = AutoEqTargets.reconstructOriginalCurve(basePoints, 4.0, AutoEqTargets.parseGraphicEq(geqText), eq0, grid, midrangeAlign = true)
        for (i in 0 until grid.size) {
            assertTrue(abs((original[i] + peqDb[i]) - aligned[i]) < 0.15)
        }
    }

    @Test fun `retarget to FLAT across all writable DeviceTargets produces sendable EQ`() {
        val eq0 = ApoText.parseImport(kzZsnProX)
        val highShelfEq = ApoText.parseImport("""
            Preamp: -6.5 dB
            Filter 1: ON LSC Fc 105 Hz Gain 5.5 dB Q 0.70
            Filter 2: ON PK Fc 220 Hz Gain -2.4 dB Q 1.10
            Filter 3: ON PK Fc 1800 Hz Gain 4.0 dB Q 1.80
            Filter 4: ON PK Fc 3200 Hz Gain -4.5 dB Q 2.50
            Filter 5: ON HSC Fc 8000 Hz Gain 6.0 dB Q 0.70
        """.trimIndent())
        val grid = AutoEqTargets.TARGET_GRID
        val baseCsv = """
            frequency,raw
            20,-1.60
            100,-1.60
            1000,0.00
            3000,7.80
            10000,3.00
            20000,0.00
        """.trimIndent()
        val zeroCsv = "frequency,raw\n20,0.0\n20000,0.0\n"
        val baseCurve = AutoEqTargets.evaluateTargetOnGrid(AutoEqTargets.parseTargetCsv(baseCsv), bassGainDb = 8.0, grid = grid)
        val flatCurve = AutoEqTargets.evaluateTargetOnGrid(AutoEqTargets.parseTargetCsv(zeroCsv), bassGainDb = 0.0, grid = grid)

        val targets = listOf(
            "MICRO" to DeviceTarget.MICRO,
            "MAX" to DeviceTarget.MAX,
            "TRN" to DeviceTarget.TRN,
            "KA15" to DeviceTarget.KA15,
            "K13" to DeviceTarget.K13,
            "MELODY" to DeviceTarget.MELODY,
            "TINY_A" to DeviceTarget.TINY_A,
            "RETRO_NANO" to DeviceTarget.RETRO_NANO,
            "FIIO_JIEZI" to DeviceTarget.FIIO_JIEZI,
            "DAWN_PRO_2" to DeviceTarget.DAWN_PRO_2,
            "MOONDROP_POSITION" to DeviceTarget.MOONDROP_POSITION,
            "ALLEGRO_MINI" to DeviceTarget.ALLEGRO_MINI,
            "JCALLY_JM12" to DeviceTarget.JCALLY_JM12,
            "KIWI_EARS_AD1" to DeviceTarget.KIWI_EARS_AD1,
            "MOONDROP_CHU_II_DSP" to DeviceTarget.MOONDROP_CHU_II_DSP,
            "SPACE_2" to DeviceTarget.SPACE_2,
            "EPZ_TP65" to DeviceTarget.EPZ_TP65,
            "AFUL_EMBER_01" to DeviceTarget.AFUL_EMBER_01,
            "ECHO_A_WRITABLE" to DeviceTarget.forEcho(WalkPlayProfiles.echoA.copy(hardwareVerified = true)),
            "MOONDROP_DUSK" to DeviceTarget.MOONDROP_DUSK,
            "FOSI_DS3" to DeviceTarget.FOSI_DS3,
            "NICEHCK_OCTAVE" to DeviceTarget.NICEHCK_OCTAVE,
            "HI_MAX" to DeviceTarget.HI_MAX,
            "TRUTHEAR_KEYX" to DeviceTarget.TRUTHEAR_KEYX,
            "LETSHUOER_LC01" to DeviceTarget.LETSHUOER_LC01,
        )
        val failures = mutableListOf<String>()
        for ((name, t) in targets) {
            if (t.readOnly) continue
            for ((caseName, eqIn) in listOf("kzZsnProX" to eq0, "highShelf" to highShelfEq)) {
                val res = AutoEqTargets.retarget(eqIn, baseCurve, flatCurve, t)
                if (res == null) {
                    failures += "$name ($caseName): retarget returned null"
                    continue
                }
                val profile = Profile("test", "Flat", bands = res.eq.bands, preampDb = res.eq.preampDb, createdAt = 0, updatedAt = 0)
                val issues = DeviceFit.block(t, profile).issues
                if (issues.isNotEmpty()) {
                    failures += "$name ($caseName): ${issues.joinToString("; ")}"
                }
            }
            val sim = AutoEqTargets.simulateHeadphone(baseCurve, flatCurve, t)
            if (sim == null) {
                failures += "$name (simulate): simulateHeadphone returned null"
            } else {
                val profile = Profile("sim", "Sim", bands = sim.eq.bands, preampDb = sim.eq.preampDb, createdAt = 0, updatedAt = 0)
                val issues = DeviceFit.block(t, profile).issues
                if (issues.isNotEmpty()) {
                    failures += "$name (simulate): ${issues.joinToString("; ")}"
                }
            }
        }
        assertTrue(failures.isEmpty(), "Failures:\n${failures.joinToString("\n")}")
    }

    @Test fun `MOONDROP Position floors preamp to 0_5 dB step and dense grid prevents narrow peak clipping`() {
        val pos = DeviceTarget.MOONDROP_POSITION
        assertEquals(0.5, pos.preampStep)

        val grid = AutoEqTargets.TARGET_GRID
        // Pick a frequency midway between two 128-point TARGET_GRID samples with a narrow Q=8 peak (+6 dB),
        // matching the EW300 / ZSN narrow-peak scenario flagged in F-077 and F-078.
        val fMid = kotlin.math.sqrt(grid.freqs[85] * grid.freqs[86])
        val eqNarrow = ImportedEq(
            listOf(
                Band("b1", FilterType.LOW_SHELF, 105.0, 2.0, 0.7),
                Band("b2", FilterType.PEAK, fMid, 6.0, 8.0),
                Band("b3", FilterType.PEAK, 5055.0, -5.5, 3.0),
            ),
            preampDb = -6.0,
        )
        val flat = DoubleArray(grid.size) { 0.0 }
        val res = assertNotNull(AutoEqTargets.retarget(eqNarrow, flat, flat, pos))
        val pre = assertNotNull(res.eq.preampDb)
        // Must sit strictly on a 0.5 dB step so firmware 0.5 never rounds UP toward 0 dB.
        assertEquals(Math.round(pre * 2.0) / 2.0, pre, 1e-9, "Expected 0.5 dB preamp step on Position, got $pre")
        val denseMax = Preamp.maxResponseDb(res.eq.bands, pos.shelfForm)
        assertTrue(pre + denseMax <= 1e-6, "Preamp $pre must cover dense max boost $denseMax on Position")
    }

    @Test fun `simulateHeadphone with sharp 5 kHz peak on Position avoids local minimum and dead bands`() {
        val grid = AutoEqTargets.TARGET_GRID
        // Model the real-world ZSN Pro X (excess energy around 5 kHz & 3.5 kHz, scooped 1 kHz) -> EW300 Silver shape.
        val src = DoubleArray(grid.size) { i ->
            val f = grid.freqs[i]
            val gauss = { fc: Double, w: Double, a: Double ->
                a * kotlin.math.exp(-((kotlin.math.ln(f / fc) / w).let { it * it }))
            }
            6.2 * (1.0 / (1.0 + Math.pow(f / 140.0, 2.0))) +
                gauss(1000.0, 0.35, -1.8) +
                gauss(3500.0, 0.16, 4.0) +
                gauss(5055.0, 0.12, 6.0) +
                gauss(8500.0, 0.25, 3.5)
        }
        val tgt = DoubleArray(grid.size) { i ->
            val f = grid.freqs[i]
            val gauss = { fc: Double, w: Double, a: Double ->
                a * kotlin.math.exp(-((kotlin.math.ln(f / fc) / w).let { it * it }))
            }
            4.2 * (1.0 / (1.0 + Math.pow(f / 140.0, 2.0))) +
                gauss(3100.0, 0.28, 7.2) +
                gauss(10000.0, 0.35, -1.5)
        }
        val pos = DeviceTarget.MOONDROP_POSITION
        val res = assertNotNull(AutoEqTargets.simulateHeadphone(src, tgt, pos, scale = 1.0))
        assertTrue(res.rmsErrorDb < 0.45, "Expected improved RMS on multi-feature target, got ${res.rmsErrorDb}")
        assertTrue(res.maxErrorDb < 1.5, "Expected no stuck local-minimum spike, got max=${res.maxErrorDb}")
        assertTrue(res.eq.bands.none { it.type == FilterType.PEAK && abs(it.gainDb) < 0.05 }, "Unexpected dead band: ${res.eq.bands}")
        val pre = assertNotNull(res.eq.preampDb)
        assertEquals(Math.round(pre * 2.0) / 2.0, pre, 1e-9)
        assertTrue(pre + Preamp.maxResponseDb(res.eq.bands, pos.shelfForm) <= 1e-6)
        assertEquals(emptyList(), DeviceFit.block(pos, Profile("zsn", "ZSN->EW300", bands = res.eq.bands, preampDb = pre, createdAt = 0, updatedAt = 0)).issues)
    }

    @Test fun `simulateHeadphoneCrossRig cancels systematic 711 vs 5128 rig offset`() {
        val grid = AutoEqTargets.TARGET_GRID
        val entry711 = AutoEqCatalog.Entry("Model A", "oratory1990", null, "in-ear", "oratory1990/in-ear/Model A")
        val entry5128 = AutoEqCatalog.Entry("Model B", "crinacle", "Bruel & Kjaer 4620", "in-ear", "crinacle/Bruel & Kjaer 4620 in-ear/Model B")
        assertEquals("gras711", AutoEqTargets.rigGroup(entry711))
        assertEquals("bk5128", AutoEqTargets.rigGroup(entry5128))

        // Synthetic 711 vs 5128 baselines differing by +5 dB around 4 kHz; both headphones sit right on their own rig baseline.
        val base711 = DoubleArray(grid.size) { 0.0 }
        val base5128 = DoubleArray(grid.size) { i ->
            val d = kotlin.math.ln(grid.freqs[i] / 4000.0) / 0.45
            5.0 * kotlin.math.exp(-(d * d))
        }
        val res = assertNotNull(
            AutoEqTargets.simulateHeadphoneCrossRig(
                sourceOriginalDb = base711,
                sourceBaselineDb = base711,
                targetOriginalDb = base5128,
                targetBaselineDb = base5128,
                target = DeviceTarget.TRN,
            ),
        )
        val eqDb = Dsp.responseDb(res.eq.bands, DeviceTarget.TRN.shelfForm, grid)
        assertTrue(eqDb.maxOf { abs(it) } < 0.25, "Cross-rig neutral headphones should produce ~0 dB EQ, got max ${eqDb.maxOf { abs(it) }}")
    }

    @Test fun `retargetFromOriginal uses multi-start with midrange alignment and fits TRN Black Pearl cleanly`() {
        val grid = AutoEqTargets.TARGET_GRID
        val orig = DoubleArray(grid.size) { i ->
            val f = grid.freqs[i]
            val dip = -3.5 * kotlin.math.exp(-((kotlin.math.ln(f / 3000.0) / 0.35).let { it * it }))
            val peak = 4.0 * kotlin.math.exp(-((kotlin.math.ln(f / 6000.0) / 0.25).let { it * it }))
            dip + peak
        }
        val targ = DoubleArray(grid.size) { i ->
            val f = grid.freqs[i]
            if (f < 200.0) 5.0 * (1.0 - kotlin.math.ln(f / 20.0) / kotlin.math.ln(10.0)) else 0.0
        }
        val res = assertNotNull(AutoEqTargets.retargetFromOriginal(orig, targ, emptyList(), DeviceTarget.TRN))
        assertTrue(res.rmsErrorDb < 0.45, "Expected low RMS from retargetFromOriginal, got ${res.rmsErrorDb}")
        val profile = Profile("trn-retarget", "TRN Retarget", bands = res.eq.bands, preampDb = res.eq.preampDb, createdAt = 0, updatedAt = 0)
        assertEquals(emptyList(), DeviceFit.block(DeviceTarget.TRN, profile).issues)
    }

    @Test fun `matchTargetFromProfile recovers targets from legacy subtitles and names without false positives`() {
        assertEquals(
            AutoEqTargets.HMS_HARMAN_OE,
            AutoEqTargets.matchTargetFromProfile("HiFiMAN Deva Pro · HMS Harman OE", "Deva Pro (HMS Harman OE)"),
        )
        assertEquals(
            AutoEqTargets.HARMAN_IE_2019,
            AutoEqTargets.matchTargetFromProfile("Simgot Audio EW300 · Harman IE 19", "EW300"),
        )
        assertEquals(
            AutoEqTargets.HMS_HARMAN_OE,
            AutoEqTargets.matchTargetFromProfile("", "Deva Pro (HMS Harman OE)"),
        )
        assertEquals(
            AutoEqTargets.JM1_HARMAN,
            AutoEqTargets.matchTargetFromProfile("", "JM-1 Harman · Black Pearl"),
        )
        // Measurement sources, edition tags, and generic presets must NOT false-match a target
        assertEquals(null, AutoEqTargets.matchTargetFromProfile("Sennheiser HD 600 · oratory1990", "HD 600"))
        assertEquals(null, AutoEqTargets.matchTargetFromProfile("Simgot EW300 · crinacle", "EW300 (silver)"))
        assertEquals(null, AutoEqTargets.matchTargetFromProfile("", "Bass boost"))
        // Ambiguous truncated prefix ("HMS Harm" matches both IE and OE) returns null; unambiguous 40-char truncation matches
        assertEquals(null, AutoEqTargets.matchTargetFromProfile("Some Very Very Long Headphone · HMS Harm", "Custom"))
        assertEquals(
            AutoEqTargets.JM1_HARMAN,
            AutoEqTargets.matchTargetFromProfile("Some Very Very Long Model · JM-1 Harma", "Custom"),
        )
    }

    @Test fun `isFormFactorCompatible enforces OE vs IE target boundaries while keeping universal targets`() {
        val overEar = AutoEqCatalog.Entry("HiFiMAN Deva Pro", "crinacle", "GRAS 43AG-7", "over-ear", "crinacle/over-ear/HiFiMAN Deva Pro")
        val inEar = AutoEqCatalog.Entry("Simgot EW300", "crinacle", "711", "in-ear", "crinacle/in-ear/Simgot EW300")
        assertTrue(AutoEqTargets.isFormFactorCompatible(AutoEqTargets.HMS_HARMAN_OE, overEar))
        assertFalse(AutoEqTargets.isFormFactorCompatible(AutoEqTargets.HMS_HARMAN_OE, inEar))
        assertTrue(AutoEqTargets.isFormFactorCompatible(AutoEqTargets.HARMAN_IE_2019, inEar))
        assertFalse(AutoEqTargets.isFormFactorCompatible(AutoEqTargets.HARMAN_IE_2019, overEar))
        assertTrue(AutoEqTargets.isFormFactorCompatible(AutoEqTargets.DEFAULT, overEar))
        assertTrue(AutoEqTargets.isFormFactorCompatible(AutoEqTargets.DEFAULT, inEar))
        assertTrue(AutoEqTargets.isFormFactorCompatible(AutoEqTargets.FLAT, overEar))
        assertTrue(AutoEqTargets.isFormFactorCompatible(AutoEqTargets.FLAT, inEar))
        assertTrue(AutoEqTargets.isFormFactorCompatible(AutoEqTargets.DF_5128_TILT, overEar))
        assertTrue(AutoEqTargets.isFormFactorCompatible(AutoEqTargets.DF_5128_TILT, inEar))
    }

    @Test fun `matchSimulatedModelName resolves paired legacy simulation profile names`() {
        val ew300 = AutoEqCatalog.Entry("Simgot EW300", "crinacle", "711", "in-ear", "crinacle/in-ear/Simgot EW300")
        val hd600 = AutoEqCatalog.Entry("Sennheiser HD 600", "oratory1990", "GRAS", "over-ear", "oratory1990/over-ear/Sennheiser HD 600")
        val entries = listOf(ew300, hd600)

        assertTrue(AutoEqCatalog.hasSimulationArrow("Deva Pro -> EW300"))
        assertTrue(AutoEqCatalog.hasSimulationArrow("Deva Pro → HD 600"))
        assertFalse(AutoEqCatalog.hasSimulationArrow("Deva Pro (HMS Harman OE)"))

        assertEquals(ew300, AutoEqCatalog.matchSimulatedModelName(entries, "Deva Pro -> EW300"))
        assertEquals(hd600, AutoEqCatalog.matchSimulatedModelName(entries, "Deva Pro → HD 600"))
        assertEquals(null, AutoEqCatalog.matchSimulatedModelName(entries, "Deva Pro (HMS Harman OE)"))
    }

    @Test fun `AEQ-11 rig compatibility excludes 5128 DF from 711 and HMS targets and adds LMG 5128 for 5128 OE`() {
        val ie711 = AutoEqCatalog.Entry("KZ ZSN Pro X", "oratory1990", null, "in-ear", "oratory1990/in-ear/KZ ZSN Pro X")
        val oe711 = AutoEqCatalog.Entry("Sennheiser HD 600", "oratory1990", "GRAS 43AG-7", "over-ear", "oratory1990/over-ear/Sennheiser HD 600")
        val ie5128 = AutoEqCatalog.Entry("Moondrop Aria", "crinacle", "Bruel & Kjaer 4620", "in-ear", "crinacle/in-ear/Moondrop Aria")
        val oe5128 = AutoEqCatalog.Entry("Hifiman Sundara", "Rtings", "Bruel & Kjaer 5128", "over-ear", "Rtings/over-ear/Hifiman Sundara")
        val ieHms = AutoEqCatalog.Entry("Test IEM", "Innerfidelity", null, "in-ear", "Innerfidelity/in-ear/Test IEM")

        assertFalse(AutoEqTargets.isRigCompatible(AutoEqTargets.DF_5128_TILT, ie711))
        assertFalse(AutoEqTargets.isRigCompatible(AutoEqTargets.DF_5128_TILT, oe711))
        assertFalse(AutoEqTargets.isRigCompatible(AutoEqTargets.DF_5128_TILT, ieHms))
        assertTrue(AutoEqTargets.isRigCompatible(AutoEqTargets.HARMAN_IE_2019, ie711))
        assertTrue(AutoEqTargets.isRigCompatible(AutoEqTargets.JM1_HARMAN, ie5128))
        assertTrue(AutoEqTargets.isRigCompatible(AutoEqTargets.DF_5128_TILT, ie5128))
        assertTrue(AutoEqTargets.isRigCompatible(AutoEqTargets.LMG_5128, oe5128))
    }

    @Test fun `AEQ-9 protectNarrowDips caps steep narrow treble dip boosts without distorting ear-gain or cuts`() {
        val grid = AutoEqTargets.TARGET_GRID
        val raw = DoubleArray(grid.size) { i ->
            val f = grid.freqs[i]
            val earGain = 6.5 * kotlin.math.exp(-((kotlin.math.ln(f / 3500.0) / 0.35).let { it * it }))
            val narrowNotch = 9.0 * kotlin.math.exp(-((kotlin.math.ln(f / 7500.0) / 0.05).let { it * it }))
            val resonanceCut = -7.0 * kotlin.math.exp(-((kotlin.math.ln(f / 5200.0) / 0.08).let { it * it }))
            earGain + narrowNotch + resonanceCut
        }
        val capped = AutoEqTargets.protectNarrowDips(raw, grid)
        val idx3500 = grid.freqs.indices.minBy { abs(grid.freqs[it] - 3500.0) }
        val idx5200 = grid.freqs.indices.minBy { abs(grid.freqs[it] - 5200.0) }
        val idx7500 = grid.freqs.indices.minBy { abs(grid.freqs[it] - 7500.0) }
        assertTrue(abs(capped[idx3500] - raw[idx3500]) < 0.05, "3.5 kHz ear-gain should be untouched")
        assertTrue(abs(capped[idx5200] - raw[idx5200]) < 0.05, "5.2 kHz resonance cut should be untouched")
        assertTrue(capped[idx7500] < raw[idx7500] - 3.0, "7.5 kHz narrow positive notch should be shaved: ${raw[idx7500]} -> ${capped[idx7500]}")
    }

    @Test fun `AutoEQ FitConfig prevents overlapping opposite-sign M-shaping PEAK pairs`() {
        val grid = AutoEqTargets.TARGET_GRID
        // Synthetic curve with a 6 kHz peak inside a broad upper-mid depression (classic M-shaping trigger)
        val raw = DoubleArray(grid.size) { i ->
            val f = grid.freqs[i]
            val broadDip = -2.2 * kotlin.math.exp(-((kotlin.math.ln(f / 5000.0) / 0.9).let { it * it }))
            val narrowBoost = 5.5 * kotlin.math.exp(-((kotlin.math.ln(f / 6100.0) / 0.22).let { it * it }))
            val midDip = -2.5 * kotlin.math.exp(-((kotlin.math.ln(f / 1450.0) / 0.45).let { it * it }))
            broadDip + narrowBoost + midDip
        }
        val res = assertNotNull(
            AutoEqTargets.retargetFromOriginal(DoubleArray(grid.size) { -raw[it] }, DoubleArray(grid.size) { 0.0 }, emptyList(), DeviceTarget.TRN),
        )
        val bands = res.eq.bands
        assertEquals(emptyList(), EqSimplify.opposingPeakPairs(bands), "Unexpected opposing PEAK pair (wide/close): $bands")
        assertTrue(res.rmsErrorDb < 0.25, "Expected clean RMS 20-10 kHz, got ${res.rmsErrorDb}")
    }

    @Test fun `opposingPeakPairs flags half-octave wide-Q opposing pairs without false positives on narrow adjacent peaks`() {
        // Real build-87 wide opposing pairs that escaped lnDiff < 0.16:
        assertTrue(
            EqSimplify.isOpposingPeakPair(
                Band("a", FilterType.PEAK, 1499.0, -4.2, 1.03),
                Band("b", FilterType.PEAK, 1863.0, +4.3, 0.46),
            ),
        )
        assertTrue(
            EqSimplify.isOpposingPeakPair(
                Band("a", FilterType.PEAK, 6110.0, +5.2, 2.01),
                Band("b", FilterType.PEAK, 8995.0, -4.4, 0.49),
            ),
        )
        assertTrue(
            EqSimplify.isOpposingPeakPair(
                Band("a", FilterType.PEAK, 5349.0, -4.6, 3.27),
                Band("b", FilterType.PEAK, 7231.0, +6.4, 0.46),
            ),
        )
        assertTrue(
            EqSimplify.isOpposingPeakPair(
                Band("a", FilterType.PEAK, 1417.0, -3.8, 1.08),
                Band("b", FilterType.PEAK, 1437.0, +3.5, 0.46),
            ),
        )
        // Legitimate narrow adjacent opposite features must not false-trigger:
        assertFalse(
            EqSimplify.isOpposingPeakPair(
                Band("a", FilterType.PEAK, 4934.0, -5.3, 3.39),
                Band("b", FilterType.PEAK, 6280.0, +3.2, 4.71),
            ),
        )
        assertFalse(
            EqSimplify.isOpposingPeakPair(
                Band("a", FilterType.PEAK, 3703.0, +5.2, 1.45),
                Band("b", FilterType.PEAK, 5003.0, -7.6, 2.84),
            ),
        )
    }
}
