package io.github.tom3k5.headphonesshapepeq.model

import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.Profile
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
            assertFalse(model.canRevertToSent(flat))

            // Applying a mood or pass filter enables save; returning to flat neutral disables it again.
            val vocalTilt = io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt(-0.5, 2.0, 0.5)
            model.update(AppModel.DRAFT_ID) { it.copy(toneTilt = vocalTilt) }
            assertTrue(model.canRevertToSent(model.effectiveProfile))
            model.update(AppModel.DRAFT_ID) { it.copy(toneTilt = null) }
            assertFalse(model.canRevertToSent(model.effectiveProfile))
            model.update(AppModel.DRAFT_ID) {
                it.copy(bands = it.bands.mapIndexed { i, b -> if (i == 0) b.copy(type = FilterType.LOW_PASS) else b })
            }
            assertTrue(model.canRevertToSent(model.effectiveProfile))
            model.update(AppModel.DRAFT_ID) {
                it.copy(bands = it.bands.mapIndexed { i, b -> if (i == 0) b.copy(type = FilterType.PEAK) else b })
            }
            assertFalse(model.canRevertToSent(model.effectiveProfile))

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

    @Test
    fun `saveDraftToLibrary never resurrects stale simulatedModel or targetId and supports fallbackProfile`() {
        val (model, scope) = testModel(DeviceTarget.TRN)
        try {
            val hp = ProfileHeadphone("HiFiMAN Deva Pro", "oratory1990", "GRAS", "over-ear", "oratory1990/deva-pro")
            val sim = ProfileHeadphone("Sennheiser HD 600", "oratory1990", "GRAS", "over-ear", "oratory1990/hd600")
            model.applyFittedEq(
                bands = listOf(Band("b1", FilterType.PEAK, 1000.0, 2.0, 1.0)),
                preampDb = -2.0,
                targetName = "Deva Pro → HD 600",
                headphone = hp,
                targetId = "harman_oe_2018",
                simulatedModel = sim,
            )
            // Explicit null arguments must save null rather than resurrecting old draft fields.
            val saved = model.saveDraftToLibrary(
                name = "Deva Pro + Wokal",
                subtitle = "HiFiMAN Deva Pro · oratory1990",
                headphone = hp,
                targetId = null,
                simulatedModel = null,
            )
            assertNotNull(saved)
            assertNull(saved.targetId)
            assertNull(saved.simulatedModel)
            assertNull(saved.simulationTargetDelta)
            assertEquals("Deva Pro + Wokal", saved.name)

            // Fallback profile allows saving even if draft was cleared while the dialog was open.
            assertNull(model.draft)
            val fallback = saved.copy(id = AppModel.DRAFT_ID, name = "")
            val fromFallback = model.saveDraftToLibrary(
                name = "Deva Pro + Cieplej",
                headphone = hp,
                targetId = null,
                simulatedModel = null,
                fallbackProfile = fallback,
            )
            assertNotNull(fromFallback)
            assertEquals("Deva Pro + Cieplej", fromFallback.name)
            assertNull(fromFallback.simulatedModel)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `toneTilt and toneBaseBands survive save, saveChangesAsNew, overwriteSent, undo, and clear on manual edit`() {
        val (model, scope) = testModel(DeviceTarget.TRN)
        try {
            val base = listOf(Band("b1", FilterType.PEAK, 1000.0, 1.5, 1.0))
            val vocalTilt = io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt(-0.5, 2.0, 0.5)
            model.ensureDraft()
            model.update(AppModel.DRAFT_ID) {
                it.copy(
                    bands = listOf(Band("b1", FilterType.PEAK, 1000.0, 3.0, 1.0)),
                    preampDb = -2.0,
                    toneTilt = vocalTilt,
                    toneBaseBands = base,
                )
            }
            val saved = model.saveDraftToLibrary(name = "Simgot EW300 + Wokal", targetId = null, simulatedModel = null)!!
            assertEquals(vocalTilt, saved.toneTilt)
            assertEquals(base, saved.toneBaseBands)
            assertEquals(vocalTilt, model.current?.toneTilt)

            // Change mood to Warm -> saveChangesAsNew preserves Warm on new profile and Vocal on old profile.
            val warmTilt = io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt(2.5, -0.5, -1.0)
            model.update(saved.id) { it.copy(toneTilt = warmTilt) }
            assertTrue(model.canRevertToSent(model.current))
            val asNew = model.saveChangesAsNew(saved.id, "Simgot EW300 + Cieplej")!!
            assertEquals(warmTilt, asNew.toneTilt)
            assertEquals(vocalTilt, model.byId(saved.id)?.toneTilt)

            // Manual band edit clears toneTilt and toneBaseBands; undo restores them.
            model.setBand(0, asNew.bands[0].copy(gainDb = 4.0))
            assertNull(model.current?.toneTilt)
            assertNull(model.current?.toneBaseBands)
            model.undo()
            assertEquals(warmTilt, model.current?.toneTilt)
            assertEquals(base, model.current?.toneBaseBands)

            // overwriteSent checkpoints the updated tilt.
            val brightTilt = io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt(-0.5, 0.5, 2.5)
            model.update(asNew.id) { it.copy(toneTilt = brightTilt) }
            model.overwriteSent(asNew.id)
            assertFalse(model.canRevertToSent(model.current))
            assertEquals(brightTilt, model.current?.toneTilt)

            // Library backup roundtrip preserves toneTilt and toneBaseBands.
            val entries = listOf(io.github.tom3k5.headphonesshapepeq.core.LibraryEntry(model.current!!))
            val encoded = io.github.tom3k5.headphonesshapepeq.core.LibraryFile.encode(entries, "1.0.0", 0L)
            val decoded = io.github.tom3k5.headphonesshapepeq.core.LibraryFile.decode(encoded) as io.github.tom3k5.headphonesshapepeq.core.LibraryRead.Library
            assertEquals(brightTilt, decoded.entries.single().profile.toneTilt)
            assertEquals(base, decoded.entries.single().profile.toneBaseBands)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `canSaveOnTune follows flat, loaded-profile, and DAC-baseline rules without cross-library blocking`() {
        val (model, scope) = testModel(DeviceTarget.TRN, load = true)
        try {
            val caps = DeviceTarget.TRN.caps
            val warmTilt = io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt(2.5, -0.5, -1.0)
            val vocalTilt = io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt(-0.5, 2.0, 0.5)
            val brightTilt = io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt(-0.5, 0.5, 2.5)
            val initialFlat = model.ensureDraft().bands

            // 1. Fresh flat draft (Neutral) cannot be saved.
            assertFalse(model.canSaveOnTune(model.effectiveProfile))

            // 2. Switching Neutral -> Vocal -> save creates a saved profile that is now unmodified.
            val vocalBands = ToneTilt.applyToBands(initialFlat, vocalTilt.bassDb, vocalTilt.vocalsDb, vocalTilt.airDb, caps)
            model.update(AppModel.DRAFT_ID) {
                it.copy(bands = vocalBands, preampDb = null, toneTilt = vocalTilt, toneBaseBands = null)
            }
            assertTrue(model.canSaveOnTune(model.effectiveProfile))

            val savedVocal = model.saveDraftToLibrary(name = "EW300 + Wokal", targetId = null, simulatedModel = null)!!
            assertFalse(model.canRevertToSent(model.current))
            assertFalse(model.canSaveOnTune(model.current))

            // Also save Warm and Bright profiles in Library to verify cross-library profiles never block saving.
            val warmBands = ToneTilt.applyToBands(model.flatBandsForDevice(caps), warmTilt.bassDb, warmTilt.vocalsDb, warmTilt.airDb, caps)
            val brightBands = ToneTilt.applyToBands(model.flatBandsForDevice(caps), brightTilt.bassDb, brightTilt.vocalsDb, brightTilt.airDb, caps)
            model.create(warmBands, preampDb = null, name = "EW300 + Cieplej", open = false, toneTilt = warmTilt)
            model.create(brightBands, preampDb = null, name = "EW300 + Jaśniej", open = false, toneTilt = brightTilt)

            // 3. Re-open saved Vocal profile: Neutral -> false, back to Vocal with fresh band IDs -> false.
            model.choose(savedVocal.id, reloadSaved = true)
            assertFalse(model.canSaveOnTune(model.current))
            model.update(savedVocal.id) {
                it.copy(bands = model.flatBandsForDevice(caps), preampDb = null, toneTilt = null, toneBaseBands = null)
            }
            assertTrue(model.canRevertToSent(model.current))
            assertTrue(model.editedParts(model.current).eq)
            assertFalse(model.canSaveOnTune(model.current))

            val vocalFresh = ToneTilt.applyToBands(model.flatBandsForDevice(caps), vocalTilt.bassDb, vocalTilt.vocalsDb, vocalTilt.airDb, caps)
            model.update(savedVocal.id) {
                it.copy(bands = vocalFresh, preampDb = null, toneTilt = vocalTilt, toneBaseBands = null)
            }
            assertFalse(model.canRevertToSent(model.current))
            assertFalse(model.editedParts(model.current).eq)
            assertFalse(model.canSaveOnTune(model.current))
            assertEquals(AppModel.SentChange.AlreadyThere, model.overwriteSent(savedVocal.id))

            // Switching saved Vocal to Warm MUST stay saveable even though another Warm profile exists in Library.
            val warmFresh = ToneTilt.applyToBands(model.flatBandsForDevice(caps), warmTilt.bassDb, warmTilt.vocalsDb, warmTilt.airDb, caps)
            model.update(savedVocal.id) {
                it.copy(bands = warmFresh, preampDb = null, toneTilt = warmTilt, toneBaseBands = null)
            }
            assertTrue(model.canSaveOnTune(model.current))

            // 4. Flat draft: Neutral -> false; Warm, Vocal, Bright, or custom slider -> true even with matching Library profiles.
            model.clearTargetToFlat()
            assertFalse(model.canSaveOnTune(model.effectiveProfile))

            for (tilt in listOf(warmTilt, vocalTilt, brightTilt)) {
                val bands = ToneTilt.applyToBands(model.flatBandsForDevice(caps), tilt.bassDb, tilt.vocalsDb, tilt.airDb, caps)
                model.update(AppModel.DRAFT_ID) {
                    it.copy(bands = bands, preampDb = null, toneTilt = tilt, toneBaseBands = null)
                }
                assertTrue(model.canSaveOnTune(model.effectiveProfile), "Expected Save enabled for tilt=$tilt")
            }

            // Custom slider tilt -> true.
            val customTilt = io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt(1.5, -0.5, 0.0)
            val customBands = ToneTilt.applyToBands(model.flatBandsForDevice(caps), customTilt.bassDb, customTilt.vocalsDb, customTilt.airDb, caps)
            model.update(AppModel.DRAFT_ID) {
                it.copy(bands = customBands, preampDb = null, toneTilt = customTilt, toneBaseBands = null)
            }
            assertTrue(model.canSaveOnTune(model.effectiveProfile))

            // Back to Neutral (flat) -> false.
            model.update(AppModel.DRAFT_ID) {
                it.copy(bands = model.flatBandsForDevice(caps), preampDb = null, toneTilt = null, toneBaseBands = null)
            }
            assertFalse(model.canSaveOnTune(model.effectiveProfile))
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `DAC-loaded draft blocks save until EQ or DAC settings change and restores baseline across reload`() {
        val dir = Files.createTempDirectory("hs-dac-baseline-test").toFile().apply { deleteOnExit() }
        val (m1, s1) = testModel(DeviceTarget.TRN, dir = dir, load = true)
        val dacBands = listOf(
            Band("d1", FilterType.LOW_SHELF, 105.0, 3.0, 0.71),
            Band("d2", FilterType.PEAK, 1000.0, -1.5, 1.0),
        )
        try {
            val hp = ProfileHeadphone("EW300", "oratory1990", "GRAS", "IEM", "ew300")
            // Unmodified DAC draft via syncDacDraft -> Save disabled.
            m1.syncDacDraft(dacBands, preampDb = -3.0, hasCustom = true, caps = DeviceTarget.TRN.caps)
            assertNotNull(m1.draftBaseline)
            assertFalse(m1.canSaveOnTune(m1.effectiveProfile))

            // Selecting headphones alone does not enable Save for an unmodified DAC curve.
            m1.updateCurrentHeadphone(hp)
            assertFalse(m1.canSaveOnTune(m1.effectiveProfile))
            m1.flush()
        } finally {
            s1.cancel()
        }

        // Reload persists draftBaseline.
        val (m2, s2) = testModel(DeviceTarget.TRN, dir = dir, load = true)
        try {
            assertNotNull(m2.draftBaseline)
            assertFalse(m2.canSaveOnTune(m2.effectiveProfile))

            // Editing a band enables Save; undo returns to baseline -> Save disabled again.
            val original = m2.effectiveProfile!!.bands[0]
            m2.setBand(0, original.copy(gainDb = 4.5))
            assertTrue(m2.canSaveOnTune(m2.effectiveProfile))
            m2.undo()
            assertFalse(m2.canSaveOnTune(m2.effectiveProfile))

            // Applying Tone Tilt on top enables Save; returning exact DAC curve + neutral tilt disables Save.
            val vocalTilt = io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt(-0.5, 2.0, 0.5)
            val baseBands = m2.effectiveProfile!!.bands
            val tilted = ToneTilt.applyToBands(baseBands, vocalTilt.bassDb, vocalTilt.vocalsDb, vocalTilt.airDb, DeviceTarget.TRN.caps)
            m2.update(AppModel.DRAFT_ID) { it.copy(bands = tilted, toneTilt = vocalTilt, toneBaseBands = baseBands) }
            assertTrue(m2.canSaveOnTune(m2.effectiveProfile))
            m2.update(AppModel.DRAFT_ID) { it.copy(bands = baseBands, toneTilt = null, toneBaseBands = null) }
            assertFalse(m2.canSaveOnTune(m2.effectiveProfile))

            // Zeroing all bands to flat disables Save even though DAC baseline was non-flat.
            m2.zeroAllBands(AppModel.DRAFT_ID)
            assertTrue(m2.isEffectivelyFlatEq(m2.effectiveProfile!!))
            assertFalse(m2.canSaveOnTune(m2.effectiveProfile))

            // openDacDraft also establishes a baseline that blocks Save until edited.
            m2.openDacDraft(dacBands, preampDb = -3.0, name = "Slot 1", open = false)
            assertNotNull(m2.draftBaseline)
            assertFalse(m2.canSaveOnTune(m2.effectiveProfile))
            m2.setBand(0, m2.effectiveProfile!!.bands[0].copy(gainDb = 5.0))
            assertTrue(m2.canSaveOnTune(m2.effectiveProfile))
        } finally {
            s2.cancel()
        }

        // Legacy state.json without baseline field deserializes cleanly and blocks unmodified fromDac draft.
        val legacyDir = Files.createTempDirectory("hs-legacy-draft-test").toFile().apply { deleteOnExit() }
        val legacyStore = ProfileStore(legacyDir)
        val legacyDraft = Profile(
            id = AppModel.DRAFT_ID,
            name = "",
            subtitle = "",
            icon = "headphones",
            bands = dacBands,
            preampDb = -3.0,
            createdAt = 1L,
            updatedAt = 1L,
        )
        legacyStore.saveState(SavedState(draft = SavedDraft(legacyDraft, fromDac = true, edited = false, fitted = false, baseline = null)))
        val (m3, s3) = testModel(DeviceTarget.TRN, dir = legacyDir, load = true)
        try {
            assertNotNull(m3.draftBaseline)
            assertFalse(m3.canSaveOnTune(m3.effectiveProfile))
        } finally {
            s3.cancel()
        }
    }

    @Test
    fun `update on DRAFT_ID after resetToFlatSession materializes draft and enables save, and applyFittedEq clears flat draft cleanly`() {
        val (model, scope) = testModel(DeviceTarget.TRN, load = true)
        try {
            val caps = DeviceTarget.TRN.caps
            model.resetToFlatSession()
            assertNull(model.draft)

            // Updating DRAFT_ID when draft == null must materialize draft instead of silently returning.
            val vocalTilt = io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt(-0.5, 2.0, 0.5)
            val vocalBands = ToneTilt.applyToBands(model.flatBandsForDevice(caps), vocalTilt.bassDb, vocalTilt.vocalsDb, vocalTilt.airDb, caps)
            model.update(AppModel.DRAFT_ID) {
                it.copy(bands = vocalBands, preampDb = null, toneTilt = vocalTilt, toneBaseBands = null)
            }
            assertNotNull(model.draft)
            assertTrue(model.canSaveOnTune(model.effectiveProfile))

            // applyFittedEq without pre-populated dacSettings: non-flat -> saveable; zeroed to flat -> non-saveable.
            model.applyFittedEq(
                bands = listOf(Band("f1", FilterType.PEAK, 1000.0, 2.5, 1.0)),
                preampDb = -2.5,
                targetName = "EW300 (Harman)",
                targetId = "harman_ie_2019",
            )
            assertTrue(model.effectiveProfile!!.dacSettings.isEmpty())
            assertTrue(model.canSaveOnTune(model.effectiveProfile))
            model.zeroAllBands(AppModel.DRAFT_ID)
            assertFalse(model.canSaveOnTune(model.effectiveProfile))
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `unfitted draft with stale targetId stays non-saveable in memory and after reload`() {
        val dir = Files.createTempDirectory("hs-unfitted-target-test").toFile().apply { deleteOnExit() }
        val (m1, s1) = testModel(DeviceTarget.TRN, dir = dir, load = true)
        try {
            val hp = ProfileHeadphone("EW300", "oratory1990", "GRAS", "IEM", "ew300")
            m1.ensureDraft()
            m1.updateCurrentTargetState(headphone = hp, targetId = "harman_ie_2019", simulatedModel = null)
            assertFalse(m1.draftFitted)
            assertFalse(m1.canRevertToSent(m1.effectiveProfile))
            assertFalse(m1.canSaveOnTune(m1.effectiveProfile))
            m1.flush()
        } finally {
            s1.cancel()
        }

        val (m2, s2) = testModel(DeviceTarget.TRN, dir = dir, load = true)
        try {
            val restored = m2.effectiveProfile!!
            assertFalse(m2.draftFitted)
            assertNull(restored.targetId)
            assertFalse(m2.canRevertToSent(restored))
            assertFalse(m2.canSaveOnTune(restored))
        } finally {
            s2.cancel()
        }
    }

    @Test
    fun `switching headphones via clearTargetToFlat unloads and reverts saved profile, opening a clean flat draft`() {
        val (model, scope) = testModel(DeviceTarget.TRN, load = true)
        try {
            val caps = DeviceTarget.TRN.caps
            val ew300 = ProfileHeadphone("Simgot Audio EW300", "AutoEQ", "GRAS", "IEM", "ew300")
            val devaPro = ProfileHeadphone("HIFIMAN Deva Pro", "oratory1990", "GRAS", "over-ear", "deva-pro")
            val vocalTilt = io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt(-0.5, 2.0, 0.5)
            val vocalBands = ToneTilt.applyToBands(model.flatBandsForDevice(caps), vocalTilt.bassDb, vocalTilt.vocalsDb, vocalTilt.airDb, caps)

            val savedEw300 = model.create(
                bands = vocalBands,
                preampDb = null,
                name = "EW300 + Wokal",
                sub = "Simgot Audio EW300 · AutoEQ",
                open = false,
                headphone = ew300,
                toneTilt = vocalTilt,
            )
            // Make an unsaved edit on the loaded saved profile before switching headphones.
            model.setBand(0, savedEw300.bands[0].copy(gainDb = 4.0))
            assertTrue(model.canRevertToSent(model.current))

            // Simulate switching headphones from EW300 to Deva Pro.
            model.clearTargetToFlat(headphone = devaPro)

            // Previously loaded saved profile must be reverted and completely untouched in Library.
            val ewAfter = model.byId(savedEw300.id)!!
            assertEquals(ew300, ewAfter.headphone)
            assertEquals("EW300 + Wokal", ewAfter.name)
            assertFalse(model.canRevertToSent(ewAfter))

            // Session must be a clean flat draft linked only to the new headphones.
            assertNull(model.currentId)
            val draft = model.effectiveProfile!!
            assertEquals(AppModel.DRAFT_ID, draft.id)
            assertEquals(devaPro, draft.headphone)
            assertNull(draft.targetId)
            assertNull(draft.simulatedModel)
            assertNull(draft.toneTilt)
            assertTrue(model.isEffectivelyFlatEq(draft))
            assertNull(model.draftBaseline)
            assertFalse(model.canSaveOnTune(draft))
            assertFalse(model.canUndo(draft))

            // Applying Vocal on the new draft enables Save and creates a brand-new Deva Pro profile.
            val newVocal = ToneTilt.applyToBands(model.flatBandsForDevice(caps), vocalTilt.bassDb, vocalTilt.vocalsDb, vocalTilt.airDb, caps)
            model.update(AppModel.DRAFT_ID) {
                it.copy(bands = newVocal, preampDb = null, toneTilt = vocalTilt, toneBaseBands = null)
            }
            assertTrue(model.canSaveOnTune(model.effectiveProfile))
            val savedDeva = model.saveDraftToLibrary(
                name = "Deva Pro + Wokal",
                subtitle = "HIFIMAN Deva Pro · oratory1990",
                headphone = devaPro,
                targetId = null,
                simulatedModel = null,
            )!!
            assertEquals("Deva Pro + Wokal", savedDeva.name)
            assertEquals(devaPro, savedDeva.headphone)
            assertEquals(ew300, model.byId(savedEw300.id)?.headphone)
        } finally {
            scope.cancel()
        }
    }
}
