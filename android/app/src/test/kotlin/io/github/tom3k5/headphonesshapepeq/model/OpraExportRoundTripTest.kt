package io.github.tom3k5.headphonesshapepeq.model

import io.github.tom3k5.headphonesshapepeq.core.ApoText
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.EqExport
import io.github.tom3k5.headphonesshapepeq.core.ExportFormat
import io.github.tom3k5.headphonesshapepeq.core.OpraCatalog
import io.github.tom3k5.headphonesshapepeq.core.Profile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OpraExportRoundTripTest {
    @Test
    fun `APO export comments keep OPRA attribution and still parse`() {
        val eq = assertNotNull(
            ApoText.parseImport(
                """
                Preamp: -3.8 dB
                Filter 1: ON PK Fc 105 Hz Gain -2.5 dB Q 0.70
                """.trimIndent(),
            ),
        )
        val profile = Profile(
            id = "p",
            name = "ZSN",
            bands = eq.bands,
            preampDb = eq.preampDb,
            createdAt = 0L,
            updatedAt = 0L,
        )
        val exported = EqExport.fileText(
            profile,
            DeviceTarget.MICRO,
            ExportFormat.APO_TXT,
            attribution = OpraCatalog.attributionLines(),
        )
        assertTrue(exported.startsWith("# OPRA"))
        assertTrue(exported.contains("CC BY-SA 4.0"))
        assertTrue(exported.contains(OpraCatalog.REPOSITORY_URI))
        val parsed = assertNotNull(Importer.parse(exported))
        assertEquals(eq.bands.size, parsed.bands.size)
        assertEquals(-3.8, parsed.preampDb)
    }
}
