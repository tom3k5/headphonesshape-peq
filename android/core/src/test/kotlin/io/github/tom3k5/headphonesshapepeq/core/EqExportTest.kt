package io.github.tom3k5.headphonesshapepeq.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EqExportTest {
    private val sampleProfile = Profile(
        id = "p1",
        name = "Chu II -> IE 600",
        bands = listOf(
            Band("b1", FilterType.LOW_SHELF, 105.0, 4.5, 0.71, enabled = true),
            Band("b2", FilterType.PEAK, 2400.0, -3.2, 1.85, enabled = true),
            Band("b3", FilterType.HIGH_PASS, 25.0, 0.0, 0.707, enabled = false),
        ),
        preampDb = -4.5,
        createdAt = 1L,
        updatedAt = 2L,
    )

    @Test fun `easyEffectsJson outputs valid equalizer schema and band mapping`() {
        val raw = EqExport.easyEffectsJson(sampleProfile, DeviceTarget.MOONDROP_POSITION)
        val root = Json.parseToJsonElement(raw).jsonObject
        val output = root.getValue("output").jsonObject
        val order = output.getValue("plugins_order").jsonArray.map { it.jsonPrimitive.content }
        assertEquals(listOf("equalizer#0"), order)

        val eq = output.getValue("equalizer#0").jsonObject
        assertEquals(-4.5, eq.getValue("input-gain").jsonPrimitive.double, 0.01)
        assertEquals(3, eq.getValue("num-bands").jsonPrimitive.int)
        assertEquals("IIR", eq.getValue("mode").jsonPrimitive.content)

        val left = eq.getValue("left").jsonObject
        assertEquals("Lo-shelf", left.getValue("band0").jsonObject.getValue("type").jsonPrimitive.content)
        assertEquals("Bell", left.getValue("band1").jsonObject.getValue("type").jsonPrimitive.content)
        assertEquals("Hi-pass", left.getValue("band2").jsonObject.getValue("type").jsonPrimitive.content)
        assertEquals(false, left.getValue("band0").jsonObject.getValue("mute").jsonPrimitive.boolean)
        assertEquals(true, left.getValue("band2").jsonObject.getValue("mute").jsonPrimitive.boolean)
    }

    @Test fun `biquadSosText matches Dsp biquad normalized coefficients`() {
        val target = DeviceTarget.MOONDROP_POSITION
        val fs = 48_000.0
        val txt = EqExport.biquadSosText(sampleProfile, target, fs)
        val expected = Dsp.biquad(sampleProfile.bands[0], target.shelfForm, fs)

        assertTrue(txt.contains("SampleRate: 48000 Hz"))
        assertTrue(txt.contains("Preamp: -4.50 dB"))
        assertTrue(txt.contains(String.format(java.util.Locale.US, "%.12f", expected.b0)))
        assertTrue(txt.contains(String.format(java.util.Locale.US, "%.12f", expected.a1)))
        assertTrue(txt.contains("SOS 01 ON LOW_SHELF"))
        assertTrue(txt.contains("SOS 03 OFF HIGH_PASS"))
    }

    @Test fun `fileNameFor sanitizes and appends format extension`() {
        assertEquals("A B Test Filters.txt", EqExport.fileNameFor("A/B:Test", ExportFormat.APO_TXT))
        assertEquals("A B Test EasyEffects.json", EqExport.fileNameFor("A/B:Test", ExportFormat.EASYEFFECTS_JSON))
        assertEquals("A B Test Biquad SOS.txt", EqExport.fileNameFor("A/B:Test", ExportFormat.BIQUAD_SOS))
        assertEquals("A B Test GraphicEQ.txt", EqExport.fileNameFor("A/B:Test", ExportFormat.GRAPHIC_EQ))
        assertEquals("A B Test Wavelet.txt", EqExport.fileNameFor("A/B:Test", ExportFormat.WAVELET_TXT))
    }

    @Test fun `graphicEqText exports exact 127 AutoEq frequencies with preamp and round-trips`() {
        val target = DeviceTarget.MOONDROP_POSITION
        val text = EqExport.graphicEqText(sampleProfile, target)
        assertTrue(text.startsWith("GraphicEQ: 20 "))
        assertTrue(text.endsWith("\n"))
        assertEquals(1, text.trim().lines().size)

        val parsed = AutoEqTargets.parseGraphicEq(text)
        assertEquals(127, parsed.size)
        assertEquals(20.0, parsed.first().first, 1e-6)
        assertEquals(19871.0, parsed.last().first, 1e-6)

        val expected = Dsp.responseDb(sampleProfile.bands, target.shelfForm, Dsp.FreqGrid(EqExport.GRAPHIC_EQ_FREQS_HZ, 48_000.0))
        val preamp = target.shownPreamp(sampleProfile)
        for (i in parsed.indices) {
            assertEquals(EqExport.GRAPHIC_EQ_FREQS_HZ[i], parsed[i].first, 1e-6)
            assertEquals(expected[i] + preamp, parsed[i].second, 0.055)
        }
        assertTrue(!text.contains("-0.0"), "Must normalize -0.0 to 0.0")
    }

    @Test fun `fileText preserves OPRA attribution on GRAPHIC_EQ but keeps WAVELET_TXT strict single-line`() {
        val attr = listOf("# Attribution: Test Author (CC BY-SA 4.0)")
        val geq = EqExport.fileText(sampleProfile, DeviceTarget.MOONDROP_POSITION, ExportFormat.GRAPHIC_EQ, attribution = attr)
        assertTrue(geq.startsWith("# Attribution: Test Author (CC BY-SA 4.0)\nGraphicEQ: 20 "))
        assertEquals(127, AutoEqTargets.parseGraphicEq(geq).size)

        val wavelet = EqExport.fileText(sampleProfile, DeviceTarget.MOONDROP_POSITION, ExportFormat.WAVELET_TXT, attribution = attr)
        assertTrue(wavelet.startsWith("GraphicEQ: 20 "))
        assertEquals(1, wavelet.trim().lines().size)
        assertEquals("text/plain", EqExport.mimeType(ExportFormat.GRAPHIC_EQ))
        assertEquals("text/plain", EqExport.mimeType(ExportFormat.WAVELET_TXT))
    }
}
