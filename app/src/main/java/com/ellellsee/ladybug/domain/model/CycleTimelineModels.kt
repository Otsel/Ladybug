package com.ellellsee.ladybug.domain.model

import java.time.LocalDate
import java.time.YearMonth

enum class CycleEventSource {
    DEFAULT,
    MANUAL,
    HEALTH_CONNECT
}

data class CyclePhaseEvent(
    val date: LocalDate,
    val phase: CyclePhase,
    val changedAtMillis: Long,
    val source: CycleEventSource = CycleEventSource.MANUAL
)

enum class PhaseEditScope(val label: String) {
    FROM_THIS_DAY("From this day forward"),
    SINGLE_DAY_ONLY("This day only")
}

data class CycleDayResolution(
    val date: LocalDate,
    val phase: CyclePhase?,
    val sourceEventDate: LocalDate?,
    val changedAtMillis: Long?,
    val isTransitionDay: Boolean,
    val phaseDayNumber: Int?,
    val isPredicted: Boolean = false,
    val predictedWindowEndDate: LocalDate? = null
)

data class CycleCalendarDayCell(
    val date: LocalDate,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
    val resolution: CycleDayResolution,
    val connectLeft: Boolean,
    val connectRight: Boolean
)

data class CycleMonthCalendar(
    val yearMonth: YearMonth,
    val weeks: List<List<CycleCalendarDayCell>>,
    val activePhaseToday: CyclePhase?,
    val activePhaseDayNumber: Int?,
    val phaseDayCountsInMonth: Map<CyclePhase, Int>
)

enum class PredictionConfidence(val label: String) {
    BASELINE("Baseline"),
    ADAPTING("Adapting"),
    PERSONALIZED("Personalized")
}

data class PredictedCycleDay(
    val date: LocalDate,
    val phase: CyclePhase,
    val windowStartDate: LocalDate,
    val windowEndDate: LocalDate,
    val phaseDayNumber: Int,
    val isPredictedTransitionDay: Boolean
)

data class PredictedPhaseWindow(
    val phase: CyclePhase,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val daysUntilStart: Int,
    val durationDays: Int
)

data class CyclePredictionForecast(
    val hasEnoughData: Boolean = false,
    val estimatedCycleLengthDays: Int = 28,
    val currentCycleDay: Int? = null,
    val completedCyclesCount: Int = 0,
    val confidence: PredictionConfidence = PredictionConfidence.BASELINE,
    val basisSummary: String = "",
    val upcomingPhases: List<PredictedPhaseWindow> = emptyList(),
    val predictedDays: Map<LocalDate, PredictedCycleDay> = emptyMap()
) {
    val nextMenstrualWindow: PredictedPhaseWindow?
        get() = upcomingPhases.firstOrNull { it.phase == CyclePhase.MENSTRUAL }
}
