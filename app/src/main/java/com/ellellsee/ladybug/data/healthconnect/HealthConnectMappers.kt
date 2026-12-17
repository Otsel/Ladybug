package com.ellellsee.ladybug.data.healthconnect

import androidx.health.connect.client.records.MealType
import com.ellellsee.ladybug.domain.model.CycleEventSource
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.CyclePhaseEvent
import com.ellellsee.ladybug.domain.model.MealEntry
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class HealthConnectPeriodInterval(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val recordedAtMillis: Long
)

data class HealthConnectFlowSample(
    val date: LocalDate,
    val recordedAtMillis: Long
)

data class HealthConnectOvulationSample(
    val date: LocalDate,
    val isPositive: Boolean,
    val recordedAtMillis: Long
)

data class HealthConnectBbtSample(
    val date: LocalDate,
    val celsius: Double,
    val recordedAtMillis: Long
)

/**
 * Pure mapper converting Health Connect menstruation periods, daily flow logs,
 * ovulation tests, and basal body temperature (e.g., from Natural Cycles, Clue, or Flo)
 * into Ladybug's carry-forward CyclePhaseEvent timeline.
 */
object HealthConnectCycleMapper {

    private const val DEFAULT_CYCLE_LENGTH_DAYS = 28
    private const val MIN_CYCLE_LENGTH_DAYS = 21
    private const val MAX_CYCLE_LENGTH_DAYS = 38
    private const val LUTEAL_LENGTH_DAYS = 14
    private const val BBT_SHIFT_THRESHOLD_CELSIUS = 0.2

    fun mapToCyclePhaseEvents(
        periods: List<HealthConnectPeriodInterval>,
        flowSamples: List<HealthConnectFlowSample>,
        ovulationSamples: List<HealthConnectOvulationSample>,
        bbtSamples: List<HealthConnectBbtSample> = emptyList(),
        today: LocalDate = LocalDate.now()
    ): List<CyclePhaseEvent> {
        val mergedPeriods = mergePeriodsAndFlow(periods, flowSamples, today)
        val eventsByDate = linkedMapOf<LocalDate, CyclePhaseEvent>()

        // Estimate cycle length when >= 2 periods exist in the synced history
        val estimatedCycleLength = estimateCycleLength(mergedPeriods)

        // 1. Place Menstrual start & post-period Follicular transitions
        val periodStartDates = mergedPeriods.map { it.startDate }.toSet()
        for (period in mergedPeriods) {
            if (!period.startDate.isAfter(today)) {
                eventsByDate[period.startDate] = CyclePhaseEvent(
                    date = period.startDate,
                    phase = CyclePhase.MENSTRUAL,
                    changedAtMillis = period.recordedAtMillis,
                    source = CycleEventSource.HEALTH_CONNECT
                )
            }
            val follicularStart = period.endDate.plusDays(1)
            if (!follicularStart.isAfter(today) && follicularStart !in periodStartDates) {
                eventsByDate.putIfAbsent(
                    follicularStart,
                    CyclePhaseEvent(
                        date = follicularStart,
                        phase = CyclePhase.FOLLICULAR,
                        changedAtMillis = period.recordedAtMillis,
                        source = CycleEventSource.HEALTH_CONNECT
                    )
                )
            }
        }

        // 2. Direct Ovulatory & subsequent Luteal transitions from positive LH/ovulation tests
        val cyclesWithDirectOvulation = mutableSetOf<LocalDate>()
        val positiveOvulations = ovulationSamples
            .filter { it.isPositive && !it.date.isAfter(today) }
            .sortedBy { it.date }

        for (ovulation in positiveOvulations) {
            val isInsidePeriod = mergedPeriods.any {
                !ovulation.date.isBefore(it.startDate) && !ovulation.date.isAfter(it.endDate)
            }
            if (!isInsidePeriod) {
                eventsByDate[ovulation.date] = CyclePhaseEvent(
                    date = ovulation.date,
                    phase = CyclePhase.OVULATORY,
                    changedAtMillis = ovulation.recordedAtMillis,
                    source = CycleEventSource.HEALTH_CONNECT
                )
                mergedPeriods.lastOrNull { !it.startDate.isAfter(ovulation.date) }
                    ?.let { cyclesWithDirectOvulation.add(it.startDate) }

                val lutealStart = ovulation.date.plusDays(2)
                val nextPeriodStart = mergedPeriods
                    .map { it.startDate }
                    .firstOrNull { it.isAfter(ovulation.date) }
                val blockedByPeriod = nextPeriodStart != null && !lutealStart.isBefore(nextPeriodStart)

                if (!lutealStart.isAfter(today) && !blockedByPeriod && lutealStart !in eventsByDate) {
                    eventsByDate[lutealStart] = CyclePhaseEvent(
                        date = lutealStart,
                        phase = CyclePhase.LUTEAL,
                        changedAtMillis = ovulation.recordedAtMillis,
                        source = CycleEventSource.HEALTH_CONNECT
                    )
                }
            }
        }

        // 3. Basal Body Temperature (BBT) sustained thermal shift detection (e.g., Natural Cycles)
        val sortedBbt = bbtSamples
            .filter { !it.date.isAfter(today) && it.celsius in 34.5..39.5 }
            .groupBy { it.date }
            .mapValues { (_, samples) -> samples.maxBy { it.recordedAtMillis } }
            .values
            .sortedBy { it.date }

        if (sortedBbt.size >= 6) {
            if (mergedPeriods.isEmpty()) {
                detectBbtShiftInWindow(sortedBbt, windowStart = null, windowEnd = today)?.let { shift ->
                    applyBbtShift(shift, today, mergedPeriods, eventsByDate)
                }
            } else {
                mergedPeriods.forEachIndexed { index, period ->
                    if (period.startDate in cyclesWithDirectOvulation) return@forEachIndexed
                    val nextPeriodStart = mergedPeriods.getOrNull(index + 1)?.startDate
                    val windowEnd = nextPeriodStart?.minusDays(1) ?: today
                    val shift = detectBbtShiftInWindow(
                        sortedBbt = sortedBbt,
                        windowStart = period.endDate.plusDays(1),
                        windowEnd = windowEnd
                    )
                    if (shift != null) {
                        applyBbtShift(shift, today, mergedPeriods, eventsByDate)
                        cyclesWithDirectOvulation.add(period.startDate)
                    }
                }
            }
        }

        // 4. Standard cycle-day progression for cycles with menstruation logged but no LH/BBT signal yet
        mergedPeriods.forEachIndexed { index, period ->
            if (period.startDate in cyclesWithDirectOvulation) return@forEachIndexed
            val nextPeriodStart = mergedPeriods.getOrNull(index + 1)?.startDate
            val ovulationOffset = (estimatedCycleLength - LUTEAL_LENGTH_DAYS).coerceAtLeast(8)
            val estimatedOvulationDate = period.startDate.plusDays(ovulationOffset.toLong())
            val estimatedLutealDate = estimatedOvulationDate.plusDays(2)

            val beforeNextPeriod = { d: LocalDate -> nextPeriodStart == null || d.isBefore(nextPeriodStart) }

            if (estimatedOvulationDate.isAfter(period.endDate) &&
                !estimatedOvulationDate.isAfter(today) &&
                beforeNextPeriod(estimatedOvulationDate)
            ) {
                eventsByDate.putIfAbsent(
                    estimatedOvulationDate,
                    CyclePhaseEvent(
                        date = estimatedOvulationDate,
                        phase = CyclePhase.OVULATORY,
                        changedAtMillis = period.recordedAtMillis,
                        source = CycleEventSource.HEALTH_CONNECT
                    )
                )
            }

            if (estimatedLutealDate.isAfter(period.endDate) &&
                !estimatedLutealDate.isAfter(today) &&
                beforeNextPeriod(estimatedLutealDate)
            ) {
                eventsByDate.putIfAbsent(
                    estimatedLutealDate,
                    CyclePhaseEvent(
                        date = estimatedLutealDate,
                        phase = CyclePhase.LUTEAL,
                        changedAtMillis = period.recordedAtMillis,
                        source = CycleEventSource.HEALTH_CONNECT
                    )
                )
            }
        }

        return eventsByDate.values.sortedBy { it.date }
    }

    private data class BbtShift(
        val ovulationDate: LocalDate,
        val lutealStartDate: LocalDate,
        val recordedAtMillis: Long
    )

    /**
     * Detects a classic 3-over-3+ sustained temperature rise (>= +0.2°C above the
     * preceding follicular baseline) indicating ovulation followed by the luteal phase.
     */
    private fun detectBbtShiftInWindow(
        sortedBbt: List<HealthConnectBbtSample>,
        windowStart: LocalDate?,
        windowEnd: LocalDate
    ): BbtShift? {
        val windowSamples = sortedBbt.filter { sample ->
            (windowStart == null || !sample.date.isBefore(windowStart)) &&
                !sample.date.isAfter(windowEnd)
        }
        if (windowSamples.size < 6) return null

        for (i in 3..(windowSamples.size - 3)) {
            val baselineWindow = windowSamples.subList(maxOf(0, i - 6), i)
            val baselineAvg = baselineWindow.map { it.celsius }.average()
            val candidateDays = windowSamples.subList(i, i + 3)

            val isConsecutiveWindow = ChronoUnit.DAYS.between(
                candidateDays.first().date,
                candidateDays.last().date
            ) <= 4
            val isSustainedRise = candidateDays.all {
                it.celsius >= baselineAvg + BBT_SHIFT_THRESHOLD_CELSIUS
            }
            if (isConsecutiveWindow && isSustainedRise) {
                val lutealStart = candidateDays.first().date
                val ovulationDay = windowSamples[i - 1].date
                return BbtShift(
                    ovulationDate = ovulationDay,
                    lutealStartDate = lutealStart,
                    recordedAtMillis = candidateDays.first().recordedAtMillis
                )
            }
        }
        return null
    }

    private fun applyBbtShift(
        shift: BbtShift,
        today: LocalDate,
        mergedPeriods: List<HealthConnectPeriodInterval>,
        eventsByDate: MutableMap<LocalDate, CyclePhaseEvent>
    ) {
        val inPeriod = { d: LocalDate ->
            mergedPeriods.any { !d.isBefore(it.startDate) && !d.isAfter(it.endDate) }
        }
        if (!shift.ovulationDate.isAfter(today) && !inPeriod(shift.ovulationDate)) {
            eventsByDate[shift.ovulationDate] = CyclePhaseEvent(
                date = shift.ovulationDate,
                phase = CyclePhase.OVULATORY,
                changedAtMillis = shift.recordedAtMillis,
                source = CycleEventSource.HEALTH_CONNECT
            )
        }
        if (!shift.lutealStartDate.isAfter(today) && !inPeriod(shift.lutealStartDate)) {
            eventsByDate[shift.lutealStartDate] = CyclePhaseEvent(
                date = shift.lutealStartDate,
                phase = CyclePhase.LUTEAL,
                changedAtMillis = shift.recordedAtMillis,
                source = CycleEventSource.HEALTH_CONNECT
            )
        }
    }

    private fun estimateCycleLength(mergedPeriods: List<HealthConnectPeriodInterval>): Int {
        if (mergedPeriods.size < 2) return DEFAULT_CYCLE_LENGTH_DAYS
        val lengths = mergedPeriods.zipWithNext { a, b ->
            ChronoUnit.DAYS.between(a.startDate, b.startDate).toInt()
        }.filter { it in MIN_CYCLE_LENGTH_DAYS..MAX_CYCLE_LENGTH_DAYS }

        return lengths.takeIf { it.isNotEmpty() }
            ?.average()
            ?.toInt()
            ?: DEFAULT_CYCLE_LENGTH_DAYS
    }

    private fun mergePeriodsAndFlow(
        periods: List<HealthConnectPeriodInterval>,
        flowSamples: List<HealthConnectFlowSample>,
        today: LocalDate
    ): List<HealthConnectPeriodInterval> {
        val rawIntervals = mutableListOf<HealthConnectPeriodInterval>()

        periods.filter { !it.startDate.isAfter(today) }.forEach { period ->
            val clampedEnd = if (period.endDate.isAfter(today)) today else period.endDate
            if (!clampedEnd.isBefore(period.startDate)) {
                rawIntervals.add(period.copy(endDate = clampedEnd))
            }
        }

        val sortedFlows = flowSamples
            .filter { !it.date.isAfter(today) }
            .sortedBy { it.date }
        if (sortedFlows.isNotEmpty()) {
            var clusterStart = sortedFlows.first().date
            var clusterEnd = clusterStart
            var clusterTimestamp = sortedFlows.first().recordedAtMillis

            for (i in 1 until sortedFlows.size) {
                val sample = sortedFlows[i]
                if (!sample.date.isAfter(clusterEnd.plusDays(1))) {
                    clusterEnd = sample.date
                    clusterTimestamp = maxOf(clusterTimestamp, sample.recordedAtMillis)
                } else {
                    rawIntervals.add(HealthConnectPeriodInterval(clusterStart, clusterEnd, clusterTimestamp))
                    clusterStart = sample.date
                    clusterEnd = sample.date
                    clusterTimestamp = sample.recordedAtMillis
                }
            }
            rawIntervals.add(HealthConnectPeriodInterval(clusterStart, clusterEnd, clusterTimestamp))
        }

        if (rawIntervals.isEmpty()) return emptyList()

        val sorted = rawIntervals.sortedBy { it.startDate }
        val merged = mutableListOf<HealthConnectPeriodInterval>()
        var current = sorted.first()
        for (i in 1 until sorted.size) {
            val next = sorted[i]
            if (!next.startDate.isAfter(current.endDate.plusDays(1))) {
                current = HealthConnectPeriodInterval(
                    startDate = current.startDate,
                    endDate = if (next.endDate.isAfter(current.endDate)) next.endDate else current.endDate,
                    recordedAtMillis = maxOf(current.recordedAtMillis, next.recordedAtMillis)
                )
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        return merged
    }
}

fun mapHealthConnectMealName(rawName: String?, mealType: Int): String {
    val cleaned = rawName?.trim().orEmpty()
    if (cleaned.isNotEmpty()) return cleaned.take(60)
    return when (mealType) {
        MealType.MEAL_TYPE_BREAKFAST -> "Breakfast (Synced)"
        MealType.MEAL_TYPE_LUNCH -> "Lunch (Synced)"
        MealType.MEAL_TYPE_DINNER -> "Dinner (Synced)"
        MealType.MEAL_TYPE_SNACK -> "Snack (Synced)"
        else -> "Synced Meal"
    }
}

data class HealthConnectNutritionSample(
    val recordId: String,
    val dataOriginPackage: String,
    val date: LocalDate,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val lastModifiedMillis: Long,
    val mealType: Int,
    val rawName: String?,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int
) {
    val calories: Int
        get() = (proteinGrams.coerceAtLeast(0) * 4) +
            (carbsGrams.coerceAtLeast(0) * 4) +
            (fatGrams.coerceAtLeast(0) * 9)

    val durationMinutes: Long
        get() = ((endTimeMillis - startTimeMillis).coerceAtLeast(0L)) / 60_000L

    val normalizedName: String
        get() = mapHealthConnectMealName(rawName, mealType).lowercase()

    val isFullDaySummary: Boolean
        get() = mealType == MealType.MEAL_TYPE_UNKNOWN &&
            durationMinutes >= FULL_DAY_SUMMARY_MIN_MINUTES &&
            (rawName.isNullOrBlank() || rawName.trim().lowercase() in GENERIC_SUMMARY_NAMES)

    companion object {
        private const val FULL_DAY_SUMMARY_MIN_MINUTES = 18L * 60L
        private val GENERIC_SUMMARY_NAMES = setOf(
            "daily summary",
            "daily total",
            "nutrition",
            "synced meal",
            "meal",
            "food"
        )
    }
}

/**
 * Deduplicates Health Connect NutritionRecords before persisting to Ladybug so
 * multi-app mirroring (e.g., MyFitnessPal + Samsung Health), full-day roll-ups,
 * and re-uploaded meal snapshots do not multiply daily calorie totals.
 */
object HealthConnectNutritionMapper {

    private val AGGREGATOR_PACKAGES = setOf(
        "com.sec.android.app.shealth",
        "com.samsung.android.shealthmonitor",
        "com.google.android.apps.fitness",
        "com.fitbit.FitbitMobile",
        "com.garmin.android.apps.connectmobile",
        "com.huawei.health"
    )

    fun deduplicateToMealEntries(
        samples: List<HealthConnectNutritionSample>
    ): List<MealEntry> {
        val validSamples = samples.filter {
            it.proteinGrams > 0 || it.carbsGrams > 0 || it.fatGrams > 0
        }
        if (validSamples.isEmpty()) return emptyList()

        val result = mutableListOf<MealEntry>()
        val byDate = validSamples.groupBy { it.date }.toSortedMap()

        for ((date, daySamples) in byDate) {
            val cleanedByOrigin = daySamples
                .groupBy { it.dataOriginPackage }
                .mapValues { (_, originSamples) -> cleanSingleOriginDay(originSamples) }
                .filterValues { it.isNotEmpty() }

            if (cleanedByOrigin.isEmpty()) continue

            val winningOriginEntry = selectAuthoritativeOrigin(cleanedByOrigin)
            winningOriginEntry.value.forEach { sample ->
                result.add(
                    MealEntry(
                        date = date,
                        name = mapHealthConnectMealName(sample.rawName, sample.mealType),
                        proteinGrams = sample.proteinGrams.coerceAtLeast(0),
                        carbsGrams = sample.carbsGrams.coerceAtLeast(0),
                        fatGrams = sample.fatGrams.coerceAtLeast(0),
                        createdAtMillis = sample.startTimeMillis,
                        externalId = "hc:${sample.recordId}"
                    )
                )
            }
        }

        return result
    }

    private fun cleanSingleOriginDay(
        originSamples: List<HealthConnectNutritionSample>
    ): List<HealthConnectNutritionSample> {
        // 1. Separate untyped full-day roll-up summaries from individual/typed meal records.
        val (fullDaySummaries, individualMeals) = originSamples.partition { it.isFullDaySummary }

        // If individual meal records exist for this origin & day, drop redundant full-day roll-ups.
        val activePool = if (individualMeals.isNotEmpty()) {
            individualMeals
        } else {
            // Only full-day summaries exist: keep the single latest snapshot.
            val latestSummary = fullDaySummaries.maxWithOrNull(
                compareBy<HealthConnectNutritionSample> { it.lastModifiedMillis }
                    .thenBy { it.calories }
                    .thenBy { it.recordId }
            )
            return listOfNotNull(latestSummary)
        }

        // 2. Collapse exact duplicate / superseded snapshots sharing the same slot
        //    (same startTime, endTime, mealType, and normalized name) to the latest version.
        val dedupedBySlot = activePool
            .groupBy { sample ->
                MealSlotKey(
                    startTimeMillis = sample.startTimeMillis,
                    endTimeMillis = sample.endTimeMillis,
                    mealType = sample.mealType,
                    normalizedName = sample.normalizedName
                )
            }
            .values
            .map { group ->
                group.maxWith(
                    compareBy<HealthConnectNutritionSample> { it.lastModifiedMillis }
                        .thenBy { it.calories }
                        .thenBy { it.recordId }
                )
            }

        // 3. Also guard against an app emitting an untyped summary with shorter duration
        //    that matches an already-present meal's exact timestamp & macros.
        return dedupedBySlot.sortedBy { it.startTimeMillis }
    }

    private fun selectAuthoritativeOrigin(
        cleanedByOrigin: Map<String, List<HealthConnectNutritionSample>>
    ): Map.Entry<String, List<HealthConnectNutritionSample>> {
        if (cleanedByOrigin.size == 1) return cleanedByOrigin.entries.first()

        return cleanedByOrigin.entries.maxWith(
            compareBy<Map.Entry<String, List<HealthConnectNutritionSample>>> { (pkg, _) ->
                // Prefer dedicated nutrition logging apps over multi-category health aggregators.
                if (pkg in AGGREGATOR_PACKAGES) 0 else 1
            }
                .thenBy { (_, meals) -> meals.size }
                .thenBy { (_, meals) -> meals.maxOf { it.lastModifiedMillis } }
                .thenBy { (pkg, _) -> pkg }
        )
    }

    private data class MealSlotKey(
        val startTimeMillis: Long,
        val endTimeMillis: Long,
        val mealType: Int,
        val normalizedName: String
    )
}
