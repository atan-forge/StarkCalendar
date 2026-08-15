package com.stark.calendar.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.stark.calendar.data.local.StarkDatabase
import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.util.RRuleHelper
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EventRepositoryRecurrenceTest {
    private lateinit var database: StarkDatabase
    private lateinit var repository: EventRepositoryImpl

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            StarkDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = EventRepositoryImpl(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun movedOccurrenceKeepsEditedDateAndOriginalMarker() = runBlocking {
        val masterId = repository.insertEvent(event(recurrenceRule = "FREQ=DAILY"))
        val edited = event(
            id = masterId,
            startDate = LocalDate(2026, 1, 5),
            endDate = LocalDate(2026, 1, 5),
            recurrenceRule = "FREQ=DAILY"
        )

        repository.saveOccurrence(edited, LocalDate(2026, 1, 2))

        val override = database.eventDao().getRecurrenceOverrides(masterId).single()
        assertEquals("2026-01-05", LocalDateTime.parse(override.startDateTime).date.toString())
        assertEquals(LocalDate(2026, 1, 2), RRuleHelper.originalOccurrenceDate(override.recurrenceRule))
    }

    @Test
    fun splitSeriesRemovesFutureOverridesAndUsesEditedStart() = runBlocking {
        val masterId = repository.insertEvent(event(recurrenceRule = "FREQ=DAILY"))
        repository.saveOccurrence(
            event(id = masterId, startDate = LocalDate(2026, 1, 4), endDate = LocalDate(2026, 1, 4)),
            LocalDate(2026, 1, 3)
        )
        val replacement = event(
            startDate = LocalDate(2026, 1, 5),
            endDate = LocalDate(2026, 1, 5),
            recurrenceRule = "FREQ=DAILY"
        )

        val replacementId = repository.splitRecurrence(
            event(id = masterId, recurrenceRule = "FREQ=DAILY"),
            LocalDate(2026, 1, 2),
            replacement
        )

        val oldMaster = repository.getEventById(masterId)!!
        val newMaster = repository.getEventById(replacementId)!!
        assertEquals("FREQ=DAILY;UNTIL=20260101", oldMaster.recurrenceRule)
        assertEquals(LocalDate(2026, 1, 5), newMaster.startDateTime.date)
        assertEquals(emptyList<Any>(), database.eventDao().getRecurrenceOverrides(masterId))
        assertNull(newMaster.recurrenceId)
    }

    private fun event(
        id: Long = 0,
        startDate: LocalDate = LocalDate(2026, 1, 1),
        endDate: LocalDate = startDate,
        recurrenceRule: String? = null
    ) = CalendarEvent(
        id = id,
        title = "Event",
        isAllDay = false,
        startDateTime = LocalDateTime(startDate, LocalTime(9, 0)),
        endDateTime = LocalDateTime(endDate, LocalTime(10, 0)),
        colorLabel = "blue",
        recurrenceRule = recurrenceRule,
        createdAt = LocalDateTime(2026, 1, 1, 8, 0),
        updatedAt = LocalDateTime(2026, 1, 1, 8, 0)
    )
}
