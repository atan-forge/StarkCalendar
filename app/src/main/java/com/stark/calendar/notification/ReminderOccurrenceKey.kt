package com.stark.calendar.notification

import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.util.RRuleHelper
import kotlinx.datetime.LocalDate

object ReminderOccurrenceKey {
    fun dateFor(event: CalendarEvent): LocalDate =
        RRuleHelper.originalOccurrenceDate(event.recurrenceRule) ?: event.startDateTime.date

    fun value(eventId: Long, date: LocalDate): String = eventId.toString() + ":" + date.toString()

    fun uri(eventId: Long, date: LocalDate): String = "starkcalendar://reminder/" + value(eventId, date)

    fun requestCode(eventId: Long, date: LocalDate): Int =
        value(eventId, date).hashCode()
}
