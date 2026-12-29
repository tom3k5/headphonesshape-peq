package io.github.tom3k5.headphonesshapepeq.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OptimizationRegressionTest {

    // ---- TextCodecs.hexLower ----

    @Test
    fun `hexLower handles empty, zero, and full byte range matching two-digit lowercase hex`() {
        assertEquals("", TextCodecs.hexLower(ByteArray(0)))
        assertEquals("000000", TextCodecs.hexLower(byteArrayOf(0, 0, 0)))

        val allBytes = ByteArray(256) { it.toByte() }
        val expected = allBytes.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        assertEquals(expected, TextCodecs.hexLower(allBytes))
    }

    // ---- AutoEqTargets.targetCsvUrl ----

    @Test
    fun `targetCsvUrl matches TargetSpec and BaselineSpec csvUrl and encodes special characters`() {
        assertEquals(
            "${AutoEqTargets.BASE_TARGETS_URL}Harman%20in-ear%202019%20without%20bass.csv",
            AutoEqTargets.targetCsvUrl("Harman in-ear 2019 without bass.csv"),
        )
        assertEquals(
            "${AutoEqTargets.BASE_TARGETS_URL}crinacle%20EARS%20%2B%20711%20~_.-.csv",
            AutoEqTargets.targetCsvUrl("crinacle EARS + 711 ~_.-.csv"),
        )
        assertEquals(
            "${AutoEqTargets.BASE_TARGETS_URL}caf%C3%A9.csv",
            AutoEqTargets.targetCsvUrl("café.csv"),
        )

        val specs = listOf(
            AutoEqTargets.DEFAULT,
            AutoEqTargets.HARMAN_IE_2019,
            AutoEqTargets.HARMAN_IE_2019_NB,
            AutoEqTargets.ORATORY_IE,
            AutoEqTargets.ORATORY_IE_NB,
            AutoEqTargets.AUTOEQ_IE_NB,
            AutoEqTargets.JM1_HARMAN,
            AutoEqTargets.JM1_HARMAN_NB,
            AutoEqTargets.HARMAN_OE_2018,
            AutoEqTargets.HARMAN_OE_2018_NB,
            AutoEqTargets.ORATORY_OE,
            AutoEqTargets.HARMAN_OE_2015,
            AutoEqTargets.HARMAN_OE_2013,
            AutoEqTargets.DF_5128_TILT,
            AutoEqTargets.DF_5128,
            AutoEqTargets.DF_KEMAR,
            AutoEqTargets.HMS_HARMAN_IE,
            AutoEqTargets.HMS_HARMAN_OE,
            AutoEqTargets.FLAT,
        )
        for (spec in specs) {
            assertEquals(spec.csvFile?.let(AutoEqTargets::targetCsvUrl), spec.csvUrl)
        }

        val sampleEntries = listOf(
            AutoEqCatalog.Entry("A", "oratory1990", null, "over-ear", "oratory1990/over-ear/A"),
            AutoEqCatalog.Entry("B", "crinacle", "EARS + 711", "over-ear", "crinacle/EARS%20+%20711%20over-ear/B"),
            AutoEqCatalog.Entry("C", "Innerfidelity", null, "over-ear", "Innerfidelity/over-ear/C"),
            AutoEqCatalog.Entry("D", "crinacle", "5128", "in-ear", "crinacle/5128%20in-ear/D"),
            AutoEqCatalog.Entry("E", "Super Review", null, "in-ear", "Super%20Review/in-ear/E"),
        )
        for (entry in sampleEntries) {
            val base = AutoEqTargets.baselineFor(entry)
            assertEquals(AutoEqTargets.targetCsvUrl(base.csvFile), base.csvUrl)
        }
    }

    // ---- AutoEqCatalog.search ----

    @Test
    fun `search normalizes whitespace, matches case-insensitively, ranks tiers, and handles empty or unmatched queries`() {
        val entries = listOf(
            AutoEqCatalog.Entry("Alpha Beta Pro", "Innerfidelity", "HMS", "over-ear", "Innerfidelity/over-ear/Alpha%20Beta%20Pro"),
            AutoEqCatalog.Entry("HD600", "Super Review", null, "over-ear", "Super%20Review/over-ear/HD600"),
            AutoEqCatalog.Entry("HD 600", "crinacle", "GRAS 43AG-7", "over-ear", "crinacle/over-ear/HD%20600"),
            AutoEqCatalog.Entry("HD 600", "oratory1990", null, "over-ear", "oratory1990/over-ear/HD%20600"),
            AutoEqCatalog.Entry("HD 600S", "oratory1990", null, "over-ear", "oratory1990/over-ear/HD%20600S"),
            AutoEqCatalog.Entry("Sennheiser Reference HD 600", "oratory1990", null, "over-ear", "oratory1990/over-ear/Ref%20HD%20600"),
            AutoEqCatalog.Entry("Studio Monitor", "oratory1990", "HD 600 Rig", "in-ear", "oratory1990/in-ear/Studio%20Monitor"),
        )

        // Empty / blank query sorts by SOURCE_PRIORITY then nameLower
        val emptyResults = AutoEqCatalog.search(entries, "   \t  ")
        assertEquals(7, emptyResults.size)
        assertEquals("oratory1990", emptyResults[0].source)
        assertEquals("HD 600", emptyResults[0].name)
        assertEquals("Innerfidelity", emptyResults.last().source)

        // Non-matching query
        assertTrue(AutoEqCatalog.search(entries, "nonexistent-model-xyz").isEmpty())

        // Exact ranking order for "  hD 600\t":
        // score 0 (exact name): HD 600 (oratory1990), HD 600 (crinacle)
        // score 1 (startsWith "hd 600"): HD 600S (oratory1990)
        // score 2 (compact name == "hd600"): HD600 (Super Review)
        // score 3 (all tokens in name): Sennheiser Reference HD 600 (oratory1990)
        // score 4 (tokens in haystack only, i.e., rig): Studio Monitor (oratory1990)
        val ranked = AutoEqCatalog.search(entries, "  hD 600\t")
        assertEquals(
            listOf(
                "HD 600" to "oratory1990",
                "HD 600" to "crinacle",
                "HD 600S" to "oratory1990",
                "HD600" to "Super Review",
                "Sennheiser Reference HD 600" to "oratory1990",
                "Studio Monitor" to "oratory1990",
            ),
            ranked.map { it.name to it.source },
        )

        // Multi-space query still matches all 6 entries via WHITESPACE_REGEX token splitting
        assertEquals(6, AutoEqCatalog.search(entries, "  hD   600  ").size)

        // Limit enforcement
        assertEquals(2, AutoEqCatalog.search(entries, "hd 600", limit = 2).size)

        // Haystack search across source, rig, formFactor
        val byFormAndRig = AutoEqCatalog.search(entries, "OVER-EAR   hms")
        assertEquals(listOf("Alpha Beta Pro"), byFormAndRig.map { it.name })
    }

    // ---- Dsp (NOTCH, BAND_STOP) & Preamp.auto ----

    @Test
    fun `dsp notch and band-stop match identically, floor at -300 dB at centre, and preamp auto is cached and deterministic`() {
        val f0 = 1000.0
        val notch = Band("n", FilterType.NOTCH, f0, 0.0, 2.0, enabled = true)
        val bandStop = Band("bs", FilterType.BAND_STOP, f0, 5.0, 2.0, enabled = true)

        assertEquals(Dsp.biquad(notch, ShelfForm.SLOPE), Dsp.biquad(bandStop, ShelfForm.Q))

        val exactGrid = Dsp.FreqGrid(doubleArrayOf(200.0, f0, 5000.0))
        val notchDb = Dsp.bandDb(notch, ShelfForm.Q, exactGrid)
        val stopDb = Dsp.bandDb(bandStop, ShelfForm.SLOPE, exactGrid)

        assertTrue(notchDb.contentEquals(stopDb))
        assertEquals(-300.0, notchDb[1], 1e-9)
        assertTrue(notchDb[0].isFinite() && notchDb[0] < 0.0 && notchDb[0] > -1.0)
        assertTrue(notchDb[2].isFinite() && notchDb[2] < 0.0 && notchDb[2] > -1.0)

        // Preamp.auto with exact centre-frequency notch only -> 0 dB (not NaN/throw)
        assertEquals(0, Preamp.auto(listOf(notch), ShelfForm.Q))
        assertEquals(0, Preamp.auto(emptyList(), ShelfForm.Q))
        assertEquals(0, Preamp.auto(listOf(Band("off", FilterType.PEAK, 1000.0, 6.0, 1.0, enabled = false)), ShelfForm.Q))

        // Boosted peak + notch + shelf: verify ShelfForm isolation and disabled-band cache consistency
        val ls = Band("ls", FilterType.LOW_SHELF, 105.0, 3.0, 2.5, enabled = true)
        val pk = Band("pk", FilterType.PEAK, 3000.0, 4.2, 1.4, enabled = true)
        val disabled = Band("d", FilterType.PEAK, 500.0, 9.0, 1.0, enabled = false)
        val eq = listOf(ls, notch, pk)
        val eqWithDisabled = eq + disabled

        val autoQ1 = Preamp.auto(eq, ShelfForm.Q)
        val autoQ2 = Preamp.auto(eqWithDisabled, ShelfForm.Q)
        val autoSlope = Preamp.auto(eq, ShelfForm.SLOPE)
        assertEquals(autoQ1, autoQ2)
        // At Q=2.5, ShelfForm.Q peaks significantly higher than ShelfForm.SLOPE
        assertTrue(autoQ1 < autoSlope, "Expected ShelfForm.Q preamp ($autoQ1) < ShelfForm.SLOPE ($autoSlope)")
        assertEquals(autoSlope, Preamp.auto(eqWithDisabled, ShelfForm.SLOPE))
    }

    // ---- EqSimplify (fitCurve, curveError, simplify / fitToTargetGrid) ----

    @Test
    fun `eqSimplify fitCurve and curveError handle edge cases and remain bit-exact across repeated calls`() {
        val caps = DeviceTarget.HI_MAX.caps
        val validTarget = DoubleArray(128) { i -> if (i in 40..80) 3.0 else -1.0 }

        // Edge cases returning null
        assertNull(EqSimplify.fitCurve(DoubleArray(127), emptyList(), 8, caps))
        assertNull(EqSimplify.fitCurve(validTarget, emptyList(), 0, caps))
        assertNull(EqSimplify.fitCurve(validTarget, emptyList(), -1, caps))
        assertNull(EqSimplify.fitCurve(validTarget.copyOf().apply { this[10] = Double.NaN }, emptyList(), 8, caps))
        assertNull(EqSimplify.fitCurve(validTarget.copyOf().apply { this[10] = Double.POSITIVE_INFINITY }, emptyList(), 8, caps))
        assertNull(EqSimplify.fitCurve(validTarget, emptyList(), 8, caps.copy(freqMinHz = 5000.0, freqMaxHz = 1000.0)))
        assertNull(EqSimplify.fitCurve(validTarget, emptyList(), 8, caps.copy(types = setOf(FilterType.LOW_SHELF))))

        // curveError edge cases: empty / all-disabled -> (0.0, 0.0), invalid slope shelf -> null
        val zeroErr = assertNotNull(EqSimplify.curveError(emptyList(), emptyList(), ShelfForm.Q))
        assertEquals(0.0, zeroErr.first)
        assertEquals(0.0, zeroErr.second)

        val badSlopeShelf = Band("bad", FilterType.LOW_SHELF, 100.0, 20.0, 5.0, enabled = true)
        assertNull(EqSimplify.curveError(listOf(badSlopeShelf), emptyList(), ShelfForm.SLOPE))

        // Seed expansion from empty / fewer-than-maxBands with non-finite fields clamped
        val messyInitial = listOf(
            Band("", FilterType.PEAK, Double.NaN, Double.POSITIVE_INFINITY, -1.0, enabled = true),
            Band("off", FilterType.PEAK, 1000.0, 4.0, 1.0, enabled = false),
        )
        val fit1 = assertNotNull(EqSimplify.fitCurve(validTarget, messyInitial, 4, caps))
        val fit2 = assertNotNull(EqSimplify.fitCurve(validTarget, messyInitial, 4, caps))
        assertEquals(fit1, fit2)
        assertEquals(4, fit1.bands.size)
        assertTrue(fit1.bands.all { it.enabled && it.freqHz in caps.freqMinHz..caps.freqMaxHz })

        // BandLimit enforcement on fitCurve
        val seeded = listOf(
            Band("b1", FilterType.PEAK, 1000.0, 3.0, 1.5, enabled = true),
            Band("b2", FilterType.PEAK, 3000.0, -2.0, 2.0, enabled = true),
        )
        val limits = mapOf("b1" to EqSimplify.BandLimit(fLo = 800.0, fHi = 1500.0, qHi = 2.0))
        val limited = assertNotNull(EqSimplify.fitCurve(validTarget, seeded, 2, caps, limits = limits))
        val b1 = limited.bands.first { it.id == "b1" }
        assertTrue(b1.freqHz in 800.0..1500.0 && b1.q <= 2.0, "BandLimit violated: $b1")

        // Determinism and curveError agreement for simplify()
        val tenBands = listOf(
            Band("b0", FilterType.LOW_SHELF, 105.0, 3.5, 0.7),
            Band("b1", FilterType.PEAK, 60.0, -2.2, 1.1),
            Band("b2", FilterType.PEAK, 180.0, 2.6, 1.4),
            Band("b3", FilterType.PEAK, 420.0, -1.8, 1.8),
            Band("b4", FilterType.PEAK, 900.0, 1.4, 1.2),
            Band("b5", FilterType.PEAK, 1800.0, -2.5, 2.3),
            Band("b6", FilterType.PEAK, 3200.0, 3.6, 2.8),
            Band("b7", FilterType.PEAK, 5400.0, -3.9, 3.5),
            Band("b8", FilterType.PEAK, 7800.0, 2.1, 2.1),
            Band("b9", FilterType.HIGH_SHELF, 10000.0, -2.4, 0.7),
        )
        val s1 = assertNotNull(EqSimplify.simplify(tenBands, 8, caps))
        val s2 = assertNotNull(EqSimplify.simplify(tenBands, 8, caps))
        assertEquals(s1, s2)

        val err = assertNotNull(EqSimplify.curveError(tenBands, s1.bands, caps.shelfForm))
        assertTrue(abs(err.first - s1.maxErrorDb) < 1e-12)
        assertTrue(abs(err.second - s1.rmsErrorDb) < 1e-12)
    }
}
