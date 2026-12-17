package com.ellellsee.ladybug.domain.usecase

import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.CyclePhaseEvent
import com.ellellsee.ladybug.ui.cycle.formatPhaseTimestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class BuildCycleMonthCalendarUseCaseTest {

    private val useCase = BuildCycleMonthCalendarUseCase()
    private val today = LocalDate.of(2026, 12, 14)
    private val zone = ZoneId.of("UTC")

    private val sampleEvents = listOf(
        CyclePhaseEvent(
            date = LocalDate.of(2026, 12, 1),
            phase = CyclePhase.MENSTRUAL,
            changedAtMillis = LocalDate.of(2026, 12, 1).atTime(8, 15).atZone(zone).toInstant().toEpochMilli()
        ),
        CyclePhaseEvent(
            date = LocalDate.of(2026, 12, 6),
            phase = CyclePhase.FOLLICULAR,
            changedAtMillis = LocalDate.of(2026, 12, 6).atTime(9, 30).atZone(zone).toInstant().toEpochMilli()
        ),
        CyclePhaseEvent(
            date = LocalDate.of(2026, 12, 12),
            phase = CyclePhase.OVULATORY,
            changedAtMillis = LocalDate.of(2026, 12, 12).atTime(7, 5).atZone(zone).toInstant().toEpochMilli()
        )
    )

    @Test
    fun `carries phase forward through today and leaves future days uncolored`() {
        val calendar = useCase(YearMonth.of(2026, 12), sampleEvents, today)
        val cellsByDate = calendar.weeks.flatten().associateBy { it.date }

        // Dec 1–5 are Menstrual
        assertEquals(CyclePhase.MENSTRUAL, cellsByDate[LocalDate.of(2026, 12, 1)]!!.resolution.phase)
        assertEquals(CyclePhase.MENSTRUAL, cellsByDate[LocalDate.of(2026, 12, 5)]!!.resolution.phase)
        assertEquals(5, cellsByDate[LocalDate.of(2026, 12, 5)]!!.resolution.phaseDayNumber)

        // Dec 6 starts Follicular and carries through Dec 11
        val dec6 = cellsByDate[LocalDate.of(2026, 12, 6)]!!.resolution
        assertEquals(CyclePhase.FOLLICULAR, dec6.phase)
        assertTrue(dec6.isTransitionDay)
        assertEquals(1, dec6.phaseDayNumber)

        val dec10 = cellsByDate[LocalDate.of(2026, 12, 10)]!!.resolution
        assertEquals(CyclePhase.FOLLICULAR, dec10.phase)
        assertFalse(dec10.isTransitionDay)
        assertEquals(LocalDate.of(2026, 12, 6), dec10.sourceEventDate)
        assertEquals(5, dec10.phaseDayNumber)

        // Today (Dec 14) carries Ovulatory from Dec 12
        assertEquals(CyclePhase.OVULATORY, calendar.activePhaseToday)
        assertEquals(3, calendar.activePhaseDayNumber)

        // Future day (Dec 15) has no phase
        assertNull(cellsByDate[LocalDate.of(2026, 12, 15)]!!.resolution.phase)
        assertTrue(cellsByDate[LocalDate.of(2026, 12, 15)]!!.isFuture)
    }

    @Test
    fun `computes connected band flags across consecutive days of the same phase`() {
        val calendar = useCase(YearMonth.of(2026, 12), sampleEvents, today)
        val cellsByDate = calendar.weeks.flatten().associateBy { it.date }

        // Start of Menstrual (Dec 1): connects right only
        val dec1 = cellsByDate[LocalDate.of(2026, 12, 1)]!!
        assertFalse(dec1.connectLeft)
        assertTrue(dec1.connectRight)

        // Middle of Menstrual (Dec 3): connects both sides
        val dec3 = cellsByDate[LocalDate.of(2026, 12, 3)]!!
        assertTrue(dec3.connectLeft)
        assertTrue(dec3.connectRight)

        // End of Menstrual (Dec 5): connects left only (Dec 6 is Follicular)
        val dec5 = cellsByDate[LocalDate.of(2026, 12, 5)]!!
        assertTrue(dec5.connectLeft)
        assertFalse(dec5.connectRight)

        // Today (Dec 14): connects left to Dec 13, does not connect right to future Dec 15
        val dec14 = cellsByDate[LocalDate.of(2026, 12, 14)]!!
        assertTrue(dec14.connectLeft)
        assertFalse(dec14.connectRight)
    }

    @Test
    fun `counts phase days accurately within the displayed month`() {
        val calendar = useCase(YearMonth.of(2026, 12), sampleEvents, today)

        assertEquals(5, calendar.phaseDayCountsInMonth[CyclePhase.MENSTRUAL])
        assertEquals(6, calendar.phaseDayCountsInMonth[CyclePhase.FOLLICULAR])
        assertEquals(3, calendar.phaseDayCountsInMonth[CyclePhase.OVULATORY])
    }

    @Test
    fun `formats phase change timestamp legibly`() {
        val millis = LocalDate.of(2026, 12, 14)
            .atTime(8, 22)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        assertEquals("Dec 14, 2026 at 8:22 AM", formatPhaseTimestamp(millis, zone))
    }
}
