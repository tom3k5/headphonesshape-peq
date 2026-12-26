package io.github.tom3k5.headphonesshapepeq.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OpraAppPathTest {
    private fun catalog(): OpraCatalog.Catalog =
        OpraCatalog.parse(
            requireNotNull(javaClass.getResourceAsStream("/opra/catalog-slice.jsonl")) { "missing OPRA slice" }
                .bufferedReader().readText(),
        )

    @Test fun `APO text with OPRA attribution round-trips through the importer parser`() {
        val preset = assertNotNull(catalog().preset("kz:zsn_pro_x::autoeq_oratory1990"))
        val text = OpraCatalog.apoText(preset)
        assertTrue(text.contains("Open Profiles for Revealing Audio"))
        assertTrue(text.contains("CC BY-SA 4.0"))
        assertTrue(text.contains("creativecommons.org/licenses/by-sa/4.0/"))
        assertTrue(text.contains("innovibe.pl/opra/"))
        assertTrue(text.contains("gzip-compressed"))
        assertTrue(text.contains(OpraCatalog.REPOSITORY_URI))
        assertTrue(text.contains(preset.author))
        val parsed = assertNotNull(ApoText.parseImport(text))
        assertEquals(preset.eq.bands.size, parsed.bands.size)
        assertEquals(preset.eq.preampDb, parsed.preampDb)
        for (i in preset.eq.bands.indices) {
            assertEquals(preset.eq.bands[i].freqHz, parsed.bands[i].freqHz, 0.01)
            assertEquals(preset.eq.bands[i].gainDb, parsed.bands[i].gainDb, 0.01)
        }
    }

    @Test fun `catalog apply uses DeviceFit and keeps a non-positive peak after headroom`() {
        val ew = assertNotNull(catalog().preset("simgot_audio:ew300::autoeq_filk_silver"))
        val applied = OpraCatalog.fitForDevice(ew.eq, DeviceTarget.MOONDROP_POSITION, catalogHeadroom = true)
        assertTrue(!applied.refused, applied.issues.joinToString())
        assertTrue(applied.eq.bands.isNotEmpty())
        val peak = Preamp.maxResponseDb(applied.eq.bands, DeviceTarget.MOONDROP_POSITION.shelfForm)
        val pre = assertNotNull(applied.eq.preampDb)
        assertTrue(pre + peak <= 1e-6, "headroom ${pre + peak}")
        assertTrue(applied.eq.bands.size <= DeviceTarget.MOONDROP_POSITION.caps.bands)
    }

    @Test fun `simplified 10-to-5 band preset recomputes headroom against the simplified bands`() {
        val ew = assertNotNull(catalog().preset("simgot_audio:ew300::autoeq_filk_silver"))
        val jm12 = DeviceTarget.JCALLY_JM12
        val applied = OpraCatalog.fitForDevice(ew.eq, jm12, catalogHeadroom = true)
        assertTrue(!applied.refused, applied.issues.joinToString())
        assertTrue(applied.eq.bands.size <= jm12.caps.bands)
        val peak = Preamp.maxResponseDb(applied.eq.bands, jm12.shelfForm)
        val pre = assertNotNull(applied.eq.preampDb)
        assertTrue(pre + peak <= 1e-6, "headroom ${pre + peak} after 10->${applied.eq.bands.size} simplification")
    }

    @Test fun `preset maps onto the existing catalog entry model`() {
        val preset = assertNotNull(catalog().preset("simgot_audio:ew300::autoeq_filk_silver"))
        val entry = preset.toEntry()
        assertEquals(preset.id, entry.relativeDir)
        assertEquals("AutoEQ", entry.source)
        assertTrue(entry.rig!!.contains("silver", ignoreCase = true))
        val found = OpraCatalog.lookup(catalog(), entry.relativeDir, entry.name, entry.source, entry.rig)
        assertEquals(preset.id, found?.id)
        assertEquals("opra:${preset.id}", OpraCatalog.targetId(preset.id))
        assertEquals(preset.id, OpraCatalog.eqIdFromTarget(OpraCatalog.targetId(preset.id)))
    }

    @Test fun `shelf Q to slope conversion preserves exact RBJ transfer function on SLOPE DACs`() {
        val grid = Dsp.DISPLAY_GRID
        for (gain in listOf(-9.0, -4.5, 3.0, 6.0, 10.0)) {
            for (q in listOf(0.5, 0.70, 0.7071067811865476, 0.71, 1.0, 1.4)) {
                val slope = assertNotNull(Dsp.shelfQToSlope(q, gain), "q=$q gain=$gain")
                val back = assertNotNull(Dsp.shelfSlopeToQ(slope, gain), "s=$slope gain=$gain")
                assertEquals(q, back, 1e-12)
                val qCurve = Dsp.bandDb(Band("q", FilterType.LOW_SHELF, 105.0, gain, q), ShelfForm.Q, grid)
                val sCurve = Dsp.bandDb(Band("s", FilterType.LOW_SHELF, 105.0, gain, slope), ShelfForm.SLOPE, grid)
                for (i in grid.freqs.indices) {
                    assertEquals(qCurve[i], sCurve[i], 1e-10, "gain=$gain q=$q @ ${grid.freqs[i]} Hz")
                }
            }
        }
        // Real 5-band shelf-heavy preset on SLOPE DAC (CrinEar Micro / MOONDROP Position)
        val rawShelfEq = ImportedEq(
            bands = listOf(
                Band("b1", FilterType.LOW_SHELF, 105.0, 7.5, 0.71),
                Band("b2", FilterType.PEAK, 1800.0, -3.2, 1.4),
                Band("b3", FilterType.HIGH_SHELF, 8500.0, -5.0, 0.70),
            ),
            preampDb = -7.5,
        )
        val applied = OpraCatalog.fitForDevice(rawShelfEq, DeviceTarget.MOONDROP_POSITION, catalogHeadroom = true)
        assertTrue(!applied.refused, applied.issues.joinToString())
        val refCurve = Dsp.responseDb(rawShelfEq.bands, ShelfForm.Q, AutoEqTargets.EVALUATION_GRID)
        val playedCurve = Dsp.responseDb(applied.eq.bands, DeviceTarget.MOONDROP_POSITION.shelfForm, AutoEqTargets.EVALUATION_GRID)
        val maxDiff = refCurve.indices.maxOf { kotlin.math.abs(playedCurve[it] - refCurve[it]) }
        assertTrue(maxDiff < 0.05, "Converted SLOPE shelf diverged by $maxDiff dB (raw would be >1.2 dB)")
    }

    @Test fun `fitForDevice refits previously refused OPRA presets cleanly across gain, Q, and LOW_PASS limits`() {
        // 1. Gain > +10 dB on TRN Black Pearl (±10 dB)
        val hotBass = ImportedEq(
            bands = listOf(
                Band("b1", FilterType.LOW_SHELF, 105.0, 11.5, 0.70),
                Band("b2", FilterType.PEAK, 3000.0, -4.0, 1.8),
                Band("b3", FilterType.HIGH_SHELF, 10000.0, -2.5, 0.70),
            ),
            preampDb = -11.5,
        )
        val trn = OpraCatalog.fitForDevice(hotBass, DeviceTarget.TRN, catalogHeadroom = true)
        assertTrue(!trn.refused, "TRN refused: ${trn.issues}")
        assertTrue(trn.refitted)
        assertEquals(
            emptyList(),
            DeviceFit.block(DeviceTarget.TRN, Profile("p", "p", bands = trn.eq.bands, preampDb = trn.eq.preampDb, createdAt = 0, updatedAt = 0)).issues,
        )
        assertTrue((trn.rmsErrorDb ?: 99.0) < 0.35, "TRN refit RMS ${trn.rmsErrorDb}")

        // 2. Q < 0.2 on JCALLY JM12 (Q >= 0.2)
        val wideQ = ImportedEq(
            bands = listOf(
                Band("b1", FilterType.PEAK, 450.0, -3.5, 0.16),
                Band("b2", FilterType.PEAK, 3200.0, 4.0, 1.5),
            ),
            preampDb = -4.0,
        )
        val jm12 = OpraCatalog.fitForDevice(wideQ, DeviceTarget.JCALLY_JM12, catalogHeadroom = true)
        assertTrue(!jm12.refused, "JM12 refused: ${jm12.issues}")
        assertTrue(jm12.refitted)
        assertTrue(jm12.eq.bands.all { it.q >= 0.2 - 1e-6 })

        // 3. LOW_PASS preset (Tin HiFi P1) on a DAC without LOW_PASS (MOONDROP FreeDSP Mini)
        val lp = assertNotNull(catalog().preset("tin_hifi:p1::oratory1990_harman_target"))
        val mini = OpraCatalog.fitForDevice(lp.eq, DeviceTarget.FREEDSP_MINI, catalogHeadroom = true)
        assertTrue(!mini.refused, "FREEDSP_MINI refused Tin HiFi P1: ${mini.issues}")
        assertTrue(mini.refitted)
        assertEquals(
            emptyList(),
            DeviceFit.block(DeviceTarget.FREEDSP_MINI, Profile("p", "p", bands = mini.eq.bands, preampDb = mini.eq.preampDb, createdAt = 0, updatedAt = 0)).issues,
        )
    }

    @Test fun `dual-rate headroom prevents 48 kHz cramping clipping on high-frequency boost presets`() {
        // Real OPRA pattern (sony:wh_ch720n): peaks ~+2.7 dB higher at 48 kHz than at 96 kHz
        val crampingPreset = ImportedEq(
            bands = listOf(
                Band("b1", FilterType.PEAK, 8912.0, -5.6, 0.18),
                Band("b2", FilterType.HIGH_SHELF, 10000.0, 10.5, 0.70),
                Band("b3", FilterType.PEAK, 10000.0, -5.1, 1.66),
            ),
            preampDb = -4.9,
        )
        val applied = OpraCatalog.fitForDevice(crampingPreset, DeviceTarget.KA15, catalogHeadroom = true)
        assertTrue(!applied.refused, applied.issues.joinToString())
        val pre = assertNotNull(applied.eq.preampDb)
        val pk96 = Preamp.maxResponseDb(applied.eq.bands, DeviceTarget.KA15.shelfForm)
        val pk48 = Preamp.maxResponseDbAtRate(applied.eq.bands, DeviceTarget.KA15.shelfForm, Dsp.REFERENCE_DAC_FS)
        assertTrue(pre + pk96 <= 1e-6, "96 kHz clipped: pre=$pre pk96=$pk96")
        assertTrue(pre + pk48 <= 1e-6, "48 kHz clipped: pre=$pre pk48=$pk48")
    }

    @Test fun `oratory1990 measurement source and Rtings target families are accurately identified`() {
        val hd600 = assertNotNull(catalog().preset("sennheiser:hd_600::oratory1990_harman_target"))
        assertEquals("oratory1990", OpraCatalog.measurementSource(hd600))
        val otherOratory = hd600.copy(id = "sennheiser:hd_800_s::oratory1990_harman_target", productName = "HD 800 S")
        val warnings = OpraCatalog.mismatchWarnings(hd600, otherOratory)
        assertTrue(warnings.none { it.code == "MEASUREMENT_UNKNOWN" || it.code == "MEASUREMENT_SOURCE" }, warnings.toString())
        assertTrue(warnings.none { it.code == "TARGET_FAMILY" || it.code == "TARGET_LABEL" }, warnings.toString())
        assertEquals(OpraCatalog.TargetFamily.HARMAN, OpraCatalog.targetFamily("Rtings/AutoEQ", "Target_Harman_IEM • Consolidated", "in_ear"))
        assertEquals(OpraCatalog.TargetFamily.RTINGS, OpraCatalog.targetFamily("Rtings/AutoEQ", "Target_Rtings_com", "in_ear"))
        assertEquals(OpraCatalog.TargetFamily.OTHER, OpraCatalog.targetFamily("Rtings/AutoEQ", "HRTF_5128_Diffuse_Field", "in_ear"))
    }
}
