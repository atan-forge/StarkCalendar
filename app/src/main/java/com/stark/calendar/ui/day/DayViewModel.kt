package com.stark.calendar.ui.day

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.domain.holiday.HolidayRepository
import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.usecase.DeleteEventUseCase
import com.stark.calendar.domain.usecase.GetEventsForDateUseCase
import com.stark.calendar.domain.model.DeleteScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.*
import kotlin.time.Clock
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DayViewModel @Inject constructor(
    private val getEventsForDateUseCase: GetEventsForDateUseCase,
    private val deleteEventUseCase: DeleteEventUseCase,
    private val holidayRepository: HolidayRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val initialDate = savedStateHandle.get<String>("date")
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

    private val _currentDate = MutableStateFlow(initialDate)
    val currentDate = _currentDate.asStateFlow()

    val events: StateFlow<List<CalendarEvent>> = _currentDate
        .flatMapLatest { date ->
            getEventsForDateUseCase(date)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val holiday: StateFlow<HolidayEntity?> = _currentDate
        .flatMapLatest { date ->
            holidayRepository.getHolidays().map { list ->
                list.find { it.date == date.toString() }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun onPageChanged(dayOffset: Int) {
        _currentDate.value = initialDate.plus(dayOffset, DateTimeUnit.DAY)
    }

    fun deleteEvent(event: CalendarEvent, scope: DeleteScope) {
        viewModelScope.launch {
            deleteEventUseCase(event, scope)
        }
    }
}
