package io.github.tom3k5.headphonesshapepeq.model

import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

class ChooseReloadTest {

    private fun testModel(): Pair<AppModel, CoroutineScope> {
        val dir = Files.createTempDirectory("hs-choose-test").toFile().apply { deleteOnExit() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val names = ProfileNames(
            seeds = listOf("Warm", "Clear", "Air"),
            profile = { "Profile $it" },
            fromDac = "From DAC",
        )
        return AppModel(ProfileStore(dir), scope, names) to scope
    }

    @Test
    fun `selecting the current profile again in Library reloads saved EQ after unsaved edits`() {
        val (model, scope) = testModel()
        try {
            val savedBands = listOf(
                Band("b1", FilterType.LOW_SHELF, 105.0, 4.0, 0.71),
                Band("b2", FilterType.PEAK, 2000.0, -2.5, 1.2),
            )
            val created = model.create(bands = savedBands, preampDb = -4.0, name = "EW300", open = false)
            model.selectBand(1)

            // Simulate user tweaking EQ without saving.
            model.setBand(1, created.bands[1].copy(gainDb = 3.0))
            model.setPreamp(-6.0)
            assertTrue(model.canRevertToSent(model.current))
            assertEquals(3.0, model.current!!.bands[1].gainDb)
            assertEquals(-6.0, model.current!!.preampDb)

            // Tapping the profile again in Library must reload saved settings and reset selection.
            model.choose(created.id, open = true, reloadSaved = true)

            assertFalse(model.canRevertToSent(model.current))
            assertEquals(-2.5, model.current!!.bands[1].gainDb)
            assertEquals(-4.0, model.current!!.preampDb)
            assertEquals(0, model.selectedBand)
            assertEquals(Page.TUNE, model.pageRequest)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `switching profiles in Library and coming back reloads previously unsaved profile while non-library choose preserves state`() {
        val (model, scope) = testModel()
        try {
            val first = model.create(
                bands = listOf(Band("b1", FilterType.PEAK, 1000.0, 2.0, 1.0)),
                preampDb = null,
                name = "First",
                open = false,
            )
            val second = model.create(
                bands = listOf(Band("b2", FilterType.PEAK, 4000.0, -3.0, 1.0)),
                preampDb = -1.0,
                name = "Second",
                open = false,
            )

            model.choose(first.id, open = false, reloadSaved = true)
            model.setBand(0, model.current!!.bands[0].copy(gainDb = 7.0))
            assertTrue(model.canRevertToSent(model.current))

            // Non-library choose (e.g. DAC background sync) leaves unsaved edits intact.
            model.choose(second.id, open = false, reloadSaved = false)
            model.choose(first.id, open = false, reloadSaved = false)
            assertEquals(7.0, model.current!!.bands[0].gainDb)

            // Library selection reloads saved curve cleanly.
            model.choose(second.id, open = true, reloadSaved = true)
            model.choose(first.id, open = true, reloadSaved = true)
            assertFalse(model.canRevertToSent(model.current))
            assertEquals(2.0, model.current!!.bands[0].gainDb)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `markSent preserves saved checkpoint so profile selection and restore still recover original EQ`() {
        val (model, scope) = testModel()
        try {
            val created = model.create(
                bands = listOf(
                    Band("b1", FilterType.PEAK, 100.0, 3.0, 1.0),
                    Band("b2", FilterType.PEAK, 1000.0, -2.0, 1.0),
                ),
                preampDb = -3.0,
                name = "Reference",
                open = false,
            )
            // Drag all mixer sliders all the way down and send to DAC.
            model.setBand(0, model.current!!.bands[0].copy(gainDb = -10.0))
            model.setBand(1, model.current!!.bands[1].copy(gainDb = -10.0))
            model.markSent(model.current!!)

            assertEquals(created.id, model.lastSentId)
            assertTrue(model.canRevertToSent(model.current))

            // Tapping the profile in Library (or Restore) recovers the original saved EQ cleanly.
            val epochBefore = model.profileLoadEpoch
            model.choose(created.id, open = true, reloadSaved = true)
            assertTrue(model.profileLoadEpoch > epochBefore)
            assertFalse(model.canRevertToSent(model.current))
            assertEquals(3.0, model.current!!.bands[0].gainDb)
            assertEquals(-2.0, model.current!!.bands[1].gainDb)
            assertEquals(-3.0, model.current!!.preampDb)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `zeroAllBands and resetToFlatSession cleanly reset slammed mixer sliders`() {
        val (model, scope) = testModel()
        try {
            val created = model.create(
                bands = listOf(
                    Band("b1", FilterType.PEAK, 100.0, -10.0, 1.0),
                    Band("b2", FilterType.PEAK, 1000.0, -10.0, 1.0, enabled = false),
                ),
                preampDb = -5.0,
                name = "Slammed",
                open = false,
            )
            assertTrue(model.hasNonFlatEq(model.current!!))
            model.zeroAllBands(created.id)
            assertFalse(model.hasNonFlatEq(model.current!!))
            assertTrue(model.current!!.bands.all { it.gainDb == 0.0 && it.enabled })
            assertEquals(null, model.current!!.preampDb)

            // Undo brings back the previous state in one step.
            model.undo()
            assertEquals(-10.0, model.current!!.bands[0].gainDb)

            // resetToFlatSession reverts unsaved edits on the active profile and opens a clean flat session.
            model.setBand(0, model.current!!.bands[0].copy(gainDb = -6.0))
            model.resetToFlatSession()
            assertEquals(null, model.currentId)
            assertEquals(null, model.effectiveProfile)
            assertEquals(-10.0, model.byId(created.id)!!.bands[0].gainDb)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `targetId and simulatedModel survive saveDraftToLibrary, reloadSaved, and library backup roundtrip`() {
        val (model, scope) = testModel()
        try {
            val deva = io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone(
                name = "HiFiMAN Deva Pro",
                source = "crinacle",
                rig = "GRAS 43AG-7",
                formFactor = "over-ear",
                relativeDir = "crinacle/over-ear/HiFiMAN Deva Pro",
            )
            val ew300 = io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone(
                name = "Simgot EW300",
                source = "crinacle",
                rig = "711",
                formFactor = "in-ear",
                relativeDir = "crinacle/in-ear/Simgot EW300",
            )
            model.applyFittedEq(listOf(Band("b1", FilterType.PEAK, 200.0, 2.5, 1.0)), -2.5, "Deva Pro (HMS Harman OE)")
            val withTarget = model.saveDraftToLibrary(
                name = "Deva Pro (HMS Harman OE)",
                subtitle = "HiFiMAN Deva Pro · HMS Harman OE",
                headphone = deva,
                targetId = io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets.HMS_HARMAN_OE.id,
                simulatedModel = null,
            )!!
            assertEquals("hms-harman-oe", withTarget.targetId)
            assertEquals(null, withTarget.simulatedModel)

            model.applyFittedEq(listOf(Band("b2", FilterType.PEAK, 3000.0, -3.0, 1.4)), -1.0, "Deva Pro -> EW300")
            val withSim = model.saveDraftToLibrary(
                name = "Deva Pro -> EW300",
                subtitle = "HiFiMAN Deva Pro · crinacle",
                headphone = deva,
                targetId = null,
                simulatedModel = ew300,
            )!!
            assertEquals(null, withSim.targetId)
            assertEquals(ew300, withSim.simulatedModel)

            // Reloading the target profile preserves its stored targetId and clears simulatedModel
            model.choose(withTarget.id, open = true, reloadSaved = true)
            assertEquals("hms-harman-oe", model.current!!.targetId)
            assertEquals(null, model.current!!.simulatedModel)

            // Reverting via restoreSent after an edit preserves targetId & simulatedModel
            model.setBand(0, model.current!!.bands[0].copy(gainDb = -5.0))
            assertTrue(model.canRevertToSent(model.current))
            model.restoreSent(withTarget.id)
            assertFalse(model.canRevertToSent(model.current))
            assertEquals("hms-harman-oe", model.current!!.targetId)
            assertEquals(null, model.current!!.simulatedModel)

            // Backup & restore roundtrip preserves targetId and simulatedModel
            val entries = listOf(
                io.github.tom3k5.headphonesshapepeq.core.LibraryEntry(withTarget),
                io.github.tom3k5.headphonesshapepeq.core.LibraryEntry(withSim),
            )
            val encoded = io.github.tom3k5.headphonesshapepeq.core.LibraryFile.encode(entries, "1.0.0", 0L)
            val decoded = io.github.tom3k5.headphonesshapepeq.core.LibraryFile.decode(encoded) as io.github.tom3k5.headphonesshapepeq.core.LibraryRead.Library
            val restoredTarget = decoded.entries.first { it.profile.name == "Deva Pro (HMS Harman OE)" }
            val restoredSim = decoded.entries.first { it.profile.name == "Deva Pro -> EW300" }
            assertEquals("hms-harman-oe", restoredTarget.profile.targetId)
            assertEquals("hms-harman-oe", restoredTarget.saved?.targetId)
            assertEquals(ew300, restoredSim.profile.simulatedModel)
            assertEquals(ew300, restoredSim.saved?.simulatedModel)
        } finally {
            scope.cancel()
        }
    }
}
