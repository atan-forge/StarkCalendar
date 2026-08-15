package com.stark.calendar.domain.usecase

import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.repository.EventRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import org.junit.Assert.assertEquals
import org.junit.Test

class GetEventsForMonthUseCaseTest {
    @Test
    fun visibleGridIncludesAdjacentMonthEvents() = runBlocking {
        val repository = FakeEventRepository(
            listOf(
                event(1, LocalDate(2026, 6, 30)),
                event(2, LocalDate(2026, 8, 9)),
                event(3, LocalDate(2026, 8, 10))
            )
        )

        val events = GetEventsForMonthUseCase(repository)(2026, Month.JULY).first()

        assertEquals(listOf(1L, 2L), events.map { it.id })
    }

    private fun event(id: Long, date: LocalDate) = CalendarEvent(
        id = id,
        title = "Event $id",
        isAllDay = false,
        startDateTime = LocalDateTime(date, LocalTime(9, 0)),
        endDateTime = LocalDateTime(date, LocalTime(10, 0)),
        colorLabel = "blue",
        createdAt = LocalDateTime(date, LocalTime(8, 0)),
        updatedAt = LocalDateTime(date, LocalTime(8, 0))
    )

    private class FakeEventRepository(private val events: List<CalendarEvent>) : EventRepository {
        override fun getAllEvents(): Flow<List<CalendarEvent>> = flowOf(events)
        override suspend fun getEventById(id: Long): CalendarEvent? = events.find { it.id == id }
        override suspend fun insertEvent(event: CalendarEvent): Long = event.id
        override suspend fun updateEvent(event: CalendarEvent) = Unit
        override suspend fun deleteEvent(event: CalendarEvent) = Unit
        override suspend fun deleteEventAndRecurrences(id: Long) = Unit
        override suspend fun deleteOccurrenceAndCreateException(event: CalendarEvent, occurrenceDate: LocalDate) = Unit
        override suspend fun saveOccurrence(event: CalendarEvent, occurrenceDate: LocalDate) = Unit
        override suspend fun saveSeries(event: CalendarEvent): Long = event.id
        override suspend fun truncateRecurrence(event: CalendarEvent, lastDate: LocalDate) = Unit
        override suspend fun splitRecurrence(
            event: CalendarEvent,
            fromDate: LocalDate,
            replacement: CalendarEvent
        ): Long = replacement.id
    }
}
