package com.ellellsee.ladybug.ui.metrics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ellellsee.ladybug.data.repository.NutritionRepository
import com.ellellsee.ladybug.domain.model.MetricWidgetType
import com.ellellsee.ladybug.domain.model.WeightChartRange
import com.ellellsee.ladybug.domain.usecase.CalculateMetricsOverviewUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject

private data class MetricsInteractionState(
    val selectedCalorieDayIndex: Int? = null,
    val selectedWeightWeekIndex: Int? = null,
    val selectedProteinDayIndex: Int? = null,
    val weightDialog: WeightLogDialogState? = null,
    val showCustomizeSheet: Boolean = false,
    val showProteinAdjustDialog: Boolean = false
)

@HiltViewModel
class MetricsViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val calculateMetricsOverview: CalculateMetricsOverviewUseCase
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()
    private val interactionState = MutableStateFlow(MetricsInteractionState())

    val uiState: StateFlow<MetricsUiState> = combine(
        repository.observeUserProfile(),
        repository.observeMetricsPreferences(),
        repository.observeLogsSince(today.minusWeeks(12)),
        interactionState
    ) { profile, prefs, logs, interaction ->
        val overview = calculateMetricsOverview(
            profile = profile,
            logs = logs,
            weightRange = prefs.weightChartRange,
            today = today
        )
        MetricsUiState(
            overview = overview,
            preferences = prefs,
            proteinGramsPerKg = profile.phasePreferences.proteinGramsPerKg,
            userWeightKg = profile.weightKg,
            selectedCalorieDayIndex = interaction.selectedCalorieDayIndex
                ?.takeIf { it in overview.calorieDays.indices },
            selectedWeightWeekIndex = interaction.selectedWeightWeekIndex
                ?.takeIf { it in overview.weeklyWeightPoints.indices },
            selectedProteinDayIndex = interaction.selectedProteinDayIndex
                ?.takeIf { it in overview.proteinDays.indices },
            weightDialog = interaction.weightDialog,
            showCustomizeSheet = interaction.showCustomizeSheet,
            showProteinAdjustDialog = interaction.showProteinAdjustDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MetricsUiState()
    )

    fun onSelectCalorieDay(index: Int) {
        interactionState.update { current ->
            val next = if (current.selectedCalorieDayIndex == index) null else index
            current.copy(selectedCalorieDayIndex = next)
        }
    }

    fun onSelectWeightWeek(index: Int) {
        interactionState.update { current ->
            val next = if (current.selectedWeightWeekIndex == index) null else index
            current.copy(selectedWeightWeekIndex = next)
        }
    }

    fun onSelectProteinDay(index: Int) {
        interactionState.update { current ->
            val next = if (current.selectedProteinDayIndex == index) null else index
            current.copy(selectedProteinDayIndex = next)
        }
    }

    fun onToggleWeightUnit() {
        val currentPrefs = uiState.value.preferences
        viewModelScope.launch {
            repository.updateMetricsPreferences(
                currentPrefs.copy(useImperialWeight = !currentPrefs.useImperialWeight)
            )
        }
    }

    fun onWeightRangeSelected(range: WeightChartRange) {
        val currentPrefs = uiState.value.preferences
        if (currentPrefs.weightChartRange == range) return
        interactionState.update { it.copy(selectedWeightWeekIndex = null) }
        viewModelScope.launch {
            repository.updateMetricsPreferences(currentPrefs.copy(weightChartRange = range))
        }
    }

    fun onOpenLogWeight() {
        val state = uiState.value
        val prefillKg = state.overview?.currentWeightKg ?: state.userWeightKg
        val displayVal = if (state.preferences.useImperialWeight) {
            prefillKg * LBS_PER_KG
        } else {
            prefillKg
        }
        interactionState.update {
            it.copy(
                weightDialog = WeightLogDialogState(
                    weightInput = String.format(Locale.US, "%.1f", displayVal),
                    selectedDate = today,
                    isEditingStartWeight = false
                )
            )
        }
    }

    fun onOpenEditStartWeight() {
        val state = uiState.value
        val startKg = state.overview?.startWeightKg ?: state.userWeightKg
        val displayVal = if (state.preferences.useImperialWeight) {
            startKg * LBS_PER_KG
        } else {
            startKg
        }
        interactionState.update {
            it.copy(
                weightDialog = WeightLogDialogState(
                    weightInput = String.format(Locale.US, "%.1f", displayVal),
                    selectedDate = today,
                    isEditingStartWeight = true
                )
            )
        }
    }

    fun onDismissWeightDialog() {
        interactionState.update { it.copy(weightDialog = null) }
    }

    fun onWeightInputChanged(value: String) {
        val sanitized = sanitizeDecimal(value)
        interactionState.update { current ->
            current.copy(
                weightDialog = current.weightDialog?.copy(
                    weightInput = sanitized,
                    showValidationError = false
                )
            )
        }
    }

    fun onWeightDateChanged(date: LocalDate) {
        if (date.isAfter(today)) return
        interactionState.update { current ->
            current.copy(
                weightDialog = current.weightDialog?.copy(selectedDate = date)
            )
        }
    }

    fun onSaveWeight() {
        val currentState = uiState.value
        val dialog = currentState.weightDialog ?: return
        val weightKg = dialog.parsedWeightKg(currentState.preferences.useImperialWeight)
        if (weightKg == null) {
            interactionState.update {
                it.copy(weightDialog = dialog.copy(showValidationError = true))
            }
            return
        }

        interactionState.update { it.copy(weightDialog = null) }
        viewModelScope.launch {
            if (dialog.isEditingStartWeight) {
                repository.updateStartWeight(weightKg)
            } else {
                repository.logScaleWeight(date = dialog.selectedDate, weightKg = weightKg)
            }
        }
    }

    fun onOpenCustomizeSheet() {
        interactionState.update { it.copy(showCustomizeSheet = true) }
    }

    fun onDismissCustomizeSheet() {
        interactionState.update { it.copy(showCustomizeSheet = false) }
    }

    fun onToggleWidgetVisibility(widget: MetricWidgetType) {
        val prefs = uiState.value.preferences
        val updatedHidden = if (widget in prefs.hiddenWidgets) {
            prefs.hiddenWidgets - widget
        } else {
            prefs.hiddenWidgets + widget
        }
        viewModelScope.launch {
            repository.updateMetricsPreferences(prefs.copy(hiddenWidgets = updatedHidden))
        }
    }

    fun onMoveWidget(widget: MetricWidgetType, moveUp: Boolean) {
        val prefs = uiState.value.preferences
        val order = prefs.widgetOrder.toMutableList()
        val index = order.indexOf(widget)
        if (index == -1) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in order.indices) return
        order.removeAt(index)
        order.add(targetIndex, widget)
        viewModelScope.launch {
            repository.updateMetricsPreferences(prefs.copy(widgetOrder = order))
        }
    }

    fun onOpenProteinAdjust() {
        interactionState.update { it.copy(showProteinAdjustDialog = true) }
    }

    fun onDismissProteinAdjust() {
        interactionState.update { it.copy(showProteinAdjustDialog = false) }
    }

    fun onSaveProteinGramsPerKg(gramsPerKg: Double) {
        interactionState.update { it.copy(showProteinAdjustDialog = false) }
        viewModelScope.launch {
            repository.updateProteinGramsPerKg(gramsPerKg)
        }
    }

    private fun sanitizeDecimal(input: String): String {
        val builder = StringBuilder()
        var hasDecimal = false
        var digitsBefore = 0
        var digitsAfter = 0

        for (char in input) {
            when {
                char.isDigit() -> {
                    if (!hasDecimal && digitsBefore < 3) {
                        builder.append(char)
                        digitsBefore++
                    } else if (hasDecimal && digitsAfter < 1) {
                        builder.append(char)
                        digitsAfter++
                    }
                }
                char == '.' && !hasDecimal && builder.isNotEmpty() -> {
                    builder.append(char)
                    hasDecimal = true
                }
            }
        }
        return builder.toString()
    }
}
