package com.ellellsee.ladybug.domain.model

import java.time.LocalDate

enum class MetricWidgetType(val title: String, val subtitle: String) {
    CALORIES(
        title = "7-Day Average Calories",
        subtitle = "Daily calorie totals over the past 7 days"
    ),
    WEIGHT(
        title = "Weight Trend",
        subtitle = "Start vs. current weight and weekly averages"
    ),
    PROTEIN(
        title = "7-Day Protein Goal",
        subtitle = "Daily check-in on meeting your protein target"
    )
}

enum class WeightChartRange(val weeks: Int, val label: String) {
    FOUR_WEEKS(4, "4W"),
    EIGHT_WEEKS(8, "8W"),
    TWELVE_WEEKS(12, "12W")
}

data class MetricsPreferences(
    val useImperialWeight: Boolean = true,
    val weightChartRange: WeightChartRange = WeightChartRange.EIGHT_WEEKS,
    val widgetOrder: List<MetricWidgetType> = MetricWidgetType.entries,
    val hiddenWidgets: Set<MetricWidgetType> = emptySet()
) {
    val visibleWidgets: List<MetricWidgetType>
        get() = widgetOrder.filterNot { it in hiddenWidgets }
}

data class DailyCaloriePoint(
    val date: LocalDate,
    val dayLabel: String,
    val calories: Int,
    val targetCalories: Int
) {
    val hasData: Boolean get() = calories > 0
}

data class WeeklyWeightPoint(
    val weekStartDate: LocalDate,
    val label: String,
    val averageWeightKg: Double,
    val weighInCount: Int
)

data class DailyProteinPoint(
    val date: LocalDate,
    val dayLabel: String,
    val proteinGrams: Int,
    val targetProteinGrams: Int
) {
    val hasData: Boolean get() = proteinGrams > 0
    val isGoalMet: Boolean get() = targetProteinGrams > 0 && proteinGrams >= targetProteinGrams
}

data class MetricsOverview(
    val calorieDays: List<DailyCaloriePoint>,
    val sevenDayAverageCalories: Int,
    val calorieLoggedDaysCount: Int,
    val dailyCalorieTarget: Int,
    val startWeightKg: Double,
    val currentWeightKg: Double,
    val totalWeightChangeKg: Double,
    val weeklyWeightPoints: List<WeeklyWeightPoint>,
    val proteinDays: List<DailyProteinPoint>,
    val proteinGoalMetCount: Int,
    val dailyProteinTargetGrams: Int,
    val sevenDayAverageProteinGrams: Int
)
