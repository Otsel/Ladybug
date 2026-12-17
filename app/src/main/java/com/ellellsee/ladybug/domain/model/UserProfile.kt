package com.ellellsee.ladybug.domain.model

data class UserProfile(
    val ageYears: Int = 30,
    val heightCm: Double = 165.0,
    val weightKg: Double = 65.0,
    val startWeightKg: Double? = null,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATELY_ACTIVE,
    val primaryGoal: PrimaryGoal = PrimaryGoal.FAT_LOSS,
    val weightGoal: WeightGoal? = null,
    val trackingMode: TrackingMode = TrackingMode.STANDARD_CYCLE,
    val phasePreferences: PhaseAdjustmentPreferences = PhaseAdjustmentPreferences()
)

data class PhaseAdjustmentPreferences(
    /**
     * When true and primaryGoal is FAT_LOSS or RECOMPOSITION, automatically shifts
     * daily calories to estimated maintenance during the luteal phase.
     */
    val enableLutealMaintenance: Boolean = true,
    /**
     * Protects lean mass and satiety across all phases (grams per kg of body weight).
     */
    val proteinGramsPerKg: Double = 1.6,
    /**
     * Minimum dietary fat floor (grams per kg) to support hormone production.
     */
    val minFatGramsPerKg: Double = 0.8,
    /**
     * Optional subtle carbohydrate preference boost during luteal phase when calories allow.
     */
    val prioritizeComplexCarbsInLuteal: Boolean = true
)
