package com.stark.calendar.ui.month

import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.domain.model.CalendarEvent
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

internal object MonthDisplayHelper {
    fun indexEvents(
        events: List<CalendarEvent>,
        rangeStart: LocalDate,
        rangeEnd: LocalDate
    ): Map<LocalDate, List<CalendarEvent>> {
        val indexed = mutableMapOf<LocalDate, MutableList<CalendarEvent>>()
        events.forEach { event ->
            var date = maxOf(event.startDateTime.date, rangeStart)
            val endDate = minOf(event.endDateTime.date, rangeEnd)
            while (date <= endDate) {
                indexed.getOrPut(date) { mutableListOf() }.add(event)
                date = date.plus(1, DateTimeUnit.DAY)
            }
        }
        return indexed.mapValues { (_, dayEvents) ->
            dayEvents.sortedWith(
                compareByDescending<CalendarEvent> { it.isAllDay }
                    .thenBy { it.startDateTime.time }
                    .thenBy { it.title.lowercase() }
            )
        }
    }

    fun indexHolidays(holidays: List<HolidayEntity>): Map<LocalDate, List<HolidayEntity>> {
        return holidays.mapNotNull { holiday ->
            runCatching { LocalDate.parse(holiday.date) }.getOrNull()?.let { it to holiday }
        }.groupBy({ it.first }, { it.second })
    }
}
