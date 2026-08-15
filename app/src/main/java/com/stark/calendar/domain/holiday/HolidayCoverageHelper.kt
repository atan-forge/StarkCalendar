package com.stark.calendar.domain.holiday

import com.stark.calendar.data.local.entity.HolidayEntity
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

data class HolidayCoverageSummary(
    val coveredYears: Set<Int>,
    val latestCoveredYear: Int?,
    val upcomingHolidays: List<HolidayEntity>,
    val missingNextYear: Int?
)

object HolidayCoverageHelper {
    fun coveredYears(holidays: Iterable<HolidayEntity>): Set<Int> = holidays.mapNotNull {
        it.date.take(4).toIntOrNull()
    }.toSet()

    fun latestCoveredYear(holidays: Iterable<HolidayEntity>): Int? = coveredYears(holidays).maxOrNull()

    fun upcoming(
        holidays: Iterable<HolidayEntity>,
        today: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
        limit: Int = 3
    ): List<HolidayEntity> = holidays.asSequence()
        .mapNotNull { holiday ->
            runCatching { LocalDate.parse(holiday.date) }.getOrNull()?.let { date -> date to holiday }
        }
        .filter { it.first >= today }
        .sortedWith(compareBy({ it.first }, { if (it.second.isNational) 0 else 1 }, { it.second.name }))
        .take(limit)
        .map { it.second }
        .toList()

    fun summary(
        holidays: Iterable<HolidayEntity>,
        today: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    ): HolidayCoverageSummary {
        val list = holidays.toList()
        val years = coveredYears(list)
        val nextYear = today.year + 1
        return HolidayCoverageSummary(
            coveredYears = years,
            latestCoveredYear = years.maxOrNull(),
            upcomingHolidays = upcoming(list, today),
            missingNextYear = nextYear.takeUnless { it in years }
        )
    }

    fun hasCoverage(holidays: Iterable<HolidayEntity>, year: Int): Boolean =
        holidays.any { it.date.startsWith("$year-") }

    fun hasCoverageForYear(holidays: Iterable<HolidayEntity>, year: Int): Boolean =
        hasCoverage(holidays, year)

    fun relativeFutureLabel(today: LocalDate, date: LocalDate): String? {
        if (date <= today) return null
        var cursor = today
        var days = 0
        while (cursor < date && days < 3660) {
            cursor = cursor.plus(1, DateTimeUnit.DAY)
            days++
        }
        return when {
            days == 1 -> "Tomorrow"
            days < 7 -> "In " + days + " days"
            days % 7 == 0 -> "In " + (days / 7) + " weeks"
            else -> "In " + days + " days"
        }
    }
}
