package io.github.tom3k5.headphonesshapepeq.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class Etap2CoreTest {
    @Test fun `responseDbAtRate captures Nyquist cramping at 48 kHz vs 384 kHz for high treble peaks`() {
        val treblePeak = listOf(Band("b1", FilterType.PEAK, 12_000.0, 6.0, 1.4, enabled = true))
        val c48 = Dsp.responseDbAtRate(treblePeak, ShelfForm.Q, 48_000.0)
        val c384 = Dsp.responseDbAtRate(treblePeak, ShelfForm.Q, Dsp.OVERSAMPLED_FS)
        val maxDiff = Dsp.maxCrampingDb(treblePeak, ShelfForm.Q, 48_000.0, minFreqHz = 2_000.0)

        assertTrue(maxDiff > 0.5, "Expected significant 48 kHz cramping above 2 kHz, got $maxDiff dB")
        val bassOnly = listOf(Band("b2", FilterType.PEAK, 200.0, 4.0, 1.0, enabled = true))
        val bassDiff = Dsp.maxCrampingDb(bassOnly, ShelfForm.Q, 48_000.0, minFreqHz = 2_000.0)
        assertTrue(bassDiff < 0.05, "Low frequency filter should have negligible cramping above 2 kHz: $bassDiff")
        assertTrue(c384.last() > c48.last(), "Uncramped reference stays higher near 20 kHz than 48 kHz RBJ")
    }

    @Test fun `loudnessDeltaDb accounts for preamp and midrange EQ gain`() {
        val bassBoostOnly = listOf(Band("b1", FilterType.LOW_SHELF, 80.0, 4.0, 0.7, enabled = true))
        val bassDelta = Dsp.loudnessDeltaDb(bassBoostOnly, ShelfForm.Q, effectivePreampDb = -4.0)
        // On a log-spaced (pink) grid with BS.1770-4 K-weighting, 80 Hz shelf adds modest perceptual loudness (~0.3 dB).
        assertTrue(bassDelta in -4.0..-3.3, "Expected around -3.7 dB, got $bassDelta")

        val midPeak = listOf(Band("b2", FilterType.PEAK, 1_000.0, 2.0, 0.7, enabled = true))
        val midDelta = Dsp.loudnessDeltaDb(midPeak, ShelfForm.Q, effectivePreampDb = -2.0)
        assertTrue(midDelta in -1.7..-0.9, "1 kHz +2 dB peak substantially offsets -2 dB preamp on pink BS.1770-4: $midDelta")

        // K-weighted pink-envelope loudness reflects 4.5 kHz presence cuts (e.g. bright planar -> Harman OE).
        val brightCut = listOf(Band("b3", FilterType.PEAK, 4_500.0, -5.0, 1.2, enabled = true))
        val cutDelta = Dsp.loudnessDeltaDb(brightCut, ShelfForm.Q, effectivePreampDb = 0.0)
        assertTrue(cutDelta < -0.5, "Expected meaningful K-weighted loudness drop for 4.5 kHz -5 dB cut, got $cutDelta")
    }

    @Test fun `ToneTilt returns identical bands at zero and shares clustered bass boost without double counting`() {
        val base = listOf(
            Band("1", FilterType.LOW_SHELF, 80.0, 1.0, 0.7, enabled = true),
            Band("2", FilterType.PEAK, 110.0, 0.0, 1.2, enabled = true),
            Band("3", FilterType.PEAK, 1_000.0, -1.0, 1.0, enabled = true),
            Band("4", FilterType.HIGH_SHELF, 8_000.0, 0.5, 0.7, enabled = true),
        )
        val caps = DeviceTarget.MICRO.caps

        assertSame(base, ToneTilt.applyToBands(base, 0.0, 0.0, 0.0, caps))

        val bassUp = ToneTilt.applyToBands(base, bassDb = 3.0, vocalsDb = 0.0, airDb = 0.0, caps = caps)
        val bassRespBase = Dsp.responseDb(base, caps.shelfForm, AutoEqTargets.TARGET_GRID)
        val bassRespAfter = Dsp.responseDb(bassUp, caps.shelfForm, AutoEqTargets.TARGET_GRID)
        val lowShift = bassRespAfter[4] - bassRespBase[4]
        assertTrue(lowShift in 1.5..4.2, "Expected smooth ~3 dB sub-bass rise without double counting, got $lowShift")
        assertTrue(abs((bassUp[2].gainDb) - base[2].gainDb) <= 1.2, "1 kHz band stays controlled: ${bassUp[2].gainDb}")

        val airUp = ToneTilt.applyToBands(base, bassDb = 0.0, vocalsDb = 0.0, airDb = 4.0, caps = caps)
        assertTrue(airUp[3].gainDb > base[3].gainDb + 1.5, "Air tilt boosts high-shelf band: ${airUp[3].gainDb}")
    }

    @Test fun `DeviceSpecs summarizes hardware capabilities accurately`() {
        val microSpec = DeviceSpecs.summarize(DeviceTarget.MICRO)
        assertEquals(8, microSpec.bandCount)
        assertTrue("PK" in microSpec.filterCodes && "LS" in microSpec.filterCodes && "HS" in microSpec.filterCodes)
        assertTrue(microSpec.supportsAb)
        assertEquals("1 dB", microSpec.preampStepLabel)

        val position = DeviceTarget.findDevice(0x35D8, 0x0123, "MOONDROP Position")!!
        val posSpec = DeviceSpecs.summarize(position)
        assertEquals(8, posSpec.bandCount)
        assertEquals("0.5 dB", posSpec.preampStepLabel)
        assertTrue(!posSpec.readOnly)
        assertTrue(position.supportsSlotAb)
        assertTrue(posSpec.supportsAb)

        val ds3 = DeviceSpecs.summarize(DeviceTarget.FOSI_DS3, reportedRateHz = 96_000)
        assertEquals(32, ds3.bandCount)
        assertEquals(96_000, ds3.sampleRateHz)
        assertTrue(!ds3.uac1Only)

        val ds3Uac1 = DeviceSpecs.summarize(DeviceTarget.FOSI_DS3_UAC1, reportedRateHz = 48_000)
        assertEquals(48_000, ds3Uac1.sampleRateHz)
        assertTrue(ds3Uac1.uac1Only)

        // Hardware A/B & volatile RAM audition matrix across protocols:
        // Verified volatile RAM audition: TRN, Micro, Truthear KEYX, MOONDROP Position.
        assertTrue(DeviceTarget.TRN.supportsAb && DeviceTarget.TRN.supportsRamAb && DeviceTarget.TRN.supportsRamAudition)
        assertTrue(DeviceTarget.TRN.experimental)
        assertTrue(DeviceSpecs.summarize(DeviceTarget.TRN).supportsAb)
        assertTrue(DeviceTarget.MICRO.supportsRamAb && DeviceTarget.MICRO.supportsRamAudition)
        assertTrue(DeviceTarget.TRUTHEAR_KEYX.isTruthearKeyx)
        assertTrue(DeviceTarget.TRUTHEAR_KEYX.supportsRamAb && DeviceTarget.TRUTHEAR_KEYX.supportsRamAudition)
        assertTrue(DeviceSpecs.summarize(DeviceTarget.TRUTHEAR_KEYX).supportsAb)
        assertTrue(position.supportsRamAudition && !position.supportsRamAb)
        assertTrue(DeviceTarget.KA15.supportsSlotAb)
        assertTrue(DeviceSpecs.summarize(DeviceTarget.KA15).supportsAb)
        assertTrue(DeviceTarget.MELODY.supportsSlotAb)
        assertTrue(DeviceTarget.FOSI_DS3.supportsSlotAb)
        assertTrue(DeviceTarget.FOSI_DS3_UAC1.supportsSlotAb)
        // Unverified / flash-persisting WalkPlay & KTmicro devices MUST stay excluded from RAM audition & A/B.
        assertTrue(!DeviceTarget.MAX.supportsAb && !DeviceTarget.MAX.supportsSlotAb && !DeviceTarget.MAX.supportsRamAudition)
        assertTrue(!DeviceTarget.SPACE_2.supportsAb && !DeviceTarget.SPACE_2.supportsSlotAb && !DeviceTarget.SPACE_2.supportsRamAudition)
        assertTrue(!DeviceTarget.EPZ_TP65.supportsAb && !DeviceTarget.EPZ_TP65.supportsSlotAb && !DeviceTarget.EPZ_TP65.supportsRamAudition)
        assertTrue(!DeviceTarget.AFUL_EMBER_01.supportsAb && !DeviceTarget.AFUL_EMBER_01.supportsSlotAb && !DeviceTarget.AFUL_EMBER_01.supportsRamAudition)
        assertTrue(!DeviceTarget.BGVP_MX1.supportsRamAb && !DeviceTarget.BGVP_MX1.supportsRamAudition)
        assertTrue(!DeviceTarget.TANCHJIM_STARGATE_II.supportsRamAb && !DeviceTarget.TANCHJIM_STARGATE_II.supportsRamAudition)
        assertTrue(!DeviceTarget.ALLEGRO_MINI.supportsAb && !DeviceTarget.ALLEGRO_MINI.supportsSlotAb && !DeviceTarget.ALLEGRO_MINI.supportsRamAudition)
    }
}
