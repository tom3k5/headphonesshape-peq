package io.github.tom3k5.headphonesshapepeq.model

import io.github.tom3k5.headphonesshapepeq.billing.Entitlement
import io.github.tom3k5.headphonesshapepeq.billing.FeatureGate
import io.github.tom3k5.headphonesshapepeq.core.AutoEqCatalog
import io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.EqExport
import io.github.tom3k5.headphonesshapepeq.core.ExportFormat
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.LibraryFile
import io.github.tom3k5.headphonesshapepeq.core.LibraryRead
import io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone
import io.github.tom3k5.headphonesshapepeq.core.ProfileToneTilt
import io.github.tom3k5.headphonesshapepeq.core.ToneTilt
import java.io.File
import java.nio.file.Files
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

/**
 * End-to-end multi-step JVM UAT scenarios covering DAC switching, headphone switching,
 * Tone Tilt / Save Profile truth table, Expert PEQ editing & history, Library lifecycle,
 * backup/restore idempotency, all export formats, and Free/Pro FeatureGate behavior.
 */
class FunctionalUatTest {

    private data class TestEnv(val model: AppModel, val scope: CoroutineScope, val dir: File) : AutoCloseable {
        override fun close() {
            scope.cancel()
            dir.deleteRecursively()
        }
    }

    private fun testModel(
        target: DeviceTarget = DeviceTarget.TRN,
        load: Boolean = true,
    ): TestEnv {
        val dir = Files.createTempDirectory("hs-uat-test").toFile()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val names = ProfileNames(
            seeds = listOf("BASS BOOST", "SOFTER VOCALS", "TREBLE BOOST"),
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
        return TestEnv(model, scope, dir)
    }

    @Test
    fun `DAC switch adapts flat band count and preserves DAC baseline`() {
        testModel(DeviceTarget.TRN).use { env ->
            val model = env.model
            // Flat sync follows TRN (10 bands) -> Micro (8 bands).
            model.syncDacDraft(bands = null, preampDb = null, hasCustom = false, caps = DeviceTarget.TRN.caps)
            assertEquals(10, model.effectiveProfile!!.bands.size)
            assertFalse(model.canSaveOnTune(model.effectiveProfile))

            model.protocol = DeviceTarget.MICRO
            model.syncDacDraft(bands = null, preampDb = null, hasCustom = false, caps = DeviceTarget.MICRO.caps)
            assertEquals(8, model.effectiveProfile!!.bands.size)
            assertFalse(model.canSaveOnTune(model.effectiveProfile))

            // Custom DAC curve sets draftBaseline; Save stays inactive until EQ/DAC changes.
            val customBands = listOf(
                Band("d1", FilterType.LOW_SHELF, 105.0, 2.5, 0.71),
                Band("d2", FilterType.PEAK, 1200.0, -1.5, 1.0),
            )
            model.syncDacDraft(customBands, preampDb = -2.0, hasCustom = true, caps = DeviceTarget.MICRO.caps)
            assertTrue(model.draftFromDac)
            assertNotNull(model.draftBaseline)
            assertFalse(model.canSaveOnTune(model.effectiveProfile))

            val hp = ProfileHeadphone("EW300", "AutoEQ", "GRAS", "IEM", "ew300")
            model.updateCurrentHeadphone(hp)
            assertFalse(model.canSaveOnTune(model.effectiveProfile))

            // Manual edit enables Save and survives subsequent DAC flat sync; undo re-disables Save.
            model.setBand(0, model.effectiveProfile!!.bands[0].copy(gainDb = 4.0))
            assertTrue(model.draftEdited)
            assertTrue(model.canSaveOnTune(model.effectiveProfile))
            model.syncDacDraft(bands = null, preampDb = null, hasCustom = false, caps = DeviceTarget.TRN.caps)
            assertEquals(2, model.effectiveProfile!!.bands.size)
            assertEquals(4.0, model.effectiveProfile!!.bands[0].gainDb)

            model.undo()
            assertFalse(model.canSaveOnTune(model.effectiveProfile))

            // Reset to flat clears baseline and opens clean device-sized session.
            model.protocol = DeviceTarget.TRN
            model.resetToFlatSession()
            model.syncDacDraft(bands = null, preampDb = null, hasCustom = false, caps = DeviceTarget.TRN.caps)
            assertNull(model.draftBaseline)
            assertEquals(10, model.effectiveProfile!!.bands.size)
            assertTrue(model.isEffectivelyFlatEq(model.effectiveProfile!!))
            assertFalse(model.canSaveOnTune(model.effectiveProfile))
        }
    }

    @Test
    fun `headphone switch always unloads and reverts active profile`() {
        testModel(DeviceTarget.TRN).use { env ->
            val model = env.model
            val caps = DeviceTarget.TRN.caps
            val ew300 = ProfileHeadphone("Simgot Audio EW300", "AutoEQ", "GRAS", "IEM", "ew300")
            val devaPro = ProfileHeadphone("HIFIMAN Deva Pro", "oratory1990", "GRAS", "over-ear", "deva-pro")
            val vocal = ProfileToneTilt(-0.5, 2.0, 0.5)
            val vocalBands = ToneTilt.applyToBands(model.flatBandsForDevice(caps), vocal.bassDb, vocal.vocalsDb, vocal.airDb, caps)

            val savedEw300 = model.create(
                bands = vocalBands,
                preampDb = null,
                name = "EW300 + Vocal",
                sub = "Simgot Audio EW300 · AutoEQ",
                open = false,
                headphone = ew300,
                toneTilt = vocal,
            )
            model.setBand(0, savedEw300.bands[0].copy(gainDb = 4.5))
            assertTrue(model.canRevertToSent(model.current))

            // Switching to Deva Pro must revert EW300 and open a clean flat draft for Deva Pro.
            model.clearTargetToFlat(headphone = devaPro)
            assertNull(model.currentId)
            val ewAfter = model.byId(savedEw300.id)!!
            assertEquals(ew300, ewAfter.headphone)
            assertFalse(model.canRevertToSent(ewAfter))

            val draft = model.effectiveProfile!!
            assertEquals(AppModel.DRAFT_ID, draft.id)
            assertEquals(devaPro, draft.headphone)
            assertNull(draft.targetId)
            assertNull(draft.simulatedModel)
            assertTrue(model.isEffectivelyFlatEq(draft))
            assertFalse(model.canSaveOnTune(draft))
            assertFalse(model.canUndo(draft))

            // Clearing headphones (null) also keeps a clean flat draft.
            model.clearTargetToFlat(headphone = null)
            assertNull(model.effectiveProfile!!.headphone)
            assertFalse(model.canSaveOnTune(model.effectiveProfile))
        }
    }

    @Test
    fun `mood cycles, save icon truth table, and name deduplication`() {
        testModel(DeviceTarget.TRN).use { env ->
            val model = env.model
            val caps = DeviceTarget.TRN.caps
            val moods = listOf("Cieplej", "Wokal", "Jaśniej", "Warm", "Vocal", "Bright")
            val vocal = ProfileToneTilt(-0.5, 2.0, 0.5)
            val warm = ProfileToneTilt(2.5, -0.5, -1.0)
            val bright = ProfileToneTilt(-0.5, 0.5, 2.5)

            model.ensureDraft()
            assertFalse(model.canSaveOnTune(model.effectiveProfile))

            // Neutral -> Vocal -> Save -> Neutral -> Vocal.
            val vocalBands = ToneTilt.applyToBands(model.flatBandsForDevice(caps), vocal.bassDb, vocal.vocalsDb, vocal.airDb, caps)
            model.update(AppModel.DRAFT_ID) { it.copy(bands = vocalBands, preampDb = null, toneTilt = vocal, toneBaseBands = null) }
            assertTrue(model.canSaveOnTune(model.effectiveProfile))
            val savedVocal = model.saveDraftToLibrary(name = "EW300 + Wokal", targetId = null, simulatedModel = null)!!
            assertFalse(model.canSaveOnTune(model.current))

            model.update(savedVocal.id) { it.copy(bands = model.flatBandsForDevice(caps), preampDb = null, toneTilt = null, toneBaseBands = null) }
            assertFalse(model.canSaveOnTune(model.current))

            val vocalFresh = ToneTilt.applyToBands(model.flatBandsForDevice(caps), vocal.bassDb, vocal.vocalsDb, vocal.airDb, caps)
            model.update(savedVocal.id) { it.copy(bands = vocalFresh, preampDb = null, toneTilt = vocal, toneBaseBands = null) }
            assertFalse(model.canSaveOnTune(model.current))

            // Switch mood to Warm on saved Vocal -> replaces suffix cleanly (never " + Wokal + Cieplej").
            val replaced = AutoEqCatalog.appendMoodSuffix(AutoEqCatalog.stripMoodSuffix(savedVocal.name, moods), "Cieplej")
            assertEquals("EW300 + Cieplej", replaced)
            val warmBands = ToneTilt.applyToBands(model.flatBandsForDevice(caps), warm.bassDb, warm.vocalsDb, warm.airDb, caps)
            model.update(savedVocal.id) { it.copy(bands = warmBands, preampDb = null, toneTilt = warm, toneBaseBands = null) }
            assertTrue(model.canSaveOnTune(model.current))
            val savedWarm = model.saveChangesAsNew(savedVocal.id, replaced)!!
            assertEquals("EW300 + Cieplej", savedWarm.name)

            // Save Bright as well, then confirm duplicate copy naming and non-blocking draft presets.
            val brightBands = ToneTilt.applyToBands(model.flatBandsForDevice(caps), bright.bassDb, bright.vocalsDb, bright.airDb, caps)
            model.create(brightBands, preampDb = null, name = "EW300 + Jaśniej", open = false, toneTilt = bright)
            assertEquals("EW300 + Wokal 2", model.suggestedCopyName("EW300 + Wokal"))

            model.clearTargetToFlat()
            model.update(AppModel.DRAFT_ID) { it.copy(bands = brightBands, preampDb = null, toneTilt = bright, toneBaseBands = null) }
            assertTrue(model.canSaveOnTune(model.effectiveProfile))
        }
    }

    @Test
    fun `expert PEQ edits, gesture collapse, undo redo, and DAC settings preservation`() {
        testModel(DeviceTarget.TRN).use { env ->
            val model = env.model
            val created = model.create(
                bands = listOf(Band("b1", FilterType.PEAK, 1000.0, 1.0, 1.0)),
                preampDb = -1.0,
                name = "Expert Test",
                open = false,
                dacSettings = mapOf("filter" to 1),
            )
            // Add, bypass, edit type/gain, and verify gesture collapse into one undo step.
            assertTrue(model.addBand(freq = 3000.0, gain = 2.0))
            assertEquals(2, model.current!!.bands.size)

            model.beginGesture()
            model.setBand(1, model.current!!.bands[1].copy(gainDb = 3.0))
            model.setBand(1, model.current!!.bands[1].copy(gainDb = 4.0))
            model.endGesture()
            model.updateCurrentDacSetting("filter", 3)

            model.undo()
            assertEquals(2.0, model.current!!.bands[1].gainDb)
            assertEquals(3, model.current!!.dacSettings["filter"])

            model.redo()
            assertEquals(4.0, model.current!!.bands[1].gainDb)
            assertEquals(3, model.current!!.dacSettings["filter"])

            // Pass filter forces gain to 0.0 dB; bypass toggles enabled flag.
            model.setBand(1, model.current!!.bands[1].copy(type = FilterType.LOW_PASS, gainDb = 5.0))
            assertEquals(0.0, model.current!!.bands[1].gainDb)
            model.toggleBypass(1)
            assertFalse(model.current!!.bands[1].enabled)

            // Delete band down to 1; deleting the last remaining band is refused on both saved profiles and drafts.
            model.deleteBand(1)
            assertEquals(1, model.current!!.bands.size)
            model.deleteBand(0)
            assertEquals(1, model.current!!.bands.size)

            model.zeroAllBands(created.id)
            assertEquals(0.0, model.current!!.bands[0].gainDb)
            assertNull(model.current!!.preampDb)
            model.clearEq(created.id)
            assertEquals(1, model.current!!.bands.size)
            assertTrue(model.isClear(model.current!!))

            // Revert restores full saved checkpoint including original dacSettings.
            model.revertToSent()
            assertFalse(model.canRevertToSent(model.current))
            assertEquals(1.0, model.current!!.bands[0].gainDb)
            assertEquals(1, model.current!!.dacSettings["filter"])

            // Draft also refuses deleting its final remaining band.
            model.exitToSession()
            model.update(AppModel.DRAFT_ID) { it.copy(bands = listOf(Band("solo", FilterType.PEAK, 1000.0, 0.0, 0.71))) }
            assertEquals(1, model.effectiveProfile!!.bands.size)
            model.deleteBand(0)
            assertEquals(1, model.effectiveProfile!!.bands.size)
        }
    }

    @Test
    fun `library lifecycle, reorder, soft delete, and idempotent backup restore`() {
        testModel(DeviceTarget.TRN).use { env ->
            val model = env.model
            val hp = ProfileHeadphone("HD 600", "oratory1990", "GRAS", "over-ear", "hd600")
            val tilt = ProfileToneTilt(1.5, 0.0, -0.5)
            val base = listOf(Band("b1", FilterType.PEAK, 1000.0, 1.0, 1.0))

            val p1 = model.create(base, -1.0, name = "Alpha", open = false, headphone = hp, dacSettings = mapOf("filter" to 2), toneTilt = tilt, toneBaseBands = base)
            val p2 = model.create(listOf(Band("b2", FilterType.PEAK, 200.0, 2.0, 0.8)), -2.0, name = "Beta", open = false)
            val p3 = model.create(listOf(Band("b3", FilterType.PEAK, 4000.0, -1.5, 1.4)), 0.0, name = "Gamma", open = false)

            // Archive Beta, reorder active (Alpha, Gamma -> Gamma, Alpha); Beta stays at index 1.
            model.setArchived(p2.id, true)
            model.moveActive(p3.id, 0)
            assertEquals(listOf(p3.id, p2.id, p1.id), model.profiles.map { it.id })

            // Duplicate, soft-delete + undoDelete, then permanently finishDelete.
            model.duplicate(p1.id)
            val dup = model.profiles.first { it.name == "Alpha 2" }
            model.delete(dup.id)
            assertTrue(model.profiles.none { it.id == dup.id })
            model.undoDelete(dup.id)
            assertTrue(model.profiles.any { it.id == dup.id })
            model.delete(dup.id)
            model.finishDelete(dup.id)
            assertTrue(model.profiles.none { it.id == dup.id })

            // saveAllAsSent checkpoints edited profiles without changing lastSentId.
            model.update(p3.id) { it.copy(preampDb = -1.0) }
            assertEquals(3, model.saveAllAsSent())
            assertFalse(model.canRevertToSent(model.byId(p3.id)))

            // Encode backup, restore into a clean model, then restore again (idempotent).
            val snapshot = model.libraryBackupSnapshot()!!
            val encoded = LibraryFile.encode(snapshot, "1.0.0", 1234L)
            val decoded = LibraryFile.decode(encoded) as LibraryRead.Library

            testModel(DeviceTarget.TRN).use { restoredEnv ->
                val restoredModel = restoredEnv.model
                restoredModel.restoreLibrary(decoded)
                assertEquals(3, restoredModel.profiles.size)
                val restoredAlpha = restoredModel.profiles.first { it.name == "Alpha" }
                assertEquals(hp, restoredAlpha.headphone)
                assertEquals(mapOf("filter" to 2), restoredAlpha.dacSettings)
                assertEquals(tilt, restoredAlpha.toneTilt)
                assertEquals(base.map { it.copy(id = "") }, restoredAlpha.toneBaseBands?.map { it.copy(id = "") })
                assertTrue(restoredModel.profiles.first { it.name == "Beta" }.archived)

                // Second restore skips all duplicates cleanly.
                restoredModel.restoreLibrary(decoded)
                assertEquals(3, restoredModel.profiles.size)
            }
        }
    }

    @Test
    fun `all export formats produce valid output with OPRA attribution where supported`() {
        testModel(DeviceTarget.TRN).use { env ->
            val model = env.model
            val hp = ProfileHeadphone("Sennheiser HD 600", "oratory1990", "GRAS", "over-ear", "opra::sennheiser::hd_600")
            val p = model.create(
                bands = listOf(
                    Band("b1", FilterType.LOW_SHELF, 105.0, 4.0, 0.71),
                    Band("b2", FilterType.PEAK, 3000.0, -2.5, 1.4),
                ),
                preampDb = -4.0,
                name = "HD 600 Studio",
                open = false,
                headphone = hp,
            )
            val attribution = listOf("OPRA CC BY-SA 4.0 attribution line")
            for (fmt in ExportFormat.entries) {
                val out = EqExport.fileText(p, DeviceTarget.TRN, fmt, attribution = attribution)
                assertTrue(out.isNotBlank(), "Empty export for $fmt")
                when (fmt) {
                    ExportFormat.APO_TXT -> assertTrue(out.contains("Filter 1:") && out.contains("OPRA CC BY-SA 4.0"))
                    ExportFormat.EASYEFFECTS_JSON -> assertTrue(out.contains("equalizer#0") && out.contains("OPRA CC BY-SA 4.0"))
                    ExportFormat.BIQUAD_SOS -> assertTrue(out.contains("b0") && out.contains("OPRA CC BY-SA 4.0"))
                    ExportFormat.GRAPHIC_EQ -> assertTrue(out.contains("GraphicEQ:") && out.contains("OPRA CC BY-SA 4.0"))
                    ExportFormat.WAVELET_TXT -> assertTrue(out.startsWith("GraphicEQ:"))
                }
            }
        }
    }

    @Test
    fun `free vs pro FeatureGate enforces limits while openDacDraft stays unrestricted`() {
        testModel(DeviceTarget.TRN).use { env ->
            val model = env.model
            val free = FeatureGate(Entitlement.Free)
            val pro = FeatureGate(Entitlement.Pro)
            assertTrue(free.canSaveNewCustomProfile(model.customProfileCount()))
            model.create(listOf(Band("b1", FilterType.PEAK, 1000.0, 2.0, 1.0)), -2.0, name = "Custom 1", open = false)
            assertFalse(free.canSaveNewCustomProfile(model.customProfileCount()))
            assertTrue(pro.canSaveNewCustomProfile(model.customProfileCount()))
            assertFalse(free.canExportFiles)
            assertTrue(pro.canExportFiles)
            assertFalse(free.canImportMultiProfileBackup)
            assertTrue(pro.canImportMultiProfileBackup)

            // openDacDraft allows inspecting DAC slots without consuming a saved profile slot.
            model.openDacDraft(
                bands = listOf(Band("s1", FilterType.PEAK, 500.0, 3.0, 1.0)),
                preampDb = -3.0,
                name = "DAC Slot 1",
                open = false,
            )
            assertEquals(1, model.customProfileCount())
            assertEquals(AppModel.DRAFT_ID, model.effectiveProfile!!.id)
            assertNotNull(model.draftBaseline)
            assertFalse(model.canSaveOnTune(model.effectiveProfile))
        }
    }

    @Test
    fun `strength scaling applies cleanly on Tone Tilt over flat baseline`() {
        testModel(DeviceTarget.TRN).use { env ->
            val model = env.model
            val caps = DeviceTarget.TRN.caps
            val flat = model.flatBandsForDevice(caps)
            val vocal = ToneTilt.applyToBands(flat, -0.5, 2.0, 0.5, caps)
            val halfVocal = AutoEqTargets.scaleBands(vocal, 0.5, caps)
            val zeroVocal = AutoEqTargets.scaleBands(vocal, 0.0, caps)

            val fullMax = vocal.maxOf { kotlin.math.abs(it.gainDb) }
            val halfMax = halfVocal.maxOf { kotlin.math.abs(it.gainDb) }
            val zeroMax = zeroVocal.maxOf { kotlin.math.abs(it.gainDb) }

            assertTrue(fullMax > 0.5)
            assertEquals(fullMax * 0.5, halfMax, 0.06)
            assertEquals(0.0, zeroMax, 1e-6)
        }
    }
}
