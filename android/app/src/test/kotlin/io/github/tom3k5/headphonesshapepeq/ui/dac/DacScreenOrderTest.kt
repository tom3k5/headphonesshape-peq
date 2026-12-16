package io.github.tom3k5.headphonesshapepeq.ui.dac

import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import kotlin.test.Test
import kotlin.test.assertEquals

class DacScreenOrderTest {
    @Test
    fun `TRN settings put balance below DAC sound and mic between balance and headphones-plus-thumb-zone`() {
        assertEquals(
            listOf("balance", "mic", "work-mode", "gain-mode", "dac-filter"),
            orderDacSettings(DeviceTarget.TRN.settings).map { it.id },
        )
    }

    @Test
    fun `Melody settings put balance first, peripheral rows next, then output, gain, filter and volume`() {
        assertEquals(
            listOf("balance", "uac", "buttons", "light", "dre", "mic", "output", "gain", "filter", "volume-steps", "volume"),
            orderDacSettings(DeviceTarget.MELODY.settings).map { it.id },
        )
    }

    @Test
    fun `Position settings put mic and gain rows before eq-index at bottom`() {
        assertEquals(
            listOf("mic-gain", "global-gain", "pre-gain", "eq-index"),
            orderDacSettings(DeviceTarget.MOONDROP_POSITION.settings).map { it.id },
        )
    }
}
