package io.github.tom3k5.headphonesshapepeq.model

import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

class ProfileDacSyncTest {

    private fun testModel(): Pair<AppModel, CoroutineScope> {
        val dir = Files.createTempDirectory("hs-dac-sync-test").toFile().apply { deleteOnExit() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val names = ProfileNames(
            seeds = listOf("Warm", "Clear", "Air"),
            profile = { "Profile $it" },
            fromDac = "From DAC",
        )
        return AppModel(ProfileStore(dir), scope, names) to scope
    }

    @Test
    fun `changing DAC setting or headphones marks active profile edited and supports overwrite, save as new, and restore`() {
        val (model, scope) = testModel()
        try {
            val hd600 = ProfileHeadphone("Sennheiser HD 600", "oratory1990", null, "over-ear", "oratory1990/over-ear/Sennheiser HD 600")
            val chu2 = ProfileHeadphone("Moondrop Chu II", "crinacle", "711", "in-ear", "crinacle/711 in-ear/Moondrop Chu II")
            val created = model.create(
                bands = listOf(Band("b1", FilterType.PEAK, 1000.0, 2.0, 1.0)),
                preampDb = -2.0,
                name = "HD 600",
                sub = "Sennheiser HD 600 · oratory1990",
                open = false,
                headphone = hd600,
                dacSettings = mapOf("output" to 0, "filter" to 0, "gain" to 1),
            )
            assertFalse(model.canRevertToSent(created))

            // Changing a playback DAC setting marks the active profile modified.
            model.updateCurrentDacSetting("filter", 4)
            model.updateCurrentHeadphone(chu2)
            val edited = model.current!!
            assertTrue(model.canRevertToSent(edited))
            val parts = model.editedParts(edited)
            assertFalse(parts.eq)
            assertTrue(parts.headphone)
            assertTrue(parts.dacSettings)

            // Non-playback DAC settings must be ignored.
            model.updateCurrentDacSetting("brightness", 9)
            assertFalse("brightness" in model.current!!.dacSettings)

            // Saving as new creates a clean copy and reverts the original profile back to its SAVED checkpoint.
            val newProfile = model.saveChangesAsNew(created.id, "Chu II NOS")
            assertNotNull(newProfile)
            assertEquals("Chu II NOS", newProfile.name)
            assertEquals(chu2, newProfile.headphone)
            assertEquals(mapOf("output" to 0, "filter" to 4, "gain" to 1), newProfile.dacSettings)
            assertEquals("Moondrop Chu II · crinacle", newProfile.subtitle)
            assertFalse(model.canRevertToSent(newProfile))
            assertEquals(newProfile.id, model.currentId)

            val originalAfterBranch = model.byId(created.id)!!
            assertFalse(model.canRevertToSent(originalAfterBranch))
            assertEquals(hd600, originalAfterBranch.headphone)
            assertEquals(0, originalAfterBranch.dacSettings["filter"])

            // Modifying again and overwriting updates the SAVED checkpoint cleanly.
            model.choose(created.id, open = false, reloadSaved = true)
            model.updateCurrentDacSetting("output", 1)
            assertTrue(model.canRevertToSent(model.current))
            model.overwriteSent(created.id)
            assertFalse(model.canRevertToSent(model.current))
            assertEquals(1, model.current!!.dacSettings["output"])

            // Modifying and restoring reverts DAC settings and headphones to SAVED.
            model.updateCurrentDacSetting("output", 0)
            model.updateCurrentHeadphone(chu2)
            assertTrue(model.canRevertToSent(model.current))
            model.restoreSent(created.id)
            assertFalse(model.canRevertToSent(model.current))
            assertEquals(1, model.current!!.dacSettings["output"])
            assertEquals(hd600, model.current!!.headphone)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `EQ undo preserves DAC settings and headphone edits`() {
        val (model, scope) = testModel()
        try {
            val hd600 = ProfileHeadphone("Sennheiser HD 600", "oratory1990", null, "over-ear", "oratory1990/over-ear/Sennheiser HD 600")
            val p = model.create(
                bands = listOf(Band("b1", FilterType.PEAK, 1000.0, 2.0, 1.0)),
                preampDb = -2.0,
                name = "HD 600",
                open = false,
                headphone = hd600,
                dacSettings = mapOf("filter" to 0),
            )
            model.setBand(0, p.bands[0].copy(gainDb = 5.0))
            model.updateCurrentDacSetting("filter", 4)
            assertEquals(5.0, model.current!!.bands[0].gainDb)
            assertEquals(4, model.current!!.dacSettings["filter"])

            model.undo()
            assertEquals(2.0, model.current!!.bands[0].gainDb)
            assertEquals(4, model.current!!.dacSettings["filter"])
            assertTrue(model.canRevertToSent(model.current))
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `applyFittedEq switches to draft without mutating previous saved profile and bumps load epoch`() {
        val (model, scope) = testModel()
        try {
            val zsn = ProfileHeadphone("KZ ZSN Pro X", "AutoEQ", "Measured by oratory1990", "in-ear", "kz:zsn_pro_x::autoeq_oratory1990")
            val ew300 = ProfileHeadphone("Simgot Audio EW300", "AutoEQ", "Measured by Filk (silver)", "in-ear", "simgot_audio:ew300::autoeq_filk_silver")
            val saved = model.create(
                bands = listOf(Band("b1", FilterType.PEAK, 1000.0, 2.0, 1.0)),
                preampDb = -2.0,
                name = "ZSN Pro X",
                open = false,
                headphone = zsn,
                targetId = "default",
            )
            val epochBefore = model.profileLoadEpoch

            model.applyFittedEq(
                bands = listOf(Band("s1", FilterType.PEAK, 3700.0, 3.0, 2.0)),
                preampDb = -3.0,
                targetName = "ZSN Pro X → EW300",
                headphone = zsn,
                targetId = null,
                simulatedModel = ew300,
            )

            assertEquals(epochBefore + 1, model.profileLoadEpoch)
            assertEquals(null, model.currentId)
            assertEquals(ew300, model.draft?.simulatedModel)
            // Previously open saved profile must remain completely untouched
            val untouched = model.byId(saved.id)!!
            assertFalse(model.canRevertToSent(untouched))
            assertEquals(null, untouched.simulatedModel)
            assertEquals("default", untouched.targetId)
        } finally {
            scope.cancel()
        }
    }
}
