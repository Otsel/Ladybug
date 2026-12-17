package com.ellellsee.ladybug.data.healthconnect

import androidx.health.connect.client.records.MealType
import com.ellellsee.ladybug.domain.model.CycleEventSource
import com.ellellsee.ladybug.domain.model.CyclePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HealthConnectCycleMapperTest {

    private val today = LocalDate.of(2026, 12, 15)

    @Test
    fun `maps menstruation period and positive ovulation test into full phase timeline`() {
        val periods = listOf(
            HealthConnectPeriodInterval(
                startDate = LocalDate.of(2026, 12, 1),
                endDate = LocalDate.of(2026, 12, 5),
                recordedAtMillis = 1_000L
            )
        )
        val ovulations = listOf(
            HealthConnectOvulationSample(
                date = LocalDate.of(2026, 12, 11),
                isPositive = false,
                recordedAtMillis = 2_000L
            ),
            HealthConnectOvulationSample(
                date = LocalDate.of(2026, 12, 12),
                isPositive = true,
                recordedAtMillis = 3_000L
            )
        )

        val events = HealthConnectCycleMapper.mapToCyclePhaseEvents(
            periods = periods,
            flowSamples = emptyList(),
            ovulationSamples = ovulations,
            today = today
        )

        val byDate = events.associateBy { it.date }
        assertEquals(4, events.size)
        assertTrue(events.all { it.source == CycleEventSource.HEALTH_CONNECT })
        assertEquals(CyclePhase.MENSTRUAL, byDate[LocalDate.of(2026, 12, 1)]?.phase)
        assertEquals(CyclePhase.FOLLICULAR, byDate[LocalDate.of(2026, 12, 6)]?.phase)
        assertEquals(CyclePhase.OVULATORY, byDate[LocalDate.of(2026, 12, 12)]?.phase)
        assertEquals(CyclePhase.LUTEAL, byDate[LocalDate.of(2026, 12, 14)]?.phase)
    }

    @Test
    fun `detects basal body temperature thermal shift to confirm ovulation and luteal phase`() {
        val periods = listOf(
            HealthConnectPeriodInterval(
                startDate = LocalDate.of(2026, 11, 27),
                endDate = LocalDate.of(2026, 12, 1),
                recordedAtMillis = 1_000L
            )
        )
        // Follicular baseline around 36.2°C, then sustained rise >= 36.5°C starting Dec 10
        val bbtSamples = listOf(
            HealthConnectBbtSample(LocalDate.of(2026, 12, 5), 36.20, 1L),
            HealthConnectBbtSample(LocalDate.of(2026, 12, 6), 36.22, 2L),
            HealthConnectBbtSample(LocalDate.of(2026, 12, 7), 36.18, 3L),
            HealthConnectBbtSample(LocalDate.of(2026, 12, 8), 36.21, 4L),
            HealthConnectBbtSample(LocalDate.of(2026, 12, 9), 36.19, 5L),
            HealthConnectBbtSample(LocalDate.of(2026, 12, 10), 36.52, 6L),
            HealthConnectBbtSample(LocalDate.of(2026, 12, 11), 36.58, 7L),
            HealthConnectBbtSample(LocalDate.of(2026, 12, 12), 36.55, 8L)
        )

        val events = HealthConnectCycleMapper.mapToCyclePhaseEvents(
            periods = periods,
            flowSamples = emptyList(),
            ovulationSamples = emptyList(),
            bbtSamples = bbtSamples,
            today = today
        )

        val byDate = events.associateBy { it.date }
        assertEquals(CyclePhase.MENSTRUAL, byDate[LocalDate.of(2026, 11, 27)]?.phase)
        assertEquals(CyclePhase.FOLLICULAR, byDate[LocalDate.of(2026, 12, 2)]?.phase)
        assertEquals(CyclePhase.OVULATORY, byDate[LocalDate.of(2026, 12, 9)]?.phase)
        assertEquals(CyclePhase.LUTEAL, byDate[LocalDate.of(2026, 12, 10)]?.phase)
    }

    @Test
    fun `progresses through ovulatory and luteal automatically when only menstruation is logged`() {
        val periods = listOf(
            HealthConnectPeriodInterval(
                startDate = LocalDate.of(2026, 11, 25),
                endDate = LocalDate.of(2026, 11, 29),
                recordedAtMillis = 1_000L
            )
        )

        val events = HealthConnectCycleMapper.mapToCyclePhaseEvents(
            periods = periods,
            flowSamples = emptyList(),
            ovulationSamples = emptyList(),
            today = today // Dec 15 = Day 21 of cycle -> should be in Luteal
        )

        val byDate = events.associateBy { it.date }
        assertEquals(CyclePhase.MENSTRUAL, byDate[LocalDate.of(2026, 11, 25)]?.phase)
        assertEquals(CyclePhase.FOLLICULAR, byDate[LocalDate.of(2026, 11, 30)]?.phase)
        assertEquals(CyclePhase.OVULATORY, byDate[LocalDate.of(2026, 12, 9)]?.phase)
        assertEquals(CyclePhase.LUTEAL, byDate[LocalDate.of(2026, 12, 11)]?.phase)
    }

    @Test
    fun `clusters consecutive menstruation flow days into a single period`() {
        val flows = listOf(
            HealthConnectFlowSample(LocalDate.of(2026, 12, 5), 1_000L),
            HealthConnectFlowSample(LocalDate.of(2026, 12, 6), 2_000L),
            HealthConnectFlowSample(LocalDate.of(2026, 12, 7), 3_000L)
        )

        val events = HealthConnectCycleMapper.mapToCyclePhaseEvents(
            periods = emptyList(),
            flowSamples = flows,
            ovulationSamples = emptyList(),
            today = today // Dec 15 = Day 11 -> still Follicular
        )

        assertEquals(2, events.size)
        assertEquals(LocalDate.of(2026, 12, 5), events[0].date)
        assertEquals(CyclePhase.MENSTRUAL, events[0].phase)
        assertEquals(LocalDate.of(2026, 12, 8), events[1].date)
        assertEquals(CyclePhase.FOLLICULAR, events[1].phase)
    }

    @Test
    fun `maps Health Connect meal names with clean fallbacks`() {
        assertEquals("Oatmeal & Berries", mapHealthConnectMealName("  Oatmeal & Berries ", MealType.MEAL_TYPE_BREAKFAST))
        assertEquals("Breakfast (Synced)", mapHealthConnectMealName(null, MealType.MEAL_TYPE_BREAKFAST))
        assertEquals("Dinner (Synced)", mapHealthConnectMealName("", MealType.MEAL_TYPE_DINNER))
        assertEquals("Synced Meal", mapHealthConnectMealName(null, MealType.MEAL_TYPE_UNKNOWN))
    }
}
