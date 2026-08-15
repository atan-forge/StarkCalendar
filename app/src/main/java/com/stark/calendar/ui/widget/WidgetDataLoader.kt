package com.stark.calendar.ui.widget

import com.stark.calendar.data.local.dao.EventDao
import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.data.mapper.toCalendarEvent
import com.stark.calendar.domain.holiday.HolidayRepository
import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.util.RecurrenceHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import javax.inject.Inject

data class WidgetData(
    val events: List<CalendarEvent>,
    val holidays: List<HolidayEntity>
)

class WidgetDataLoader @Inject constructor(
    private val eventDao: EventDao,
    private val holidayRepository: HolidayRepository
) {
    suspend fun load(month: LocalDate): WidgetData {
        return withContext(Dispatchers.IO) {
            val (gridStart, gridEnd) = WidgetDisplayHelper.gridRange(month)
            val events = eventDao.getEventsForRange(
                gridStart.toString() + "T00:00",
                gridEnd.toString() + "T23:59:59"
            ).first().map { it.toCalendarEvent() }
            val expanded = RecurrenceHelper.expandEvents(events, gridStart, gridEnd)
            val holidays = holidayRepository.getHolidaysForRange(gridStart.toString(), gridEnd.toString()).first()
            WidgetData(expanded, holidays)
        }
    }
}
