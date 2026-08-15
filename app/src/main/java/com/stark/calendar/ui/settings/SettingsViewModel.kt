package com.stark.calendar.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stark.calendar.R
import com.stark.calendar.domain.holiday.HolidayCoverageHelper
import com.stark.calendar.domain.holiday.HolidayCoverageSummary
import com.stark.calendar.domain.holiday.HolidayFileValidationException
import com.stark.calendar.domain.holiday.HolidayFileValidationFailure
import com.stark.calendar.domain.holiday.HolidayRepository
import com.stark.calendar.domain.repository.EventRepository
import com.stark.calendar.util.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val portabilityManager: DataPortabilityManager,
    private val holidayRepository: HolidayRepository,
    private val eventRepository: EventRepository,
    private val widgetUpdater: WidgetUpdater
) : ViewModel() {

    private val _message = MutableSharedFlow<String>()
    val message = _message.asSharedFlow()

    private val _pendingHolidayImport = MutableStateFlow<HolidayImportPreview?>(null)
    internal val pendingHolidayImport = _pendingHolidayImport.asStateFlow()

    private val _holidayImportBusy = MutableStateFlow(false)
    internal val holidayImportBusy = _holidayImportBusy.asStateFlow()

    val holidaySummary = holidayRepository.getHolidays()
        .map { HolidayCoverageHelper.summary(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HolidayCoverageSummary(emptySet(), null, emptyList(), null))

    val hasEvents = eventRepository.getAllEvents()
        .map { events -> events.any { !it.isDeleted } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun exportData(uri: Uri) {
        viewModelScope.launch {
            val message = when (portabilityManager.exportData(uri)) {
                DataExportOutcome.Exported -> R.string.backup_exported
                DataExportOutcome.NoEvents -> R.string.no_events_to_export
                DataExportOutcome.Failed -> R.string.backup_export_failed
            }
            _message.emit(context.getString(message))
        }
    }

    fun importData(uri: Uri) {
        viewModelScope.launch {
            portabilityManager.importData(uri)
                .onSuccess { outcome ->
                    _message.emit(
                        when {
                            outcome.importedCount == 0 -> context.getString(R.string.no_new_events)
                            !outcome.remindersReconciled -> context.resources.getQuantityString(
                                R.plurals.imported_events_reminder_warning,
                                outcome.importedCount,
                                outcome.importedCount
                            )
                            else -> context.resources.getQuantityString(
                                R.plurals.imported_events,
                                outcome.importedCount,
                                outcome.importedCount
                            )
                        }
                    )
                    if (outcome.importedCount > 0) widgetUpdater.update()
                }
                .onFailure { _message.emit(context.getString(R.string.backup_import_failed)) }
        }
    }

    fun importHolidays(uri: Uri) {
        if (_holidayImportBusy.value) return
        viewModelScope.launch {
            _holidayImportBusy.value = true
            try {
                portabilityManager.prepareHolidayImport(uri)
                    .onSuccess { preview ->
                        _pendingHolidayImport.value = preview
                    }
                    .onFailure { error ->
                        val message = if (
                            (error as? HolidayFileValidationException)?.reason ==
                            HolidayFileValidationFailure.MULTIPLE_YEARS
                        ) {
                            R.string.holiday_import_one_year
                        } else {
                            R.string.holiday_import_failed
                        }
                        _message.emit(context.getString(message))
                    }
            } finally {
                _holidayImportBusy.value = false
            }
        }
    }

    internal fun confirmHolidayImport() {
        val preview = _pendingHolidayImport.value ?: return
        if (_holidayImportBusy.value) return
        viewModelScope.launch {
            _holidayImportBusy.value = true
            try {
                portabilityManager.commitHolidayImport(preview)
                    .onSuccess {
                        _pendingHolidayImport.value = null
                        _message.emit(context.getString(R.string.holiday_data_updated, preview.year.toString()))
                        widgetUpdater.update()
                    }
                    .onFailure {
                        _message.emit(context.getString(R.string.holiday_import_failed))
                    }
            } finally {
                _holidayImportBusy.value = false
            }
        }
    }

    internal fun cancelHolidayImport() {
        if (!_holidayImportBusy.value) {
            _pendingHolidayImport.value = null
        }
    }
}
