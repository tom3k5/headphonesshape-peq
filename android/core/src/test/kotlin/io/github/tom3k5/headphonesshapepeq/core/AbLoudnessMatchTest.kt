package io.github.tom3k5.headphonesshapepeq.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AbLoudnessMatchTest {
    @Test fun `WalkPlay RAM A B keeps exact preamp register with zero residual`() {
        for (pre in listOf(0, -1, -2, -3, -6, -12, -30)) {
            val plan = AbLoudness.planWalkPlayRam(pre)
            assertEquals(pre, plan.bypassPreampDb)
            assertEquals(0.0, plan.residualDb, 1e-9)
        }
    }

    @Test fun `MOONDROP Position A B matches exact pre-gain quantized to 0_5 dB and never boosts`() {
        val pos = DeviceTarget.MOONDROP_POSITION
        val exact = AbLoudness.planPositionAb(-2.5, pos.preampMin)
        assertEquals(-2.5, exact.controlB, 1e-9)
        assertEquals(0.0, exact.residualDb, 1e-9)

        val quantized = AbLoudness.planPositionAb(-2.2, pos.preampMin)
        assertEquals(-2.0, quantized.controlB, 1e-9)
        assertEquals(-0.2, quantized.residualDb, 1e-9)

        val positive = AbLoudness.planPositionAb(1.5, pos.preampMin)
        assertEquals(0.0, positive.controlB, 1e-9)
        assertEquals(0.0, positive.residualDb, 1e-9)

        val floored = AbLoudness.planPositionAb(-40.0, pos.preampMin)
        assertEquals(pos.preampMin, floored.controlB, 1e-9)
        assertEquals(-40.0 - pos.preampMin, floored.residualDb, 1e-9)
    }

    @Test fun `FiiO and Fosi volume A B attenuate directly by preamp dB and never boost above current volume`() {
        // FiiO 120-step (0.5 dB): -3.5 dB preamp at volume 40.0 dB -> 36.5 dB, 0.0 residual
        val fiio120 = AbLoudness.planVolumeAb(currentVolDb = 40.0, refPreampDb = -3.5, stepDb = 0.5, minDb = 0.0)
        assertEquals(36.5, fiio120.controlB, 1e-9)
        assertEquals(0.0, fiio120.residualDb, 1e-9)

        // FiiO 60-step (1.0 dB): -2.4 dB preamp at volume 40.0 dB -> 38.0 dB, -0.4 residual
        val fiio60 = AbLoudness.planVolumeAb(currentVolDb = 40.0, refPreampDb = -2.4, stepDb = 1.0, minDb = 0.0)
        assertEquals(38.0, fiio60.controlB, 1e-9)
        assertEquals(-0.4, fiio60.residualDb, 1e-9)

        // Near floor (vol 2.0 dB, preamp -5.0 dB): clamps at 0.0 dB with exact -3.0 dB residual
        val floored = AbLoudness.planVolumeAb(currentVolDb = 2.0, refPreampDb = -5.0, stepDb = 1.0, minDb = 0.0)
        assertEquals(0.0, floored.controlB, 1e-9)
        assertEquals(-3.0, floored.residualDb, 1e-9)

        // Fosi DS3 UAC1 bypassOffset = +3.0 dB (EQ OFF is +3.0 dB louder than a USER slot):
        //  - preamp -2.0 dB -> cuts 5.0 dB total (40 -> 35), 0.0 residual
        val fosiVocal = AbLoudness.planVolumeAb(currentVolDb = 40.0, refPreampDb = -2.0, bypassOffsetDb = +3.0, stepDb = 1.0, minDb = 0.0)
        assertEquals(35.0, fosiVocal.controlB, 1e-9)
        assertEquals(0.0, fosiVocal.residualDb, 1e-9)
        //  - preamp 0.0 dB -> still cuts 3.0 dB (40 -> 37), 0.0 residual
        val fosiFlat = AbLoudness.planVolumeAb(currentVolDb = 40.0, refPreampDb = 0.0, bypassOffsetDb = +3.0, stepDb = 1.0, minDb = 0.0)
        assertEquals(37.0, fosiFlat.controlB, 1e-9)
        assertEquals(0.0, fosiFlat.residualDb, 1e-9)
        //  - near floor (vol 3.0 dB, preamp -2.0 dB, bypassOffset +3.0 dB) -> clamps at 0.0 dB with exact -2.0 dB residual
        val fosiFloor = AbLoudness.planVolumeAb(currentVolDb = 3.0, refPreampDb = -2.0, bypassOffsetDb = +3.0, stepDb = 1.0, minDb = 0.0)
        assertEquals(0.0, fosiFloor.controlB, 1e-9)
        assertEquals(-2.0, fosiFloor.residualDb, 1e-9)
    }

    @Test fun `A B does not raise the B control above the level already in use`() {
        val matched = Dsp.abMatchedControlDb(currentDb = 0.0, loudnessADb = -1.0, loudnessBDb = -2.0, stepDb = 1.0, minDb = -18.0)
        assertEquals(0.0, matched, 1e-9)
        val residual = Dsp.abResidualDb(currentDb = 0.0, loudnessADb = -1.0, loudnessBDb = -2.0, stepDb = 1.0, minDb = -18.0)
        assertEquals(1.0, residual, 1e-9)
    }

    @Test fun `FiiO 120-step 0_5 dB and 60-step 1_0 dB Dsp helpers respect volume floor and stay unbiased`() {
        val res120 = Dsp.abResidualDb(currentDb = 40.0, loudnessADb = -4.23, loudnessBDb = 0.0, stepDb = 0.5, minDb = 0.0)
        assertTrue(abs(res120) <= 0.25 + 1e-9, "120-step residual $res120 dB")
        val resLow = Dsp.abResidualDb(currentDb = 2.0, loudnessADb = -5.0, loudnessBDb = 0.0, stepDb = 1.0, minDb = 0.0)
        assertEquals(-3.0, resLow, 1e-9)
    }
}
