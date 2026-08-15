package com.stark.calendar.notification

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ReminderOccurrenceKeyTest {
    @Test fun differentOccurrencesHaveDifferentRequestCodes() {
        assertNotEquals(
            ReminderOccurrenceKey.requestCode(4L, LocalDate(2026, 1, 1)),
            ReminderOccurrenceKey.requestCode(4L, LocalDate(2026, 1, 2))
        )
    }

    @Test fun differentOccurrencesHaveDifferentIdentityUris() {
        assertNotEquals(
            ReminderOccurrenceKey.uri(4L, LocalDate(2026, 1, 1)),
            ReminderOccurrenceKey.uri(4L, LocalDate(2026, 1, 2))
        )
    }

    @Test fun scheduledReminderKeyRoundTrips() {
        val key = ScheduledReminderKey(42L, LocalDate(2026, 7, 17))

        assertEquals(key, ScheduledReminderKey.parse(key.toString()))
        assertEquals(null, ScheduledReminderKey.parse("invalid"))
    }
}
