package com.stark.calendar.ui.month

import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.domain.model.CalendarEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthDisplayHelperTest {
    private fun event(
        id: Long,
        title: String,
        start: LocalDate,
        end: LocalDate = start,
        allDay: Boolean = false,
        hour: Int = 9
    ) = CalendarEvent(
        id = id,
        title = title,
        isAllDay = allDay,
        startDateTime = LocalDateTime(start, LocalTime(hour, 0)),
        endDateTime = LocalDateTime(end, LocalTime(hour + 1, 0)),
        colorLabel = "blue",
        createdAt = LocalDateTime(start, LocalTime(8, 0)),
        updatedAt = LocalDateTime(start, LocalTime(8, 0))
    )

    @Test
    fun multiDayEventsAreIndexedForEveryVisibleDate() {
        val event = event(1, "Trip", LocalDate(2026, 6, 30), LocalDate(2026, 7, 2))
        val index = MonthDisplayHelper.indexEvents(
            listOf(event),
            LocalDate(2026, 7, 1),
            LocalDate(2026, 7, 31)
        )

        assertFalse(index.containsKey(LocalDate(2026, 6, 30)))
        assertEquals("Trip", index.getValue(LocalDate(2026, 7, 1)).single().title)
        assertEquals("Trip", index.getValue(LocalDate(2026, 7, 2)).single().title)
    }

    @Test
    fun allDayEventsSortBeforeTimedEvents() {
        val date = LocalDate(2026, 7, 1)
        val index = MonthDisplayHelper.indexEvents(
            listOf(event(1, "Timed", date), event(2, "All day", date, allDay = true)),
            date,
            date
        )

        assertEquals(listOf("All day", "Timed"), index.getValue(date).map { it.title })
    }

    @Test
    fun holidayIndexSkipsMalformedDatesAndKeepsDuplicateDates() {
        val index = MonthDisplayHelper.indexHolidays(
            listOf(
                HolidayEntity("2026-07-01", "First", true),
                HolidayEntity("2026-07-01", "Second", false),
                HolidayEntity("invalid", "Invalid", true)
            )
        )

        assertEquals(2, index.getValue(LocalDate(2026, 7, 1)).size)
        assertTrue(index.keys.none { it.toString() == "invalid" })
    }
}
