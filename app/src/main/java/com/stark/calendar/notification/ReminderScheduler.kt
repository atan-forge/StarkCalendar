package com.stark.calendar.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.util.RecurrenceHelper
import com.stark.calendar.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val alarmStore: ReminderAlarmStore
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val reconciliationMutex = Mutex()

    private fun scheduleOccurrence(event: CalendarEvent): ScheduledReminderKey? {
        val offset = event.reminderOffset ?: return null
        if (event.isDeleted || event.id == 0L) return null
        val zone = TimeZone.currentSystemDefault()
        val triggerDate = event.startDateTime.date
        val occurrenceDate = ReminderOccurrenceKey.dateFor(event)
        val start = if (event.isAllDay) LocalDateTime(triggerDate, LocalTime(9, 0))
        else event.startDateTime
        val trigger = start.toInstant(zone).minus(offset.toLong().minutes).toEpochMilliseconds()
        if (trigger <= Clock.System.now().toEpochMilliseconds()) return null

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            data = ReminderOccurrenceKey.uri(event.id, occurrenceDate).toUri()
            putExtra("title", event.title)
            putExtra(
                "message",
                if (event.isAllDay) context.getString(R.string.all_day_event)
                else context.getString(R.string.starts_at, event.startDateTime.time.toString().take(5))
            )
            putExtra("eventId", event.id)
            putExtra("date", triggerDate.toString())
            putExtra("occurrenceDate", occurrenceDate.toString())
        }
        val pending = PendingIntent.getBroadcast(
            context,
            ReminderOccurrenceKey.requestCode(event.id, occurrenceDate),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canScheduleExact = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
        if (canScheduleExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
        return ScheduledReminderKey(event.id, occurrenceDate)
    }

    suspend fun rescheduleAll(events: List<CalendarEvent>) {
        reconciliationMutex.withLock {
            alarmStore.load().forEach(::cancel)
            val scheduled = mutableSetOf<ScheduledReminderKey>()
            try {
                val zone = TimeZone.currentSystemDefault()
                val today = Clock.System.now().toLocalDateTime(zone).date
                val end = today.plus(366, DateTimeUnit.DAY)
                val expanded = RecurrenceHelper.expandEvents(events, today, end)
                expanded.asSequence()
                    .filter { it.reminderOffset != null && !it.isDeleted }
                    .sortedBy { it.startDateTime }
                    .take(MAX_SCHEDULED_REMINDERS)
                    .forEach { occurrence ->
                        scheduleOccurrence(occurrence)?.let(scheduled::add)
                    }
            } finally {
                alarmStore.replace(scheduled)
            }
        }
    }

    private fun cancel(key: ScheduledReminderKey) {
        val pending = PendingIntent.getBroadcast(
            context,
            ReminderOccurrenceKey.requestCode(key.eventId, key.occurrenceDate),
            Intent(context, ReminderReceiver::class.java).apply {
                data = ReminderOccurrenceKey.uri(key.eventId, key.occurrenceDate).toUri()
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pending?.let(alarmManager::cancel)
    }

    private companion object {
        const val MAX_SCHEDULED_REMINDERS = 1_000
    }
}
