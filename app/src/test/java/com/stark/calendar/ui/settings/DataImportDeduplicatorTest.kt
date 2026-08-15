package com.stark.calendar.ui.settings

import com.stark.calendar.domain.model.CalendarEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DataImportDeduplicatorTest {
    @Test
    fun duplicateMasterSkipsItsOverrides() {
        val master = event(10, "Series", LocalDate(2026, 1, 1))
        val override = event(11, "Series", LocalDate(2026, 1, 2), recurrenceId = 10)
        val existing = listOf(event(99, "Series", LocalDate(2026, 1, 1)))

        assertEquals(emptyList<CalendarEvent>(), DataImportDeduplicator.newEvents(listOf(master, override), existing))
    }

    @Test
    fun newMasterKeepsItsOverridesTogether() {
        val master = event(10, "Series", LocalDate(2026, 1, 1))
        val override = event(11, "Changed", LocalDate(2026, 1, 2), recurrenceId = 10)

        assertEquals(2, DataImportDeduplicator.newEvents(listOf(master, override), emptyList()).size)
    }

    private fun event(id: Long, title: String, date: LocalDate, recurrenceId: Long? = null) = CalendarEvent(
        id = id,
        title = title,
        isAllDay = false,
        startDateTime = LocalDateTime(date, LocalTime(9, 0)),
        endDateTime = LocalDateTime(date, LocalTime(10, 0)),
        colorLabel = "blue",
        recurrenceRule = recurrenceId?.let { "X-ORIGINAL-DATE=20260102" },
        recurrenceId = recurrenceId,
        createdAt = LocalDateTime(date, LocalTime(8, 0)),
        updatedAt = LocalDateTime(date, LocalTime(8, 0))
    )
}
