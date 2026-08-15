package com.stark.calendar.ui.event

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventValidatorTest {
    private val date = LocalDate(2026, 1, 10)

    @Test fun blankTitleIsInvalid() {
        assertFalse(EventValidator.validate("  ", false, date, LocalTime(9, 0), date, LocalTime(10, 0)).isValid)
    }

    @Test fun sameDayEndMustBeAfterStart() {
        assertFalse(EventValidator.validate("Meeting", false, date, LocalTime(10, 0), date, LocalTime(10, 0)).isValid)
        assertTrue(EventValidator.validate("Meeting", false, date, LocalTime(23, 0), date.plus(1, DateTimeUnit.DAY), LocalTime(1, 0)).isValid)
    }

    @Test fun allDayIgnoresTimeOrdering() {
        assertTrue(EventValidator.validate("Holiday", true, date, LocalTime(18, 0), date, LocalTime(9, 0)).isValid)
    }
}
