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
}
