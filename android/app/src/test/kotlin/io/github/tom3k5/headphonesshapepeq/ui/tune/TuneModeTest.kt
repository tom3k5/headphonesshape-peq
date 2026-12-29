package io.github.tom3k5.headphonesshapepeq.ui.tune

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TuneModeTest {

    @Test
    fun `formatPairTargetDisplayName shows mood when no target or simulation is active`() {
        assertEquals("Brak", formatPairTargetDisplayName(null, null, "Brak"))
        assertEquals("Brak", formatPairTargetDisplayName("   ", " ", "Brak"))
        assertEquals("Cieplej", formatPairTargetDisplayName(null, "Cieplej", "Brak"))
        assertEquals("Wokal", formatPairTargetDisplayName(null, "Wokal", "Brak"))
        assertEquals("Jaśniej", formatPairTargetDisplayName(" ", "Jaśniej", "Brak"))
    }

    @Test
    fun `formatPairTargetDisplayName combines target or model with active mood`() {
        assertEquals("Harman IE", formatPairTargetDisplayName("Harman IE", null, "Brak"))
        assertEquals("Harman IE + Wokal", formatPairTargetDisplayName("Harman IE", "Wokal", "Brak"))
        assertEquals("HD 600 + Cieplej", formatPairTargetDisplayName(" HD 600 ", " Cieplej ", "Brak"))
        assertEquals("HD 600", formatPairTargetDisplayName("HD 600", " ", "Brak"))
    }

    @Test
    fun `formatPairTargetDisplayName shows Custom when EQ is modified without target or mood`() {
        assertEquals("Brak", formatPairTargetDisplayName(null, null, "Brak", hasCustomEq = false, customLabel = "Własny"))
        assertEquals("Własny", formatPairTargetDisplayName(null, null, "Brak", hasCustomEq = true, customLabel = "Własny"))
        assertEquals("Wokal", formatPairTargetDisplayName(null, "Wokal", "Brak", hasCustomEq = true, customLabel = "Własny"))
        assertEquals("HD 600", formatPairTargetDisplayName("HD 600", null, "Brak", hasCustomEq = true, customLabel = "Własny"))
    }

    @Test
    fun `ToneTiltState activeMood resolves Warm, Vocal, Bright and returns null for Neutral or custom`() {
        assertNull(ToneTiltState.NEUTRAL.activeMood)
        assertEquals(ToneMood.WARM, ToneTiltState(ToneMood.WARM.bassDb, ToneMood.WARM.vocalsDb, ToneMood.WARM.airDb).activeMood)
        assertEquals(ToneMood.VOCAL, ToneTiltState(ToneMood.VOCAL.bassDb, ToneMood.VOCAL.vocalsDb, ToneMood.VOCAL.airDb).activeMood)
        assertEquals(ToneMood.BRIGHT, ToneTiltState(ToneMood.BRIGHT.bassDb, ToneMood.BRIGHT.vocalsDb, ToneMood.BRIGHT.airDb).activeMood)
        assertNull(ToneTiltState(1.0, 0.0, 0.0).activeMood)
    }
}
