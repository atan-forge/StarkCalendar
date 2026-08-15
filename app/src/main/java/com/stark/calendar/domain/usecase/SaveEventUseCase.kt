package com.stark.calendar.domain.usecase

import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.model.RecurrenceEditScope
import com.stark.calendar.domain.repository.EventRepository
import com.stark.calendar.notification.ReminderScheduler
import com.stark.calendar.util.WidgetUpdater
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.coroutines.flow.first
import kotlin.time.Clock
import javax.inject.Inject

class SaveEventUseCase @Inject constructor(
    private val repository: EventRepository,
    private val reminderScheduler: ReminderScheduler,
    private val widgetUpdater: WidgetUpdater
) {
    suspend operator fun invoke(
        event: CalendarEvent,
        scope: RecurrenceEditScope = RecurrenceEditScope.ALL,
        occurrenceDate: kotlinx.datetime.LocalDate? = null
    ): Long {
        val timeZone = TimeZone.currentSystemDefault()
        val now = Clock.System.now().toLocalDateTime(timeZone)
        val eventWithTimestamps = if (event.id == 0L) {
            event.copy(createdAt = now, updatedAt = now)
        } else {
            event.copy(updatedAt = now)
        }
        val existing = if (event.id == 0L) null else repository.getEventById(event.id)
        val master = existing?.recurrenceId?.let { repository.getEventById(it) } ?: existing
        val isRecurringOccurrence = occurrenceDate != null &&
            (existing?.recurrenceRule != null || existing?.recurrenceId != null)

        if (event.id != 0L && scope == RecurrenceEditScope.THIS_ONLY && isRecurringOccurrence) {
            repository.saveOccurrence(eventWithTimestamps, occurrenceDate!!)
            reminderScheduler.rescheduleAll(repository.getAllEvents().first())
            widgetUpdater.update()
            return event.id
        }
        if (event.id != 0L && scope == RecurrenceEditScope.THIS_AND_FOLLOWING && isRecurringOccurrence) {
            val id = repository.splitRecurrence(eventWithTimestamps, occurrenceDate!!, eventWithTimestamps)
            reminderScheduler.rescheduleAll(repository.getAllEvents().first())
            widgetUpdater.update()
            return id
        }

        if (event.id != 0L && scope == RecurrenceEditScope.ALL && isRecurringOccurrence && master != null) {
            val seriesEvent = eventWithTimestamps.copy(
                id = master.id,
                recurrenceId = null,
                recurrenceRule = seriesRule(eventWithTimestamps.recurrenceRule, master.recurrenceRule),
                createdAt = master.createdAt
            )
            val id = repository.saveSeries(seriesEvent)
            reminderScheduler.rescheduleAll(repository.getAllEvents().first())
            widgetUpdater.update()
            return id
        }

        val id = if (event.id == 0L) {
            repository.insertEvent(eventWithTimestamps)
        } else {
            repository.updateEvent(eventWithTimestamps)
            event.id
        }

        reminderScheduler.rescheduleAll(repository.getAllEvents().first())
        widgetUpdater.update()
        
        return id
    }

    private fun seriesRule(input: String?, existing: String?): String? {
        val inputFrequency = input?.substringBefore(';')?.uppercase()
        val existingFrequency = existing?.substringBefore(';')?.uppercase()
        return if (inputFrequency != null && inputFrequency == existingFrequency) existing else input
    }
}
