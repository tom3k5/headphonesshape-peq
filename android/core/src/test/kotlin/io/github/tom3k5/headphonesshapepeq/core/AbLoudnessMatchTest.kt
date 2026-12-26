package io.github.tom3k5.headphonesshapepeq.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AbLoudnessMatchTest {
    @Test fun `Position A B matches Default slot 0 and stays within one global-gain step`() {
        val pos = DeviceTarget.MOONDROP_POSITION
        val factory = Dsp.loudnessDeltaDb(Dsp.POSITION_FACTORY_DEFAULT_BANDS, pos.shelfForm, Dsp.POSITION_FACTORY_PRE_GAIN_DB)
        assertTrue(factory < -1.5 && factory > -2.6, "Default slot 0 loudness $factory dB")
        val loudA = -3.1
        val globalB = Dsp.abMatchedControlDb(0.0, loudA, factory, Dsp.POSITION_GLOBAL_GAIN_STEP_DB, -18.0)
        val residual = Dsp.abResidualDb(0.0, loudA, factory, Dsp.POSITION_GLOBAL_GAIN_STEP_DB, -18.0)
        assertEquals(-1.0, globalB, 1e-9)
        assertTrue(abs(residual) < 0.5, "Position residual $residual dB")
        val oldGlobalB = -3.0
        val oldResidual = loudA - (factory + oldGlobalB)
        assertTrue(abs(oldResidual) > 2.0, "old flat-B match should stay the large miss, got $oldResidual")
        assertTrue(abs(residual) < abs(oldResidual) - 1.5)
    }

    @Test fun `Vocal ToneMood with -2 dB preamp matches music-LTAS loudness instead of over-boosting B`() {
        val trn = DeviceProtocol.TRN
        val flat = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
            .mapIndexed { i, hz -> Band("b$i", FilterType.PEAK, hz.toDouble(), 0.0, 0.71, enabled = true) }
        val vocal = ToneTilt.applyToBands(flat, -0.5, 2.0, 0.5, trn.caps)
        val pre = trn.devicePreamp(vocal, null)
        assertEquals(-2, pre)
        val loudA = Dsp.loudnessDeltaDb(vocal, trn.caps.shelfForm, pre.toDouble())
        assertTrue(loudA in -1.75..-1.35, "Expected Vocal (-2 dB preamp) music-LTAS loudness near -1.5 dB, got $loudA")
    }

    @Test fun `A B does not raise the B control above the level already in use`() {
        val matched = Dsp.abMatchedControlDb(currentDb = 0.0, loudnessADb = -1.0, loudnessBDb = -2.0, stepDb = 1.0, minDb = -18.0)
        assertEquals(0.0, matched, 1e-9)
        val residual = Dsp.abResidualDb(0.0, -1.0, -2.0, 1.0, -18.0)
        assertEquals(1.0, residual, 1e-9)
    }

    @Test fun `TRN complementary Butterworth shelves produce flat 0_01 dB A B trim with negligible ripple`() {
        val qButterworth = 1.0 / kotlin.math.sqrt(2.0)
        for (cut in listOf(-0.07, -0.37, -0.63, -0.99)) {
            val bands = listOf(
                Band("ls", FilterType.LOW_SHELF, 1_000.0, cut, qButterworth),
                Band("hs", FilterType.HIGH_SHELF, 1_000.0, cut, qButterworth),
            )
            val resp = Dsp.responseDb(bands, ShelfForm.Q)
            val maxRipple = resp.maxOf { abs(it - cut) }
            assertTrue(maxRipple < 1e-3, "Complementary shelf trim $cut dB had ripple $maxRipple dB")
        }
    }

    @Test fun `FiiO 120-step 0_5 dB and 60-step 1_0 dB A B matching respect volume floor and stay unbiased`() {
        // 120-step (0.5 dB): loudnessA = -4.23 dB at volume 80 (40.0 dB) -> matches to within 0.25 dB
        val res120 = Dsp.abResidualDb(currentDb = 40.0, loudnessADb = -4.23, loudnessBDb = 0.0, stepDb = 0.5, minDb = 0.0)
        assertTrue(abs(res120) <= 0.25 + 1e-9, "120-step residual $res120 dB")
        // Near minimum volume (vol 2 = 2.0 dB on 60-step): clamps cleanly at 0.0 and reports honest residual
        val resLow = Dsp.abResidualDb(currentDb = 2.0, loudnessADb = -5.0, loudnessBDb = 0.0, stepDb = 1.0, minDb = 0.0)
        assertEquals(-3.0, resLow, 1e-9)
    }
}
