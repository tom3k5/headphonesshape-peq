package io.github.tom3k5.headphonesshapepeq.ui.dac

import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import kotlin.test.Test
import kotlin.test.assertEquals

class DacScreenOrderTest {
    @Test
    fun `TRN settings put peripheral rows above thumb-zone output, gain and filter`() {
        assertEquals(
            listOf("mic", "balance", "work-mode", "gain-mode", "dac-filter"),
            orderDacSettings(DeviceTarget.TRN.settings).map { it.id },
        )
    }

    @Test
    fun `Melody settings put screen and peripheral rows above output, gain, filter and volume`() {
        assertEquals(
            listOf("uac", "buttons", "light", "dre", "mic", "balance", "output", "gain", "filter", "volume-steps", "volume"),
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
