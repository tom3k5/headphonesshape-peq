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
}
