package io.github.tom3k5.headphonesshapepeq.model

import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone
import io.github.tom3k5.headphonesshapepeq.core.ToneTilt
import java.io.File
import java.nio.file.Files
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

class DraftSessionTest {

    private fun testModel(
        target: DeviceTarget = DeviceTarget.MICRO,
        dir: File = Files.createTempDirectory("hs-draft-test").toFile().apply { deleteOnExit() },
        load: Boolean = false,
    ): Pair<AppModel, CoroutineScope> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val names = ProfileNames(
            seeds = listOf("Warm", "Clear", "Air"),
            profile = { "Profile $it" },
            fromDac = "From DAC",
        )
        val model = AppModel(
            store = ProfileStore(dir),
            scope = scope,
            names = names,
            ioDispatcher = Dispatchers.Unconfined,
            mainDispatcher = Dispatchers.Unconfined,
        )
        model.protocol = target
        if (load) model.load()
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

    @Test
    fun `no-profile state persists across restart instead of falling back to first library profile`() {
        val dir = Files.createTempDirectory("hs-no-profile-reload").toFile().apply { deleteOnExit() }
        val hd600 = ProfileHeadphone("Sennheiser HD 600", "oratory1990", null, "over-ear", "oratory1990/over-ear/Sennheiser HD 600")
        val chu2 = ProfileHeadphone("Moondrop Chu II", "crinacle", "711", "in-ear", "crinacle/711/Moondrop Chu II")

        val (first, firstScope) = testModel(DeviceTarget.MAX, dir = dir, load = true)
        try {
            assertFalse(first.loading)
            first.create(
                bands = listOf(Band("b1", FilterType.PEAK, 1000.0, 4.0, 1.0)),
                preampDb = -4.0,
                name = "HD 600 Saved",
                open = false,
                headphone = hd600,
                targetId = "harman_oe_2018",
            )
            first.create(
                bands = listOf(Band("b2", FilterType.LOW_SHELF, 105.0, 3.0, 0.71)),
                preampDb = -3.0,
                name = "Chu II Saved",
                open = false,
                headphone = chu2,
            )
            // Exit to "no profile" (e.g. after DAC flat reset) while saved profiles remain in Library.
            first.resetToFlatSession()
            first.flush()
            assertNull(first.currentId)
        } finally {
            firstScope.cancel()
        }

        val (reloaded, reloadScope) = testModel(DeviceTarget.MAX, dir = dir, load = true)
        try {
            assertFalse(reloaded.loading)
            assertFalse(reloaded.loadError)
            assertEquals(2, reloaded.profiles.size)
            assertNull(reloaded.currentId)
            assertNull(reloaded.current)
            assertNull(reloaded.draft)
            assertFalse(reloaded.draftEdited)
            assertFalse(reloaded.draftFitted)
        } finally {
            reloadScope.cancel()
        }
    }

    @Test
    fun `explicit None target and manual or fitted draft session persist across restart`() {
        val dir = Files.createTempDirectory("hs-draft-reload").toFile().apply { deleteOnExit() }
        val hd600 = ProfileHeadphone("Sennheiser HD 600", "oratory1990", null, "over-ear", "oratory1990/over-ear/Sennheiser HD 600")
        val ew300 = ProfileHeadphone("Simgot EW300", "crinacle", "711", "in-ear", "crinacle/711/Simgot EW300")

        // 1. Library has a profile for HD 600, user clears target to "None" with EW300 connected.
        val (m1, s1) = testModel(DeviceTarget.MAX, dir = dir, load = true)
        try {
            m1.create(
                bands = listOf(Band("b1", FilterType.PEAK, 2000.0, 3.5, 1.2)),
                preampDb = -3.5,
                name = "HD 600 Profile",
                open = false,
                headphone = hd600,
                targetId = "harman_oe_2018",
            )
            m1.clearTargetToFlat(headphone = ew300)
            m1.flush()
        } finally {
            s1.cancel()
        }

        // 2. Restart keeps "None" state (no profile selected), EW300 headphone, and flat draft protected from DAC sync.
        val (m2, s2) = testModel(DeviceTarget.MAX, dir = dir, load = true)
        try {
            assertNull(m2.currentId)
            assertNull(m2.current)
            val restoredNone = assertNotNull(m2.draft)
            assertEquals(AppModel.DRAFT_ID, restoredNone.id)
            assertEquals(ew300, restoredNone.headphone)
            assertNull(restoredNone.targetId)
            assertNull(restoredNone.simulatedModel)
            assertTrue(m2.draftEdited)
            assertFalse(m2.draftFitted)
            assertTrue(restoredNone.bands.all { it.gainDb == 0.0 })

            // 3. Apply a fitted AutoEQ draft without saving, then manually tweak a band and restart.
            m2.applyFittedEq(
                bands = listOf(Band("f1", FilterType.PEAK, 250.0, 2.5, 1.1)),
                preampDb = -2.5,
                targetName = "EW300 (Harman)",
                headphone = ew300,
                targetId = "harman_ie_2019",
            )
            m2.setBand(0, m2.draft!!.bands[0].copy(gainDb = 4.0))
            m2.flush()
        } finally {
            s2.cancel()
        }

        val (m3, s3) = testModel(DeviceTarget.MAX, dir = dir, load = true)
        try {
            assertNull(m3.currentId)
            val restoredFitted = assertNotNull(m3.draft)
            assertTrue(m3.draftEdited)
            assertTrue(m3.draftFitted)
            assertEquals(ew300, restoredFitted.headphone)
            assertEquals("harman_ie_2019", restoredFitted.targetId)
            assertEquals(4.0, restoredFitted.bands[0].gainDb)
            assertEquals(-2.5, restoredFitted.preampDb)

            // 4. Selecting a saved profile clears persisted draft and restores that profile on next restart.
            val savedId = m3.profiles.first().id
            m3.choose(savedId, open = true, reloadSaved = true)
            m3.flush()
        } finally {
            s3.cancel()
        }

        val (m4, s4) = testModel(DeviceTarget.MAX, dir = dir, load = true)
        try {
            assertEquals(m4.profiles.first().id, m4.currentId)
            assertNull(m4.draft)
            assertFalse(m4.draftEdited)
            assertFalse(m4.draftFitted)
        } finally {
            s4.cancel()
        }
    }

    @Test
    fun `legacy state json with lastOpen null and no draft field reloads with no profile selected`() {
        val dir = Files.createTempDirectory("hs-legacy-null-open").toFile().apply { deleteOnExit() }
        val store = ProfileStore(dir)
        val p1 = io.github.tom3k5.headphonesshapepeq.core.Profile(
            id = "legacy01",
            name = "Saved First",
            bands = listOf(Band("b1", FilterType.PEAK, 1000.0, 2.0, 1.0)),
            preampDb = -2.0,
            createdAt = 1L,
            updatedAt = 1L,
        )
        store.save(p1)
        File(dir, "state.json").writeText("""{"order":["legacy01"],"lastOpen":null,"lastBand":0,"lastSent":null,"seeded":true,"deletedIds":[]}""")

        val (reloaded, scope) = testModel(DeviceTarget.MICRO, dir = dir, load = true)
        try {
            assertFalse(reloaded.loading)
            assertFalse(reloaded.loadError)
            assertEquals(1, reloaded.profiles.size)
            assertNull(reloaded.currentId)
            assertNull(reloaded.draft)
        } finally {
            scope.cancel()
        }
    }
}
