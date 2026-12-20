package io.github.tom3k5.headphonesshapepeq.ui.dac

import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import kotlin.test.Test
import kotlin.test.assertEquals

class DacScreenOrderTest {
    @Test
    fun `TRN settings group balance and mic in section 1 and output, gain and filter in section 2`() {
        val ordered = orderDacSettings(DeviceTarget.TRN.settings)
        assertEquals(
            listOf("balance", "mic", "work-mode", "gain-mode", "dac-filter"),
            ordered.map { it.id },
        )
        assertEquals(
            listOf(true, false, true, false, false),
            ordered.indices.map { hasDacSectionBreakBefore(ordered, it) },
        )
    }

    @Test
    fun `Melody settings put balance first, peripheral rows next, then output, gain, filter and volume`() {
        val ordered = orderDacSettings(DeviceTarget.MELODY.settings)
        assertEquals(
            listOf("balance", "uac", "buttons", "light", "dre", "mic", "output", "gain", "filter", "volume-steps", "volume"),
            ordered.map { it.id },
        )
        assertEquals(
            listOf(true, false, false, false, false, false, true, false, false, false, false),
            ordered.indices.map { hasDacSectionBreakBefore(ordered, it) },
        )
    }

    @Test
    fun `Position settings put mic and gain rows before eq-index at bottom`() {
        val ordered = orderDacSettings(DeviceTarget.MOONDROP_POSITION.settings)
        assertEquals(
            listOf("mic-gain", "global-gain", "pre-gain", "eq-index"),
            ordered.map { it.id },
        )
        assertEquals(
            listOf(true, false, false, true),
            ordered.indices.map { hasDacSectionBreakBefore(ordered, it) },
        )
    }
}
