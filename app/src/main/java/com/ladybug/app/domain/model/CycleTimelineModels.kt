package com.ladybug.app.domain.model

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
    val phaseDayNumber: Int?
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
