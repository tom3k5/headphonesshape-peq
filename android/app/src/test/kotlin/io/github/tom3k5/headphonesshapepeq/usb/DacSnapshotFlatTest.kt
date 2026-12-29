package io.github.tom3k5.headphonesshapepeq.usb

import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.DevicePlan
import io.github.tom3k5.headphonesshapepeq.core.DeviceProtocol
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.ProtocolMicro
import io.github.tom3k5.headphonesshapepeq.core.WalkPlay
import io.github.tom3k5.headphonesshapepeq.core.native.FamilyState
import io.github.tom3k5.headphonesshapepeq.core.native.FiioCodec
import io.github.tom3k5.headphonesshapepeq.core.native.FiioKa15
import io.github.tom3k5.headphonesshapepeq.core.native.FiioRegisters
import io.github.tom3k5.headphonesshapepeq.core.native.FiioSnapshot
import io.github.tom3k5.headphonesshapepeq.core.native.FosiCatalog
import io.github.tom3k5.headphonesshapepeq.core.native.FosiCodec
import io.github.tom3k5.headphonesshapepeq.core.native.FreeDspMiniCodec
import io.github.tom3k5.headphonesshapepeq.core.native.MoondropCatalog
import io.github.tom3k5.headphonesshapepeq.core.native.MoondropCodec
import io.github.tom3k5.headphonesshapepeq.core.native.MoondropGen1Catalog
import io.github.tom3k5.headphonesshapepeq.core.native.MoondropGen1Codec
import io.github.tom3k5.headphonesshapepeq.core.native.NativeState
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlayProfiles
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlayReset
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlaySnapshot
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Verifies [DacSnapshot.hasActiveEqCurve] and [DacSnapshot.matchesFlat] across hardware states and DAC families. */
class DacSnapshotFlatTest {

    private fun trnSnapshot(plan: DevicePlan.Ready): DacSnapshot {
        val bands = plan.bands.map { w ->
            val report = WalkPlay.bandWriteReport(w, 0, WalkPlay.TRN_BAND_LEN)
            report[1] = WalkPlay.READ.toByte()
            report[3] = 0
            DeviceProtocol.TRN.parseBand(report, w.index)
        }
        return DacSnapshot(
            firmware = "0.6",
            slot = 0,
            bands = bands,
            preampDb = plan.preampDb,
            readMs = 10L,
            protocol = DeviceProtocol.TRN,
            target = DeviceTarget.TRN,
        )
    }

    private fun trnPlan(bands: List<Band>, preampDb: Double? = null): DevicePlan.Ready {
        val profile = Profile("test", "test", bands = bands, preampDb = preampDb, createdAt = 0L, updatedAt = 0L)
        return assertIs(DeviceProtocol.TRN.plan(profile))
    }

    private fun microSnapshot(plan: DevicePlan.Ready, trimDb: Int = 0): DacSnapshot {
        val bands = plan.bands.map { w ->
            val report = WalkPlay.bandWriteReport(w, 0)
            report[1] = WalkPlay.READ.toByte()
            report[3] = 0
            WalkPlay.parseBand(report)
        }
        return DacSnapshot(
            firmware = "1.0",
            slot = 0,
            bands = bands,
            preampDb = plan.preampDb,
            readMs = 10L,
            protocol = DeviceProtocol.MICRO,
            target = DeviceTarget.MICRO,
            trimDb = trimDb,
        )
    }

    private fun draftBands(freqs: List<Double>, q: Double = 0.71, gainDb: Double = 0.0): List<Band> =
        freqs.mapIndexed { i, hz -> Band("b$i", FilterType.PEAK, hz, gainDb, q, enabled = true) }

    private fun profile(bands: List<Band>, preampDb: Double? = null): Profile =
        Profile("draft", "draft", bands = bands, preampDb = preampDb, createdAt = 0L, updatedAt = 0L)

    private fun ka15Snapshot(slot: Int, preampTenths: Int): DacSnapshot {
        val cfg = FiioKa15.CONFIG
        val codec = FiioCodec(cfg)
        val regs = List(cfg.maxFilters) { i -> FiioRegisters(i, 1000, 0, 100, 0) }
        val raw = FiioSnapshot(cfg.productName, slot, regs.size, preampTenths, regs)
        return DacSnapshot(
            firmware = "1.0",
            slot = slot,
            bands = emptyList(),
            preampDb = null,
            readMs = 10L,
            protocol = null,
            nativeState = NativeState.Fiio(codec, raw),
            target = DeviceTarget.KA15,
        )
    }

    private fun fosiSnapshot(slot: Int, eqOn: Boolean, upsampling: Int, gainDb: Int): DacSnapshot {
        val model = FosiCatalog.ds3
        val bands = List(model.bandCount) { i ->
            FosiCodec.RawBand(slot, i, 2, 1000f.toRawBits(), 1.0f.toRawBits(), 1.0f.toRawBits(), 0f.toRawBits())
        }
        val slotInfo = FosiCodec.SlotInfo(slot, gainDb, ByteArray(model.nameBytes))
        val reads = FosiCodec.DacReads(null, null, null, null, upsampling, null, null, null, null)
        val snap = FosiCodec.Snapshot(
            model = model,
            firmware = FosiCodec.Firmware(listOf(1, 0)),
            layout = FosiCodec.Layout(model.bandCount, 0),
            eqSwitch = FosiCodec.EqSwitch(eqOn, 0),
            slots = mapOf(slot to slotInfo),
            active = slotInfo,
            slot = slot,
            bands = bands,
            settings = reads,
        )
        return DacSnapshot(
            firmware = "1.0",
            slot = slot,
            bands = emptyList(),
            preampDb = null,
            readMs = 10L,
            protocol = null,
            target = DeviceTarget.FOSI_DS3,
            familyState = FamilyState.Fosi(model, snap),
        )
    }

    @Test
    fun `factory flat TRN snapshot has no active curve`() {
        assertFalse(trnSnapshot(DeviceProtocol.TRN.flatPlan()).hasActiveEqCurve())
    }

    @Test
    fun `single 1 kHz 0 dB flat band sent to TRN has no active curve`() {
        val plan = trnPlan(listOf(Band("b0", FilterType.PEAK, 1000.0, 0.0, 0.71)), preampDb = null)
        assertFalse(trnSnapshot(plan).hasActiveEqCurve())
    }

    @Test
    fun `post-factory-reset 8 PURE 0 dB bands on TRN have no active curve`() {
        val pureBands = WalkPlayReset.PURE_HZ.mapIndexed { i, hz ->
            WalkPlay.BandWrite(i, hz.toDouble(), 0.0, WalkPlayReset.PURE_Q, WalkPlay.TYPE_PK, rateHz = DeviceProtocol.TRN.caps.coefficientRateHz)
        }
        val factoryTail = DeviceProtocol.TRN.flatPlan().bands.drop(pureBands.size)
        val snap = trnSnapshot(DevicePlan.Ready(pureBands + factoryTail, 0))
        assertFalse(snap.hasActiveEqCurve())
    }

    @Test
    fun `peak gain, pass filter, or nonzero preamp counts as active curve`() {
        assertTrue(trnSnapshot(trnPlan(listOf(Band("b0", FilterType.PEAK, 1000.0, 2.5, 1.4)), preampDb = null)).hasActiveEqCurve())
        assertTrue(trnSnapshot(trnPlan(listOf(Band("b0", FilterType.LOW_PASS, 8000.0, 0.0, 0.71)), preampDb = null)).hasActiveEqCurve())
        assertTrue(trnSnapshot(trnPlan(listOf(Band("b0", FilterType.PEAK, 1000.0, 0.0, 0.71)), preampDb = -3.0)).hasActiveEqCurve())
    }

    @Test
    fun `matchesFlat treats TRN factory, legacy 1 kHz reset, and PURE reset as matching flat draft`() {
        val trnDraft = profile(draftBands(listOf(31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)))
        assertTrue(trnSnapshot(DeviceProtocol.TRN.flatPlan()).matchesFlat(trnDraft))

        val legacyFlat = trnPlan(listOf(Band("b0", FilterType.PEAK, 1000.0, 0.0, 0.71)), preampDb = null)
        assertTrue(trnSnapshot(legacyFlat).matchesFlat(trnDraft))

        val pureBands = WalkPlayReset.PURE_HZ.mapIndexed { i, hz ->
            WalkPlay.BandWrite(i, hz.toDouble(), 0.0, WalkPlayReset.PURE_Q, WalkPlay.TYPE_PK, rateHz = DeviceProtocol.TRN.caps.coefficientRateHz)
        }
        val factoryTail = DeviceProtocol.TRN.flatPlan().bands.drop(pureBands.size)
        assertTrue(trnSnapshot(DevicePlan.Ready(pureBands + factoryTail, 0)).matchesFlat(trnDraft))
    }

    @Test
    fun `matchesFlat rejects non-flat, invalid, and cumulative tiny-cut profiles`() {
        val flatSnap = trnSnapshot(DeviceProtocol.TRN.flatPlan())
        val baseFreqs = listOf(31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)
        assertFalse(flatSnap.matchesFlat(profile(emptyList())))
        assertFalse(flatSnap.matchesFlat(profile(listOf(Band("b0", FilterType.PEAK, 1000.0, 1.5, 1.0)))))
        assertFalse(flatSnap.matchesFlat(profile(listOf(Band("b0", FilterType.LOW_PASS, 8000.0, 0.0, 0.71)))))
        assertFalse(flatSnap.matchesFlat(profile(draftBands(baseFreqs), preampDb = -2.0)))
        assertFalse(flatSnap.matchesFlat(profile(draftBands(baseFreqs), preampDb = -0.04)))
        assertFalse(flatSnap.matchesFlat(profile(draftBands(baseFreqs, gainDb = -0.04))))
        assertFalse(flatSnap.matchesFlat(profile(listOf(Band("b0", FilterType.PEAK, 5.0, 0.0, 0.71)))))
        assertFalse(flatSnap.matchesFlat(profile(listOf(
            Band("b0", FilterType.PEAK, 1000.0, 0.0, 0.71, enabled = true),
            Band("b1", FilterType.PEAK, Double.NaN, 0.0, 0.71, enabled = false),
        ))))
        assertTrue(flatSnap.matchesFlat(profile(listOf(Band("b0", FilterType.PEAK, 1000.0, 2.0, 0.71, enabled = false)))))

        val flatDraft = profile(draftBands(baseFreqs))
        assertFalse(trnSnapshot(trnPlan(listOf(Band("b0", FilterType.PEAK, 1000.0, 2.5, 1.4)))).matchesFlat(flatDraft))
        assertFalse(trnSnapshot(trnPlan(listOf(Band("b0", FilterType.LOW_PASS, 8000.0, 0.0, 0.71)))).matchesFlat(flatDraft))
        assertFalse(trnSnapshot(trnPlan(listOf(Band("b0", FilterType.PEAK, 1000.0, 0.0, 0.71)), preampDb = -3.0)).matchesFlat(flatDraft))
        assertFalse(trnSnapshot(trnPlan(draftBands(baseFreqs, gainDb = -0.04))).matchesFlat(flatDraft))
    }

    @Test
    fun `matchesFlat respects Protocol Micro MAX VOLUME trimDb`() {
        val microDraft = profile(draftBands(listOf(60.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0)))
        val flatRegs = ProtocolMicro.flatPlan()
        assertTrue(microSnapshot(flatRegs, trimDb = 0).matchesFlat(microDraft))
        assertFalse(microSnapshot(flatRegs, trimDb = -10).matchesFlat(microDraft))
        assertTrue(microSnapshot(flatRegs.copy(preampDb = -10), trimDb = -10).matchesFlat(microDraft))
    }

    @Test
    fun `matchesFlat handles FiiO KA15 preampOffsetDb 12 dB and stock slots`() {
        val cfg = FiioKa15.CONFIG
        val draft = profile(draftBands(listOf(31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)))
        val userSlot = cfg.userSlots.first()
        val stockSlot = cfg.stockSlots.first()
        assertTrue(ka15Snapshot(userSlot, preampTenths = 120).matchesFlat(draft))
        assertFalse(ka15Snapshot(userSlot, preampTenths = 0).matchesFlat(draft))
        assertFalse(ka15Snapshot(stockSlot, preampTenths = 120).matchesFlat(draft))
    }

    @Test
    fun `matchesFlat handles FreeDspMini, Dusk, EchoA, and Fosi family states`() {
        val mini = MoondropCatalog.freedspMini
        val miniDraft = profile(draftBands(List(mini.bandCount) { 100.0 * (it + 1) }))
        val miniBands = List(mini.bandCount) { i ->
            FreeDspMiniCodec.Band(i, 1000, 182, 0, WalkPlay.TYPE_PK, FreeDspMiniCodec.SLOT_CUSTOM)
        }
        fun miniSnap(preGain: MoondropCodec.Gain?, slot: Int = FreeDspMiniCodec.SLOT_CUSTOM): DacSnapshot = DacSnapshot(
            firmware = "1.0",
            slot = slot,
            bands = emptyList(),
            preampDb = null,
            readMs = 10L,
            protocol = null,
            target = DeviceTarget.FREEDSP_MINI,
            familyState = FamilyState.FreeDspMini(
                mini,
                FreeDspMiniCodec.Read(null, slot, miniBands.map { it.copy(slot = slot) }, preGain, emptyList()),
            ),
        )
        assertTrue(miniSnap(MoondropCodec.Gain(0)).matchesFlat(miniDraft))
        assertFalse(miniSnap(MoondropCodec.Gain(-256)).matchesFlat(miniDraft))
        assertFalse(miniSnap(null).matchesFlat(miniDraft))
        assertFalse(miniSnap(MoondropCodec.Gain(0), slot = 0).matchesFlat(miniDraft))

        val dusk = MoondropGen1Catalog.duskSp
        val duskDraft = profile(draftBands(List(dusk.bandCount) { 100.0 * (it + 1) }))
        val duskBands = List(dusk.bandCount) { i -> MoondropGen1Codec.RawBand(i + 1, 1000, 256, 0, 0) }
        fun duskSnap(activeIndex: Int) = DacSnapshot(
            firmware = "1.0",
            slot = activeIndex,
            bands = emptyList(),
            preampDb = null,
            readMs = 10L,
            protocol = null,
            target = DeviceTarget.MOONDROP_DUSK,
            familyState = FamilyState.Dusk(dusk, MoondropGen1Codec.Snapshot(dusk, activeIndex, duskBands)),
        )
        assertTrue(duskSnap(dusk.customIndex).matchesFlat(duskDraft))
        assertFalse(duskSnap(1).matchesFlat(duskDraft))

        val echo = WalkPlayProfiles.echoA
        val echoDraft = profile(draftBands(List(echo.caps.bands) { 60.0 * (it + 1) }))
        val echoBands = ProtocolMicro.flatPlan().bands.map { w ->
            val report = WalkPlay.bandWriteReport(w, 0)
            report[1] = WalkPlay.READ.toByte()
            report[3] = 0
            WalkPlay.parseBand(report)
        }
        fun echoSnap(preampDb: Int) = DacSnapshot(
            firmware = "1.0",
            slot = 0,
            bands = emptyList(),
            preampDb = null,
            readMs = 10L,
            protocol = null,
            target = DeviceTarget.ECHO_A,
            familyState = FamilyState.EchoA(echo, WalkPlaySnapshot("1.0", 0, echoBands, preampDb)),
        )
        assertTrue(echoSnap(0).matchesFlat(echoDraft))
        assertFalse(echoSnap(-2).matchesFlat(echoDraft))

        val fosiUserSlot = FosiCatalog.ds3.userSlots.first()
        val fosiDraft = profile(draftBands(List(FosiCatalog.ds3.bandCount) { 30.0 + it * 500.0 }))
        assertTrue(fosiSnapshot(fosiUserSlot, eqOn = true, upsampling = 0, gainDb = 0).matchesFlat(fosiDraft))
        assertFalse(fosiSnapshot(fosiUserSlot, eqOn = false, upsampling = 0, gainDb = 0).matchesFlat(fosiDraft))
        assertFalse(fosiSnapshot(fosiUserSlot, eqOn = true, upsampling = 1, gainDb = 0).matchesFlat(fosiDraft))
        assertFalse(fosiSnapshot(fosiUserSlot, eqOn = true, upsampling = 0, gainDb = -1).matchesFlat(fosiDraft))
        assertFalse(fosiSnapshot(0, eqOn = true, upsampling = 0, gainDb = 0).matchesFlat(fosiDraft))
    }

    @Test
    fun `flatPlan-derived bands re-encode identically to flatPlan registers for all WalkPlay protocols`() {
        for (proto in DeviceProtocol.entries) {
            val flat = proto.flatPlan()
            val bands = flat.bands.map { Band("b${it.index}", FilterType.PEAK, it.freq, 0.0, it.q, enabled = true) }
            val planned = assertIs<DevicePlan.Ready>(proto.plan(profile(bands)), "protocol=$proto")
            assertTrue(proto.matches(planned, flat.bands.map { it.registers() }, flat.preampDb), "protocol=$proto")
        }
    }
}
