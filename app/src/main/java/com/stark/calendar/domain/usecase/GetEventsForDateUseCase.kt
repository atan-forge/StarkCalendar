package com.stark.calendar.domain.usecase

import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.repository.EventRepository
import com.stark.calendar.domain.util.RecurrenceHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import javax.inject.Inject

class GetEventsForDateUseCase @Inject constructor(
    private val repository: EventRepository
) {
    operator fun invoke(date: LocalDate): Flow<List<CalendarEvent>> {
        return repository.getAllEvents().map { events ->
            RecurrenceHelper.expandEvents(events, date, date)
                .sortedWith(compareBy<CalendarEvent> { !it.isAllDay }.thenBy { it.startDateTime })
        }
    }
}
