package com.stark.calendar.domain.holiday

import com.stark.calendar.data.local.entity.HolidayEntity
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayCoverageHelperTest {
    private val holidays = listOf(
        HolidayEntity("2026-12-25", "Christmas", true),
        HolidayEntity("2027-01-01", "New year", true)
    )

    @Test fun coverageUsesYearsFromDates() {
        assertEquals(setOf(2026, 2027), HolidayCoverageHelper.coveredYears(holidays))
        assertEquals(2027, HolidayCoverageHelper.latestCoveredYear(holidays))
    }

    @Test fun upcomingIsSortedAndMissingYearIsDetected() {
        val summary = HolidayCoverageHelper.summary(holidays, LocalDate(2026, 12, 1))
        assertEquals("Christmas", summary.upcomingHolidays.first().name)
        assertFalse(HolidayCoverageHelper.hasCoverage(holidays, 2025))
        assertTrue(HolidayCoverageHelper.hasCoverage(holidays, 2027))
    }
}
