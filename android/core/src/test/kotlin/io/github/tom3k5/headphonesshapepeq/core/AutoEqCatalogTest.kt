package io.github.tom3k5.headphonesshapepeq.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AutoEqCatalogTest {
    private val sampleIndex = """
        # Index
        This is a list of all equalization profiles.

        - [1MORE Aero (ANC Off)](./HypetheSonics/GRAS%20RA0045%20in-ear/1MORE%20Aero%20(ANC%20Off)) by HypetheSonics on GRAS RA0045
        - [Sennheiser HD 600](./crinacle/GRAS%2043AG-7%20over-ear/Sennheiser%20HD%20600) by crinacle on GRAS 43AG-7
        - [Sennheiser HD 600](./oratory1990/over-ear/Sennheiser%20HD%20600) by oratory1990
        - [Moondrop Aria](./Super%20Review/in-ear/Moondrop%20Aria) by Super Review
        - [Moondrop Aria](./oratory1990/in-ear/Moondrop%20Aria) by oratory1990
        - [Moondrop Chu II](./crinacle/711%20in-ear/Moondrop%20Chu%20II) by crinacle on 711
    """.trimIndent()

    @Test fun `parseIndex decodes model, source, rig, form factor and ParametricEQ URL`() {
        val entries = AutoEqCatalog.parseIndex(sampleIndex)
        assertEquals(6, entries.size)

        val aero = entries[0]
        assertEquals("1MORE Aero (ANC Off)", aero.name)
        assertEquals("HypetheSonics", aero.source)
        assertEquals("GRAS RA0045", aero.rig)
        assertEquals("in-ear", aero.formFactor)
        assertEquals(
            "https://raw.githubusercontent.com/jaakkopasanen/AutoEq/master/results/HypetheSonics/GRAS%20RA0045%20in-ear/1MORE%20Aero%20(ANC%20Off)/1MORE%20Aero%20(ANC%20Off)%20ParametricEQ.txt",
            aero.parametricEqUrl,
        )

        val hdOratory = entries[2]
        assertEquals("Sennheiser HD 600", hdOratory.name)
        assertEquals("oratory1990", hdOratory.source)
        assertEquals(null, hdOratory.rig)
        assertEquals("over-ear", hdOratory.formFactor)
    }

    @Test fun `search matches multi-word queries and ranks oratory1990 before other sources on exact match`() {
        val entries = AutoEqCatalog.parseIndex(sampleIndex)
        val results = AutoEqCatalog.search(entries, "hd 600")
        assertEquals(2, results.size)
        assertEquals("oratory1990", results[0].source)
        assertEquals("crinacle", results[1].source)

        val filtered = AutoEqCatalog.search(entries, "moondrop", sourceFilter = "crinacle")
        assertEquals(1, filtered.size)
        assertEquals("Moondrop Chu II", filtered.single().name)
    }

    @Test fun `defaultProfileName fits within 18 chars cleanly`() {
        assertEquals("Sennheiser HD 600", AutoEqCatalog.defaultProfileName("Sennheiser HD 600"))
        val compact = AutoEqCatalog.defaultProfileName("1MORE Aero (ANC Off)")
        assertEquals("1MORE Aero", compact)
        assertTrue(compact.length <= 18)

        val longName = AutoEqCatalog.defaultProfileName("Audio-Technica ATH-M50xBT2")
        assertTrue(longName.length <= 18)
    }

    @Test fun `extractModelName and pairedProfileName prioritize readable model codes over brand prefixes`() {
        assertEquals("EW300", AutoEqCatalog.extractModelName("Simgot EW300"))
        assertEquals("EW300", AutoEqCatalog.extractModelName("Simgot Audio EW300"))
        assertEquals("IE 600", AutoEqCatalog.extractModelName("Sennheiser IE 600"))
        assertEquals("DUSK", AutoEqCatalog.extractModelName("Moondrop x Crinacle DUSK"))
        assertEquals("DT 770 Pro", AutoEqCatalog.extractModelName("Beyerdynamic DT 770 Pro (250 Ohm)"))
        assertEquals("ATH-M50xBT2", AutoEqCatalog.extractModelName("Audio-Technica ATH-M50xBT2"))

        assertEquals("EW300 → IE 600", AutoEqCatalog.pairedProfileName("Simgot EW300", "Sennheiser IE 600"))
        assertEquals("ZSN Pro X → EW300 (silver)", AutoEqCatalog.pairedProfileName("KZ ZSN Pro X", "Simgot Audio EW300 (silver)"))
        assertEquals("EW300 (Harman IE)", AutoEqCatalog.targetProfileName("Simgot EW300", "Harman IE"))

        val longPair = AutoEqCatalog.pairedProfileName(
            "Audio-Technica ATH-M50xBT2",
            "Beyerdynamic DT 1990 Pro (balanced pads)",
            maxLen = 36,
        )
        assertTrue(longPair.length <= 36)
        assertEquals("ATH-M50xBT2 → DT 1990 Pro", longPair)
    }

    @Test fun `profileName and profileSubtitle match identically across Tune and Library flows`() {
        val ew300 = AutoEqCatalog.Entry("Simgot Audio EW300", "crinacle", null, "in-ear", "crinacle/in-ear/Simgot EW300")
        val ie600 = AutoEqCatalog.Entry("Sennheiser IE 600", "oratory1990", null, "in-ear", "oratory1990/in-ear/Sennheiser IE 600")

        // AutoEq Default on same headphones matches both in Tune save and Profile -> New -> AutoEQ
        assertEquals("EW300 (AutoEq)", AutoEqCatalog.profileName(ew300.name, null, "AutoEq"))
        assertEquals("Simgot Audio EW300 · crinacle", AutoEqCatalog.profileSubtitle(ew300, null, "AutoEq", isDefaultTarget = true))

        // Retargeting matches identically across flows
        assertEquals("EW300 (Harman IE 19)", AutoEqCatalog.profileName(ew300.name, null, "Harman IE 19"))
        assertEquals("Simgot Audio EW300 · Harman IE 19", AutoEqCatalog.profileSubtitle(ew300, null, "Harman IE 19", isDefaultTarget = false))

        // Simulating another model uses source → target and keeps source entry subtitle
        assertEquals("EW300 → IE 600", AutoEqCatalog.profileName(ew300.name, ie600.name, "AutoEq"))
        assertEquals("Simgot Audio EW300 · crinacle", AutoEqCatalog.profileSubtitle(ew300, ie600, "AutoEq", isDefaultTarget = true))
        // Legacy ASCII arrow profiles still parse cleanly
        assertTrue(AutoEqCatalog.hasSimulationArrow("EW300 -> IE 600"))
        assertTrue(AutoEqCatalog.hasSimulationArrow("EW300 → IE 600"))
        assertEquals(ie600, AutoEqCatalog.matchSimulatedModelName(listOf(ew300, ie600), "EW300 -> IE 600"))
        assertEquals(ie600, AutoEqCatalog.matchSimulatedModelName(listOf(ew300, ie600), "EW300 → IE 600"))
    }

    @Test fun `matchProfileSubtitle resolves exact source, retargeted target, and truncated names`() {
        val entries = AutoEqCatalog.parseIndex(sampleIndex)

        val exactSource = AutoEqCatalog.matchProfileSubtitle(entries, "Sennheiser HD 600 · crinacle")
        assertEquals("crinacle", exactSource?.source)
        assertEquals("Sennheiser HD 600", exactSource?.name)

        val targetSubtitle = AutoEqCatalog.matchProfileSubtitle(entries, "Sennheiser HD 600 · Harman OE")
        assertEquals("oratory1990", targetSubtitle?.source)

        val truncated = AutoEqCatalog.matchProfileSubtitle(entries, "1MORE Aero (ANC")
        assertEquals("1MORE Aero (ANC Off)", truncated?.name)

        assertEquals(null, AutoEqCatalog.matchProfileSubtitle(entries, ""))
        assertEquals(null, AutoEqCatalog.matchProfileSubtitle(entries, "From DAC"))
    }

    @Test fun `profileName includes mood label when target is None, retargeted, or simulated`() {
        assertEquals(
            "Deva Pro + Wokal",
            AutoEqCatalog.profileName("HiFiMAN Deva Pro", null, null, fallbackLabel = "Black Pearl", moodLabel = "Wokal"),
        )
        assertEquals(
            "EW300 (Harman IE 19) + Cieplej",
            AutoEqCatalog.profileName("Simgot Audio EW300", null, "Harman IE 19", moodLabel = "Cieplej"),
        )
        assertEquals(
            "EW300 → IE 600 + Jaśniej",
            AutoEqCatalog.profileName("Simgot Audio EW300", "Sennheiser IE 600", null, moodLabel = "Jaśniej"),
        )
        assertEquals(
            "Wokal · Black Pearl",
            AutoEqCatalog.profileName(null, null, null, fallbackLabel = "Black Pearl", moodLabel = "Wokal"),
        )
        // Truncation preserves the " + <mood>" suffix inside maxLen.
        val longName = AutoEqCatalog.profileName(
            "Audio-Technica ATH-M50xBT2 Wireless Studio Monitor",
            null,
            null,
            maxLen = 36,
            moodLabel = "Wokal",
        )
        assertTrue(longName.length <= 36)
        assertTrue(longName.endsWith(" + Wokal"), "Expected mood suffix preserved, got '$longName'")
        assertEquals("Test + Wokal", AutoEqCatalog.appendMoodSuffix("Test + Wokal", "Wokal"))
    }

    @Test
    fun `stripMoodSuffix removes trailing mood suffix cleanly and replaces moods without stacking`() {
        val moods = listOf("Cieplej", "Wokal", "Jaśniej", "Warm", "Vocal", "Bright")
        assertEquals("EW300", AutoEqCatalog.stripMoodSuffix("EW300 + Wokal", moods))
        assertEquals("Deva Pro (Harman OE)", AutoEqCatalog.stripMoodSuffix("Deva Pro (Harman OE) + Cieplej", moods))
        assertEquals("EW300", AutoEqCatalog.stripMoodSuffix("EW300 + vocal", moods))
        // Standalone mood name or unmatched suffix stays unchanged.
        assertEquals("Wokal", AutoEqCatalog.stripMoodSuffix("Wokal", moods))
        assertEquals("EW300 + Custom", AutoEqCatalog.stripMoodSuffix("EW300 + Custom", moods))
        // Replacing mood swaps instead of stacking " + Wokal + Cieplej".
        val stripped = AutoEqCatalog.stripMoodSuffix("EW300 + Wokal", moods)
        assertEquals("EW300 + Cieplej", AutoEqCatalog.appendMoodSuffix(stripped, "Cieplej"))
        // Leading "<mood> · " prefix (used when no headphones are selected) is stripped cleanly too.
        val strippedPrefix = AutoEqCatalog.stripMoodSuffix("Vocal · CrinEar Protocol Micro", moods)
        assertEquals("CrinEar Protocol Micro", strippedPrefix)
        assertEquals("CrinEar Protocol Micro + Warm", AutoEqCatalog.appendMoodSuffix(strippedPrefix, "Warm"))
    }
}
