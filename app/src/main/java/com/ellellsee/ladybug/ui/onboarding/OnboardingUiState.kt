package com.ellellsee.ladybug.ui.onboarding

import com.ellellsee.ladybug.domain.model.ActivityLevel
import com.ellellsee.ladybug.domain.model.MacroTargets
import com.ellellsee.ladybug.domain.model.UserProfile
import com.ellellsee.ladybug.domain.model.WeightGoal

enum class OnboardingStep {
    WELCOME,
    ABOUT,
    METRICS,
    ACTIVITY,
    GOALS,
    SUMMARY
}

enum class MeasurementSystem(val label: String) {
    IMPERIAL("US (ft, lbs)"),
    METRIC("Metric (cm, kg)")
}

data class OnboardingUiState(
    val currentStep: OnboardingStep = OnboardingStep.WELCOME,
    val measurementSystem: MeasurementSystem = MeasurementSystem.IMPERIAL,
    val ageInput: String = "",
    val heightFeetInput: String = "",
    val heightInchesInput: String = "",
    val heightCmInput: String = "",
    val weightInput: String = "",
    val showMetricsValidationErrors: Boolean = false,
    val selectedActivityLevel: ActivityLevel = ActivityLevel.MODERATELY_ACTIVE,
    val selectedGoal: WeightGoal = WeightGoal.MAINTAIN,
    val calculatedTargets: MacroTargets? = null,
    val isSaving: Boolean = false
) {
    val parsedAge: Int?
        get() = ageInput.toIntOrNull()?.takeIf { it in MIN_AGE..MAX_AGE }

    val parsedHeightCm: Double?
        get() = when (measurementSystem) {
            MeasurementSystem.IMPERIAL -> {
                val feet = heightFeetInput.toIntOrNull()
                val inches = if (heightInchesInput.isBlank()) 0 else heightInchesInput.toIntOrNull()
                if (feet != null && inches != null && feet in MIN_FEET..MAX_FEET && inches in 0..11) {
                    val totalCm = ((feet * 12) + inches) * CM_PER_INCH
                    totalCm.takeIf { it in MIN_HEIGHT_CM..MAX_HEIGHT_CM }
                } else {
                    null
                }
            }
            MeasurementSystem.METRIC -> {
                heightCmInput.toDoubleOrNull()?.takeIf { it in MIN_HEIGHT_CM..MAX_HEIGHT_CM }
            }
        }

    val parsedWeightKg: Double?
        get() = when (measurementSystem) {
            MeasurementSystem.IMPERIAL -> {
                weightInput.toDoubleOrNull()
                    ?.takeIf { it in MIN_WEIGHT_LBS..MAX_WEIGHT_LBS }
                    ?.let { it * KG_PER_LB }
            }
            MeasurementSystem.METRIC -> {
                weightInput.toDoubleOrNull()?.takeIf { it in MIN_WEIGHT_KG..MAX_WEIGHT_KG }
            }
        }

    val ageError: String?
        get() = when {
            !showMetricsValidationErrors -> null
            ageInput.isBlank() -> "Enter your age"
            parsedAge == null -> "Enter an age between $MIN_AGE and $MAX_AGE"
            else -> null
        }

    val heightError: String?
        get() = when {
            !showMetricsValidationErrors -> null
            measurementSystem == MeasurementSystem.IMPERIAL -> when {
                heightFeetInput.isBlank() -> "Enter your height"
                parsedHeightCm == null -> "Enter a valid height ($MIN_FEET–$MAX_FEET ft, 0–11 in)"
                else -> null
            }
            else -> when {
                heightCmInput.isBlank() -> "Enter your height"
                parsedHeightCm == null -> "Enter a height between ${MIN_HEIGHT_CM.toInt()} and ${MAX_HEIGHT_CM.toInt()} cm"
                else -> null
            }
        }

    val weightError: String?
        get() = when {
            !showMetricsValidationErrors -> null
            weightInput.isBlank() -> "Enter your weight"
            parsedWeightKg == null -> if (measurementSystem == MeasurementSystem.IMPERIAL) {
                "Enter a weight between ${MIN_WEIGHT_LBS.toInt()} and ${MAX_WEIGHT_LBS.toInt()} lbs"
            } else {
                "Enter a weight between ${MIN_WEIGHT_KG.toInt()} and ${MAX_WEIGHT_KG.toInt()} kg"
            }
            else -> null
        }

    val isMetricsValid: Boolean
        get() = parsedAge != null && parsedHeightCm != null && parsedWeightKg != null

    fun toUserProfile(): UserProfile? {
        val age = parsedAge ?: return null
        val heightCm = parsedHeightCm ?: return null
        val weightKg = parsedWeightKg ?: return null
        return UserProfile(
            ageYears = age,
            heightCm = heightCm,
            weightKg = weightKg,
            activityLevel = selectedActivityLevel,
            primaryGoal = selectedGoal.primaryGoal,
            weightGoal = selectedGoal
        )
    }

    companion object {
        const val CM_PER_INCH = 2.54
        const val KG_PER_LB = 0.45359237
        const val MIN_AGE = 13
        const val MAX_AGE = 120
        const val MIN_FEET = 3
        const val MAX_FEET = 8
        const val MIN_HEIGHT_CM = 90.0
        const val MAX_HEIGHT_CM = 250.0
        const val MIN_WEIGHT_LBS = 60.0
        const val MAX_WEIGHT_LBS = 700.0
        const val MIN_WEIGHT_KG = 27.0
        const val MAX_WEIGHT_KG = 320.0
    }
}
