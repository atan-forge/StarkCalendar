package com.stark.calendar.domain.usecase

import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.model.DeleteScope
import com.stark.calendar.domain.util.RRuleHelper
import com.stark.calendar.domain.repository.EventRepository
import com.stark.calendar.notification.ReminderScheduler
import com.stark.calendar.util.WidgetUpdater
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import javax.inject.Inject

class DeleteEventUseCase @Inject constructor(
    private val repository: EventRepository,
    private val reminderScheduler: ReminderScheduler,
    private val widgetUpdater: WidgetUpdater
) {
    suspend operator fun invoke(event: CalendarEvent, scope: DeleteScope) {
        when (scope) {
            DeleteScope.ALL -> repository.deleteEventAndRecurrences(event.recurrenceId ?: event.id)
            DeleteScope.THIS_ONLY -> {
                if (event.recurrenceRule == null && event.recurrenceId == null) {
                    repository.deleteEvent(event)
                } else {
                    val date = RRuleHelper.originalOccurrenceDate(event.recurrenceRule) ?: event.startDateTime.date
                    repository.deleteOccurrenceAndCreateException(event, date)
                }
            }
            DeleteScope.THIS_AND_FOLLOWING -> {
                val date = RRuleHelper.originalOccurrenceDate(event.recurrenceRule) ?: event.startDateTime.date
                repository.truncateRecurrence(event, date.plus(-1, DateTimeUnit.DAY))
            }
        }
        reminderScheduler.rescheduleAll(repository.getAllEvents().first())
        widgetUpdater.update()
    }
}
