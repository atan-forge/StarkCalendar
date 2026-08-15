package com.stark.calendar.ui.settings

import com.stark.calendar.domain.model.CalendarEvent
import kotlinx.serialization.json.Json

object DataImportValidator {
    const val MAX_RECORDS = 10_000

    fun validateEvents(events: List<CalendarEvent>): Result<Unit> {
        if (events.size > MAX_RECORDS) return Result.failure(IllegalArgumentException("Too many events"))
        if (events.any { it.title.trim().isEmpty() || it.title.trim().length > 100 }) {
            return Result.failure(IllegalArgumentException("Invalid event title"))
        }
        if (events.any {
                it.endDateTime.date < it.startDateTime.date ||
                    (!it.isAllDay && it.endDateTime.date == it.startDateTime.date &&
                        it.endDateTime.time <= it.startDateTime.time)
            }) {
            return Result.failure(IllegalArgumentException("Invalid event range"))
        }
        val ids = events.map { it.id }.filter { it != 0L }
        if (ids.size != ids.toSet().size) {
            return Result.failure(IllegalArgumentException("Duplicate event ID"))
        }
        val masterIds = events
            .filter { it.recurrenceId == null && it.recurrenceRule != null && it.id != 0L }
            .mapTo(mutableSetOf()) { it.id }
        if (events.any { it.id < 0L || it.recurrenceId?.let { parent -> parent <= 0L || parent !in masterIds } == true }) {
            return Result.failure(IllegalArgumentException("Invalid recurrence reference"))
        }
        if (events.any { it.reminderOffset != null && it.reminderOffset !in 0..525_600 }) {
            return Result.failure(IllegalArgumentException("Invalid reminder offset"))
        }
        return Result.success(Unit)
    }

    inline fun <reified T> decode(input: String, json: Json): Result<T> = runCatching {
        json.decodeFromString<T>(input)
    }
}
