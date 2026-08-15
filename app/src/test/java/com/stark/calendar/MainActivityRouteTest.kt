package com.stark.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MainActivityRouteTest {
    @Test
    fun eventReminderOpensTheOccurrenceEvenWhenDateIsPresent() {
        assertEquals("event/42/2026-07-17", initialRoute(42L, "2026-07-17"))
    }

    @Test
    fun dateWithoutEventOpensDay() {
        assertEquals("day/2026-07-17", initialRoute(0L, "2026-07-17"))
    }

    @Test
    fun malformedDateFallsBackToMonth() {
        assertNull(initialRoute(0L, "not-a-date"))
    }

    @Test
    fun eventWithMalformedDateStillOpensWithoutAnOccurrenceDate() {
        assertEquals("event/42/none", initialRoute(42L, "not-a-date"))
    }

    @Test
    fun nonPositiveEventIdIsRejected() {
        assertNull(initialRoute(-1L, null))
    }
}
