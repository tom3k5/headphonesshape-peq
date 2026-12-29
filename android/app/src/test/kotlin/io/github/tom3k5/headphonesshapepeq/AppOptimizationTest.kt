package io.github.tom3k5.headphonesshapepeq

import io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.DeviceFit
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.model.EqState
import io.github.tom3k5.headphonesshapepeq.model.HistoryFile
import io.github.tom3k5.headphonesshapepeq.model.ImportFile
import io.github.tom3k5.headphonesshapepeq.model.Importer
import io.github.tom3k5.headphonesshapepeq.model.ProfileHistory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.serialization.json.Json

class AppOptimizationTest {

    @Test
    fun `ImportFile decode strips UTF-8 BOM and decodes UTF-16LE and UTF-16BE cleanly`() {
        val sample = "Preamp: -3.0 dB\nFilter 1: ON PK Fc 1000 Hz Gain 2.5 dB Q 1.20\n"

        assertEquals("", ImportFile.decode(ByteArray(0)))
        assertEquals(sample, ImportFile.decode(sample.toByteArray(Charsets.UTF_8)))

        val utf8Bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + sample.toByteArray(Charsets.UTF_8)
        assertEquals(sample, ImportFile.decode(utf8Bom))

        val utf16LeBom = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + sample.toByteArray(Charsets.UTF_16LE)
        assertEquals(sample, ImportFile.decode(utf16LeBom))

        val utf16BeBom = byteArrayOf(0xFE.toByte(), 0xFF.toByte()) + sample.toByteArray(Charsets.UTF_16BE)
        assertEquals(sample, ImportFile.decode(utf16BeBom))

        val parsed = assertNotNull(Importer.parse(ImportFile.decode(utf8Bom)))
        assertEquals(-3.0, parsed.preampDb)
        assertEquals(1, parsed.bands.size)
        assertEquals(1000.0, parsed.bands[0].freqHz)

        val incoming = ImportFile.fromText(ImportFile.decode(utf8Bom), "My IEM Filters.txt")
        assertEquals("MY IEM", incoming.name)
        assertNotNull(incoming.eq)
        assertNull(incoming.error)
    }

    @Test
    fun `Importer fit preserves native profile intent and clamps WalkPlay bands cleanly`() {
        val text = """
            Preamp: -4.25 dB
            Filter 1: ON PK Fc 100 Hz Gain 3.0 dB Q 1.40
            Filter 2: ON PK Fc 500 Hz Gain 0.0 dB Q 1.00
        """.trimIndent()
        val parsed = assertNotNull(Importer.parse(text))

        val (ka15, ka15Note) = Importer.fit(parsed, DeviceTarget.KA15)
        assertNull(ka15Note)
        assertEquals(-4.25, ka15.preampDb)
        assertEquals(2, ka15.bands.size)

        val (micro, _) = Importer.fit(parsed, DeviceTarget.MICRO)
        assertEquals(-5.0, micro.preampDb)
        assertEquals(2, micro.bands.size)

        val (dawnPro2, dawnNote) = Importer.fit(parsed, DeviceTarget.DAWN_PRO_2)
        assertNull(dawnNote)
        assertEquals(-4.25, dawnPro2.preampDb)
        assertEquals(2, dawnPro2.bands.size)
    }

    @Test
    fun `HistoryFile serialization round-trips EqState and ProfileHistory`() {
        val history = HistoryFile(
            profiles = mapOf(
                "p1" to ProfileHistory(
                    undo = listOf(EqState(listOf(Band("b1", FilterType.PEAK, 1000.0, 2.0, 1.0)), -2.0)),
                    redo = emptyList(),
                    sent = EqState(listOf(Band("b1", FilterType.PEAK, 1000.0, 2.5, 1.0)), -3.0),
                ),
            ),
        )
        val encoded = Json.encodeToString(HistoryFile.serializer(), history)
        val decoded = Json.decodeFromString(HistoryFile.serializer(), encoded)
        assertEquals(history, decoded)
    }

    @Test
    fun `AutoEq retarget to FLAT followed by Importer fit has no send-blocking issues`() {
        val baseEq = assertNotNull(Importer.parse("""
            Preamp: -6.5 dB
            Filter 1: ON LSC Fc 105 Hz Gain 5.5 dB Q 0.70
            Filter 2: ON PK Fc 220 Hz Gain -2.4 dB Q 1.10
            Filter 3: ON PK Fc 1800 Hz Gain 4.0 dB Q 1.80
            Filter 4: ON PK Fc 3200 Hz Gain -4.5 dB Q 2.50
            Filter 5: ON HSC Fc 8000 Hz Gain 6.0 dB Q 0.70
        """.trimIndent()))
        val grid = AutoEqTargets.TARGET_GRID
        val baseCurve = AutoEqTargets.evaluateTargetOnGrid(listOf(20.0 to -1.6, 1000.0 to 0.0, 3000.0 to 7.8, 20000.0 to 0.0), bassGainDb = 8.0, grid = grid)
        val flatCurve = AutoEqTargets.evaluateTargetOnGrid(listOf(20.0 to 0.0, 20000.0 to 0.0), bassGainDb = 0.0, grid = grid)

        val targets = listOf(
            DeviceTarget.MICRO,
            DeviceTarget.MAX,
            DeviceTarget.TRN,
            DeviceTarget.KA15,
            DeviceTarget.K13,
            DeviceTarget.DAWN_PRO_2,
            DeviceTarget.MOONDROP_POSITION,
            DeviceTarget.EPZ_TP65,
            DeviceTarget.JCALLY_JM12,
            DeviceTarget.FOSI_DS3,
            DeviceTarget.AFUL_EMBER_01,
        )
        for (target in targets) {
            if (target.readOnly) continue
            val retargeted = assertNotNull(AutoEqTargets.retarget(baseEq, baseCurve, flatCurve, target), "Null retarget for ${target.caps.name}")
            val (fitted, _) = Importer.fit(retargeted.eq, target)
            val shelfStep = target.highShelfStepDb
            val normalized = fitted.bands.map { b ->
                val g = if (b.type == FilterType.HIGH_SHELF && shelfStep != null && b.gainDb.isFinite()) {
                    Math.round(b.gainDb / shelfStep) * shelfStep
                } else b.gainDb
                if (b.type == FilterType.LOW_PASS || b.type == FilterType.HIGH_PASS) b.copy(gainDb = 0.0) else b.copy(gainDb = g)
            }
            val profile = Profile("draft", "Flat", bands = normalized, preampDb = fitted.preampDb, createdAt = 0, updatedAt = 0)
            val issues = DeviceFit.block(target, profile).issues
            assertEquals(emptyList(), issues, "Unexpected issues for ${target.caps.name}: $issues")
        }
    }
}
