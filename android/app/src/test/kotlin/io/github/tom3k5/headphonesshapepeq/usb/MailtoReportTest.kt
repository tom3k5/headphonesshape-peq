package io.github.tom3k5.headphonesshapepeq.usb

import io.github.tom3k5.headphonesshapepeq.core.native.UnknownReport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MailtoReportTest {

    @Test
    fun `mailtoUrl percent-encodes subject and body using percent20 and respects URI length cap`() {
        val uri = DeviceReport.mailtoUrl(
            base = "mailto:hspeq@innovibe.pl",
            subject = "[Feedback / Bug] HeadphonesShape PEQ 1.0.0",
            body = "Line 1: hello world\nLine 2: VID:PID 1234:5678",
        )
        assertTrue(uri.startsWith("mailto:hspeq@innovibe.pl?subject="))
        assertTrue("&body=" in uri)
        assertFalse("+" in uri, "mailto: must use %20 instead of + for spaces")
        assertTrue("%20" in uri)

        val hugeBody = "A".repeat(20_000)
        val truncated = DeviceReport.mailtoUrl("mailto:hspeq@innovibe.pl", "DAC report", hugeBody)
        assertTrue(truncated.length <= UnknownReport.LINK_MAX, "URI exceeded LINK_MAX: ${truncated.length}")
        assertTrue("truncated" in truncated)
    }

    @Test
    fun `reportDestinationUrl routes mailto and plain HTTPS cleanly`() {
        val mail = DeviceReport.reportDestinationUrl("mailto:hspeq@innovibe.pl", "Bug", "Body")
        assertTrue(mail.startsWith("mailto:hspeq@innovibe.pl?subject=Bug&body=Body"))

        val plain = DeviceReport.reportDestinationUrl("https://innovibe.pl/en/headphonesshape-peq/play/", "Bug", "Body")
        assertEquals("https://innovibe.pl/en/headphonesshape-peq/play/", plain)
    }

    @Test
    fun `shareFallback decodes mailto URI into readable text and preserves literal plus signs`() {
        val uri = DeviceReport.mailtoUrl(
            base = "mailto:hspeq@innovibe.pl",
            subject = "[Feedback] Gain +3.5 dB",
            body = "DAC: TRN Black Pearl\nNote: 1+1=2",
        )
        val fallback = ReportLink.shareFallback(uri)
        assertEquals("hspeq@innovibe.pl", fallback.recipient)
        assertEquals("[Feedback] Gain +3.5 dB", fallback.subject)
        assertFalse("%20" in fallback.text)
        assertTrue("To: hspeq@innovibe.pl" in fallback.text)
        assertTrue("Subject: [Feedback] Gain +3.5 dB" in fallback.text)
        assertTrue("Note: 1+1=2" in fallback.text)

        val https = ReportLink.shareFallback("https://innovibe.pl/en/headphonesshape-peq/play/")
        assertEquals(null, https.recipient)
        assertEquals(null, https.subject)
        assertEquals("https://innovibe.pl/en/headphonesshape-peq/play/", https.text)
    }
}
