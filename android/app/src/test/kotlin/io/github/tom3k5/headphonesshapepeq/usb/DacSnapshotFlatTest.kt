package io.github.tom3k5.headphonesshapepeq.usb

import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.DevicePlan
import io.github.tom3k5.headphonesshapepeq.core.DeviceProtocol
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.WalkPlay
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlayReset
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Verifies [DacSnapshot.hasActiveEqCurve] on TRN Black Pearl reads so the DAC tab's flat-reset row reflects hardware state. */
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
}
