package com.stark.calendar.ui.month

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MonthPagerHelperTest {
    private val baseMonth = LocalDate(2026, 7, 1)

    @Test
    fun pageAndMonthConversionsHandleYearBoundaries() {
        assertEquals(LocalDate(2027, 1, 1), MonthPagerHelper.monthForPage(baseMonth, 506, 500))
        assertEquals(LocalDate(2025, 12, 1), MonthPagerHelper.monthForPage(baseMonth, 493, 500))
        assertEquals(506, MonthPagerHelper.pageForMonth(baseMonth, LocalDate(2027, 1, 20), 500, 1000))
        assertEquals(493, MonthPagerHelper.pageForMonth(baseMonth, LocalDate(2025, 12, 20), 500, 1000))
    }

    @Test
    fun currentMonthMapsToInitialPage() {
        assertEquals(500, MonthPagerHelper.pageForMonth(baseMonth, LocalDate(2026, 7, 31), 500, 1000))
    }

    @Test
    fun targetOutsidePagerRangeIsRejected() {
        assertNull(MonthPagerHelper.pageForMonth(baseMonth, LocalDate(2100, 1, 1), 500, 1000))
    }
}
