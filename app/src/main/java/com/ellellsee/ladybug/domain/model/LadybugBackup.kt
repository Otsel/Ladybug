package com.ellellsee.ladybug.domain.model

data class LadybugBackup(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val onboardingCompleted: Boolean,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val userProfile: UserProfile,
    val metricsPreferences: MetricsPreferences,
    val dailyLogs: List<DailyLog>,
    val mealEntries: List<MealEntry>,
    val cyclePhaseEvents: List<CyclePhaseEvent>
) {
    companion object {
        const val APP_IDENTIFIER = "Ladybug"
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class LocalDataStats(
    val dailyLogCount: Int = 0,
    val mealCount: Int = 0,
    val cycleEventCount: Int = 0
)
