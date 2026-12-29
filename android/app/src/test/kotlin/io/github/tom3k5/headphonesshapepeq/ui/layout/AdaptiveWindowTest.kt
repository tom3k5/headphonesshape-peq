package io.github.tom3k5.headphonesshapepeq.ui.layout

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdaptiveWindowTest {
    @Test
    fun `M3 width breakpoints classify compact medium and expanded`() {
        assertEquals(WindowClass.COMPACT, classifyWindow(360.dp))
        assertEquals(WindowClass.COMPACT, classifyWindow(412.dp))
        assertEquals(WindowClass.COMPACT, classifyWindow(599.dp))
        assertEquals(WindowClass.MEDIUM, classifyWindow(600.dp))
        assertEquals(WindowClass.MEDIUM, classifyWindow(760.dp))
        assertEquals(WindowClass.MEDIUM, classifyWindow(839.dp))
        assertEquals(WindowClass.EXPANDED, classifyWindow(840.dp))
        assertEquals(WindowClass.EXPANDED, classifyWindow(1024.dp))
    }

    @Test
    fun `compact uses single pane bottom bar and bottom sheet`() {
        val m = AdaptiveMetrics(WindowClass.COMPACT, maxWidth = 412.dp, maxHeight = 892.dp)
        assertFalse(m.isTwoPane)
        assertFalse(m.useNavigationRail)
        assertFalse(m.useSideSheet)
        assertFalse(m.isCompactHeight)
    }

    @Test
    fun `medium landscape enables two pane rail side sheet and compact height flag`() {
        val m = AdaptiveMetrics(WindowClass.MEDIUM, maxWidth = 760.dp, maxHeight = 520.dp)
        assertTrue(m.isTwoPane)
        assertTrue(m.useNavigationRail)
        assertTrue(m.useSideSheet)
        assertTrue(m.isCompactHeight)
        assertEquals(340.dp, m.supportingPaneWidth)
        assertEquals(320.dp, m.listPaneWidth)
    }

    @Test
    fun `expanded tablet uses full canonical pane widths and capped side sheet`() {
        val m = AdaptiveMetrics(WindowClass.EXPANDED, maxWidth = 1024.dp, maxHeight = 768.dp)
        assertTrue(m.isTwoPane)
        assertTrue(m.useNavigationRail)
        assertTrue(m.useSideSheet)
        assertFalse(m.isCompactHeight)
        assertEquals(360.dp, m.supportingPaneWidth)
        assertEquals(360.dp, m.listPaneWidth)
        assertEquals(392.dp, m.sideSheetWidth)
    }
}
