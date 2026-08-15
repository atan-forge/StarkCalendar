package com.stark.calendar.ui.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetStateHelperTest {
    @Test
    fun firstInvalidationChangesTheDefaultRevision() {
        assertEquals(1, WidgetStateHelper.nextRevision(null))
    }

    @Test
    fun invalidationIncrementsTheRevision() {
        assertEquals(42, WidgetStateHelper.nextRevision(41))
    }

    @Test
    fun invalidationWrapsWithoutOverflow() {
        assertEquals(0, WidgetStateHelper.nextRevision(Int.MAX_VALUE))
    }
}
