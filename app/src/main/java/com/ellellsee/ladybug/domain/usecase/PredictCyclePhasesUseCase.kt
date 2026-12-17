package com.ellellsee.ladybug.domain.usecase

import com.ellellsee.ladybug.domain.model.CycleEventSource
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.CyclePhaseEvent
import com.ellellsee.ladybug.domain.model.CyclePredictionForecast
import com.ellellsee.ladybug.domain.model.PredictedCycleDay
import com.ellellsee.ladybug.domain.model.PredictedPhaseWindow
import com.ellellsee.ladybug.domain.model.PredictionConfidence
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Predicts upcoming cycle phase transitions and daily forecast bands based on
 * the user's logged cycle history and current active phase.
 *
 * Adapts cycle length and individual phase durations from historical transitions
 * when available, falling back smoothly to a physiological 28-day baseline.
 */
class PredictCyclePhasesUseCase @Inject constructor() {

    operator fun invoke(
        events: List<CyclePhaseEvent>,
        today: LocalDate = LocalDate.now(),
        horizonDays: Int = DEFAULT_HORIZON_DAYS
    ): CyclePredictionForecast {
        val biologicalEvents = events
            .filter { !it.date.isAfter(today) && it.phase != CyclePhase.RECOVERY_MANUAL }
            .sortedBy { it.date }

        if (biologicalEvents.isEmpty()) {
            return CyclePredictionForecast(hasEnoughData = false)
        }

        // Collapse consecutive identical phase entries so phase durations reflect real transitions
        val transitions = collapseConsecutivePhases(biologicalEvents)

        val menstrualStarts = transitions
            .filter { it.phase == CyclePhase.MENSTRUAL }
            .map { it.date }

        val completedCycleLengths = menstrualStarts
            .zipWithNext { start, nextStart ->
                ChronoUnit.DAYS.between(start, nextStart).toInt()
            }
            .filter { it in MIN_CYCLE_LENGTH_DAYS..MAX_CYCLE_LENGTH_DAYS }

        val learnedMenstrualDays = averageTransitionDuration(
            transitions = transitions,
            fromPhase = CyclePhase.MENSTRUAL,
            toPhase = CyclePhase.FOLLICULAR,
            validRange = 2..9
        )
        val learnedFollicularDays = averageTransitionDuration(
            transitions = transitions,
            fromPhase = CyclePhase.FOLLICULAR,
            toPhase = CyclePhase.OVULATORY,
            validRange = 3..22
        )
        val learnedOvulatoryDays = averageTransitionDuration(
            transitions = transitions,
            fromPhase = CyclePhase.OVULATORY,
            toPhase = CyclePhase.LUTEAL,
            validRange = 1..4
        )
        val learnedLutealDays = averageTransitionDuration(
            transitions = transitions,
            fromPhase = CyclePhase.LUTEAL,
            toPhase = CyclePhase.MENSTRUAL,
            validRange = 10..18
        )

        val estimatedCycleLength = when {
            completedCycleLengths.isNotEmpty() -> {
                completedCycleLengths.takeLast(6).average().roundToInt()
                    .coerceIn(MIN_CYCLE_LENGTH_DAYS, MAX_CYCLE_LENGTH_DAYS)
            }
            learnedMenstrualDays != null && learnedFollicularDays != null &&
                learnedOvulatoryDays != null && learnedLutealDays != null -> {
                (learnedMenstrualDays + learnedFollicularDays + learnedOvulatoryDays + learnedLutealDays)
                    .coerceIn(MIN_CYCLE_LENGTH_DAYS, MAX_CYCLE_LENGTH_DAYS)
            }
            else -> DEFAULT_CYCLE_LENGTH_DAYS
        }

        val phaseDurations = computePhaseDurations(
            cycleLength = estimatedCycleLength,
            menstrual = learnedMenstrualDays,
            follicular = learnedFollicularDays,
            ovulatory = learnedOvulatoryDays,
            luteal = learnedLutealDays
        )

        val currentEvent = transitions.last()
        val currentPhase = currentEvent.phase
        val currentPhaseStart = currentEvent.date

        // Determine current cycle day if a recent menstrual start is logged
        val lastMenstrualStart = menstrualStarts.lastOrNull()
        val currentCycleDay = lastMenstrualStart?.let { start ->
            val day = ChronoUnit.DAYS.between(start, today).toInt() + 1
            day.takeIf { it in 1..(estimatedCycleLength + 14) }
        }

        // Compute the first upcoming transition strictly after today
        val firstNextPhase = nextPhaseAfter(currentPhase)
        val expectedEndOfCurrentPhase = computeExpectedEndOfCurrentPhase(
            currentPhase = currentPhase,
            currentPhaseStart = currentPhaseStart,
            lastMenstrualStart = lastMenstrualStart,
            estimatedCycleLength = estimatedCycleLength,
            phaseDurations = phaseDurations
        )
        val firstNextTransitionDate = expectedEndOfCurrentPhase.plusDays(1)
            .let { candidate -> if (!candidate.isAfter(today)) today.plusDays(1) else candidate }

        val horizonEnd = today.plusDays(horizonDays.toLong().coerceAtLeast(35L))
        val predictedDays = linkedMapOf<LocalDate, PredictedCycleDay>()

        // 1. Fill remaining future days of the current active phase (if any exist before firstNextTransitionDate)
        val tomorrow = today.plusDays(1)
        if (firstNextTransitionDate.isAfter(tomorrow)) {
            val currentWindowEnd = firstNextTransitionDate.minusDays(1)
            var cursor = tomorrow
            while (!cursor.isAfter(currentWindowEnd) && !cursor.isAfter(horizonEnd)) {
                val dayNum = ChronoUnit.DAYS.between(currentPhaseStart, cursor).toInt() + 1
                predictedDays[cursor] = PredictedCycleDay(
                    date = cursor,
                    phase = currentPhase,
                    windowStartDate = currentPhaseStart,
                    windowEndDate = currentWindowEnd,
                    phaseDayNumber = dayNum,
                    isPredictedTransitionDay = false
                )
                cursor = cursor.plusDays(1)
            }
        }

        // 2. Project subsequent phase windows across the forecast horizon
        val projectedWindows = mutableListOf<PredictedPhaseWindow>()
        var phaseCursor = firstNextPhase
        var startCursor = firstNextTransitionDate

        while (!startCursor.isAfter(horizonEnd)) {
            val duration = phaseDurations.getValue(phaseCursor)
            val endDate = startCursor.plusDays(duration.toLong() - 1L)
            val daysUntil = ChronoUnit.DAYS.between(today, startCursor).toInt()

            projectedWindows.add(
                PredictedPhaseWindow(
                    phase = phaseCursor,
                    startDate = startCursor,
                    endDate = endDate,
                    daysUntilStart = daysUntil,
                    durationDays = duration
                )
            )

            var dayCursor = startCursor
            var dayNum = 1
            while (!dayCursor.isAfter(endDate) && !dayCursor.isAfter(horizonEnd)) {
                predictedDays[dayCursor] = PredictedCycleDay(
                    date = dayCursor,
                    phase = phaseCursor,
                    windowStartDate = startCursor,
                    windowEndDate = endDate,
                    phaseDayNumber = dayNum,
                    isPredictedTransitionDay = dayNum == 1
                )
                dayCursor = dayCursor.plusDays(1)
                dayNum++
            }

            phaseCursor = nextPhaseAfter(phaseCursor)
            startCursor = endDate.plusDays(1)
        }

        val nonDefaultTransitions = transitions.count { it.source != CycleEventSource.DEFAULT }
        val confidence = when {
            completedCycleLengths.size >= 2 -> PredictionConfidence.PERSONALIZED
            completedCycleLengths.size == 1 || nonDefaultTransitions >= 2 -> PredictionConfidence.ADAPTING
            else -> PredictionConfidence.BASELINE
        }

        val basisSummary = when (confidence) {
            PredictionConfidence.PERSONALIZED -> {
                val count = completedCycleLengths.size
                "Personalized from $count logged cycles (~$estimatedCycleLength-day avg)."
            }
            PredictionConfidence.ADAPTING -> {
                if (completedCycleLengths.size == 1) {
                    "Adapting from 1 logged cycle (~$estimatedCycleLength days) and recent transitions."
                } else {
                    "Adapting from your logged phase transitions using a ~$estimatedCycleLength-day cycle."
                }
            }
            PredictionConfidence.BASELINE -> {
                "Estimated from your current phase using a $estimatedCycleLength-day baseline."
            }
        }

        return CyclePredictionForecast(
            hasEnoughData = true,
            estimatedCycleLengthDays = estimatedCycleLength,
            currentCycleDay = currentCycleDay,
            completedCyclesCount = completedCycleLengths.size,
            confidence = confidence,
            basisSummary = basisSummary,
            upcomingPhases = projectedWindows.take(4),
            predictedDays = predictedDays
        )
    }

    private fun computeExpectedEndOfCurrentPhase(
        currentPhase: CyclePhase,
        currentPhaseStart: LocalDate,
        lastMenstrualStart: LocalDate?,
        estimatedCycleLength: Int,
        phaseDurations: Map<CyclePhase, Int>
    ): LocalDate {
        val phaseDuration = phaseDurations.getValue(currentPhase)
        val durationBasedEnd = currentPhaseStart.plusDays(phaseDuration.toLong() - 1L)

        // If we are in Luteal and anchored to a recent period start within this cycle,
        // align the predicted next period closely with the expected cycle length when consistent.
        if (currentPhase == CyclePhase.LUTEAL && lastMenstrualStart != null) {
            val daysSincePeriod = ChronoUnit.DAYS.between(lastMenstrualStart, currentPhaseStart).toInt()
            if (daysSincePeriod in 8..25) {
                val cycleAnchoredEnd = lastMenstrualStart.plusDays(estimatedCycleLength.toLong() - 1L)
                // Only prefer cycle-anchored end if it still leaves a realistic luteal span (10..18 days)
                val impliedLutealDays = ChronoUnit.DAYS.between(currentPhaseStart, cycleAnchoredEnd).toInt() + 1
                if (impliedLutealDays in 10..18) {
                    return cycleAnchoredEnd
                }
            }
        }
        return durationBasedEnd
    }

    private fun computePhaseDurations(
        cycleLength: Int,
        menstrual: Int?,
        follicular: Int?,
        ovulatory: Int?,
        luteal: Int?
    ): Map<CyclePhase, Int> {
        val m = (menstrual ?: DEFAULT_MENSTRUAL_DAYS).coerceIn(2, 9)
        val o = (ovulatory ?: DEFAULT_OVULATORY_DAYS).coerceIn(1, 4)
        val l = (luteal ?: DEFAULT_LUTEAL_DAYS).coerceIn(10, 18)

        // Follicular phase is the primary variable phase that scales with cycle length
        val remainingForFollicular = (cycleLength - m - o - l).coerceAtLeast(3)
        val f = if (follicular != null && m + follicular + o + l == cycleLength) {
            follicular
        } else {
            remainingForFollicular
        }

        // Reconcile luteal if cycleLength was very short (e.g., 21 days) so sum equals cycleLength
        val sum = m + f + o + l
        val adjustedLuteal = if (sum != cycleLength) {
            (l - (sum - cycleLength)).coerceAtLeast(8)
        } else {
            l
        }

        return mapOf(
            CyclePhase.MENSTRUAL to m,
            CyclePhase.FOLLICULAR to f,
            CyclePhase.OVULATORY to o,
            CyclePhase.LUTEAL to adjustedLuteal
        )
    }

    private fun collapseConsecutivePhases(events: List<CyclePhaseEvent>): List<CyclePhaseEvent> {
        val collapsed = mutableListOf<CyclePhaseEvent>()
        for (event in events) {
            val previous = collapsed.lastOrNull()
            if (previous == null || previous.phase != event.phase) {
                collapsed.add(event)
            }
        }
        return collapsed
    }

    private fun averageTransitionDuration(
        transitions: List<CyclePhaseEvent>,
        fromPhase: CyclePhase,
        toPhase: CyclePhase,
        validRange: IntRange
    ): Int? {
        val durations = transitions.zipWithNext { current, next ->
            if (current.phase == fromPhase && next.phase == toPhase) {
                ChronoUnit.DAYS.between(current.date, next.date).toInt()
            } else {
                null
            }
        }.filterNotNull().filter { it in validRange }

        return durations
            .takeLast(6)
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.roundToInt()
    }

    private fun nextPhaseAfter(phase: CyclePhase): CyclePhase = when (phase) {
        CyclePhase.MENSTRUAL -> CyclePhase.FOLLICULAR
        CyclePhase.FOLLICULAR -> CyclePhase.OVULATORY
        CyclePhase.OVULATORY -> CyclePhase.LUTEAL
        CyclePhase.LUTEAL -> CyclePhase.MENSTRUAL
        CyclePhase.RECOVERY_MANUAL -> CyclePhase.FOLLICULAR
    }

    companion object {
        const val DEFAULT_HORIZON_DAYS = 90
        private const val DEFAULT_CYCLE_LENGTH_DAYS = 28
        private const val MIN_CYCLE_LENGTH_DAYS = 21
        private const val MAX_CYCLE_LENGTH_DAYS = 45
        private const val DEFAULT_MENSTRUAL_DAYS = 5
        private const val DEFAULT_OVULATORY_DAYS = 2
        private const val DEFAULT_LUTEAL_DAYS = 14
    }
}
