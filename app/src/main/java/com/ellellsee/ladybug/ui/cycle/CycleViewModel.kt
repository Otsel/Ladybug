package com.ellellsee.ladybug.ui.cycle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ellellsee.ladybug.data.repository.NutritionRepository
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.PhaseEditScope
import com.ellellsee.ladybug.domain.usecase.BuildCycleMonthCalendarUseCase
import com.ellellsee.ladybug.domain.usecase.PredictCyclePhasesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

private data class CycleNavigationState(
    val displayedMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val showPredictionsOnCalendar: Boolean = true,
    val isEditingSelectedDay: Boolean = false,
    val selectedEditScope: PhaseEditScope = PhaseEditScope.FROM_THIS_DAY
)

@HiltViewModel
class CycleViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val buildCycleMonthCalendar: BuildCycleMonthCalendarUseCase,
    private val predictCyclePhases: PredictCyclePhasesUseCase
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()
    private val navState = MutableStateFlow(
        CycleNavigationState(
            displayedMonth = YearMonth.from(today),
            selectedDate = today
        )
    )

    val uiState: StateFlow<CycleUiState> = combine(
        repository.observeCyclePhaseEvents(),
        navState
    ) { events, nav ->
        val sortedEvents = events.sortedBy { it.date }
        val forecast = predictCyclePhases(
            events = sortedEvents,
            today = today
        )
        val activePredictions = if (nav.showPredictionsOnCalendar) {
            forecast.predictedDays
        } else {
            emptyMap()
        }
        val calendar = buildCycleMonthCalendar(
            yearMonth = nav.displayedMonth,
            events = sortedEvents,
            today = today,
            predictedDays = activePredictions
        )
        val selectedResolution = buildCycleMonthCalendar.resolveDay(
            date = nav.selectedDate,
            sortedEvents = sortedEvents,
            today = today,
            predictedDays = forecast.predictedDays
        )
        val hasExplicitEventOnSelected = sortedEvents.any { it.date == nav.selectedDate }

        CycleUiState(
            displayedMonth = nav.displayedMonth,
            selectedDate = nav.selectedDate,
            today = today,
            calendar = calendar,
            selectedDayResolution = selectedResolution,
            forecast = forecast,
            showPredictionsOnCalendar = nav.showPredictionsOnCalendar,
            isEditingSelectedDay = nav.isEditingSelectedDay && !nav.selectedDate.isAfter(today),
            selectedEditScope = nav.selectedEditScope,
            canClearSelectedDayChange = hasExplicitEventOnSelected
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CycleUiState(
            displayedMonth = YearMonth.from(today),
            selectedDate = today,
            today = today
        )
    )

    fun onPreviousMonth() {
        navState.update { current ->
            val targetMonth = current.displayedMonth.minusMonths(1)
            current.copy(
                displayedMonth = targetMonth,
                isEditingSelectedDay = false
            )
        }
    }

    fun onNextMonth() {
        navState.update { current ->
            val targetMonth = current.displayedMonth.plusMonths(1)
            current.copy(
                displayedMonth = targetMonth,
                isEditingSelectedDay = false
            )
        }
    }

    fun onJumpToToday() {
        navState.update {
            it.copy(
                displayedMonth = YearMonth.from(today),
                selectedDate = today,
                isEditingSelectedDay = false
            )
        }
    }

    fun onTogglePredictionsOnCalendar() {
        navState.update { current ->
            current.copy(showPredictionsOnCalendar = !current.showPredictionsOnCalendar)
        }
    }

    fun onSelectDate(date: LocalDate) {
        navState.update { current ->
            current.copy(
                displayedMonth = YearMonth.from(date),
                selectedDate = date,
                isEditingSelectedDay = false,
                selectedEditScope = PhaseEditScope.FROM_THIS_DAY
            )
        }
    }

    fun onSelectPredictedDate(date: LocalDate) {
        navState.update { current ->
            current.copy(
                displayedMonth = YearMonth.from(date),
                selectedDate = date,
                showPredictionsOnCalendar = true,
                isEditingSelectedDay = false,
                selectedEditScope = PhaseEditScope.FROM_THIS_DAY
            )
        }
    }

    fun onToggleEditSelectedDay() {
        navState.update { current ->
            if (current.selectedDate.isAfter(today)) return@update current
            current.copy(isEditingSelectedDay = !current.isEditingSelectedDay)
        }
    }

    fun onEditScopeChanged(scope: PhaseEditScope) {
        navState.update { it.copy(selectedEditScope = scope) }
    }

    fun onSelectPhaseForDate(phase: CyclePhase) {
        val current = navState.value
        if (current.selectedDate.isAfter(today)) return

        val effectiveScope = if (current.selectedDate == today) {
            PhaseEditScope.FROM_THIS_DAY
        } else {
            current.selectedEditScope
        }

        navState.update { it.copy(isEditingSelectedDay = false) }
        viewModelScope.launch {
            repository.setCyclePhase(
                date = current.selectedDate,
                phase = phase,
                scope = effectiveScope
            )
        }
    }

    fun onClearPhaseChangeOnSelectedDay() {
        val targetDate = navState.value.selectedDate
        navState.update { it.copy(isEditingSelectedDay = false) }
        viewModelScope.launch {
            repository.clearCyclePhaseChange(targetDate)
        }
    }
}
