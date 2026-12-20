package io.github.tom3k5.headphonesshapepeq.ui.tune

import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.Dsp
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.ShelfForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponseGraphRangeTest {
    private val caps = DeviceTarget.MOONDROP_POSITION.caps

    @Test
    fun `rangeForCurves expands vertical bounds when Nyquist cramping ideal curve exceeds default range`() {
        val bands = listOf(
            Band(id = "shelf", type = FilterType.HIGH_SHELF, freqHz = 12_000.0, gainDb = 12.0, q = 2.0),
            Band(id = "peak", type = FilterType.PEAK, freqHz = 16_000.0, gainDb = 12.0, q = 0.71),
        )
        val expectedBase = PlotMap.range(caps, frOverlay = false)
        val base = PlotMap.rangeForCurves(caps, bands, ShelfForm.Q, targetCurve = null, originalCurve = null, showCramping = false)
        assertEquals(expectedBase, base)

        val cramped = PlotMap.rangeForCurves(
            caps,
            bands,
            ShelfForm.Q,
            targetCurve = null,
            originalCurve = null,
            showCramping = true,
            crampingRateHz = Dsp.REFERENCE_DAC_FS,
        )
        assertTrue("Expected upper bound > ${base.second} dB for cramped treble shelf, got $cramped", cramped.second > base.second)
    }
}
