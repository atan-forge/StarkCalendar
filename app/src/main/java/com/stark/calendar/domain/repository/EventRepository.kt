package com.stark.calendar.domain.repository

import com.stark.calendar.domain.model.CalendarEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface EventRepository {
    fun getAllEvents(): Flow<List<CalendarEvent>>
    suspend fun getEventById(id: Long): CalendarEvent?
    suspend fun insertEvent(event: CalendarEvent): Long
    suspend fun updateEvent(event: CalendarEvent)
    suspend fun deleteEvent(event: CalendarEvent)
    suspend fun deleteEventAndRecurrences(id: Long)
    suspend fun deleteOccurrenceAndCreateException(event: CalendarEvent, occurrenceDate: LocalDate)
    suspend fun saveOccurrence(event: CalendarEvent, occurrenceDate: LocalDate)
    suspend fun saveSeries(event: CalendarEvent): Long
    suspend fun truncateRecurrence(event: CalendarEvent, lastDate: LocalDate)
    suspend fun splitRecurrence(event: CalendarEvent, fromDate: LocalDate, replacement: CalendarEvent): Long
}
