package com.stark.calendar.ui.settings

import com.stark.calendar.domain.holiday.HolidayFileValidator
import com.stark.calendar.domain.model.CalendarEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import java.io.ByteArrayInputStream
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataImportValidatorTest {
    private val date = LocalDate(2026, 1, 10)

    @Test
    fun sameDayTimedEventsMustEndAfterTheyStart() {
        assertFalse(DataImportValidator.validateEvents(listOf(event(endTime = LocalTime(9, 0)))).isSuccess)
        assertFalse(DataImportValidator.validateEvents(listOf(event(endTime = LocalTime(8, 0)))).isSuccess)
    }

    @Test
    fun allDayEventsIgnoreHiddenTimeOrdering() {
        val event = event(isAllDay = true, startTime = LocalTime(18, 0), endTime = LocalTime(9, 0))
        assertTrue(DataImportValidator.validateEvents(listOf(event)).isSuccess)
    }

    @Test
    fun recurrenceMustReferenceAnImportedMaster() {
        assertFalse(DataImportValidator.validateEvents(listOf(event(id = 2, recurrenceId = 99))).isSuccess)
    }

    @Test
    fun duplicateEventIdsAreRejected() {
        assertFalse(DataImportValidator.validateEvents(listOf(event(id = 1), event(id = 1))).isSuccess)
    }

    @Test
    fun overrideMustReferenceARecurringMaster() {
        val master = event(id = 1)
        val override = event(id = 2, recurrenceId = 1)

        assertTrue(DataImportValidator.validateEvents(listOf(master, override)).isFailure)
    }

    @Test
    fun reminderOffsetHasAReasonableBound() {
        assertTrue(DataImportValidator.validateEvents(listOf(event(id = 1).copy(reminderOffset = -1))).isFailure)
        assertTrue(DataImportValidator.validateEvents(listOf(event(id = 1).copy(reminderOffset = 10))).isSuccess)
    }

    @Test
    fun oversizedInputIsRejectedBeforeCompleteRead() {
        val bytes = ByteArray(HolidayFileValidator.MAX_INPUT_BYTES + 1)

        assertTrue(runCatching { HolidayFileValidator.readUtf8(ByteArrayInputStream(bytes)) }.isFailure)
    }

    private fun event(
        id: Long = 1,
        isAllDay: Boolean = false,
        startTime: LocalTime = LocalTime(9, 0),
        endTime: LocalTime = LocalTime(10, 0),
        recurrenceId: Long? = null
    ) = CalendarEvent(
        id = id,
        title = "Meeting",
        isAllDay = isAllDay,
        startDateTime = LocalDateTime(date, startTime),
        endDateTime = LocalDateTime(date, endTime),
        colorLabel = "blue",
        recurrenceId = recurrenceId,
        createdAt = LocalDateTime(date, LocalTime(8, 0)),
        updatedAt = LocalDateTime(date, LocalTime(8, 0))
    )
}
