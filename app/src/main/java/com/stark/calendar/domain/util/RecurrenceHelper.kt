package com.stark.calendar.domain.util

import com.stark.calendar.domain.model.CalendarEvent
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

object RecurrenceHelper {
    fun expandEvents(
        events: List<CalendarEvent>,
        startDate: LocalDate,
        endDate: LocalDate
    ): List<CalendarEvent> {
        if (endDate < startDate) return emptyList()
        val result = mutableListOf<CalendarEvent>()
        val overrides = events.filter { it.recurrenceId != null }
        val masters = events.filter { it.recurrenceId == null && it.recurrenceRule != null && !it.isDeleted }
        val overridesByOccurrence = overrides.associateBy { override ->
            override.recurrenceId to
                (RRuleHelper.originalOccurrenceDate(override.recurrenceRule) ?: override.startDateTime.date)
        }

        events.filter { it.recurrenceId == null && it.recurrenceRule == null && !it.isDeleted }
            .filter { overlaps(it, startDate, endDate) }
            .forEach(result::add)

        masters.forEach { master ->
            val rule = parseRule(master.recurrenceRule) ?: return@forEach
            val anchor = master.startDateTime.date
            val durationDays = daysBetween(anchor, master.endDateTime.date)
            val searchStart = startDate.plus(-durationDays, DateTimeUnit.DAY)
            var occurrenceIndex = indexNear(anchor, searchStart, rule)
            var occurrence = occurrenceAt(anchor, rule, occurrenceIndex)
            while (occurrence > searchStart && occurrenceIndex > 0) {
                occurrenceIndex--
                occurrence = occurrenceAt(anchor, rule, occurrenceIndex)
            }

            var generated = 0
            while (occurrence <= endDate && generated < MAX_RANGE_OCCURRENCES) {
                if (rule.until != null && occurrence > rule.until) break
                if (rule.count != null && occurrenceIndex >= rule.count) break
                val occurrenceEvent = occurrenceEvent(master, occurrence)
                val override = overridesByOccurrence[master.id to occurrence]
                if (override != null) {
                    if (!override.isDeleted && overlaps(override, startDate, endDate)) result += override
                } else if (overlaps(occurrenceEvent, startDate, endDate)) {
                    result += occurrenceEvent
                }
                occurrenceIndex++
                occurrence = occurrenceAt(anchor, rule, occurrenceIndex)
                generated++
            }
        }

        overrides.filter { !it.isDeleted && overlaps(it, startDate, endDate) }
            .filter { override ->
                val parent = masters.firstOrNull { it.id == override.recurrenceId }
                parent != null && parent.recurrenceRule != null
            }
            .filter { override -> result.none { it.id == override.id } }
            .forEach(result::add)

        return result.sortedWith(compareBy<CalendarEvent>({ !it.isAllDay }, { it.startDateTime }, { it.title }))
    }

    private fun overlaps(event: CalendarEvent, start: LocalDate, end: LocalDate): Boolean =
        event.startDateTime.date <= end && event.endDateTime.date >= start

    private fun occurrenceEvent(master: CalendarEvent, date: LocalDate): CalendarEvent {
        val durationDays = daysBetween(master.startDateTime.date, master.endDateTime.date)
        val endDate = date.plus(durationDays, DateTimeUnit.DAY)
        return master.copy(
            startDateTime = LocalDateTime(date, master.startDateTime.time),
            endDateTime = LocalDateTime(endDate, master.endDateTime.time)
        )
    }

    private fun daysBetween(start: LocalDate, end: LocalDate): Int {
        var date = start
        var days = 0
        while (date < end && days < MAX_DURATION_DAYS) {
            date = date.plus(1, DateTimeUnit.DAY)
            days++
        }
        return days
    }

    private fun occurrenceAt(anchor: LocalDate, rule: ParsedRule, index: Int): LocalDate = when (rule.frequency) {
        Frequency.DAILY -> anchor.plus(index * rule.interval, DateTimeUnit.DAY)
        Frequency.WEEKLY -> anchor.plus(index * rule.interval * 7, DateTimeUnit.DAY)
        Frequency.MONTHLY -> {
            val targetMonth = LocalDate(anchor.year, anchor.month, 1)
                .plus(index * rule.interval, DateTimeUnit.MONTH)
            val day = if (anchor.isLastDayOfMonth()) targetMonth.lastDayOfMonth()
            else minOf(anchor.day, targetMonth.lastDayOfMonth())
            LocalDate(targetMonth.year, targetMonth.month, day)
        }
        Frequency.YEARLY -> {
            val year = anchor.year + index * rule.interval
            val lastDay = LocalDate(year, anchor.month, 1)
                .plus(1, DateTimeUnit.MONTH)
                .plus(-1, DateTimeUnit.DAY)
                .day
            LocalDate(year, anchor.month, minOf(anchor.day, lastDay))
        }
    }

    private fun indexNear(anchor: LocalDate, target: LocalDate, rule: ParsedRule): Int {
        if (target <= anchor) return 0
        val estimate: Int = when (rule.frequency) {
            Frequency.DAILY -> ((target.toEpochDays() - anchor.toEpochDays()) / rule.interval).toInt()
            Frequency.WEEKLY -> ((target.toEpochDays() - anchor.toEpochDays()) / (rule.interval * 7)).toInt()
            Frequency.MONTHLY -> {
                val months = (target.year - anchor.year) * 12 + target.month.ordinal - anchor.month.ordinal
                months / rule.interval
            }
            Frequency.YEARLY -> (target.year - anchor.year) / rule.interval
        }
        return estimate.coerceAtLeast(0)
    }

    private fun LocalDate.isLastDayOfMonth(): Boolean = day == lastDayOfMonth()

    private fun LocalDate.lastDayOfMonth(): Int {
        val lastDay = LocalDate(year, month, 1)
            .plus(1, DateTimeUnit.MONTH)
            .plus(-1, DateTimeUnit.DAY)
        return lastDay.day
    }

    private fun parseRule(value: String?): ParsedRule? {
        val fields = value.orEmpty().split(';').associate {
            val index = it.indexOf('=')
            if (index < 0) it to "" else it.substring(0, index).uppercase() to it.substring(index + 1)
        }
        val frequency = when (fields["FREQ"]?.uppercase()) {
            "DAILY" -> Frequency.DAILY
            "WEEKLY" -> Frequency.WEEKLY
            "MONTHLY" -> Frequency.MONTHLY
            "YEARLY" -> Frequency.YEARLY
            else -> return null
        }
        val until = fields["UNTIL"]?.takeIf { it.length >= 8 }?.let {
            runCatching { LocalDate(it.substring(0, 4).toInt(), it.substring(4, 6).toInt(), it.substring(6, 8).toInt()) }.getOrNull()
        }
        return ParsedRule(
            frequency = frequency,
            interval = fields["INTERVAL"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1,
            count = fields["COUNT"]?.toIntOrNull()?.takeIf { it > 0 },
            until = until
        )
    }

    private data class ParsedRule(
        val frequency: Frequency,
        val interval: Int,
        val count: Int?,
        val until: LocalDate?
    )

    private enum class Frequency { DAILY, WEEKLY, MONTHLY, YEARLY }

    private const val MAX_RANGE_OCCURRENCES = 10_000
    private const val MAX_DURATION_DAYS = 366
}
