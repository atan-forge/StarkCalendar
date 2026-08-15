package com.stark.calendar.ui.widget

import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.domain.model.CalendarEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetDisplayHelperTest {
    private fun event(id: Long, title: String, date: LocalDate, allDay: Boolean = false) =
        CalendarEvent(id, title, allDay, LocalDateTime(date, LocalTime(9, 0)), LocalDateTime(date, LocalTime(10, 0)), "blue", createdAt = LocalDateTime(date, LocalTime(8, 0)), updatedAt = LocalDateTime(date, LocalTime(8, 0)))

    @Test fun displayedMonthDefaultsToCurrentMonth() {
        assertEquals(
            LocalDate(2026, 7, 1),
            WidgetDisplayHelper.displayedMonth(null, null, LocalDate(2026, 7, 18))
        )
    }

    @Test fun displayedMonthUsesStoredValuesPerWidget() {
        assertEquals(
            LocalDate(2025, 12, 1),
            WidgetDisplayHelper.displayedMonth(2025, 12, LocalDate(2026, 7, 18))
        )
    }

    @Test fun invalidStoredMonthFallsBackToCurrentMonth() {
        assertEquals(
            LocalDate(2026, 7, 1),
            WidgetDisplayHelper.displayedMonth(2026, 13, LocalDate(2026, 7, 18))
        )
    }

    @Test fun monthPreviewKeepsOneTitleAndCountsTheRest() {
        val summary = WidgetDisplayHelper.monthPreview(listOf(event(1, "First", LocalDate(2026, 1, 1)), event(2, "Second", LocalDate(2026, 1, 1))))
        assertEquals("First", summary.firstEvent?.title)
        assertEquals(1, summary.hiddenCount)
    }

    @Test fun allDayEventsSortBeforeTimedEvents() {
        val date = LocalDate(2026, 1, 1)
        val events = WidgetDisplayHelper.eventsForDate(listOf(event(1, "Timed", date), event(2, "All day", date, true)), date)
        assertEquals("All day", events.first().title)
    }

    @Test fun agendaPrefersUserEvents() {
        val date = LocalDate(2026, 1, 1)
        val agenda = WidgetDisplayHelper.agenda(
            events = listOf(event(1, "Prepare", date)),
            holidays = emptyList(),
            now = LocalDateTime(date, LocalTime(8, 0)),
            displayedMonth = date
        )
        assertTrue(agenda.items.first().title == "Prepare")
        assertEquals(AgendaSource.TODAY, agenda.source)
    }

    @Test fun agendaIncludesAnOngoingMultiDayEventForToday() {
        val event = event(1, "Trip", LocalDate(2025, 12, 31)).copy(
            endDateTime = LocalDateTime(LocalDate(2026, 1, 2), LocalTime(10, 0))
        )

        val agenda = WidgetDisplayHelper.agenda(
            events = listOf(event),
            holidays = emptyList(),
            now = LocalDateTime(LocalDate(2026, 1, 1), LocalTime(15, 0)),
            displayedMonth = LocalDate(2026, 1, 1)
        )

        assertEquals(LocalDate(2026, 1, 1), agenda.items.single().date)
    }

    @Test fun agendaExcludesTimedEventsThatAlreadyEndedToday() {
        val date = LocalDate(2026, 1, 1)
        val agenda = WidgetDisplayHelper.agenda(
            events = listOf(event(1, "Finished", date)),
            holidays = emptyList(),
            now = LocalDateTime(date, LocalTime(15, 0)),
            displayedMonth = date
        )

        assertTrue(agenda.items.isEmpty())
    }

    @Test fun agendaExcludesPastHolidays() {
        val today = LocalDate(2026, 1, 2)
        val agenda = WidgetDisplayHelper.agenda(
            events = emptyList(),
            holidays = listOf(HolidayEntity("2026-01-01", "Yesterday", true)),
            now = LocalDateTime(today, LocalTime(9, 0)),
            displayedMonth = today
        )

        assertTrue(agenda.items.isEmpty())
    }

    @Test fun agendaIsScopedToTheDisplayedMonth() {
        val today = LocalDate(2026, 1, 2)
        val agenda = WidgetDisplayHelper.agenda(
            events = emptyList(),
            holidays = listOf(
                HolidayEntity("2026-01-10", "January", true),
                HolidayEntity("2026-02-10", "February", true)
            ),
            now = LocalDateTime(today, LocalTime(9, 0)),
            displayedMonth = today
        )

        assertEquals("January", agenda.items.single().title)
    }

    @Test fun pastDisplayedMonthHasNoUpcomingAgenda() {
        val now = LocalDate(2026, 2, 2)
        val agenda = WidgetDisplayHelper.agenda(
            events = listOf(event(1, "Past", LocalDate(2026, 1, 10))),
            holidays = listOf(HolidayEntity("2026-01-15", "Past holiday", true)),
            now = LocalDateTime(now, LocalTime(9, 0)),
            displayedMonth = LocalDate(2026, 1, 1)
        )

        assertTrue(agenda.items.isEmpty())
    }

    @Test fun futureDisplayedMonthShowsFutureEvents() {
        val now = LocalDate(2026, 1, 2)
        val agenda = WidgetDisplayHelper.agenda(
            events = listOf(event(1, "Future", LocalDate(2026, 2, 10))),
            holidays = emptyList(),
            now = LocalDateTime(now, LocalTime(9, 0)),
            displayedMonth = LocalDate(2026, 2, 1)
        )

        assertEquals("Future", agenda.items.single().title)
    }

    @Test fun holidayFallbackPrefersNationalHoliday() {
        val agenda = WidgetDisplayHelper.agenda(
            events = emptyList(),
            holidays = listOf(
                HolidayEntity("2026-01-02", "Joint leave", false),
                HolidayEntity("2026-01-01", "National holiday", true)
            ),
            now = LocalDateTime(LocalDate(2025, 12, 31), LocalTime(9, 0)),
            displayedMonth = LocalDate(2026, 1, 1)
        )

        assertEquals("National holiday", agenda.items.single().title)
        assertEquals(AgendaSource.HOLIDAY_FALLBACK, agenda.source)
    }

    @Test fun agendaLimitControlsVisibleItemsAndHiddenCount() {
        val date = LocalDate(2026, 1, 1)
        val events = listOf(
            event(1, "First", date),
            event(2, "Second", date),
            event(3, "Third", date)
        )

        val now = LocalDateTime(date, LocalTime(8, 0))
        val compact = WidgetDisplayHelper.agenda(events, emptyList(), now, date, limit = 2)
        val expanded = WidgetDisplayHelper.agenda(events, emptyList(), now, date, limit = 3)

        assertEquals(2, compact.items.size)
        assertEquals(1, compact.hiddenCount)
        assertEquals(3, expanded.items.size)
        assertEquals(0, expanded.hiddenCount)
    }

    @Test fun monthNavigationHandlesYearBoundaries() {
        assertEquals(
            LocalDate(2027, 1, 1),
            WidgetDisplayHelper.shiftMonth(LocalDate(2026, 12, 1), 1)
        )
        assertEquals(
            LocalDate(2026, 12, 1),
            WidgetDisplayHelper.shiftMonth(LocalDate(2027, 1, 1), -1)
        )
    }

    @Test fun displayedMonthComparisonIncludesYear() {
        assertTrue(WidgetDisplayHelper.isInDisplayedMonth(LocalDate(2026, 1, 15), LocalDate(2026, 1, 1)))
        assertTrue(!WidgetDisplayHelper.isInDisplayedMonth(LocalDate(2027, 1, 15), LocalDate(2026, 1, 1)))
    }
}
