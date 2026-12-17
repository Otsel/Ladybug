package com.ellellsee.ladybug.domain.usecase

import com.ellellsee.ladybug.domain.model.DailyLog
import com.ellellsee.ladybug.domain.model.PhaseAdjustmentPreferences
import com.ellellsee.ladybug.domain.model.UserProfile
import com.ellellsee.ladybug.domain.model.WeightChartRange
import com.ellellsee.ladybug.domain.model.WeightGoal
import com.ellellsee.ladybug.ui.metrics.formatSignedWeightDelta
import com.ellellsee.ladybug.ui.metrics.formatWeightValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalculateMetricsOverviewUseCaseTest {

    private val macroUseCase = CalculateAdaptiveMacrosUseCase()
    private val useCase = CalculateMetricsOverviewUseCase(macroUseCase)

    private val today = LocalDate.of(2026, 12, 14) // Monday
    private val sampleProfile = UserProfile(
        ageYears = 30,
        heightCm = 165.0,
        weightKg = 65.0,
        startWeightKg = 66.0,
        weightGoal = WeightGoal.LOSE_HALF_LB,
        primaryGoal = WeightGoal.LOSE_HALF_LB.primaryGoal,
        phasePreferences = PhaseAdjustmentPreferences(proteinGramsPerKg = 1.6)
    )

    @Test
    fun `computes 7-day calorie series and average over logged days`() {
        val logs = listOf(
            DailyLog(date = today.minusDays(4), caloriesConsumed = 1800, proteinGrams = 100),
            DailyLog(date = today.minusDays(2), caloriesConsumed = 2000, proteinGrams = 110),
            DailyLog(date = today, caloriesConsumed = 1900, proteinGrams = 105)
        )

        val overview = useCase(
            profile = sampleProfile,
            logs = logs,
            weightRange = WeightChartRange.EIGHT_WEEKS,
            today = today
        )

        assertEquals(7, overview.calorieDays.size)
        assertEquals(today.minusDays(6), overview.calorieDays.first().date)
        assertEquals("Today", overview.calorieDays.last().dayLabel)
        assertEquals(3, overview.calorieLoggedDaysCount)
        assertEquals(1900, overview.sevenDayAverageCalories)
    }

    @Test
    fun `aggregates weekly average weights and calculates start-to-current change`() {
        val logs = listOf(
            // 2 weeks ago (week of Nov 30): avg = 65.5
            DailyLog(date = LocalDate.of(2026, 11, 30), scaleWeightKg = 65.8),
            DailyLog(date = LocalDate.of(2026, 12, 2), scaleWeightKg = 65.2),
            // Last week (week of Dec 7): avg = 64.9
            DailyLog(date = LocalDate.of(2026, 12, 8), scaleWeightKg = 65.0),
            DailyLog(date = LocalDate.of(2026, 12, 10), scaleWeightKg = 64.8),
            // Current week (week of Dec 14): avg = 64.4
            DailyLog(date = today, scaleWeightKg = 64.4)
        )

        val overview = useCase(
            profile = sampleProfile,
            logs = logs,
            weightRange = WeightChartRange.FOUR_WEEKS,
            today = today
        )

        assertEquals(3, overview.weeklyWeightPoints.size)
        assertEquals(65.5, overview.weeklyWeightPoints[0].averageWeightKg, 0.01)
        assertEquals(2, overview.weeklyWeightPoints[0].weighInCount)
        assertEquals(64.9, overview.weeklyWeightPoints[1].averageWeightKg, 0.01)
        assertEquals(64.4, overview.weeklyWeightPoints[2].averageWeightKg, 0.01)

        assertEquals(66.0, overview.startWeightKg, 0.01)
        assertEquals(64.4, overview.currentWeightKg, 0.01)
        assertEquals(-1.6, overview.totalWeightChangeKg, 0.01)
    }

    @Test
    fun `tracks daily protein goal met status across past 7 days`() {
        // 65kg * 1.6 = 104g protein goal
        val logs = listOf(
            DailyLog(date = today.minusDays(5), proteinGrams = 104), // met (exact)
            DailyLog(date = today.minusDays(3), proteinGrams = 120), // met
            DailyLog(date = today.minusDays(1), proteinGrams = 95),  // missed
            DailyLog(date = today, proteinGrams = 110)               // met
        )

        val overview = useCase(
            profile = sampleProfile,
            logs = logs,
            weightRange = WeightChartRange.EIGHT_WEEKS,
            today = today
        )

        assertEquals(104, overview.dailyProteinTargetGrams)
        assertEquals(7, overview.proteinDays.size)
        assertEquals(3, overview.proteinGoalMetCount)
        assertTrue(overview.proteinDays.first { it.date == today.minusDays(5) }.isGoalMet)
        assertFalse(overview.proteinDays.first { it.date == today.minusDays(1) }.isGoalMet)
        assertTrue(overview.proteinDays.last().isGoalMet)
    }

    @Test
    fun `formats weight values and signed deltas cleanly in imperial and metric`() {
        assertEquals("65.0 kg", formatWeightValue(65.0, useImperial = false))
        assertEquals("-1.5 kg", formatSignedWeightDelta(-1.5, useImperial = false))
        assertEquals("+2.0 kg", formatSignedWeightDelta(2.0, useImperial = false))
        assertEquals("0.0 lbs", formatSignedWeightDelta(-0.001, useImperial = true))
    }
}
