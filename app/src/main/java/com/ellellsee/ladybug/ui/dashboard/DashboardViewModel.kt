package com.ellellsee.ladybug.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ellellsee.ladybug.data.repository.NutritionRepository
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.MealEntry
import com.ellellsee.ladybug.domain.usecase.CalculateAdaptiveMacrosUseCase
import com.ellellsee.ladybug.ui.metrics.LBS_PER_KG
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

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val calculateAdaptiveMacros: CalculateAdaptiveMacrosUseCase
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()
    private val _weighInDialog = MutableStateFlow<DailyWeighInDialogState?>(null)
    private val _mealEditor = MutableStateFlow<MealEditorState?>(null)
    private val _mealPendingDelete = MutableStateFlow<MealEntry?>(null)

    val uiState: StateFlow<DashboardUiState> = combine(
        combine(
            repository.observeUserProfile(),
            repository.observeDailyLog(today),
            repository.observeMealsForDay(today),
            repository.observeCyclePhaseEvents(),
            repository.observeMetricsPreferences()
        ) { profile, log, meals, phaseEvents, metricsPrefs ->
            val effectivePhase = phaseEvents
                .sortedBy { it.date }
                .lastOrNull { !it.date.isAfter(today) }
                ?.phase
                ?: log.activePhase
            val syncedLog = log.copy(activePhase = effectivePhase)
            val targets = calculateAdaptiveMacros(
                profile = profile,
                activePhase = effectivePhase,
                isManualRecoveryDay = syncedLog.isManualRecoveryDay
            )
            DashboardUiState(
                userProfile = profile,
                todayLog = syncedLog,
                todayMeals = meals,
                macroTargets = targets,
                selectedPhase = effectivePhase,
                useImperialWeight = metricsPrefs.useImperialWeight
            )
        },
        _weighInDialog,
        _mealEditor,
        _mealPendingDelete
    ) { baseState, weighInDialog, editor, pendingDelete ->
        baseState.copy(
            weighInDialog = weighInDialog,
            mealEditor = editor,
            mealPendingDelete = pendingDelete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    fun onPhaseSelected(phase: CyclePhase) {
        viewModelScope.launch {
            repository.setCyclePhase(date = today, phase = phase)
        }
    }

    fun onLutealMaintenanceToggled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setLutealMaintenanceEnabled(enabled)
        }
    }

    fun onOpenWeighInDialog() {
        val state = uiState.value
        val displayWeight = if (state.useImperialWeight) {
            state.userProfile.weightKg * LBS_PER_KG
        } else {
            state.userProfile.weightKg
        }
        _weighInDialog.value = DailyWeighInDialogState(
            weightInput = String.format(Locale.US, "%.1f", displayWeight)
        )
    }

    fun onDismissWeighInDialog() {
        _weighInDialog.value = null
    }

    fun onWeighInInputChanged(value: String) {
        val sanitized = sanitizeDecimal(value)
        _weighInDialog.update { it?.copy(weightInput = sanitized, showValidationError = false) }
    }

    fun onSaveTodayWeighIn() {
        val currentState = uiState.value
        val dialog = currentState.weighInDialog ?: return
        val weightKg = dialog.parsedWeightKg(currentState.useImperialWeight)
        if (weightKg == null) {
            _weighInDialog.update { it?.copy(showValidationError = true) }
            return
        }

        _weighInDialog.value = null
        viewModelScope.launch {
            repository.logScaleWeight(date = today, weightKg = weightKg)
        }
    }

    fun onOpenQuickLogMeal() {
        _mealEditor.value = MealEditorState()
    }

    fun onEditMeal(meal: MealEntry) {
        _mealEditor.value = MealEditorState(
            editingMealId = meal.id,
            existingCreatedAtMillis = meal.createdAtMillis,
            existingExternalId = meal.externalId,
            nameInput = meal.name,
            proteinInput = meal.proteinGrams.toString(),
            carbsInput = meal.carbsGrams.toString(),
            fatInput = meal.fatGrams.toString()
        )
    }

    fun onDismissMealEditor() {
        _mealEditor.value = null
    }

    fun onMealNameChanged(value: String) {
        _mealEditor.update { it?.copy(nameInput = value.take(60)) }
    }

    fun onMealProteinChanged(value: String) {
        val sanitized = value.filter { it.isDigit() }.take(4)
        _mealEditor.update { it?.copy(proteinInput = sanitized, showValidationError = false) }
    }

    fun onMealCarbsChanged(value: String) {
        val sanitized = value.filter { it.isDigit() }.take(4)
        _mealEditor.update { it?.copy(carbsInput = sanitized, showValidationError = false) }
    }

    fun onMealFatChanged(value: String) {
        val sanitized = value.filter { it.isDigit() }.take(4)
        _mealEditor.update { it?.copy(fatInput = sanitized, showValidationError = false) }
    }

    fun onSaveMeal() {
        val editor = _mealEditor.value ?: return
        if (!editor.isValid) {
            _mealEditor.update { it?.copy(showValidationError = true) }
            return
        }

        val mealName = editor.nameInput.trim().ifBlank { "Quick Meal" }
        val meal = MealEntry(
            id = editor.editingMealId ?: 0L,
            date = today,
            name = mealName,
            proteinGrams = editor.proteinGrams,
            carbsGrams = editor.carbsGrams,
            fatGrams = editor.fatGrams,
            createdAtMillis = editor.existingCreatedAtMillis ?: System.currentTimeMillis(),
            externalId = editor.existingExternalId
        )
        _mealEditor.value = null

        viewModelScope.launch {
            repository.saveMealEntry(meal)
        }
    }

    fun onRequestDeleteMeal(meal: MealEntry) {
        _mealPendingDelete.value = meal
    }

    fun onDismissDeleteMeal() {
        _mealPendingDelete.value = null
    }

    fun onConfirmDeleteMeal() {
        val meal = _mealPendingDelete.value ?: return
        _mealPendingDelete.value = null
        viewModelScope.launch {
            repository.deleteMealEntry(meal)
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
