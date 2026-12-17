package com.ellellsee.ladybug.data.backup

import com.ellellsee.ladybug.domain.model.ActivityLevel
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.CyclePhaseEvent
import com.ellellsee.ladybug.domain.model.DailyLog
import com.ellellsee.ladybug.domain.model.LadybugBackup
import com.ellellsee.ladybug.domain.model.MealEntry
import com.ellellsee.ladybug.domain.model.MetricWidgetType
import com.ellellsee.ladybug.domain.model.MetricsPreferences
import com.ellellsee.ladybug.domain.model.PhaseAdjustmentPreferences
import com.ellellsee.ladybug.domain.model.PrimaryGoal
import com.ellellsee.ladybug.domain.model.ThemeMode
import com.ellellsee.ladybug.domain.model.TrackingMode
import com.ellellsee.ladybug.domain.model.UserProfile
import com.ellellsee.ladybug.domain.model.WeightChartRange
import com.ellellsee.ladybug.domain.model.WeightGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LadybugBackupSerializerTest {

    private val serializer = LadybugBackupSerializer()

    @Test
    fun `round-trips complete backup preserving profile, preferences, logs, meals, and cycle events`() {
        val original = LadybugBackup(
            schemaVersion = 1,
            exportedAtMillis = 1797280000000L,
            onboardingCompleted = true,
            themeMode = ThemeMode.DARK,
            userProfile = UserProfile(
                ageYears = 29,
                heightCm = 165.1,
                weightKg = 63.8,
                startWeightKg = 65.5,
                activityLevel = ActivityLevel.VERY_ACTIVE,
                primaryGoal = PrimaryGoal.FAT_LOSS,
                weightGoal = WeightGoal.LOSE_HALF_LB,
                trackingMode = TrackingMode.STANDARD_CYCLE,
                phasePreferences = PhaseAdjustmentPreferences(
                    enableLutealMaintenance = true,
                    proteinGramsPerKg = 1.8,
                    minFatGramsPerKg = 0.85,
                    prioritizeComplexCarbsInLuteal = false
                )
            ),
            metricsPreferences = MetricsPreferences(
                useImperialWeight = false,
                weightChartRange = WeightChartRange.TWELVE_WEEKS,
                widgetOrder = listOf(
                    MetricWidgetType.WEIGHT,
                    MetricWidgetType.PROTEIN,
                    MetricWidgetType.CALORIES
                ),
                hiddenWidgets = setOf(MetricWidgetType.CALORIES)
            ),
            dailyLogs = listOf(
                DailyLog(
                    date = LocalDate.of(2026, 12, 13),
                    caloriesConsumed = 1840,
                    proteinGrams = 112,
                    carbsGrams = 210,
                    fatGrams = 58,
                    scaleWeightKg = 64.0,
                    energyLevel = 4,
                    activePhase = CyclePhase.OVULATORY,
                    isManualRecoveryDay = false,
                    notes = "Felt \"strong\" today\nSlept 8 hrs"
                ),
                DailyLog(
                    date = LocalDate.of(2026, 12, 14),
                    caloriesConsumed = 498,
                    proteinGrams = 38,
                    carbsGrams = 46,
                    fatGrams = 18,
                    scaleWeightKg = 63.8,
                    energyLevel = null,
                    activePhase = CyclePhase.LUTEAL,
                    isManualRecoveryDay = true,
                    notes = ""
                )
            ),
            mealEntries = listOf(
                MealEntry(
                    id = 7L,
                    date = LocalDate.of(2026, 12, 14),
                    name = "Grilled Salmon \"Power\" Bowl",
                    proteinGrams = 38,
                    carbsGrams = 46,
                    fatGrams = 18,
                    createdAtMillis = 1797279000000L
                )
            ),
            cyclePhaseEvents = listOf(
                CyclePhaseEvent(
                    date = LocalDate.of(2026, 12, 11),
                    phase = CyclePhase.OVULATORY,
                    changedAtMillis = 1797000000000L
                ),
                CyclePhaseEvent(
                    date = LocalDate.of(2026, 12, 14),
                    phase = CyclePhase.LUTEAL,
                    changedAtMillis = 1797275000000L
                )
            )
        )

        val encoded = serializer.encode(original)
        val decodedResult = serializer.decode(encoded)

        assertTrue("Expected decode success, got: ${decodedResult.exceptionOrNull()}", decodedResult.isSuccess)
        assertEquals(original, decodedResult.getOrThrow())
    }

    @Test
    fun `rejects non-Ladybug JSON files`() {
        val result = serializer.decode("""{"app": "OtherApp", "schemaVersion": 1}""")
        assertTrue(result.isFailure)
    }

    @Test
    fun `rejects unsupported schema version and malformed JSON`() {
        assertTrue(
            serializer.decode("""{"app": "Ladybug", "schemaVersion": 99, "userProfile": {}}""").isFailure
        )
        assertTrue(
            serializer.decode("{not valid json").isFailure
        )
    }
}
