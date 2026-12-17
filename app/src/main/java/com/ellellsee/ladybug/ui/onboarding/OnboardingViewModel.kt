package com.ellellsee.ladybug.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ellellsee.ladybug.data.repository.NutritionRepository
import com.ellellsee.ladybug.domain.model.ActivityLevel
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.WeightGoal
import com.ellellsee.ladybug.domain.usecase.CalculateAdaptiveMacrosUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import kotlin.math.floor
import kotlin.math.roundToInt

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val calculateAdaptiveMacros: CalculateAdaptiveMacrosUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onGetStarted() {
        _uiState.update { it.copy(currentStep = OnboardingStep.ABOUT) }
    }

    fun onContinueFromAbout() {
        _uiState.update { it.copy(currentStep = OnboardingStep.METRICS) }
    }

    fun onMeasurementSystemChanged(newSystem: MeasurementSystem) {
        _uiState.update { current ->
            if (current.measurementSystem == newSystem) return@update current

            val existingHeightCm = current.parsedHeightCm
            val existingWeightKg = current.parsedWeightKg

            var newFeet = current.heightFeetInput
            var newInches = current.heightInchesInput
            var newCm = current.heightCmInput
            val newWeight: String

            when (newSystem) {
                MeasurementSystem.METRIC -> {
                    newCm = existingHeightCm?.roundToInt()?.toString().orEmpty()
                    newWeight = existingWeightKg?.let { formatDecimal(it) }.orEmpty()
                }
                MeasurementSystem.IMPERIAL -> {
                    if (existingHeightCm != null) {
                        val totalInches = (existingHeightCm / OnboardingUiState.CM_PER_INCH).roundToInt()
                        newFeet = floor(totalInches / 12.0).toInt().toString()
                        newInches = (totalInches % 12).toString()
                    } else {
                        newFeet = ""
                        newInches = ""
                    }
                    newWeight = existingWeightKg
                        ?.let { formatDecimal(it / OnboardingUiState.KG_PER_LB) }
                        .orEmpty()
                }
            }

            current.copy(
                measurementSystem = newSystem,
                heightFeetInput = newFeet,
                heightInchesInput = newInches,
                heightCmInput = newCm,
                weightInput = newWeight,
                showMetricsValidationErrors = false
            )
        }
    }

    fun onAgeChanged(value: String) {
        val sanitized = value.filter { it.isDigit() }.take(3)
        _uiState.update { it.copy(ageInput = sanitized) }
    }

    fun onHeightFeetChanged(value: String) {
        val sanitized = value.filter { it.isDigit() }.take(1)
        _uiState.update { it.copy(heightFeetInput = sanitized) }
    }

    fun onHeightInchesChanged(value: String) {
        val sanitized = value.filter { it.isDigit() }.take(2)
        _uiState.update { it.copy(heightInchesInput = sanitized) }
    }

    fun onHeightCmChanged(value: String) {
        val sanitized = sanitizeDecimal(value)
        _uiState.update { it.copy(heightCmInput = sanitized) }
    }

    fun onWeightChanged(value: String) {
        val sanitized = sanitizeDecimal(value)
        _uiState.update { it.copy(weightInput = sanitized) }
    }

    fun onContinueFromMetrics() {
        _uiState.update { current ->
            if (current.isMetricsValid) {
                current.copy(
                    currentStep = OnboardingStep.ACTIVITY,
                    showMetricsValidationErrors = false
                )
            } else {
                current.copy(showMetricsValidationErrors = true)
            }
        }
    }

    fun onActivityLevelSelected(level: ActivityLevel) {
        _uiState.update { it.copy(selectedActivityLevel = level) }
    }

    fun onContinueFromActivity() {
        _uiState.update { it.copy(currentStep = OnboardingStep.GOALS) }
    }

    fun onGoalSelected(goal: WeightGoal) {
        _uiState.update { it.copy(selectedGoal = goal) }
    }

    fun onCalculateBudget() {
        _uiState.update { current ->
            val profile = current.toUserProfile() ?: return@update current.copy(
                currentStep = OnboardingStep.METRICS,
                showMetricsValidationErrors = true
            )
            // Compute the baseline daily target for the selected goal (non-luteal baseline)
            val targets = calculateAdaptiveMacros(
                profile = profile,
                activePhase = CyclePhase.FOLLICULAR
            )
            current.copy(
                calculatedTargets = targets,
                currentStep = OnboardingStep.SUMMARY
            )
        }
    }

    fun onBack() {
        _uiState.update { current ->
            val previous = when (current.currentStep) {
                OnboardingStep.WELCOME -> OnboardingStep.WELCOME
                OnboardingStep.ABOUT -> OnboardingStep.WELCOME
                OnboardingStep.METRICS -> OnboardingStep.ABOUT
                OnboardingStep.ACTIVITY -> OnboardingStep.METRICS
                OnboardingStep.GOALS -> OnboardingStep.ACTIVITY
                OnboardingStep.SUMMARY -> OnboardingStep.GOALS
            }
            current.copy(currentStep = previous)
        }
    }

    fun onFinishOnboarding() {
        val current = _uiState.value
        if (current.isSaving) return
        val profile = current.toUserProfile() ?: return

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository.completeOnboarding(profile)
        }
    }

    private fun sanitizeDecimal(input: String): String {
        val maxDigitsBeforeDecimal = 3
        val builder = StringBuilder()
        var hasDecimal = false
        var digitsBefore = 0
        var digitsAfter = 0

        for (char in input) {
            when {
                char.isDigit() -> {
                    if (!hasDecimal && digitsBefore < maxDigitsBeforeDecimal) {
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

    private fun formatDecimal(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }
}
