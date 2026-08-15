package com.stark.calendar.ui.widget

import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.domain.model.CalendarEvent
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.plus

data class EventIndicatorSummary(
    val visibleEvents: List<CalendarEvent>,
    val hiddenCount: Int
)

data class MonthPreviewSummary(
    val firstEvent: CalendarEvent?,
    val hiddenCount: Int,
    val totalCount: Int
)

data class AgendaItem(
    val date: LocalDate,
    val title: String,
    val timeLabel: String,
    val colorLabel: String?,
    val isHoliday: Boolean
)

data class AgendaSummary(
    val items: List<AgendaItem>,
    val hiddenCount: Int,
    val source: AgendaSource
)

enum class AgendaSource { TODAY, SELECTED, UPCOMING, HOLIDAY_FALLBACK, EMPTY }

object WidgetDisplayHelper {
    fun displayedMonth(storedYear: Int?, storedMonth: Int?, now: LocalDate): LocalDate {
        val year = storedYear ?: now.year
        val monthNumber = storedMonth?.takeIf { it in 1..12 } ?: now.month.ordinal + 1
        return LocalDate(year, Month(monthNumber), 1)
    }

    fun monthStart(date: LocalDate): LocalDate = LocalDate(date.year, date.month, 1)

    fun shiftMonth(date: LocalDate, offset: Int): LocalDate =
        monthStart(date).plus(offset, DateTimeUnit.MONTH)

    fun isInDisplayedMonth(date: LocalDate, month: LocalDate): Boolean =
        date.year == month.year && date.month == month.month

    fun gridRange(month: LocalDate): Pair<LocalDate, LocalDate> {
        val first = monthStart(month)
        val mondayOffset = first.dayOfWeek.ordinal
        val gridStart = first.plus(-mondayOffset, DateTimeUnit.DAY)
        return gridStart to gridStart.plus(41, DateTimeUnit.DAY)
    }

    fun daysInMonthGrid(month: LocalDate): List<LocalDate> {
        val (start, end) = gridRange(month)
        return generateSequence(start) { if (it < end) it.plus(1, DateTimeUnit.DAY) else null }.toList()
    }

    fun eventsForDate(events: List<CalendarEvent>, date: LocalDate): List<CalendarEvent> =
        events.filter { it.startDateTime.date <= date && it.endDateTime.date >= date && !it.isDeleted }
            .sortedWith(compareBy<CalendarEvent>({ !it.isAllDay }, { it.startDateTime }, { it.title }))

    fun indicators(events: List<CalendarEvent>, limit: Int = 3): EventIndicatorSummary =
        EventIndicatorSummary(events.take(limit), (events.size - limit).coerceAtLeast(0))

    fun monthPreview(events: List<CalendarEvent>): MonthPreviewSummary =
        MonthPreviewSummary(events.firstOrNull(), (events.size - 1).coerceAtLeast(0), events.size)

    fun holidayForDate(holidays: List<HolidayEntity>, date: LocalDate): HolidayEntity? =
        holidays.firstOrNull { it.date == date.toString() }

    fun agenda(
        events: List<CalendarEvent>,
        holidays: List<HolidayEntity>,
        now: LocalDateTime,
        displayedMonth: LocalDate,
        limit: Int = 3
    ): AgendaSummary {
        val firstDay = monthStart(displayedMonth)
        val lastDay = firstDay.plus(1, DateTimeUnit.MONTH).plus(-1, DateTimeUnit.DAY)
        val today = now.date
        val currentMonth = monthStart(today) == firstDay

        if (lastDay < today) return AgendaSummary(emptyList(), 0, AgendaSource.EMPTY)

        val visibleStart = if (currentMonth && today > firstDay) today else firstDay
        val candidates = events.mapNotNull { event ->
            if (event.isDeleted || event.startDateTime.date > lastDay || event.endDateTime.date < visibleStart) {
                return@mapNotNull null
            }
            if (!event.isAllDay && event.endDateTime <= now) return@mapNotNull null
            val date = if (event.startDateTime.date < visibleStart) visibleStart else event.startDateTime.date
            date to event
        }.sortedWith(
            compareBy<Pair<LocalDate, CalendarEvent>>({ it.first }, { !it.second.isAllDay }, { it.second.startDateTime }, { it.second.title })
        )
        if (candidates.isNotEmpty()) {
            val items = candidates.take(limit).map { (date, event) -> event.toAgendaItem(date) }
            val source = if (currentMonth && items.any { it.date == today }) AgendaSource.TODAY else AgendaSource.UPCOMING
            return AgendaSummary(items, (candidates.size - limit).coerceAtLeast(0), source)
        }

        val holidayCandidates = holidays.mapNotNull { holiday ->
            runCatching { LocalDate.parse(holiday.date) }.getOrNull()?.let { it to holiday }
        }.filter { (date, _) -> date >= visibleStart && date <= lastDay }
            .sortedWith(compareBy({ it.first }, { if (it.second.isNational) 0 else 1 }, { it.second.name }))
        val fallback = holidayCandidates.firstOrNull()
        return if (fallback == null) AgendaSummary(emptyList(), 0, AgendaSource.EMPTY)
        else AgendaSummary(listOf(fallback.toAgendaItem()), 0, AgendaSource.HOLIDAY_FALLBACK)
    }

    private fun CalendarEvent.toAgendaItem(date: LocalDate) = AgendaItem(
        date = date,
        title = title,
        timeLabel = if (isAllDay) "" else startDateTime.time.toString().take(5),
        colorLabel = colorLabel,
        isHoliday = false
    )

    private fun Pair<LocalDate, HolidayEntity>.toAgendaItem() = AgendaItem(
        date = first,
        title = second.name,
        timeLabel = "",
        colorLabel = null,
        isHoliday = true
    )
}
