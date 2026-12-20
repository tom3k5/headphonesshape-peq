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
        // ZSN Pro X -> EW300 on Position, measured on this tree: A is -2.649 dB.
        val loudA = -2.649
        val globalB = Dsp.abMatchedControlDb(0.0, loudA, factory, Dsp.POSITION_GLOBAL_GAIN_STEP_DB, -18.0)
        val residual = Dsp.abResidualDb(0.0, loudA, factory, Dsp.POSITION_GLOBAL_GAIN_STEP_DB, -18.0)
        assertEquals(-1.0, globalB, 1e-9)
        assertTrue(abs(residual) < 0.5, "Position residual $residual dB")
        val oldGlobalB = -3.0
        val oldResidual = loudA - (factory + oldGlobalB)
        assertTrue(abs(oldResidual) > 2.0, "old flat-B match should stay the large miss, got $oldResidual")
        assertTrue(abs(residual) < abs(oldResidual) - 1.5)
    }

    @Test fun `A B does not raise the B control above the level already in use`() {
        val matched = Dsp.abMatchedControlDb(currentDb = 0.0, loudnessADb = -1.0, loudnessBDb = -2.0, stepDb = 1.0, minDb = -18.0)
        assertEquals(0.0, matched, 1e-9)
        val residual = Dsp.abResidualDb(0.0, -1.0, -2.0, 1.0, -18.0)
        assertEquals(1.0, residual, 1e-9)
    }
}
