package io.github.tom3k5.headphonesshapepeq.model

import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone
import io.github.tom3k5.headphonesshapepeq.core.ToneTilt
import java.nio.file.Files
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

class DraftSessionTest {

    private fun testModel(target: DeviceTarget = DeviceTarget.MICRO): Pair<AppModel, CoroutineScope> {
        val dir = Files.createTempDirectory("hs-draft-test").toFile().apply { deleteOnExit() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val names = ProfileNames(
            seeds = listOf("Warm", "Clear", "Air"),
            profile = { "Profile $it" },
            fromDac = "From DAC",
        )
        val model = AppModel(ProfileStore(dir), scope, names)
        model.protocol = target
        return model to scope
    }

    @Test
    fun `ensureDraft starts with flat bands matching active DAC band count`() {
        val (model, scope) = testModel(DeviceTarget.MICRO)
        try {
            val draft = model.ensureDraft()
            val caps = DeviceTarget.MICRO.caps
            assertEquals(caps.bands, draft.bands.size)
            assertNull(draft.preampDb)
            assertTrue(draft.bands.all { it.enabled && it.type == FilterType.PEAK && it.gainDb == 0.0 })
            assertTrue(draft.bands.all { it.freqHz in caps.freqMinHz..caps.freqMaxHz })
            assertTrue(draft.bands.all { it.q in caps.qMin..caps.qMax })
            assertFalse(model.canRevertToSent(draft))
            assertFalse(model.draftFromDac)
            assertFalse(model.draftFitted)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `syncDacDraft loads active DAC EQ when nothing was selected and resets to flat device band count at zero`() {
        val (model, scope) = testModel(DeviceTarget.MICRO)
        try {
            val hp = ProfileHeadphone(
                name = "Sennheiser HD 600",
                source = "oratory1990",
                formFactor = "over-ear",
                relativeDir = "oratory1990/data/over-ear/Sennheiser HD 600",
            )
            model.updateCurrentHeadphone(hp)

            // 1. Connected DAC holds custom EQ -> EQ tab immediately shows DAC settings and keeps headphone link.
            val dacBands = listOf(
                Band("d1", FilterType.LOW_SHELF, 105.0, 4.5, 0.71),
                Band("d2", FilterType.PEAK, 3000.0, -2.0, 1.4),
            )
            model.syncDacDraft(dacBands, preampDb = -4.5, hasCustom = true, caps = DeviceTarget.MAX.caps)
            val fromDac = model.draft!!
            assertTrue(model.draftFromDac)
            assertEquals(2, fromDac.bands.size)
            assertEquals(4.5, fromDac.bands[0].gainDb)
            assertEquals(-4.5, fromDac.preampDb)
            assertEquals(hp, fromDac.headphone)

            // 2. DAC is at position 0 (flat) -> EQ tab shows all flat bands matching connected DAC capabilities.
            model.syncDacDraft(bands = null, preampDb = null, hasCustom = false, caps = DeviceTarget.MAX.caps)
            val flatMax = model.draft!!
            assertFalse(model.draftFromDac)
            assertEquals(DeviceTarget.MAX.caps.bands, flatMax.bands.size)
            assertNull(flatMax.preampDb)
            assertTrue(flatMax.bands.all { it.gainDb == 0.0 && it.enabled })
            assertEquals(hp, flatMax.headphone)

            // 3. Switching to a different DAC before user edits updates the flat band count.
            model.syncDacDraft(bands = null, preampDb = null, hasCustom = false, caps = DeviceTarget.MICRO.caps)
            assertEquals(DeviceTarget.MICRO.caps.bands, model.draft!!.bands.size)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `manual edits in flat draft survive DAC sync and work directly with ToneTilt without simulation`() {
        val (model, scope) = testModel(DeviceTarget.MAX)
        try {
            val draft = model.ensureDraft()
            assertEquals(DeviceTarget.MAX.caps.bands, draft.bands.size)

            // Simple mode Tone Tilt works immediately on the flat bank without selecting any AutoEQ target.
            val tilted = ToneTilt.applyToBands(draft.bands, bassDb = 3.0, vocalsDb = 0.0, airDb = 0.0, caps = DeviceTarget.MAX.caps)
            assertTrue(tilted.any { abs(it.gainDb) >= 0.5 })

            // Once user edits a band, syncDacDraft must not overwrite their manual tuning.
            model.setBand(0, draft.bands[0].copy(gainDb = 2.5))
            assertTrue(model.draftEdited)
            assertTrue(model.canRevertToSent(model.draft))
            model.syncDacDraft(bands = null, preampDb = null, hasCustom = false, caps = DeviceTarget.MICRO.caps)
            assertEquals(DeviceTarget.MAX.caps.bands, model.draft!!.bands.size)
            assertEquals(2.5, model.draft!!.bands[0].gainDb)

            // clearEq on draft returns a flat device-sized band bank, never an empty list.
            model.clearEq(AppModel.DRAFT_ID)
            assertEquals(DeviceTarget.MAX.caps.bands, model.draft!!.bands.size)
            assertTrue(model.draft!!.bands.all { it.gainDb == 0.0 })
            assertNull(model.draft!!.preampDb)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `resetToFlatSession exits loaded profile and clears fitted target so EQ syncs to reset DAC`() {
        val (model, scope) = testModel(DeviceTarget.MAX)
        try {
            val loaded = model.create(
                bands = listOf(Band("p1", FilterType.PEAK, 1000.0, 5.0, 1.0)),
                preampDb = -5.0,
                name = "Saved Harman",
                open = false,
                targetId = "harman_ie_2019",
            )
            assertEquals(loaded.id, model.currentId)
            val epochBefore = model.profileLoadEpoch

            // Simulate DAC reset (factory reset or flat EQ reset) while a library profile was loaded.
            model.resetToFlatSession()
            assertNull(model.currentId)
            assertFalse(model.draftEdited)
            assertFalse(model.draftFitted)
            assertFalse(model.draftFromDac)
            assertTrue(model.profileLoadEpoch > epochBefore)

            // Subsequent DAC sync populates flat bands matching reset DAC with no active target.
            model.syncDacDraft(bands = null, preampDb = null, hasCustom = false, caps = DeviceTarget.MAX.caps)
            val resetDraft = model.effectiveProfile!!
            assertEquals(AppModel.DRAFT_ID, resetDraft.id)
            assertEquals(DeviceTarget.MAX.caps.bands, resetDraft.bands.size)
            assertTrue(resetDraft.bands.all { it.gainDb == 0.0 && it.enabled })
            assertNull(resetDraft.preampDb)
            assertNull(resetDraft.targetId)
            assertNull(resetDraft.simulatedModel)

            // Saving a manual/reset draft with no fitted target must persist targetId = null (stays "None").
            model.setBand(0, resetDraft.bands[0].copy(gainDb = 1.5))
            val savedManual = model.saveDraftToLibrary(name = "Manual DAC", targetId = null, simulatedModel = null)!!
            assertNull(savedManual.targetId)
            assertNull(savedManual.simulatedModel)
            assertEquals(1.5, savedManual.bands[0].gainDb)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `clearTargetToFlat clears target and simulation to flat DAC bands while keeping headphones`() {
        val (model, scope) = testModel(DeviceTarget.MAX)
        try {
            val hp = io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone(
                name = "Simgot EW300",
                source = "oratory1990",
                rig = "GRAS",
                formFactor = "IEM",
                relativeDir = "ew300",
            )
            model.applyFittedEq(
                bands = listOf(Band("b1", FilterType.PEAK, 1000.0, 3.0, 1.0)),
                preampDb = -3.0,
                targetName = "EW300 (Harman)",
                headphone = hp,
                targetId = "harman_ie_2019",
            )
            assertTrue(model.draftFitted)
            val epochBefore = model.profileLoadEpoch

            model.clearTargetToFlat(headphone = hp)
            assertNull(model.currentId)
            assertFalse(model.draftFitted)
            assertFalse(model.draftFromDac)
            assertTrue(model.draftEdited)
            assertTrue(model.profileLoadEpoch > epochBefore)

            val flat = model.effectiveProfile!!
            assertEquals(AppModel.DRAFT_ID, flat.id)
            assertEquals(hp, flat.headphone)
            assertNull(flat.targetId)
            assertNull(flat.simulatedModel)
            assertNull(flat.preampDb)
            assertEquals(DeviceTarget.MAX.caps.bands, flat.bands.size)
            assertTrue(flat.bands.all { it.gainDb == 0.0 && it.enabled })

            // Existing custom EQ on the DAC must not overwrite the user's explicit "None" selection.
            model.syncDacDraft(
                bands = listOf(Band("old", FilterType.PEAK, 200.0, 4.0, 1.0)),
                preampDb = -4.0,
                hasCustom = true,
                caps = DeviceTarget.MAX.caps,
            )
            assertTrue(model.effectiveProfile!!.bands.all { it.gainDb == 0.0 })
        } finally {
            scope.cancel()
        }
    }
}
