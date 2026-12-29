package io.github.tom3k5.headphonesshapepeq.ui.tune

import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParamStepTest {
    private val caps = DeviceTarget.MOONDROP_POSITION.caps

    @Test
    fun `gain micro step advances by 0_1 dB and respects bounds`() {
        val scale = Param.GAIN.scaleFor(caps, FilterType.PEAK)!!
        assertEquals(0.1, Param.GAIN.stepBy(0.0, +1, scale), 1e-6)
        assertEquals(-0.1, Param.GAIN.stepBy(0.0, -1, scale), 1e-6)
        assertEquals(scale.max, Param.GAIN.stepBy(scale.max, +1, scale), 1e-6)
        assertEquals(scale.min, Param.GAIN.stepBy(scale.min, -1, scale), 1e-6)
    }

    @Test
    fun `freq micro step advances by 1_24 octave and guarantees progress above min`() {
        val scale = Param.FREQ.scaleFor(caps, FilterType.PEAK)!!
        val steppedUp = Param.FREQ.stepBy(1000.0, +1, scale)
        assertTrue("Expected ~1029 Hz, got $steppedUp", steppedUp in 1025.0..1035.0)
        val steppedLow = Param.FREQ.stepBy(scale.min, +1, scale)
        assertTrue("Expected frequency strictly above ${scale.min}, got $steppedLow", steppedLow > scale.min)
    }

    @Test
    fun `q micro step adjusts smoothly without exceeding bounds`() {
        val scale = Param.Q.scaleFor(caps, FilterType.PEAK)!!
        assertEquals(1.05, Param.Q.stepBy(1.0, +1, scale), 1e-6)
        assertEquals(0.95, Param.Q.stepBy(1.0, -1, scale), 1e-6)
        assertEquals(scale.min, Param.Q.stepBy(scale.min, -1, scale), 1e-6)
    }
}
