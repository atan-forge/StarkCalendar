package com.stark.calendar.domain.usecase

import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.repository.EventRepository
import com.stark.calendar.domain.util.RecurrenceHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.*
import javax.inject.Inject

class GetEventsForMonthUseCase @Inject constructor(
    private val repository: EventRepository
) {
    operator fun invoke(year: Int, month: Month): Flow<List<CalendarEvent>> {
        val firstDayOfMonth = LocalDate(year, month, 1)
        val startDate = firstDayOfMonth.minus(firstDayOfMonth.dayOfWeek.ordinal, DateTimeUnit.DAY)
        val endDate = startDate.plus(41, DateTimeUnit.DAY)
        
        return repository.getAllEvents().map { events ->
            RecurrenceHelper.expandEvents(events, startDate, endDate)
        }
    }
}
