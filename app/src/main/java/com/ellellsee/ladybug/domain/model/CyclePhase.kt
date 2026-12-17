package com.ellellsee.ladybug.domain.model

enum class CyclePhase(val displayName: String, val guidanceSummary: String) {
    MENSTRUAL(
        displayName = "Menstrual",
        guidanceSummary = "Prioritize rest, hydration, and iron-rich foods."
    ),
    FOLLICULAR(
        displayName = "Follicular",
        guidanceSummary = "Rising energy—great window for consistent training and goal progress."
    ),
    OVULATORY(
        displayName = "Ovulatory",
        guidanceSummary = "Peak energy and recovery capacity for most cycles."
    ),
    LUTEAL(
        displayName = "Luteal",
        guidanceSummary = "Higher metabolic demand and lower energy—consider maintenance and complex carbs."
    ),
    RECOVERY_MANUAL(
        displayName = "Recovery Day",
        guidanceSummary = "Manual maintenance override active to protect energy and longevity."
    )
}

enum class TrackingMode {
    STANDARD_CYCLE,
    IRREGULAR_OR_PERIMENOPAUSE,
    SYMPTOM_LED
}

enum class PrimaryGoal(val displayName: String, val defaultCalorieDelta: Int) {
    FAT_LOSS("Sustainable Fat Loss", -350),
    MAINTENANCE("Maintenance & Longevity", 0),
    RECOMPOSITION("Body Recomposition", -150),
    MUSCLE_GAIN("Lean Muscle Gain", 250)
}

enum class WeightGoal(
    val displayName: String,
    val description: String,
    val dailyCalorieDelta: Int,
    val primaryGoal: PrimaryGoal
) {
    LOSE_1_LB(
        displayName = "Lose 1 lb per week",
        description = "Steady ~500 kcal daily deficit",
        dailyCalorieDelta = -500,
        primaryGoal = PrimaryGoal.FAT_LOSS
    ),
    LOSE_HALF_LB(
        displayName = "Lose 0.5 lb per week",
        description = "Gentle ~250 kcal daily deficit",
        dailyCalorieDelta = -250,
        primaryGoal = PrimaryGoal.FAT_LOSS
    ),
    MAINTAIN(
        displayName = "Maintain",
        description = "Stay balanced at your estimated maintenance",
        dailyCalorieDelta = 0,
        primaryGoal = PrimaryGoal.MAINTENANCE
    ),
    GAIN_HALF_LB(
        displayName = "Gain 0.5 lb per week",
        description = "Gradual ~250 kcal daily surplus",
        dailyCalorieDelta = 250,
        primaryGoal = PrimaryGoal.MUSCLE_GAIN
    ),
    GAIN_1_LB(
        displayName = "Gain 1 lb per week",
        description = "Focused ~500 kcal daily surplus",
        dailyCalorieDelta = 500,
        primaryGoal = PrimaryGoal.MUSCLE_GAIN
    )
}

enum class ActivityLevel(
    val multiplier: Double,
    val label: String,
    val description: String
) {
    SEDENTARY(
        multiplier = 1.2,
        label = "Sedentary",
        description = "Mostly seated or desk work with little structured exercise"
    ),
    LIGHTLY_ACTIVE(
        multiplier = 1.375,
        label = "Lightly Active",
        description = "Light daily movement or 1–3 light workouts per week"
    ),
    MODERATELY_ACTIVE(
        multiplier = 1.55,
        label = "Moderately Active",
        description = "Regular movement or 3–5 moderate workouts per week"
    ),
    VERY_ACTIVE(
        multiplier = 1.725,
        label = "Very Active",
        description = "Daily intense training or a physically demanding job"
    )
}
