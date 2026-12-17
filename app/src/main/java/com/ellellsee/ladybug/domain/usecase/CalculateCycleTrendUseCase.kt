package com.ellellsee.ladybug.domain.usecase

import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.DailyLog
import javax.inject.Inject

data class WeightTrendSummary(
    val sevenDayAverageKg: Double?,
    val currentPhaseAverageKg: Double?,
    val sampleCount: Int
)

/**
 * Smooths daily weight fluctuations to support a healthy mindset across hormonal shifts.
 */
class CalculateCycleTrendUseCase @Inject constructor() {

    operator fun invoke(
        recentLogs: List<DailyLog>,
        targetPhase: CyclePhase
    ): WeightTrendSummary {
        val sortedWeights = recentLogs
            .sortedByDescending { it.date }
            .mapNotNull { it.scaleWeightKg }

        val sevenDayAvg = sortedWeights
            .take(7)
            .takeIf { it.isNotEmpty() }
            ?.average()

        val phaseAvg = recentLogs
            .filter { it.activePhase == targetPhase }
            .mapNotNull { it.scaleWeightKg }
            .takeIf { it.isNotEmpty() }
            ?.average()

        return WeightTrendSummary(
            sevenDayAverageKg = sevenDayAvg,
            currentPhaseAverageKg = phaseAvg,
            sampleCount = sortedWeights.size
        )
    }
}
