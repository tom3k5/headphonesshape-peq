package io.github.tom3k5.headphonesshapepeq.core

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FrMeasurementImportTest {

    private fun syntheticSquigCsv(): String = buildString {
        appendLine("frequency,raw")
        val freqs = Dsp.logFreqs(80, 20.0, 20_000.0)
        for (f in freqs) {
            // Simple synthetic V-shaped headphone curve (+4 dB bass, -3 dB upper mid)
            val db = 94.0 + (if (f < 120.0) 4.0 else 0.0) - (if (f in 1500.0..4000.0) 3.0 else 0.0)
            appendLine(String.format(java.util.Locale.US, "%.2f,%.2f", f, db))
        }
    }

    private fun syntheticRewTxt(): String = buildString {
        appendLine("* Measurement data saved by REW V5.30")
        appendLine("* Freq(Hz) SPL(dB) Phase(deg)")
        val freqs = Dsp.logFreqs(60, 20.0, 20_000.0)
        for ((i, f) in freqs.withIndex()) {
            val spl = 85.0 + if (f < 100.0) 3.0 else 0.0
            val phase = ((i * 37) % 360) - 180.0
            appendLine(String.format(java.util.Locale.US, "%.3f %.3f %.2f", f, spl, phase))
        }
    }

    private fun syntheticAsr4ColCsv(rightOffsetDb: Double): String = buildString {
        appendLine("Ch1 Frequency (Hz),Ch1 Level (dBSPL),Ch2 Frequency (Hz),Ch2 Level (dBSPL)")
        val freqs = Dsp.logFreqs(64, 20.0, 20_000.0)
        for (f in freqs) {
            val left = 94.0 + if (f < 150.0) -3.5 else 0.0
            val right = left + if (f in 800.0..2500.0) rightOffsetDb else 0.2
            appendLine(String.format(java.util.Locale.US, "%.2f,%.2f,%.2f,%.2f", f, left, f, right))
        }
    }

    private fun buildSyntheticXlsx(rows: List<List<String>>): ByteArray {
        val sharedStrings = ArrayList<String>()
        val ssIndex = HashMap<String, Int>()
        fun intern(s: String): Int = ssIndex.getOrPut(s) {
            sharedStrings += s
            sharedStrings.lastIndex
        }

        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            rows.forEachIndexed { rIdx, row ->
                append("""<row r="${rIdx + 1}">""")
                row.forEachIndexed { cIdx, cell ->
                    val colLetter = ('A' + cIdx).toString()
                    val num = cell.toDoubleOrNull()
                    if (num != null) {
                        append("""<c r="$colLetter${rIdx + 1}"><v>$cell</v></c>""")
                    } else {
                        val idx = intern(cell)
                        append("""<c r="$colLetter${rIdx + 1}" t="s"><v>$idx</v></c>""")
                    }
                }
                append("</row>")
            }
            append("</sheetData></worksheet>")
        }

        val ssXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8"?>""")
            append("""<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
            for (s in sharedStrings) {
                val esc = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                append("<si><t>$esc</t></si>")
            }
            append("</sst>")
        }

        val wbXml = """<?xml version="1.0" encoding="UTF-8"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="FR" sheetId="1" r:id="rId1"/></sheets></workbook>"""
        val relsXml = """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>"""

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            fun add(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add("xl/workbook.xml", wbXml)
            add("xl/_rels/workbook.xml.rels", relsXml)
            add("xl/sharedStrings.xml", ssXml)
            add("xl/worksheets/sheet1.xml", sheetXml)
        }
        return out.toByteArray()
    }

    @Test fun `parses squig link CSV and fits PEQ for connected DAC`() {
        val parsed = FrMeasurementImport.parse(syntheticSquigCsv().toByteArray(), "My IEM.csv")
        assertEquals(FrFileFormat.SQUIG_REW_CSV, parsed.format)
        assertEquals(FrImportMode.MEASUREMENT, parsed.defaultMode)
        assertEquals("My IEM", parsed.suggestedName)
        assertFalse(parsed.hasStereoChannels)
        assertEquals(80, parsed.points.size)

        val fitted = assertNotNull(FrMeasurementImport.fitToTarget(parsed, FrImportMode.MEASUREMENT, DeviceTarget.TRN))
        assertTrue(fitted.eq.bands.isNotEmpty())
        assertTrue(fitted.eq.bands.size <= DeviceTarget.TRN.caps.bands)
        assertTrue(fitted.rmsErrorDb < 1.5, "RMS error too high: ${fitted.rmsErrorDb}")
        val probe = Profile("id", "My IEM", bands = fitted.eq.bands, preampDb = fitted.eq.preampDb, createdAt = 0, updatedAt = 0)
        assertTrue(DeviceFit.block(DeviceTarget.TRN, probe).issues.isEmpty())
    }

    @Test fun `parses REW whitespace txt ignoring phase column`() {
        val parsed = FrMeasurementImport.parse(syntheticRewTxt().toByteArray(), "REW_Sweep.txt")
        assertEquals(FrFileFormat.SQUIG_REW_CSV, parsed.format)
        assertFalse(parsed.hasStereoChannels, "REW Phase column must not be mistaken for Right channel")
        assertEquals(60, parsed.points.size)
        assertEquals(88.0, parsed.points.first().second, 0.01)
    }

    @Test fun `parses AutoEq GraphicEQ txt as correction by default and supports both modes`() {
        val sample = Profile(
            id = "p",
            name = "Sample",
            bands = listOf(
                Band("b1", FilterType.LOW_SHELF, 105.0, 4.0, 0.71, true),
                Band("b2", FilterType.PEAK, 3000.0, -3.5, 2.0, true),
            ),
            preampDb = -4.0,
            createdAt = 0,
            updatedAt = 0,
        )
        val geqText = EqExport.graphicEqText(sample, DeviceTarget.MOONDROP_POSITION)
        val parsed = FrMeasurementImport.parse(geqText.toByteArray(), "HD 600 GraphicEQ.txt")
        assertEquals(FrFileFormat.GRAPHIC_EQ, parsed.format)
        assertEquals(FrImportMode.CORRECTION, parsed.defaultMode)
        assertEquals("HD 600", parsed.suggestedName)
        assertEquals(127, parsed.points.size)

        val asCorrection = assertNotNull(FrMeasurementImport.fitToTarget(parsed, FrImportMode.CORRECTION, DeviceTarget.TRN))
        assertTrue(asCorrection.rmsErrorDb < 0.6, "GraphicEQ correction refit RMS too high: ${asCorrection.rmsErrorDb}")

        val asMeasurement = assertNotNull(FrMeasurementImport.fitToTarget(parsed, FrImportMode.MEASUREMENT, DeviceTarget.TRN))
        assertTrue(asMeasurement.eq.bands.isNotEmpty())
    }

    @Test fun `parses ASR 4-column CSV L R, averages channels, and flags significant imbalance`() {
        val parsed = FrMeasurementImport.parse(syntheticAsr4ColCsv(rightOffsetDb = 4.2).toByteArray(), "ASR_Headphone_LR.csv")
        assertEquals(FrFileFormat.ASR_CSV_LR, parsed.format)
        assertTrue(parsed.hasStereoChannels)
        val imb = assertNotNull(parsed.imbalance)
        assertTrue(imb.significant, "4.2 dB channel mismatch should flag significant imbalance")
        assertEquals(4.2, imb.maxDiffDb, 0.15)

        val matched = FrMeasurementImport.parse(syntheticAsr4ColCsv(rightOffsetDb = 0.5).toByteArray(), "ASR_Matched.csv")
        assertFalse(assertNotNull(matched.imbalance).significant)
    }

    @Test fun `parses legacy ASR XLSX with 3-column Freq Left Right channels`() {
        val rows = buildList {
            add(listOf("Frequency (Hz)", "Left (dBSPL)", "Right (dBSPL)"))
            val freqs = Dsp.logFreqs(40, 20.0, 20_000.0)
            for (f in freqs) {
                val l = 92.0 + if (f < 100.0) -4.0 else 0.0
                val r = l + 0.6
                add(listOf(String.format(java.util.Locale.US, "%.2f", f), String.format(java.util.Locale.US, "%.2f", l), String.format(java.util.Locale.US, "%.2f", r)))
            }
        }
        val xlsxBytes = buildSyntheticXlsx(rows)
        val parsed = FrMeasurementImport.parse(xlsxBytes, "Legacy_ASR_Review.xlsx")
        assertEquals(FrFileFormat.ASR_XLSX, parsed.format)
        assertTrue(parsed.hasStereoChannels)
        assertEquals(40, parsed.points.size)
        assertEquals(88.3, parsed.points.first().second, 0.05)
        assertTrue(abs(assertNotNull(parsed.imbalance).maxDiffDb - 0.6) < 0.05)

        val fitted = assertNotNull(FrMeasurementImport.fitToTarget(parsed, FrImportMode.MEASUREMENT, DeviceTarget.TRN))
        assertTrue(fitted.eq.bands.isNotEmpty())
    }

    @Test fun `rejects empty or non-FR garbage files`() {
        assertFailsWith<IllegalArgumentException> { FrMeasurementImport.parse(ByteArray(0)) }
        assertFailsWith<IllegalArgumentException> { FrMeasurementImport.parse("hello world\nno numbers here".toByteArray()) }
    }
}
