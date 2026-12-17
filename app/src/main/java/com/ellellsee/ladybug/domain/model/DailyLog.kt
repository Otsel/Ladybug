package com.ellellsee.ladybug.domain.model

import java.time.LocalDate

data class DailyLog(
    val date: LocalDate,
    val caloriesConsumed: Int = 0,
    val proteinGrams: Int = 0,
    val carbsGrams: Int = 0,
    val fatGrams: Int = 0,
    val scaleWeightKg: Double? = null,
    val energyLevel: Int? = null, // 1..5
    val activePhase: CyclePhase = CyclePhase.FOLLICULAR,
    val isManualRecoveryDay: Boolean = false,
    val notes: String = ""
)
