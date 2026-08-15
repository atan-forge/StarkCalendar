package com.stark.calendar.data.mapper

import com.stark.calendar.data.local.entity.EventEntity
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class EventMapperTest {
    @Test
    fun entityMappingPreservesTimestamps() {
        val created = "2026-01-01T08:00"
        val updated = "2026-01-02T09:30"
        val entity = EventEntity(
            id = 7,
            title = "Meeting",
            isAllDay = false,
            startDateTime = "2026-01-03T10:00",
            endDateTime = "2026-01-03T11:00",
            colorLabel = "blue",
            createdAt = created,
            updatedAt = updated
        )

        val event = entity.toCalendarEvent()

        assertEquals(LocalDateTime.parse(created), event.createdAt)
        assertEquals(LocalDateTime.parse(updated), event.updatedAt)
    }
}
