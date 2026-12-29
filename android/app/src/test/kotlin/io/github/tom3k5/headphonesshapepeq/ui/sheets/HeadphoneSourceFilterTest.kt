package io.github.tom3k5.headphonesshapepeq.ui.sheets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeadphoneSourceFilterTest {
    @Test
    fun `your headphones stay on MY when that list has entries`() {
        assertEquals("__my__", defaultHeadphoneSourceFilter(preferMy = true, myItemsNotEmpty = true))
    }

    @Test
    fun `your headphones fall back to ALL when MY is empty`() {
        assertNull(defaultHeadphoneSourceFilter(preferMy = true, myItemsNotEmpty = false))
    }

    @Test
    fun `simulate model opens on ALL even when MY has entries`() {
        assertNull(defaultHeadphoneSourceFilter(preferMy = false, myItemsNotEmpty = true))
    }

    @Test
    fun `other-rig list is visible when the kept target is already from another rig`() {
        assertEquals(false, otherRigTargetsVisible(showOtherRigs = false, keepMismatch = false))
        assertEquals(true, otherRigTargetsVisible(showOtherRigs = true, keepMismatch = false))
        assertEquals(true, otherRigTargetsVisible(showOtherRigs = false, keepMismatch = true))
        assertEquals(true, otherRigTargetsVisible(showOtherRigs = true, keepMismatch = true))
    }
}
