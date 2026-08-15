package com.stark.calendar.ui.month

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

internal object MonthPagerHelper {
    fun monthStart(date: LocalDate): LocalDate = LocalDate(date.year, date.month, 1)

    fun monthForPage(baseMonth: LocalDate, page: Int, initialPage: Int): LocalDate {
        return monthStart(baseMonth).plus(page - initialPage, DateTimeUnit.MONTH)
    }

    fun pageForMonth(
        baseMonth: LocalDate,
        targetMonth: LocalDate,
        initialPage: Int,
        pageCount: Int
    ): Int? {
        val base = monthStart(baseMonth)
        val target = monthStart(targetMonth)
        val monthOffset = (target.year - base.year) * 12 + target.month.ordinal - base.month.ordinal
        val page = initialPage + monthOffset
        return page.takeIf { it in 0 until pageCount }
    }
}
