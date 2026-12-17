package com.ellellsee.ladybug.ui.metrics

import com.ellellsee.ladybug.domain.model.MetricsOverview
import com.ellellsee.ladybug.domain.model.MetricsPreferences
import java.time.LocalDate
import java.util.Locale

const val LBS_PER_KG = 2.2046226218

data class WeightLogDialogState(
    val weightInput: String = "",
    val selectedDate: LocalDate = LocalDate.now(),
    val isEditingStartWeight: Boolean = false,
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
        if (weightInput.isBlank()) return "Enter a weight"
        return if (parsedWeightKg(useImperial) == null) {
            if (useImperial) "Enter a weight between 60 and 700 lbs"
            else "Enter a weight between 27 and 320 kg"
        } else {
            null
        }
    }
}

data class MetricsUiState(
    val overview: MetricsOverview? = null,
    val preferences: MetricsPreferences = MetricsPreferences(),
    val proteinGramsPerKg: Double = 1.6,
    val userWeightKg: Double = 65.0,
    val selectedCalorieDayIndex: Int? = null,
    val selectedWeightWeekIndex: Int? = null,
    val selectedProteinDayIndex: Int? = null,
    val weightDialog: WeightLogDialogState? = null,
    val showCustomizeSheet: Boolean = false,
    val showProteinAdjustDialog: Boolean = false
)

fun formatWeightValue(weightKg: Double, useImperial: Boolean): String {
    val value = if (useImperial) weightKg * LBS_PER_KG else weightKg
    val unit = if (useImperial) "lbs" else "kg"
    return String.format(Locale.US, "%.1f %s", value, unit)
}

fun formatSignedWeightDelta(deltaKg: Double, useImperial: Boolean): String {
    val value = if (useImperial) deltaKg * LBS_PER_KG else deltaKg
    val unit = if (useImperial) "lbs" else "kg"
    val rounded = kotlin.math.round(value * 10.0) / 10.0
    val prefix = when {
        rounded > 0.0 -> "+"
        else -> ""
    }
    val displayValue = if (rounded == -0.0) 0.0 else rounded
    return String.format(Locale.US, "%s%.1f %s", prefix, displayValue, unit)
}
