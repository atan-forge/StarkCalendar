package com.stark.calendar.domain.util

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RRuleHelperTest {
    @Test fun untilIsReplacedDeterministically() {
        val rule = RRuleHelper.withUntil("FREQ=DAILY;UNTIL=20270101T235959Z", LocalDate(2026, 12, 31))
        assertEquals("FREQ=DAILY;UNTIL=20261231T235959Z", rule)
        assertFalse(rule.orEmpty().contains("20270101"))
    }

    @Test fun originalOccurrenceMarkerRoundTrips() {
        val rule = RRuleHelper.withOriginalOccurrenceDate(null, LocalDate(2026, 2, 3))
        assertTrue(rule.contains("X-ORIGINAL-DATE=20260203"))
        assertEquals(LocalDate(2026, 2, 3), RRuleHelper.originalOccurrenceDate(rule))
    }
}
