package com.ellellsee.ladybug.ui.dashboard

import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.DailyLog
import com.ellellsee.ladybug.domain.model.MacroTargets
import com.ellellsee.ladybug.domain.model.MealEntry
import com.ellellsee.ladybug.domain.model.UserProfile
import com.ellellsee.ladybug.domain.model.calculateCaloriesFromMacros
import com.ellellsee.ladybug.ui.metrics.LBS_PER_KG
import java.time.LocalDate

data class DailyWeighInDialogState(
    val weightInput: String = "",
    val showValidationError: Boolean = false
) {
    fun parsedWeightKg(useImperial: Boolean): Double? {
        val raw = weightInput.toDoubleOrNull() ?: return null
        return if (useImperial) {
            raw.takeIf { it in 60.0..700.0 }?.div(LBS_PER_KG)
        } else {
            raw.takeIf { it in 27.0..320.0 }
        }
    }

    fun validationError(useImperial: Boolean): String? {
        if (!showValidationError) return null
        if (weightInput.isBlank()) return "Enter today's weight"
        return if (parsedWeightKg(useImperial) == null) {
            if (useImperial) "Enter a weight between 60 and 700 lbs"
            else "Enter a weight between 27 and 320 kg"
        } else {
            null
        }
    }
}

data class MealEditorState(
    val editingMealId: Long? = null,
    val existingCreatedAtMillis: Long? = null,
    val existingExternalId: String? = null,
    val nameInput: String = "",
    val proteinInput: String = "",
    val carbsInput: String = "",
    val fatInput: String = "",
    val showValidationError: Boolean = false
) {
    val isEditing: Boolean
        get() = editingMealId != null

    val proteinGrams: Int
        get() = proteinInput.toIntOrNull()?.coerceAtLeast(0) ?: 0

    val carbsGrams: Int
        get() = carbsInput.toIntOrNull()?.coerceAtLeast(0) ?: 0

    val fatGrams: Int
        get() = fatInput.toIntOrNull()?.coerceAtLeast(0) ?: 0

    val proteinCalories: Int
        get() = proteinGrams * 4

    val carbsCalories: Int
        get() = carbsGrams * 4

    val fatCalories: Int
        get() = fatGrams * 9

    val calculatedCalories: Int
        get() = calculateCaloriesFromMacros(
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = fatGrams
        )

    val isValid: Boolean
        get() = proteinGrams > 0 || carbsGrams > 0 || fatGrams > 0

    val validationError: String?
        get() = if (showValidationError && !isValid) {
            "Enter at least one macro amount greater than 0g"
        } else {
            null
        }
}

data class DashboardUiState(
    val userProfile: UserProfile = UserProfile(),
    val todayLog: DailyLog = DailyLog(date = LocalDate.now()),
    val todayMeals: List<MealEntry> = emptyList(),
    val macroTargets: MacroTargets? = null,
    val selectedPhase: CyclePhase = CyclePhase.FOLLICULAR,
    val useImperialWeight: Boolean = true,
    val weighInDialog: DailyWeighInDialogState? = null,
    val mealEditor: MealEditorState? = null,
    val mealPendingDelete: MealEntry? = null
) {
    val needsTodayWeighIn: Boolean
        get() = todayLog.scaleWeightKg == null
}
