package io.github.tom3k5.headphonesshapepeq.core

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OpraCatalogTest {
    private fun fixture(): String =
        requireNotNull(javaClass.getResourceAsStream("/opra/catalog-slice.jsonl")) { "missing OPRA slice" }
            .bufferedReader().readText()

    private val catalog by lazy { OpraCatalog.parse(fixture()) }

    @Test fun `JSONL slice joins vendor product and eq`() {
        assertTrue(catalog.vendors.size >= 10)
        assertTrue(catalog.products.size >= 10)
        assertTrue(catalog.presets.size >= 10)
        val zsn = assertNotNull(catalog.preset("kz:zsn_pro_x::autoeq_oratory1990"))
        assertEquals("KZ", zsn.vendorName)
        assertEquals("ZSN Pro X", zsn.productName)
        assertEquals("AutoEQ", zsn.author)
        assertEquals("in-ear", zsn.formFactor)
        assertEquals(10, zsn.eq.bands.size)
        assertEquals(-3.8, zsn.eq.preampDb)
        assertEquals(OpraCatalog.TargetFamily.AUTOEQ_DEFAULT, zsn.targetFamily)
    }

    @Test fun `gain_db becomes preset preamp and search covers details`() {
        val silver = assertNotNull(catalog.preset("simgot_audio:ew300::autoeq_filk_silver"))
        assertEquals(-3.7, silver.eq.preampDb)
        val hits = catalog.search("silver")
        assertTrue(hits.any { it.id == silver.id })
        assertTrue(catalog.search("crinacle").isEmpty() || catalog.search("oratory1990").isNotEmpty())
    }

    @Test fun `low_pass slope 12 maps to Butterworth Q and other slope is dropped`() {
        val lp = assertNotNull(catalog.preset("tin_hifi:p1::oratory1990_harman_target"))
        val pass = lp.eq.bands.single { it.type == FilterType.LOW_PASS }
        assertEquals(11_000.0, pass.freqHz)
        assertEquals(0.0, pass.gainDb)
        assertEquals(sqrt(0.5), pass.q, 1e-12)
        val injected = OpraCatalog.parse(
            """
            {"type":"vendor","id":"x","data":{"name":"X"}}
            {"type":"product","id":"x::y","data":{"name":"Y","subtype":"in_ear","vendor_id":"x"}}
            {"type":"eq","id":"x:y::slope24","data":{"author":"oratory1990","details":"Harman Target","type":"parametric_eq","product_id":"x::y","parameters":{"gain_db":-1.0,"bands":[{"type":"low_pass","frequency":8000,"slope":24}]}}}
            """.trimIndent(),
        )
        val dropped = assertNotNull(injected.preset("x:y::slope24"))
        assertTrue(dropped.eq.bands.none { it.type == FilterType.LOW_PASS })
        assertTrue(dropped.warnings.any { it.code == "UNSUPPORTED_SLOPE" })
        assertEquals(-1.0, dropped.eq.preampDb)
    }

    @Test fun `all 24 sub-20 Hz bands stay in the catalog and DeviceFit moves them into freqMinHz`() {
        val sub = catalog.presets.flatMap { preset ->
            preset.eq.bands.filter { it.freqHz < 20.0 }.map { preset.id to it }
        }
        assertEquals(24, sub.size)
        assertTrue(sub.any { abs(it.second.freqHz - 8.5) < 1e-9 })
        val position = DeviceTarget.MOONDROP_POSITION
        assertEquals(20.0, position.caps.freqMinHz)
        for ((id, band) in sub) {
            val profile = Profile("p", id, bands = listOf(band), preampDb = -6.0, createdAt = 0, updatedAt = 0)
            when (val out = DeviceFit.forSend(position, profile)) {
                is DeviceFit.Out.AsIs -> error("$id  ${band.freqHz} Hz should not send as-is")
                is DeviceFit.Out.EnabledOnly -> error("$id unexpected EnabledOnly")
                is DeviceFit.Out.Refused -> {
                    // Gain outside Position's range can refuse; frequency itself must still be movable when gain fits.
                    val gr = position.caps.gainRange(band.type)
                    if (band.gainDb in gr) error("$id refused: ${out.issues}")
                }
                is DeviceFit.Out.Simplified -> {
                    assertTrue(out.profile.bands.all { it.freqHz >= position.caps.freqMinHz - 1e-9 }, id)
                }
            }
        }
    }

    @Test fun `catalog lookup uses opraEqId then HD 600 and EW300 silver collisions`() {
        val byId = OpraCatalog.lookup(catalog, "sennheiser:hd_600::oratory1990_harman_target", "HD 600", "oratory1990")
        assertEquals("sennheiser:hd_600::oratory1990_harman_target", byId?.id)
        val hd = OpraCatalog.lookup(catalog, null, "Sennheiser HD 600", "oratory1990")
        assertEquals("sennheiser::hd_600", hd?.productId)
        val hd2020 = OpraCatalog.lookup(catalog, null, "HD 600 2020", "AutoEQ", "Measured by crinacle")
        assertEquals("sennheiser::hd_600_2020", hd2020?.productId)
        val silver = OpraCatalog.lookup(catalog, null, "Simgot Audio EW300 (silver)", "Filk", "Measured by Filk (silver)")
        assertEquals("simgot_audio:ew300::autoeq_filk_silver", silver?.id)
        val silverLegacyRig = OpraCatalog.lookup(catalog, "Filk/in-ear/Simgot Audio EW300 (silver)", "Simgot Audio EW300 (silver)", "Filk", "GRAS 43AG-7")
        assertEquals("simgot_audio:ew300::autoeq_filk_silver", silverLegacyRig?.id)
        val zsnLegacyRig = OpraCatalog.lookup(catalog, "oratory1990/in-ear/KZ ZSN Pro X", "KZ ZSN Pro X", "oratory1990", "GRAS 43AG-7")
        assertEquals("kz:zsn_pro_x::autoeq_oratory1990", zsnLegacyRig?.id)
    }

    @Test fun `simulateFromPeq uses EQ_A minus EQ_B and reconstructOriginalFromPeq is minus EQ without T`() {
        val a = assertNotNull(catalog.preset("kz:zsn_pro_x::autoeq_oratory1990"))
        val b = assertNotNull(catalog.preset("simgot_audio:ew300::autoeq_filk_silver"))
        val result = assertNotNull(
            AutoEqTargets.simulateFromPeq(a.eq, b.eq, DeviceTarget.MOONDROP_POSITION),
        )
        assertTrue(result.eq.bands.isNotEmpty())
        assertTrue(result.rmsErrorDb.isFinite())
        val original = assertNotNull(AutoEqTargets.reconstructOriginalFromPeq(a.eq))
        val response = Dsp.responseDb(a.eq.bands, ShelfForm.Q, AutoEqTargets.TARGET_GRID)
        for (i in original.indices) assertEquals(-response[i], original[i], 1e-9)
        assertNull(AutoEqTargets.reconstructOriginalFromPeq(a.eq, DoubleArray(3)))
        val oratory = assertNotNull(catalog.preset("sennheiser:hd_600::oratory1990_harman_target"))
        val mismatch = OpraCatalog.mismatchWarnings(a, oratory)
        assertTrue(mismatch.any { it.code == "TARGET_FAMILY" })
        val few = catalog.presets.firstOrNull { it.eq.bands.size < 7 }
        if (few != null) assertTrue(few.warnings.any { it.code == "FEWER_THAN_7" })
    }

    @Test fun `subtype maps to AutoEq form-factor labels`() {
        assertEquals("in-ear", OpraCatalog.formFactorOf("in_ear"))
        assertEquals("over-ear", OpraCatalog.formFactorOf("over_the_ear"))
        assertEquals("on-ear", OpraCatalog.formFactorOf("on_ear"))
        assertEquals("earbud", OpraCatalog.formFactorOf("earbuds"))
        assertNull(OpraCatalog.formFactorOf("other"))
    }

    @Test fun `pair ranking and warnings distinguish measurement sources and target labels`() {
        val a = assertNotNull(catalog.preset("kz:zsn_pro_x::autoeq_oratory1990"))
        val sameSource = a.copy(id = "same", details = "Measured by oratory1990")
        val otherSource = a.copy(id = "other", details = "Measured by crinacle")
        assertTrue(OpraCatalog.pairRank(a, sameSource) < OpraCatalog.pairRank(a, otherSource))
        assertTrue(OpraCatalog.mismatchWarnings(a, otherSource).any { it.code == "MEASUREMENT_SOURCE" })
        assertTrue(OpraCatalog.mismatchWarnings(a, sameSource).any { it.code == "TARGET_UNKNOWN" })
        val harman = a.copy(id = "h", author = "oratory1990", details = "Harman Target", targetFamily = OpraCatalog.TargetFamily.HARMAN)
        val usound = harman.copy(id = "u", details = "USound Target", targetFamily = OpraCatalog.TargetFamily.USOUND)
        assertTrue(OpraCatalog.mismatchWarnings(harman, usound).any { it.code == "TARGET_LABEL" })
        assertTrue(OpraCatalog.mismatchWarnings(a, a).isEmpty())
    }

    @Test fun `export credits both presets and user targets`() {
        val a = assertNotNull(catalog.preset("kz:zsn_pro_x::autoeq_oratory1990"))
        val b = assertNotNull(catalog.preset("simgot_audio:ew300::autoeq_filk_silver"))
        val profile = Profile(
            "p", "simulation", bands = emptyList(), createdAt = 0, updatedAt = 0,
            headphone = ProfileHeadphone.fromEntry(a.toEntry()),
            simulatedModel = ProfileHeadphone.fromEntry(b.toEntry()),
            simulationTargetDelta = SimulationTargetDelta(List(128) { 0.0 }, "My targets, CC BY 4.0"),
        )
        val text = OpraCatalog.attributionLines(profile, catalog).joinToString("\n")
        assertTrue(text.contains(OpraCatalog.REPOSITORY_URI))
        assertTrue(text.contains(a.id) && text.contains(b.id))
        assertTrue(text.contains("My targets, CC BY 4.0"))
        val json = EqExport.fileText(profile, DeviceTarget.MOONDROP_POSITION, ExportFormat.EASYEFFECTS_JSON,
            attribution = OpraCatalog.attributionLines(profile, catalog))
        assertTrue(json.contains("headphonesshape_peq_attribution"))
        assertTrue(json.contains(a.id) && json.contains(b.id))
    }
}
