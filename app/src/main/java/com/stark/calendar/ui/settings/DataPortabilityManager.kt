package com.stark.calendar.ui.settings

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.stark.calendar.data.local.StarkDatabase
import com.stark.calendar.data.local.entity.HolidayDatasetEntity
import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.data.mapper.toEventEntity
import com.stark.calendar.domain.holiday.HolidayFileValidator
import com.stark.calendar.domain.holiday.HolidayRepository
import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.repository.EventRepository
import com.stark.calendar.notification.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

sealed interface DataExportOutcome {
    data object Exported : DataExportOutcome
    data object NoEvents : DataExportOutcome
    data object Failed : DataExportOutcome
}

data class EventImportOutcome(
    val importedCount: Int,
    val remindersReconciled: Boolean
)

internal data class HolidayImportPreview(
    val year: Int,
    val holidays: List<HolidayEntity>,
    val recordCount: Int,
    val replacesExistingData: Boolean
)

@Singleton
class DataPortabilityManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: StarkDatabase,
    private val repository: EventRepository,
    private val holidayRepository: HolidayRepository,
    private val reminderScheduler: ReminderScheduler
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = false
    }

    suspend fun exportData(uri: Uri): DataExportOutcome {
        val events = repository.getAllEvents().first()
        if (events.isEmpty()) return DataExportOutcome.NoEvents
        return try {
            val output = context.contentResolver.openOutputStream(uri)
                ?: error("Output unavailable")
            output.use { it.write(json.encodeToString(events).toByteArray(StandardCharsets.UTF_8)) }
            DataExportOutcome.Exported
        } catch (_: Exception) {
            DataExportOutcome.Failed
        }
    }

    suspend fun importData(uri: Uri): Result<EventImportOutcome> {
        val input = readInput(uri).getOrElse { return Result.failure(it) }
        val decoded = DataImportValidator.decode<List<CalendarEvent>>(input, json).getOrElse {
            return Result.failure(it)
        }
        val imported = decoded.map { it.copy(title = it.title.trim()) }
        DataImportValidator.validateEvents(imported).getOrElse { return Result.failure(it) }
        val existing = repository.getAllEvents().first()
        val newEvents = DataImportDeduplicator.newEvents(imported, existing)
        if (newEvents.isEmpty()) return Result.success(EventImportOutcome(0, true))

        runCatching {
            database.withTransaction {
                val idMap = mutableMapOf<Long, Long>()
                newEvents.filter { it.recurrenceId == null }.forEach { event ->
                    val newId = database.eventDao().insertEvent(event.copy(id = 0, recurrenceId = null).toEventEntity())
                    if (event.id != 0L) idMap[event.id] = newId
                }
                newEvents.filter { it.recurrenceId != null }.forEach { event ->
                    val parentId = idMap[event.recurrenceId]
                        ?: error("Invalid recurrence reference")
                    database.eventDao().insertEvent(
                        event.copy(id = 0, recurrenceId = parentId).toEventEntity()
                    )
                }
            }
        }.getOrElse { return Result.failure(it) }

        val remindersReconciled = runCatching {
            reminderScheduler.rescheduleAll(repository.getAllEvents().first())
        }.isSuccess
        return Result.success(EventImportOutcome(newEvents.size, remindersReconciled))
    }

    internal suspend fun prepareHolidayImport(uri: Uri): Result<HolidayImportPreview> = runCatching {
        val input = readInput(uri).getOrThrow()
        val validated = HolidayFileValidator.validate(input, json).getOrThrow()
        val startDate = "${validated.year}-01-01"
        val endDate = "${validated.year}-12-31"
        val replacesExistingData =
            database.holidayDao().isYearAuthoritative(validated.year) ||
                holidayRepository.getHolidaysForRange(startDate, endDate).first().isNotEmpty()
        HolidayImportPreview(
            year = validated.year,
            holidays = validated.holidays,
            recordCount = validated.holidays.size,
            replacesExistingData = replacesExistingData
        )
    }

    internal suspend fun commitHolidayImport(preview: HolidayImportPreview): Result<Int> = runCatching {
        val startDate = "${preview.year}-01-01"
        val endDate = "${preview.year}-12-31"
        database.withTransaction {
            database.holidayDao().deleteHolidaysForRange(startDate, endDate)
            database.holidayDao().insertHolidays(preview.holidays)
            database.holidayDao().insertHolidayDataset(HolidayDatasetEntity(preview.year))
        }
        preview.recordCount
    }

    private fun readInput(uri: Uri): Result<String> = runCatching {
        val input = context.contentResolver.openInputStream(uri) ?: error("Input unavailable")
        input.use(HolidayFileValidator::readUtf8)
    }
}
