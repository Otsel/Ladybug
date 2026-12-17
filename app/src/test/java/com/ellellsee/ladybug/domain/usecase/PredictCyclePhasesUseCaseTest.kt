package com.ellellsee.ladybug.domain.usecase

import com.ellellsee.ladybug.domain.model.CycleEventSource
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.CyclePhaseEvent
import com.ellellsee.ladybug.domain.model.PredictionConfidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class PredictCyclePhasesUseCaseTest {

    private val predictUseCase = PredictCyclePhasesUseCase()
    private val calendarUseCase = BuildCycleMonthCalendarUseCase()
    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun `returns empty forecast when no biological cycle events exist`() {
        val forecast = predictUseCase(emptyList(), today)
        assertFalse(forecast.hasEnoughData)
        assertTrue(forecast.upcomingPhases.isEmpty())
        assertTrue(forecast.predictedDays.isEmpty())
    }

    @Test
    fun `predicts baseline 28-day upcoming phases from a single active phase`() {
        val events = listOf(
            event(today.minusDays(2), CyclePhase.FOLLICULAR, CycleEventSource.DEFAULT)
        )

        val forecast = predictUseCase(events, today)

        assertTrue(forecast.hasEnoughData)
        assertEquals(28, forecast.estimatedCycleLengthDays)
        assertEquals(PredictionConfidence.BASELINE, forecast.confidence)
        assertEquals(4, forecast.upcomingPhases.size)
        assertEquals(
            listOf(
                CyclePhase.OVULATORY,
                CyclePhase.LUTEAL,
                CyclePhase.MENSTRUAL,
                CyclePhase.FOLLICULAR
            ),
            forecast.upcomingPhases.map { it.phase }
        )

        // Default follicular = 7 days starting today-2 -> ends today+4 -> Ovulatory starts today+5
        val ovulatory = forecast.upcomingPhases.first()
        assertEquals(today.plusDays(5), ovulatory.startDate)
        assertEquals(5, ovulatory.daysUntilStart)

        // Tomorrow is still projected Follicular (Day 4)
        val tomorrowPrediction = forecast.predictedDays[today.plusDays(1)]
        assertNotNull(tomorrowPrediction)
        assertEquals(CyclePhase.FOLLICULAR, tomorrowPrediction?.phase)
        assertEquals(4, tomorrowPrediction?.phaseDayNumber)
        assertFalse(tomorrowPrediction?.isPredictedTransitionDay ?: true)
    }

    @Test
    fun `learns personalized cycle length and phase durations from multiple completed cycles`() {
        // Two completed 30-day cycles with 6-day periods and 13-day luteal phases:
        // Cycle 1: Oct 14 Menstrual (6d) -> Oct 20 Follicular (9d) -> Oct 29 Ovulatory (2d) -> Oct 31 Luteal (13d)
        // Cycle 2: Nov 13 Menstrual (6d) -> Nov 19 Follicular (9d) -> Nov 28 Ovulatory (2d) -> Nov 30 Luteal (13d)
        // Cycle 3: Dec 13 Menstrual (currently Day 5 on Dec 17)
        val events = listOf(
            event(LocalDate.of(2026, 10, 14), CyclePhase.MENSTRUAL),
            event(LocalDate.of(2026, 10, 20), CyclePhase.FOLLICULAR),
            event(LocalDate.of(2026, 10, 29), CyclePhase.OVULATORY),
            event(LocalDate.of(2026, 10, 31), CyclePhase.LUTEAL),
            event(LocalDate.of(2026, 11, 13), CyclePhase.MENSTRUAL),
            event(LocalDate.of(2026, 11, 19), CyclePhase.FOLLICULAR),
            event(LocalDate.of(2026, 11, 28), CyclePhase.OVULATORY),
            event(LocalDate.of(2026, 11, 30), CyclePhase.LUTEAL),
            event(LocalDate.of(2026, 12, 13), CyclePhase.MENSTRUAL)
        )

        val forecast = predictUseCase(events, today)

        assertTrue(forecast.hasEnoughData)
        assertEquals(30, forecast.estimatedCycleLengthDays)
        assertEquals(2, forecast.completedCyclesCount)
        assertEquals(5, forecast.currentCycleDay)
        assertEquals(PredictionConfidence.PERSONALIZED, forecast.confidence)

        // 6-day Menstrual started Dec 13 -> Dec 18 is Day 6 -> Follicular starts Dec 19
        val nextFollicular = forecast.upcomingPhases[0]
        assertEquals(CyclePhase.FOLLICULAR, nextFollicular.phase)
        assertEquals(LocalDate.of(2026, 12, 19), nextFollicular.startDate)
        assertEquals(9, nextFollicular.durationDays)

        // Next Menstrual should land exactly 30 days after Dec 13 -> Jan 12, 2027
        val nextMenstrual = forecast.nextMenstrualWindow
        assertNotNull(nextMenstrual)
        assertEquals(LocalDate.of(2027, 1, 12), nextMenstrual?.startDate)
        assertEquals(6, nextMenstrual?.durationDays)
    }

    @Test
    fun `clamps overdue phase transition to tomorrow so predictions stay strictly in the future`() {
        val events = listOf(
            event(today.minusDays(20), CyclePhase.LUTEAL)
        )

        val forecast = predictUseCase(events, today)

        assertTrue(forecast.hasEnoughData)
        val nextMenstrual = forecast.upcomingPhases.first()
        assertEquals(CyclePhase.MENSTRUAL, nextMenstrual.phase)
        assertEquals(today.plusDays(1), nextMenstrual.startDate)
        assertEquals(1, nextMenstrual.daysUntilStart)
        assertTrue(forecast.predictedDays.keys.all { it.isAfter(today) })
    }

    @Test
    fun `ignores manual recovery override when anchoring biological predictions`() {
        val events = listOf(
            event(today.minusDays(2), CyclePhase.MENSTRUAL),
            event(today, CyclePhase.RECOVERY_MANUAL)
        )

        val forecast = predictUseCase(events, today)

        assertTrue(forecast.hasEnoughData)
        assertEquals(3, forecast.currentCycleDay)
        assertEquals(CyclePhase.FOLLICULAR, forecast.upcomingPhases.first().phase)
    }

    @Test
    fun `calendar separates logged and predicted bands at today boundary and excludes predicted from logged counts`() {
        val events = listOf(
            event(LocalDate.of(2026, 12, 15), CyclePhase.MENSTRUAL)
        )
        val forecast = predictUseCase(events, today)
        val calendar = calendarUseCase(
            yearMonth = YearMonth.of(2026, 12),
            events = events,
            today = today,
            predictedDays = forecast.predictedDays
        )
        val allCells = calendar.weeks.flatten()

        val todayCell = allCells.first { it.date == today }
        val tomorrowCell = allCells.first { it.date == today.plusDays(1) }

        assertFalse(todayCell.resolution.isPredicted)
        assertTrue(tomorrowCell.resolution.isPredicted)
        assertEquals(CyclePhase.MENSTRUAL, todayCell.resolution.phase)
        assertEquals(CyclePhase.MENSTRUAL, tomorrowCell.resolution.phase)
        // Visual boundary break between logged today and predicted tomorrow
        assertFalse(todayCell.connectRight)
        assertFalse(tomorrowCell.connectLeft)

        // Only Dec 15, 16, 17 are logged Menstrual days in December
        assertEquals(3, calendar.phaseDayCountsInMonth[CyclePhase.MENSTRUAL])
    }

    private fun event(
        date: LocalDate,
        phase: CyclePhase,
        source: CycleEventSource = CycleEventSource.MANUAL
    ) = CyclePhaseEvent(
        date = date,
        phase = phase,
        changedAtMillis = 1_700_000_000_000L,
        source = source
    )
}
