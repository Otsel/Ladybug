package com.ellellsee.ladybug.domain.model

data class MacroTargets(
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val estimatedMaintenanceCalories: Int,
    val activePhase: CyclePhase,
    val isAdaptiveMaintenanceActive: Boolean,
    val adjustmentReason: String
)
