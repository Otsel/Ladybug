package com.ellellsee.ladybug.domain.usecase

import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.DailyCaloriePoint
import com.ellellsee.ladybug.domain.model.DailyLog
import com.ellellsee.ladybug.domain.model.DailyProteinPoint
import com.ellellsee.ladybug.domain.model.MetricsOverview
import com.ellellsee.ladybug.domain.model.UserProfile
import com.ellellsee.ladybug.domain.model.WeightChartRange
import com.ellellsee.ladybug.domain.model.WeeklyWeightPoint
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

class CalculateMetricsOverviewUseCase @Inject constructor(
    private val calculateAdaptiveMacros: CalculateAdaptiveMacrosUseCase
) {
    private val weekLabelFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)

    operator fun invoke(
        profile: UserProfile,
        logs: List<DailyLog>,
        weightRange: WeightChartRange,
        today: LocalDate = LocalDate.now()
    ): MetricsOverview {
        val logsByDate = logs.associateBy { it.date }
        val todayPhase = logsByDate[today]?.activePhase ?: CyclePhase.FOLLICULAR
        val baselineTargets = calculateAdaptiveMacros(
            profile = profile,
            activePhase = todayPhase,
            isManualRecoveryDay = logsByDate[today]?.isManualRecoveryDay ?: false
        )

        val pastSevenDates = (6L downTo 0L).map { offset -> today.minusDays(offset) }

        val calorieDays = pastSevenDates.map { date ->
            val log = logsByDate[date]
            val dayTargets = if (log != null) {
                calculateAdaptiveMacros(
                    profile = profile,
                    activePhase = log.activePhase,
                    isManualRecoveryDay = log.isManualRecoveryDay
                )
            } else {
                baselineTargets
            }
            DailyCaloriePoint(
                date = date,
                dayLabel = formatDayLabel(date, today),
                calories = log?.caloriesConsumed ?: 0,
                targetCalories = dayTargets.calories
            )
        }

        val loggedCalorieDays = calorieDays.filter { it.hasData }
        val sevenDayAvgCalories = loggedCalorieDays
            .takeIf { it.isNotEmpty() }
            ?.map { it.calories }
            ?.average()
            ?.roundToInt()
            ?: 0

        val proteinDays = pastSevenDates.map { date ->
            val log = logsByDate[date]
            val dayTargets = if (log != null) {
                calculateAdaptiveMacros(
                    profile = profile,
                    activePhase = log.activePhase,
                    isManualRecoveryDay = log.isManualRecoveryDay
                )
            } else {
                baselineTargets
            }
            DailyProteinPoint(
                date = date,
                dayLabel = formatDayLabel(date, today),
                proteinGrams = log?.proteinGrams ?: 0,
                targetProteinGrams = dayTargets.proteinGrams
            )
        }

        val proteinGoalMetCount = proteinDays.count { it.isGoalMet }
        val sevenDayAvgProtein = proteinDays
            .filter { it.hasData }
            .takeIf { it.isNotEmpty() }
            ?.map { it.proteinGrams }
            ?.average()
            ?.roundToInt()
            ?: 0

        // Weekly average weight trend
        val logsWithWeight = logs
            .filter { it.scaleWeightKg != null }
            .sortedBy { it.date }

        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val earliestIncludedWeek = currentWeekStart.minusWeeks((weightRange.weeks - 1).toLong())

        val weeklyWeightPoints = logsWithWeight
            .groupBy { it.date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
            .filterKeys { !it.isBefore(earliestIncludedWeek) && !it.isAfter(currentWeekStart) }
            .toSortedMap()
            .map { (weekStart, weekLogs) ->
                val weights = weekLogs.mapNotNull { it.scaleWeightKg }
                WeeklyWeightPoint(
                    weekStartDate = weekStart,
                    label = weekStart.format(weekLabelFormatter),
                    averageWeightKg = weights.average(),
                    weighInCount = weights.size
                )
            }

        val startWeightKg = profile.startWeightKg
            ?: logsWithWeight.firstOrNull()?.scaleWeightKg
            ?: profile.weightKg
        val currentWeightKg = logsWithWeight.lastOrNull()?.scaleWeightKg
            ?: profile.weightKg
        val totalWeightChangeKg = currentWeightKg - startWeightKg

        return MetricsOverview(
            calorieDays = calorieDays,
            sevenDayAverageCalories = sevenDayAvgCalories,
            calorieLoggedDaysCount = loggedCalorieDays.size,
            dailyCalorieTarget = baselineTargets.calories,
            startWeightKg = startWeightKg,
            currentWeightKg = currentWeightKg,
            totalWeightChangeKg = totalWeightChangeKg,
            weeklyWeightPoints = weeklyWeightPoints,
            proteinDays = proteinDays,
            proteinGoalMetCount = proteinGoalMetCount,
            dailyProteinTargetGrams = baselineTargets.proteinGrams,
            sevenDayAverageProteinGrams = sevenDayAvgProtein
        )
    }

    private fun formatDayLabel(date: LocalDate, today: LocalDate): String =
        if (date == today) {
            "Today"
        } else {
            date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)
        }
}
