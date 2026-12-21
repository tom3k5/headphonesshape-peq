package io.github.tom3k5.headphonesshapepeq.billing

import io.github.tom3k5.headphonesshapepeq.BuildConfig
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Policy guard verifying Google Play anti-steering constraints on build flags, merged Play string
 * resources across EN/PL/ZH, and the Play-specific bundled PRIVACY.md document.
 */
class PlayPolicyGuardTest {

    private fun appSrcDir(): File {
        val candidates = listOf(
            File("src"),
            File("app/src"),
            File("android/app/src"),
        )
        return candidates.firstOrNull { File(it, "main/res/values/strings.xml").isFile }
            ?: error("Could not locate app/src from working directory ${File(".").absolutePath}")
    }

    private fun parseStrings(file: File): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val out = LinkedHashMap<String, String>()
        for (i in 0 until nodes.length) {
            val elem = nodes.item(i) as? org.w3c.dom.Element ?: continue
            val name = elem.getAttribute("name")
            if (name.isNotBlank()) out[name] = elem.textContent.orEmpty()
        }
        return out
    }

    @Test
    fun `build flags match the active distribution channel`() {
        when (BuildConfig.BUILD_TYPE) {
            "play" -> {
                assertFalse(BuildConfig.SHOW_DONATE_LINKS, "play build must disable external donate links")
                assertTrue(BuildConfig.IS_PLAY_DISTRIBUTION, "play build must enable IS_PLAY_DISTRIBUTION")
            }
            "release", "beta" -> {
                assertTrue(BuildConfig.SHOW_DONATE_LINKS)
                assertFalse(BuildConfig.IS_PLAY_DISTRIBUTION)
            }
            else -> {
                assertFalse(BuildConfig.IS_PLAY_DISTRIBUTION)
            }
        }
    }

    @Test
    fun `merged Play string resources override all 9 steering keys and contain zero forbidden links`() {
        val src = appSrcDir()
        val nonTranslatableKeys = listOf(
            "privacy_url",
            "feedback_url",
            "report_url",
            "rejected_url",
            "rejected_link",
            "source_code_url",
        )
        val localizedKeys = listOf(
            "website_url",
            "privacy_url_label",
            "support_coffee_url",
        )
        val forbiddenTokens = listOf("github.com", "ko-fi", "fdroid", "f-droid", "obtainium", "/releases")

        val mainDefault = parseStrings(File(src, "main/res/values/strings.xml"))
        val playDefault = parseStrings(File(src, "play/res/values/strings.xml"))

        for (key in nonTranslatableKeys + localizedKeys) {
            assertTrue(key in playDefault, "Missing required Play override for '$key' in src/play/res/values/strings.xml")
        }

        val locales = listOf("values", "values-pl", "values-zh")
        for (locale in locales) {
            val mainLocale = parseStrings(File(src, "main/res/$locale/strings.xml"))
            val playLocale = parseStrings(File(src, "play/res/$locale/strings.xml"))

            for (key in localizedKeys) {
                assertTrue(key in playLocale, "Missing required Play override for '$key' in src/play/res/$locale/strings.xml")
            }

            // Simulate Android resource merge for this locale in the `play` build type:
            // main default -> play default -> main locale -> play locale.
            val merged = LinkedHashMap<String, String>()
            merged.putAll(mainDefault)
            merged.putAll(playDefault)
            merged.putAll(mainLocale)
            merged.putAll(playLocale)

            for ((key, value) in merged) {
                val lower = value.lowercase()
                for (token in forbiddenTokens) {
                    assertFalse(
                        token in lower,
                        "Forbidden token '$token' leaked into merged play/$locale string '$key' = '$value'",
                    )
                }
            }
            assertFalse("github" in merged.getValue("privacy_url_label").lowercase(), "privacy_url_label in play/$locale still mentions GitHub")
            assertFalse("github" in merged.getValue("rejected_link").lowercase(), "rejected_link in play/$locale still mentions GitHub")
            assertEquals("", merged.getValue("source_code_url"), "source_code_url must be empty in play/$locale")
            assertEquals("", merged.getValue("support_coffee_url"), "support_coffee_url must be empty in play/$locale")
            assertTrue(
                "google play billing" in merged.getValue("privacy_minimal_body").lowercase(),
                "privacy_minimal_body in play/$locale must disclose Google Play Billing",
            )
            val expectedPlayWebsite = if (locale == "values-pl") {
                "https://innovibe.pl/headphonesshape-peq/play/"
            } else {
                "https://innovibe.pl/en/headphonesshape-peq/play/"
            }
            assertEquals(expectedPlayWebsite, merged.getValue("website_url"), "play/$locale must point to its dedicated Play product page")
            assertEquals("https://innovibe.pl/en/headphonesshape-peq/privacy/", merged.getValue("privacy_url"))
        }
    }

    @Test
    fun `FOSS and non-Play string resources point to the main product pages`() {
        val src = appSrcDir()
        val mainDefault = parseStrings(File(src, "main/res/values/strings.xml"))
        val mainPl = parseStrings(File(src, "main/res/values-pl/strings.xml"))
        val mainZh = parseStrings(File(src, "main/res/values-zh/strings.xml"))

        assertEquals("https://innovibe.pl/en/headphonesshape-peq/", mainDefault.getValue("website_url"))
        assertEquals("https://innovibe.pl/headphonesshape-peq/", mainPl.getValue("website_url"))
        assertEquals("https://innovibe.pl/en/headphonesshape-peq/", mainZh.getValue("website_url"))
        assertEquals("https://github.com/tom3k5/headphonesshape-peq/blob/main/PRIVACY.md", mainDefault.getValue("privacy_url"))
    }

    @Test
    fun `Play bundled PRIVACY_PLAY document is free of steering links and discloses Play Billing`() {
        val src = appSrcDir()
        val privacyPlay = File(src, "play/PRIVACY_PLAY.md")
        assertTrue(privacyPlay.isFile, "src/play/PRIVACY_PLAY.md must exist")
        val text = privacyPlay.readText()
        val lower = text.lowercase()
        for (token in listOf("github.com", "ko-fi", "fdroid", "f-droid", "obtainium", "/releases")) {
            assertFalse(token in lower, "Forbidden token '$token' found in PRIVACY_PLAY.md")
        }
        assertTrue("google play billing" in lower, "PRIVACY_PLAY.md must disclose Google Play Billing")
    }

    @Test
    fun `Play billing gateway initializes startConnection and uses non-deprecated productsList`() {
        val src = appSrcDir()
        val gateway = File(src, "play/kotlin/io/github/tom3k5/headphonesshapepeq/billing/PlatformBillingGateway.kt")
        assertTrue(gateway.isFile, "Play PlatformBillingGateway.kt must exist")
        val code = gateway.readText()
        assertTrue("startConnection(" in code, "PlayBillingGateway must call BillingClient.startConnection()")
        assertTrue("productsList" in code, "PlayBillingGateway must use Purchase.productsList (Billing Library 9)")
        assertFalse(".products)" in code || ".products " in code, "PlayBillingGateway must not use deprecated Purchase.products")
    }
}
