package com.stark.calendar.ui.event

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.model.DeleteScope
import com.stark.calendar.domain.model.RecurrenceEditScope
import com.stark.calendar.domain.util.RRuleHelper
import com.stark.calendar.domain.usecase.DeleteEventUseCase
import com.stark.calendar.domain.usecase.GetEventByIdUseCase
import com.stark.calendar.domain.usecase.SaveEventUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.*
import kotlin.time.Clock
import javax.inject.Inject

enum class RecurrenceType {
    NONE, DAILY, WEEKLY, MONTHLY, YEARLY
}

@HiltViewModel
class EventViewModel @Inject constructor(
    private val getEventByIdUseCase: GetEventByIdUseCase,
    private val saveEventUseCase: SaveEventUseCase,
    private val deleteEventUseCase: DeleteEventUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val eventId: Long = savedStateHandle.get<String>("eventId")
        ?.toLongOrNull()
        ?.takeIf { it > 0L }
        ?: 0L
    private val initialDateString: String? = savedStateHandle.get<String>("date")

    private val _uiState = MutableStateFlow(EventUiState())
    val uiState: StateFlow<EventUiState> = _uiState.asStateFlow()

    init {
        val timeZone = TimeZone.currentSystemDefault()
        val now = Clock.System.now().toLocalDateTime(timeZone)
        
        if (eventId != 0L) {
            viewModelScope.launch {
                getEventByIdUseCase(eventId)?.let { event ->
                    val requestedDate = initialDateString
                        ?.takeUnless { it == "none" }
                        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    val seriesMaster = event.recurrenceId?.let { getEventByIdUseCase(it) }
                    val recurrenceRule = seriesMaster?.recurrenceRule ?: event.recurrenceRule
                    val isRecurring = recurrenceRule != null || event.recurrenceId != null
                    val durationDays = daysBetween(event.startDateTime.date, event.endDateTime.date)
                    val displayStart = if (requestedDate != null && isRecurring) {
                        LocalDateTime(requestedDate!!, event.startDateTime.time)
                    } else {
                        event.startDateTime
                    }
                    val displayEnd = if (requestedDate != null && isRecurring) {
                        LocalDateTime(requestedDate!!.plus(durationDays, DateTimeUnit.DAY), event.endDateTime.time)
                    } else {
                        event.endDateTime
                    }
                    _uiState.value = EventUiState(
                        id = event.id,
                        title = event.title,
                        isAllDay = event.isAllDay,
                        startDate = displayStart.date,
                        startTime = event.startDateTime.time,
                        endDate = displayEnd.date,
                        endTime = event.endDateTime.time,
                        colorLabel = event.colorLabel,
                        recurrence = parseRRule(recurrenceRule),
                        recurrenceId = event.recurrenceId,
                        reminderEnabled = event.reminderOffset != null,
                        reminderOffset = event.reminderOffset ?: 10,
                        createdAt = event.createdAt,
                        updatedAt = event.updatedAt,
                        occurrenceDate = if (isRecurring) {
                            RRuleHelper.originalOccurrenceDate(event.recurrenceRule) ?: requestedDate
                        } else null
                    ).validated()
                }
            }
        } else if (initialDateString != null && initialDateString != "none") {
            val date = runCatching { LocalDate.parse(initialDateString.orEmpty()) }.getOrElse { now.date }
            _uiState.value = _uiState.value.copy(
                startDate = date,
                endDate = date
            ).validated()
        } else {
             _uiState.value = _uiState.value.copy(
                startDate = now.date,
                endDate = now.date
            ).validated()
        }
    }

    fun onTitleChange(title: String) {
        updateState { copy(title = title) }
    }

    fun onAllDayToggle(isAllDay: Boolean) {
        updateState { copy(isAllDay = isAllDay) }
    }

    fun onStartDateChange(date: LocalDate) {
        updateState { copy(startDate = date, endDate = if (endDate < date) date else endDate) }
    }

    fun onStartTimeChange(time: LocalTime) {
        updateState { copy(startTime = time) }
    }

    fun onEndDateChange(date: LocalDate) {
        updateState { copy(endDate = date) }
    }

    fun onEndTimeChange(time: LocalTime) {
        updateState { copy(endTime = time) }
    }

    fun onColorChange(color: String) {
        updateState { copy(colorLabel = color) }
    }

    fun onRecurrenceChange(type: RecurrenceType) {
        updateState { copy(recurrence = type) }
    }

    fun onReminderToggle(enabled: Boolean) {
        updateState { copy(reminderEnabled = enabled) }
    }

    fun onReminderOffsetChange(offset: Int) {
        updateState { copy(reminderOffset = offset) }
    }

    fun onSave(onSuccess: () -> Unit) {
        onSave(RecurrenceEditScope.ALL, onSuccess)
    }

    fun onSave(scope: RecurrenceEditScope, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val state = _uiState.value
            if (!state.validation.isValid) return@launch
            saveEventUseCase(state.toCalendarEvent(), scope, state.occurrenceDate)
            onSuccess()
        }
    }

    fun onDelete(scope: DeleteScope, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.id == 0L) return@launch
            deleteEventUseCase(state.toCalendarEvent(), scope)
            onSuccess()
        }
    }

    private fun updateState(transform: EventUiState.() -> EventUiState) {
        _uiState.value = _uiState.value.transform().validated()
    }

    private fun daysBetween(start: LocalDate, end: LocalDate): Int {
        var date = start
        var days = 0
        while (date < end && days < 366) {
            date = date.plus(1, DateTimeUnit.DAY)
            days++
        }
        return days
    }

    private fun toRRule(type: RecurrenceType): String? {
        return when (type) {
            RecurrenceType.NONE -> null
            RecurrenceType.DAILY -> "FREQ=DAILY"
            RecurrenceType.WEEKLY -> "FREQ=WEEKLY"
            RecurrenceType.MONTHLY -> "FREQ=MONTHLY"
            RecurrenceType.YEARLY -> "FREQ=YEARLY"
        }
    }

    private fun parseRRule(rrule: String?): RecurrenceType {
        if (rrule == null) return RecurrenceType.NONE
        val normalized = rrule.uppercase()
        return when {
            normalized.contains("FREQ=DAILY") -> RecurrenceType.DAILY
            normalized.contains("FREQ=WEEKLY") -> RecurrenceType.WEEKLY
            normalized.contains("FREQ=MONTHLY") -> RecurrenceType.MONTHLY
            normalized.contains("FREQ=YEARLY") -> RecurrenceType.YEARLY
            else -> RecurrenceType.NONE
        }
    }

    private fun EventUiState.toCalendarEvent(): CalendarEvent {
        val timeZone = TimeZone.currentSystemDefault()
        val now = Clock.System.now().toLocalDateTime(timeZone)

        return CalendarEvent(
            id = id,
            title = title.trim(),
            isAllDay = isAllDay,
            startDateTime = LocalDateTime(startDate, startTime),
            endDateTime = LocalDateTime(endDate, endTime),
            colorLabel = colorLabel,
            recurrenceRule = toRRule(recurrence),
            recurrenceId = recurrenceId,
            reminderOffset = if (reminderEnabled) reminderOffset else null,
            createdAt = createdAt ?: now,
            updatedAt = now
        )
    }
}

data class EventUiState(
    val id: Long = 0,
    val title: String = "",
    val isAllDay: Boolean = false,
    val startDate: LocalDate = LocalDate(2026, 1, 1),
    val startTime: LocalTime = LocalTime(9, 0),
    val endDate: LocalDate = LocalDate(2026, 1, 1),
    val endTime: LocalTime = LocalTime(10, 0),
    val colorLabel: String = "blue",
    val recurrence: RecurrenceType = RecurrenceType.NONE,
    val recurrenceId: Long? = null,
    val reminderEnabled: Boolean = false,
    val reminderOffset: Int = 10,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val occurrenceDate: LocalDate? = null,
    val validation: EventValidationResult = EventValidator.validate(
        title = title,
        isAllDay = isAllDay,
        startDate = startDate,
        startTime = startTime,
        endDate = endDate,
        endTime = endTime
    )
)

private fun EventUiState.validated(): EventUiState {
    return copy(
        validation = EventValidator.validate(
            title = title,
            isAllDay = isAllDay,
            startDate = startDate,
            startTime = startTime,
            endDate = endDate,
            endTime = endTime
        )
    )
}
