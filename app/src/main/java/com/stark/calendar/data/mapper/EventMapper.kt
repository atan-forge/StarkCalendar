package com.stark.calendar.data.mapper

import com.stark.calendar.data.local.entity.EventEntity
import com.stark.calendar.domain.model.CalendarEvent
import kotlinx.datetime.LocalDateTime

fun EventEntity.toCalendarEvent(): CalendarEvent {
    return CalendarEvent(
        id = id,
        title = title,
        isAllDay = isAllDay,
        startDateTime = LocalDateTime.parse(startDateTime),
        endDateTime = LocalDateTime.parse(endDateTime),
        colorLabel = colorLabel,
        recurrenceRule = recurrenceRule,
        recurrenceId = recurrenceId,
        reminderOffset = reminderOffset,
        isDeleted = isDeleted,
        createdAt = LocalDateTime.parse(createdAt),
        updatedAt = LocalDateTime.parse(updatedAt)
    )
}

fun CalendarEvent.toEventEntity(): EventEntity {
    return EventEntity(
        id = id,
        title = title,
        isAllDay = isAllDay,
        startDateTime = startDateTime.toString(),
        endDateTime = endDateTime.toString(),
        colorLabel = colorLabel,
        recurrenceRule = recurrenceRule,
        recurrenceId = recurrenceId,
        reminderOffset = reminderOffset,
        isDeleted = isDeleted,
        createdAt = createdAt.toString(),
        updatedAt = updatedAt.toString()
    )
}
