package com.stark.calendar.ui.settings

import com.stark.calendar.domain.model.CalendarEvent

object DataImportDeduplicator {
    fun newEvents(
        imported: List<CalendarEvent>,
        existing: List<CalendarEvent>
    ): List<CalendarEvent> {
        val keys = existing.mapTo(mutableSetOf(), ::masterKey)
        val newMasterIds = mutableSetOf<Long>()
        val newZeroIdMasters = mutableSetOf<CalendarEvent>()
        imported.filter { it.recurrenceId == null }.forEach { master ->
            if (keys.add(masterKey(master))) {
                if (master.id == 0L) newZeroIdMasters += master else newMasterIds += master.id
            }
        }

        return imported.filter { event ->
            if (event.recurrenceId != null) {
                event.recurrenceId in newMasterIds
            } else {
                event.id in newMasterIds || event in newZeroIdMasters
            }
        }
    }

    private fun masterKey(event: CalendarEvent): List<Any?> = listOf(
        event.title.trim(), event.isAllDay, event.startDateTime, event.endDateTime,
        event.colorLabel, event.recurrenceRule, event.reminderOffset, event.isDeleted
    )
}
