package com.stark.calendar.domain.model

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

@Serializable
data class CalendarEvent(
    val id: Long = 0,
    val title: String,
    val isAllDay: Boolean,
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime,
    val colorLabel: String,
    val recurrenceRule: String? = null,
    val recurrenceId: Long? = null,
    val reminderOffset: Int? = null,
    val isDeleted: Boolean = false,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
)
