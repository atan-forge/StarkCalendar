package com.stark.calendar.ui.event

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

enum class EventValidationError {
    TITLE_REQUIRED,
    TITLE_TOO_LONG,
    END_DATE_BEFORE_START,
    END_TIME_NOT_AFTER_START
}

data class EventValidationResult(
    val titleError: EventValidationError? = null,
    val dateTimeError: EventValidationError? = null
) {
    val isValid: Boolean get() = titleError == null && dateTimeError == null
}

object EventValidator {
    const val MAX_TITLE_LENGTH = 100

    fun validate(
        title: String,
        isAllDay: Boolean,
        startDate: LocalDate,
        startTime: LocalTime,
        endDate: LocalDate,
        endTime: LocalTime
    ): EventValidationResult {
        val titleError = when {
            title.trim().isEmpty() -> EventValidationError.TITLE_REQUIRED
            title.trim().length > MAX_TITLE_LENGTH -> EventValidationError.TITLE_TOO_LONG
            else -> null
        }
        val dateTimeError = when {
            endDate < startDate -> EventValidationError.END_DATE_BEFORE_START
            !isAllDay && endDate == startDate && endTime <= startTime -> EventValidationError.END_TIME_NOT_AFTER_START
            else -> null
        }
        return EventValidationResult(titleError, dateTimeError)
    }
}
