package com.ladybug.app.domain.usecase

import com.ladybug.app.domain.model.CycleCalendarDayCell
import com.ladybug.app.domain.model.CycleDayResolution
import com.ladybug.app.domain.model.CycleMonthCalendar
import com.ladybug.app.domain.model.CyclePhaseEvent
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

class BuildCycleMonthCalendarUseCase @Inject constructor() {

    operator fun invoke(
        yearMonth: YearMonth,
        events: List<CyclePhaseEvent>,
        today: LocalDate = LocalDate.now()
    ): CycleMonthCalendar {
        val sortedEvents = events.sortedBy { it.date }

        val firstOfMonth = yearMonth.atDay(1)
        val lastOfMonth = yearMonth.atEndOfMonth()

        val gridStart = firstOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        val gridEnd = lastOfMonth.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))

        val allDates = generateSequence(gridStart) { it.plusDays(1) }
            .takeWhile { !it.isAfter(gridEnd) }
            .toList()

        val cells = allDates.map { date ->
            val resolution = resolveDay(date, sortedEvents, today)
            val prevPhase = resolveDay(date.minusDays(1), sortedEvents, today).phase
            val nextPhase = resolveDay(date.plusDays(1), sortedEvents, today).phase
            val phase = resolution.phase

            CycleCalendarDayCell(
                date = date,
                isCurrentMonth = YearMonth.from(date) == yearMonth,
                isToday = date == today,
                isFuture = date.isAfter(today),
                resolution = resolution,
                connectLeft = phase != null && prevPhase == phase,
                connectRight = phase != null && nextPhase == phase
            )
        }

        val weeks = cells.chunked(7)
        val todayResolution = resolveDay(today, sortedEvents, today)

        val phaseCounts = cells
            .filter { it.isCurrentMonth && it.resolution.phase != null }
            .groupingBy { it.resolution.phase!! }
            .eachCount()

        return CycleMonthCalendar(
            yearMonth = yearMonth,
            weeks = weeks,
            activePhaseToday = todayResolution.phase,
            activePhaseDayNumber = todayResolution.phaseDayNumber,
            phaseDayCountsInMonth = phaseCounts
        )
    }

    fun resolveDay(
        date: LocalDate,
        sortedEvents: List<CyclePhaseEvent>,
        today: LocalDate = LocalDate.now()
    ): CycleDayResolution {
        if (date.isAfter(today)) {
            return CycleDayResolution(
                date = date,
                phase = null,
                sourceEventDate = null,
                changedAtMillis = null,
                isTransitionDay = false,
                phaseDayNumber = null
            )
        }

        val activeEvent = sortedEvents.lastOrNull { !it.date.isAfter(date) }
            ?: return CycleDayResolution(
                date = date,
                phase = null,
                sourceEventDate = null,
                changedAtMillis = null,
                isTransitionDay = false,
                phaseDayNumber = null
            )

        val dayNumber = ChronoUnit.DAYS.between(activeEvent.date, date).toInt() + 1
        return CycleDayResolution(
            date = date,
            phase = activeEvent.phase,
            sourceEventDate = activeEvent.date,
            changedAtMillis = activeEvent.changedAtMillis,
            isTransitionDay = activeEvent.date == date,
            phaseDayNumber = dayNumber
        )
    }
}
