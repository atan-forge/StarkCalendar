package com.stark.calendar.notification

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.datetime.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class ScheduledReminderKey(val eventId: Long, val occurrenceDate: LocalDate) {
    override fun toString(): String = "$eventId|$occurrenceDate"

    companion object {
        fun parse(value: String): ScheduledReminderKey? {
            val separator = value.indexOf('|')
            if (separator <= 0) return null
            val eventId = value.substring(0, separator).toLongOrNull() ?: return null
            val date = runCatching { LocalDate.parse(value.substring(separator + 1)) }.getOrNull() ?: return null
            return ScheduledReminderKey(eventId, date)
        }
    }
}

@Singleton
class ReminderAlarmStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val preferences = context.getSharedPreferences("scheduled_reminders", Context.MODE_PRIVATE)

    @Synchronized
    fun load(): Set<ScheduledReminderKey> =
        preferences.getStringSet(KEYS, emptySet()).orEmpty().mapNotNull(ScheduledReminderKey::parse).toSet()

    @Synchronized
    fun replace(keys: Set<ScheduledReminderKey>) {
        val stored = preferences.edit()
            .putStringSet(KEYS, keys.mapTo(mutableSetOf()) { it.toString() })
            .commit()
        if (!stored) Log.w("ReminderAlarmStore", "scheduled reminder registry was not persisted")
    }

    private companion object {
        const val KEYS = "keys"
    }
}
