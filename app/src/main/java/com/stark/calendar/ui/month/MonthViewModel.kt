package com.stark.calendar.ui.month

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.domain.holiday.HolidayRepository
import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.usecase.GetEventsForMonthUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.datetime.*
import kotlin.time.Clock
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MonthViewModel @Inject constructor(
    private val getEventsForMonthUseCase: GetEventsForMonthUseCase,
    private val holidayRepository: HolidayRepository
) : ViewModel() {

    private val _displayedMonth = MutableStateFlow(
        MonthPagerHelper.monthStart(
            Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        )
    )

    val uiState: StateFlow<MonthUiState> = _displayedMonth
        .flatMapLatest { month ->
            getEventsForMonthUseCase(month.year, month.month)
                .map { events -> MonthUiState(month, events, false) }
                .onStart { emit(MonthUiState(month, emptyList(), true)) }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            MonthUiState(_displayedMonth.value, emptyList(), true)
        )

    val holidays: StateFlow<List<HolidayEntity>> = holidayRepository.getHolidays()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onDisplayedMonthChanged(month: LocalDate) {
        _displayedMonth.value = MonthPagerHelper.monthStart(month)
    }
}

data class MonthUiState(
    val displayedMonth: LocalDate,
    val events: List<CalendarEvent>,
    val isLoading: Boolean
)
