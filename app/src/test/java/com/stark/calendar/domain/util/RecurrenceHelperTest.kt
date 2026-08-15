package com.stark.calendar.domain.util

import com.stark.calendar.domain.model.CalendarEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class RecurrenceHelperTest {
    @Test
    fun monthlyRecurrenceKeepsMonthEndAnchor() {
        val master = event(1, LocalDate(2026, 1, 31), recurrenceRule = "FREQ=MONTHLY")
        val dates = RecurrenceHelper.expandEvents(
            listOf(master), LocalDate(2026, 1, 1), LocalDate(2026, 5, 31)
        ).map { it.startDateTime.date }

        assertEquals(
            listOf(
                LocalDate(2026, 1, 31), LocalDate(2026, 2, 28),
                LocalDate(2026, 3, 31), LocalDate(2026, 4, 30), LocalDate(2026, 5, 31)
            ),
            dates
        )
    }

    @Test
    fun yearlyLeapDayReturnsOnLeapYears() {
        val master = event(1, LocalDate(2024, 2, 29), recurrenceRule = "FREQ=YEARLY")
        val dates = RecurrenceHelper.expandEvents(
            listOf(master), LocalDate(2024, 1, 1), LocalDate(2028, 12, 31)
        ).map { it.startDateTime.date }

        assertEquals(
            listOf(
                LocalDate(2024, 2, 29), LocalDate(2025, 2, 28),
                LocalDate(2026, 2, 28), LocalDate(2027, 2, 28), LocalDate(2028, 2, 29)
            ),
            dates
        )
    }

    @Test
    fun timedMultiDayEventAppearsOnEachCoveredDate() {
        val multiDay = event(
            1,
            LocalDate(2026, 1, 1),
            endDate = LocalDate(2026, 1, 2),
            startTime = LocalTime(23, 0),
            endTime = LocalTime(1, 0)
        )

        val result = RecurrenceHelper.expandEvents(
            listOf(multiDay), LocalDate(2026, 1, 2), LocalDate(2026, 1, 2)
        )

        assertEquals(listOf(multiDay), result)
    }

    @Test
    fun deletedAndOrphanedOverridesDoNotReappear() {
        val master = event(1, LocalDate(2026, 1, 1), recurrenceRule = "FREQ=DAILY")
        val deleted = event(
            2, LocalDate(2026, 1, 2), recurrenceId = 1,
            recurrenceRule = "X-ORIGINAL-DATE=20260102", isDeleted = true
        )
        val orphan = event(
            3, LocalDate(2026, 1, 2), recurrenceId = 99,
            recurrenceRule = "X-ORIGINAL-DATE=20260102"
        )

        val dates = RecurrenceHelper.expandEvents(
            listOf(master, deleted, orphan), LocalDate(2026, 1, 1), LocalDate(2026, 1, 3)
        ).map { it.startDateTime.date }

        assertEquals(listOf(LocalDate(2026, 1, 1), LocalDate(2026, 1, 3)), dates)
    }

    @Test
    fun oldDailySeriesCanExpandBeyondFiveThousandHistoricalOccurrences() {
        val master = event(1, LocalDate(2000, 1, 1), recurrenceRule = "FREQ=DAILY")

        val dates = RecurrenceHelper.expandEvents(
            listOf(master), LocalDate(2026, 7, 1), LocalDate(2026, 7, 3)
        ).map { it.startDateTime.date }

        assertEquals(
            listOf(LocalDate(2026, 7, 1), LocalDate(2026, 7, 2), LocalDate(2026, 7, 3)),
            dates
        )
    }

    @Test
    fun movedOverrideReplacesOriginalAndAppearsOnEditedDate() {
        val master = event(1, LocalDate(2026, 1, 1), recurrenceRule = "FREQ=DAILY")
        val moved = event(
            2,
            LocalDate(2026, 1, 5),
            recurrenceId = 1,
            recurrenceRule = "X-ORIGINAL-DATE=20260102"
        )

        val dates = RecurrenceHelper.expandEvents(
            listOf(master, moved), LocalDate(2026, 1, 1), LocalDate(2026, 1, 5)
        ).map { it.startDateTime.date }

        assertEquals(
            listOf(
                LocalDate(2026, 1, 1), LocalDate(2026, 1, 3), LocalDate(2026, 1, 4),
                LocalDate(2026, 1, 5), LocalDate(2026, 1, 5)
            ),
            dates
        )
    }

    private fun event(
        id: Long,
        date: LocalDate,
        endDate: LocalDate = date,
        startTime: LocalTime = LocalTime(9, 0),
        endTime: LocalTime = LocalTime(10, 0),
        recurrenceRule: String? = null,
        recurrenceId: Long? = null,
        isDeleted: Boolean = false
    ) = CalendarEvent(
        id = id,
        title = "Event $id",
        isAllDay = false,
        startDateTime = LocalDateTime(date, startTime),
        endDateTime = LocalDateTime(endDate, endTime),
        colorLabel = "blue",
        recurrenceRule = recurrenceRule,
        recurrenceId = recurrenceId,
        isDeleted = isDeleted,
        createdAt = LocalDateTime(date, LocalTime(8, 0)),
        updatedAt = LocalDateTime(date, LocalTime(8, 0))
    )
}
