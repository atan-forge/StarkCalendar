package com.stark.calendar.data.repository

import androidx.room.withTransaction
import com.stark.calendar.data.local.StarkDatabase
import com.stark.calendar.data.mapper.toCalendarEvent
import com.stark.calendar.data.mapper.toEventEntity
import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.repository.EventRepository
import com.stark.calendar.domain.util.RRuleHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import javax.inject.Inject

class EventRepositoryImpl @Inject constructor(
    private val database: StarkDatabase
) : EventRepository {
    private val eventDao get() = database.eventDao()

    override fun getAllEvents(): Flow<List<CalendarEvent>> =
        eventDao.getAllEvents().map { items -> items.map { it.toCalendarEvent() } }

    override suspend fun getEventById(id: Long): CalendarEvent? =
        eventDao.getEventById(id)?.toCalendarEvent()

    override suspend fun insertEvent(event: CalendarEvent): Long = eventDao.insertEvent(event.toEventEntity())

    override suspend fun updateEvent(event: CalendarEvent) = eventDao.updateEvent(event.toEventEntity())

    override suspend fun deleteEvent(event: CalendarEvent) = eventDao.deleteEvent(event.toEventEntity())

    override suspend fun deleteEventAndRecurrences(id: Long) = eventDao.deleteEventAndRecurrences(id)

    override suspend fun deleteOccurrenceAndCreateException(event: CalendarEvent, occurrenceDate: LocalDate) {
        database.withTransaction {
            val parentId = event.recurrenceId ?: event.id
            val existing = eventDao.getRecurrenceOverrides(parentId).firstOrNull { override ->
                (RRuleHelper.originalOccurrenceDate(override.recurrenceRule)
                    ?: LocalDateTime.parse(override.startDateTime).date) == occurrenceDate
            }
            if (existing != null) {
                eventDao.updateEvent(existing.copy(isDeleted = true, updatedAt = event.updatedAt.toString()))
            } else {
                val parent = eventDao.getEventById(parentId)?.toCalendarEvent() ?: event
                val durationDays = daysBetween(parent.startDateTime.date, parent.endDateTime.date)
                val exception = event.copy(
                    id = 0,
                    title = parent.title,
                    recurrenceRule = RRuleHelper.withOriginalOccurrenceDate(null, occurrenceDate),
                    recurrenceId = parentId,
                    startDateTime = LocalDateTime(occurrenceDate, parent.startDateTime.time),
                    endDateTime = LocalDateTime(occurrenceDate.plus(durationDays, DateTimeUnit.DAY), parent.endDateTime.time),
                    isDeleted = true
                )
                eventDao.insertEvent(exception.toEventEntity())
            }
        }
    }

    override suspend fun saveOccurrence(event: CalendarEvent, occurrenceDate: LocalDate) {
        database.withTransaction {
            val parentId = event.recurrenceId ?: event.id
            val existing = eventDao.getRecurrenceOverrides(parentId).firstOrNull { override ->
                (RRuleHelper.originalOccurrenceDate(override.recurrenceRule)
                    ?: LocalDateTime.parse(override.startDateTime).date) == occurrenceDate
            }
            val exception = event.copy(
                id = existing?.id ?: 0,
                recurrenceId = parentId,
                recurrenceRule = RRuleHelper.withOriginalOccurrenceDate(null, occurrenceDate),
                startDateTime = event.startDateTime,
                endDateTime = event.endDateTime,
                createdAt = existing?.let { LocalDateTime.parse(it.createdAt) } ?: event.createdAt,
                isDeleted = false
            )
            if (existing == null) eventDao.insertEvent(exception.toEventEntity())
            else eventDao.updateEvent(exception.toEventEntity())
        }
    }

    override suspend fun saveSeries(event: CalendarEvent): Long {
        return database.withTransaction {
            val parentId = event.recurrenceId ?: event.id
            val master = eventDao.getEventById(parentId)?.toCalendarEvent() ?: event
            val durationDays = daysBetween(event.startDateTime.date, event.endDateTime.date)
            val updatedMaster = event.copy(
                id = parentId,
                recurrenceId = null,
                startDateTime = LocalDateTime(master.startDateTime.date, event.startDateTime.time),
                endDateTime = LocalDateTime(
                    master.startDateTime.date.plus(durationDays, DateTimeUnit.DAY),
                    event.endDateTime.time
                ),
                createdAt = master.createdAt
            )
            eventDao.updateEvent(updatedMaster.toEventEntity())

            for (override in eventDao.getRecurrenceOverrides(parentId).filterNot { it.isDeleted }) {
                eventDao.deleteEvent(override)
            }

            parentId
        }
    }

    override suspend fun truncateRecurrence(event: CalendarEvent, lastDate: LocalDate) {
        database.withTransaction {
            val parentId = event.recurrenceId ?: event.id
            val master = eventDao.getEventById(parentId)?.toCalendarEvent() ?: event
            eventDao.updateEvent(
                master.copy(
                    recurrenceRule = RRuleHelper.withUntil(master.recurrenceRule, lastDate),
                    updatedAt = event.updatedAt
                ).toEventEntity()
            )
            deleteOverridesFrom(parentId, lastDate.plus(1, DateTimeUnit.DAY))
        }
    }

    override suspend fun splitRecurrence(event: CalendarEvent, fromDate: LocalDate, replacement: CalendarEvent): Long {
        return database.withTransaction {
            val parentId = event.recurrenceId ?: event.id
            val master = eventDao.getEventById(parentId)?.toCalendarEvent() ?: event
            eventDao.updateEvent(
                master.copy(
                    recurrenceRule = RRuleHelper.withUntil(master.recurrenceRule, fromDate.plus(-1, DateTimeUnit.DAY)),
                    updatedAt = event.updatedAt
                ).toEventEntity()
            )
            deleteOverridesFrom(parentId, fromDate)
            val newMaster = replacement.copy(
                id = 0,
                recurrenceId = null,
                startDateTime = replacement.startDateTime,
                endDateTime = replacement.endDateTime
            )
            eventDao.insertEvent(newMaster.toEventEntity())
        }
    }

    private suspend fun deleteOverridesFrom(parentId: Long, fromDate: LocalDate) {
        val overrides = eventDao.getRecurrenceOverrides(parentId).filter { override ->
                val originalDate = RRuleHelper.originalOccurrenceDate(override.recurrenceRule)
                    ?: LocalDateTime.parse(override.startDateTime).date
                originalDate >= fromDate
            }
        for (override in overrides) eventDao.deleteEvent(override)
    }

    private fun daysBetween(start: LocalDate, end: LocalDate): Int {
        var date = start
        var days = 0
        while (date < end && days < 366) {
            date = date.plus(1, DateTimeUnit.DAY)
            days++
        }
        return days
    }
}
