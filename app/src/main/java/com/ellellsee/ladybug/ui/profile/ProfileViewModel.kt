package com.ellellsee.ladybug.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ellellsee.ladybug.data.repository.NutritionRepository
import com.ellellsee.ladybug.domain.model.ActivityLevel
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.WeightGoal
import com.ellellsee.ladybug.domain.usecase.CalculateAdaptiveMacrosUseCase
import com.ellellsee.ladybug.ui.onboarding.MeasurementSystem
import com.ellellsee.ladybug.ui.onboarding.OnboardingUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.floor
import kotlin.math.roundToInt

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val calculateAdaptiveMacros: CalculateAdaptiveMacrosUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadCurrentProfile()
    }

    fun loadCurrentProfile() {
        viewModelScope.launch {
            val profile = repository.observeUserProfile().first()
            val metricsPrefs = repository.observeMetricsPreferences().first()
            val initial = ProfileUiState.fromUserProfile(
                profile = profile,
                useImperial = metricsPrefs.useImperialWeight
            )
            _uiState.value = withUpdatedPreview(initial)
        }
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
                    newWeight = existingWeightKg?.let { ProfileUiState.formatProfileDecimal(it) }.orEmpty()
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
                        ?.let { ProfileUiState.formatProfileDecimal(it / OnboardingUiState.KG_PER_LB) }
                        .orEmpty()
                }
            }

            withUpdatedPreview(
                current.copy(
                    measurementSystem = newSystem,
                    heightFeetInput = newFeet,
                    heightInchesInput = newInches,
                    heightCmInput = newCm,
                    weightInput = newWeight,
                    showValidationErrors = false
                )
            )
        }
    }

    fun onAgeChanged(value: String) {
        val sanitized = value.filter { it.isDigit() }.take(3)
        _uiState.update { withUpdatedPreview(it.copy(ageInput = sanitized)) }
    }

    fun onHeightFeetChanged(value: String) {
        val sanitized = value.filter { it.isDigit() }.take(1)
        _uiState.update { withUpdatedPreview(it.copy(heightFeetInput = sanitized)) }
    }

    fun onHeightInchesChanged(value: String) {
        val sanitized = value.filter { it.isDigit() }.take(2)
        _uiState.update { withUpdatedPreview(it.copy(heightInchesInput = sanitized)) }
    }

    fun onHeightCmChanged(value: String) {
        val sanitized = sanitizeDecimal(value)
        _uiState.update { withUpdatedPreview(it.copy(heightCmInput = sanitized)) }
    }

    fun onWeightChanged(value: String) {
        val sanitized = sanitizeDecimal(value)
        _uiState.update { withUpdatedPreview(it.copy(weightInput = sanitized)) }
    }

    fun onActivityLevelSelected(level: ActivityLevel) {
        _uiState.update { withUpdatedPreview(it.copy(selectedActivityLevel = level)) }
    }

    fun onGoalSelected(goal: WeightGoal) {
        _uiState.update { withUpdatedPreview(it.copy(selectedGoal = goal)) }
    }

    fun onSaveChanges() {
        val current = _uiState.value
        if (current.isSaving) return
        val updatedProfile = current.toUpdatedUserProfile()
        if (updatedProfile == null) {
            _uiState.update { it.copy(showValidationErrors = true) }
            return
        }

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository.updateUserProfile(updatedProfile)
            val currentMetricsPrefs = repository.observeMetricsPreferences().first()
            val wantsImperial = current.measurementSystem == MeasurementSystem.IMPERIAL
            if (currentMetricsPrefs.useImperialWeight != wantsImperial) {
                repository.updateMetricsPreferences(
                    currentMetricsPrefs.copy(useImperialWeight = wantsImperial)
                )
            }
            _uiState.update {
                withUpdatedPreview(
                    it.copy(
                        originalProfile = updatedProfile,
                        isSaving = false,
                        didSaveSuccessfully = true
                    )
                )
            }
        }
    }

    fun onSaveHandled() {
        _uiState.update { it.copy(didSaveSuccessfully = false) }
    }

    private fun withUpdatedPreview(state: ProfileUiState): ProfileUiState {
        val draftProfile = state.toUpdatedUserProfile()
        val targets = draftProfile?.let {
            calculateAdaptiveMacros(
                profile = it,
                activePhase = CyclePhase.FOLLICULAR
            )
        }
        return state.copy(previewTargets = targets)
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
