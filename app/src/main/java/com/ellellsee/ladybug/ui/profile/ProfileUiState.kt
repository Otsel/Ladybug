package com.ellellsee.ladybug.ui.profile

import com.ellellsee.ladybug.domain.model.ActivityLevel
import com.ellellsee.ladybug.domain.model.MacroTargets
import com.ellellsee.ladybug.domain.model.PrimaryGoal
import com.ellellsee.ladybug.domain.model.UserProfile
import com.ellellsee.ladybug.domain.model.WeightGoal
import com.ellellsee.ladybug.ui.onboarding.MeasurementSystem
import com.ellellsee.ladybug.ui.onboarding.OnboardingUiState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

data class ProfileUiState(
    val isLoaded: Boolean = false,
    val originalProfile: UserProfile = UserProfile(),
    val measurementSystem: MeasurementSystem = MeasurementSystem.IMPERIAL,
    val ageInput: String = "",
    val heightFeetInput: String = "",
    val heightInchesInput: String = "",
    val heightCmInput: String = "",
    val weightInput: String = "",
    val selectedActivityLevel: ActivityLevel = ActivityLevel.MODERATELY_ACTIVE,
    val selectedGoal: WeightGoal = WeightGoal.MAINTAIN,
    val previewTargets: MacroTargets? = null,
    val showValidationErrors: Boolean = false,
    val isSaving: Boolean = false,
    val didSaveSuccessfully: Boolean = false
) {
    val parsedAge: Int?
        get() = ageInput.toIntOrNull()?.takeIf { it in OnboardingUiState.MIN_AGE..OnboardingUiState.MAX_AGE }

    val parsedHeightCm: Double?
        get() = when (measurementSystem) {
            MeasurementSystem.IMPERIAL -> {
                val feet = heightFeetInput.toIntOrNull()
                val inches = if (heightInchesInput.isBlank()) 0 else heightInchesInput.toIntOrNull()
                if (feet != null && inches != null &&
                    feet in OnboardingUiState.MIN_FEET..OnboardingUiState.MAX_FEET &&
                    inches in 0..11
                ) {
                    val totalCm = ((feet * 12) + inches) * OnboardingUiState.CM_PER_INCH
                    totalCm.takeIf { it in OnboardingUiState.MIN_HEIGHT_CM..OnboardingUiState.MAX_HEIGHT_CM }
                } else {
                    null
                }
            }
            MeasurementSystem.METRIC -> {
                heightCmInput.toDoubleOrNull()
                    ?.takeIf { it in OnboardingUiState.MIN_HEIGHT_CM..OnboardingUiState.MAX_HEIGHT_CM }
            }
        }

    val parsedWeightKg: Double?
        get() = when (measurementSystem) {
            MeasurementSystem.IMPERIAL -> {
                weightInput.toDoubleOrNull()
                    ?.takeIf { it in OnboardingUiState.MIN_WEIGHT_LBS..OnboardingUiState.MAX_WEIGHT_LBS }
                    ?.let { it * OnboardingUiState.KG_PER_LB }
            }
            MeasurementSystem.METRIC -> {
                weightInput.toDoubleOrNull()
                    ?.takeIf { it in OnboardingUiState.MIN_WEIGHT_KG..OnboardingUiState.MAX_WEIGHT_KG }
            }
        }

    val ageError: String?
        get() = when {
            !showValidationErrors -> null
            ageInput.isBlank() -> "Enter your age"
            parsedAge == null -> "Enter an age between ${OnboardingUiState.MIN_AGE} and ${OnboardingUiState.MAX_AGE}"
            else -> null
        }

    val heightError: String?
        get() = when {
            !showValidationErrors -> null
            measurementSystem == MeasurementSystem.IMPERIAL -> when {
                heightFeetInput.isBlank() -> "Enter your height"
                parsedHeightCm == null -> "Enter a valid height (${OnboardingUiState.MIN_FEET}–${OnboardingUiState.MAX_FEET} ft, 0–11 in)"
                else -> null
            }
            else -> when {
                heightCmInput.isBlank() -> "Enter your height"
                parsedHeightCm == null -> "Enter a height between ${OnboardingUiState.MIN_HEIGHT_CM.toInt()} and ${OnboardingUiState.MAX_HEIGHT_CM.toInt()} cm"
                else -> null
            }
        }

    val weightError: String?
        get() = when {
            !showValidationErrors -> null
            weightInput.isBlank() -> "Enter your weight"
            parsedWeightKg == null -> if (measurementSystem == MeasurementSystem.IMPERIAL) {
                "Enter a weight between ${OnboardingUiState.MIN_WEIGHT_LBS.toInt()} and ${OnboardingUiState.MAX_WEIGHT_LBS.toInt()} lbs"
            } else {
                "Enter a weight between ${OnboardingUiState.MIN_WEIGHT_KG.toInt()} and ${OnboardingUiState.MAX_WEIGHT_KG.toInt()} kg"
            }
            else -> null
        }

    val isValid: Boolean
        get() = parsedAge != null && parsedHeightCm != null && parsedWeightKg != null

    val hasUnsavedChanges: Boolean
        get() {
            val draft = toUpdatedUserProfile() ?: return true
            val orig = originalProfile
            return draft.ageYears != orig.ageYears ||
                abs(draft.heightCm - orig.heightCm) > 0.3 ||
                abs(draft.weightKg - orig.weightKg) > 0.08 ||
                draft.activityLevel != orig.activityLevel ||
                draft.weightGoal != resolveWeightGoal(orig)
        }

    fun toUpdatedUserProfile(): UserProfile? {
        val age = parsedAge ?: return null
        val heightCm = parsedHeightCm ?: return null
        val weightKg = parsedWeightKg ?: return null
        return originalProfile.copy(
            ageYears = age,
            heightCm = heightCm,
            weightKg = weightKg,
            activityLevel = selectedActivityLevel,
            primaryGoal = selectedGoal.primaryGoal,
            weightGoal = selectedGoal
        )
    }

    companion object {
        fun fromUserProfile(
            profile: UserProfile,
            useImperial: Boolean
        ): ProfileUiState {
            val system = if (useImperial) MeasurementSystem.IMPERIAL else MeasurementSystem.METRIC
            val totalInches = (profile.heightCm / OnboardingUiState.CM_PER_INCH).roundToInt()
            val feet = floor(totalInches / 12.0).toInt().toString()
            val inches = (totalInches % 12).toString()
            val cm = profile.heightCm.roundToInt().toString()
            val weightDisplay = if (useImperial) {
                formatProfileDecimal(profile.weightKg / OnboardingUiState.KG_PER_LB)
            } else {
                formatProfileDecimal(profile.weightKg)
            }

            return ProfileUiState(
                isLoaded = true,
                originalProfile = profile,
                measurementSystem = system,
                ageInput = profile.ageYears.toString(),
                heightFeetInput = feet,
                heightInchesInput = inches,
                heightCmInput = cm,
                weightInput = weightDisplay,
                selectedActivityLevel = profile.activityLevel,
                selectedGoal = resolveWeightGoal(profile)
            )
        }

        fun resolveWeightGoal(profile: UserProfile): WeightGoal =
            profile.weightGoal ?: when (profile.primaryGoal) {
                PrimaryGoal.FAT_LOSS -> WeightGoal.LOSE_HALF_LB
                PrimaryGoal.RECOMPOSITION -> WeightGoal.LOSE_HALF_LB
                PrimaryGoal.MAINTENANCE -> WeightGoal.MAINTAIN
                PrimaryGoal.MUSCLE_GAIN -> WeightGoal.GAIN_HALF_LB
            }

        fun formatProfileDecimal(value: Double): String {
            val rounded = (value * 10.0).roundToInt() / 10.0
            return if (rounded % 1.0 == 0.0) {
                rounded.toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", rounded)
            }
        }
    }
}
