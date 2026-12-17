package com.ellellsee.ladybug.data.healthconnect

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BasalBodyTemperatureRecord
import androidx.health.connect.client.records.MenstruationFlowRecord
import androidx.health.connect.client.records.MenstruationPeriodRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.OvulationTestRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.ellellsee.ladybug.data.repository.NutritionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlin.reflect.KClass

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthConnectStatus(
    val availability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val grantedPermissions: Set<String> = emptySet()
) {
    val hasWeightPermission: Boolean
        get() = HealthConnectManager.PERMISSION_READ_WEIGHT in grantedPermissions

    val hasNutritionPermission: Boolean
        get() = HealthConnectManager.PERMISSION_READ_NUTRITION in grantedPermissions

    val hasCyclePermission: Boolean
        get() = HealthConnectManager.PERMISSION_READ_MENSTRUATION in grantedPermissions ||
            HealthConnectManager.PERMISSION_READ_OVULATION_TEST in grantedPermissions ||
            HealthConnectManager.PERMISSION_READ_BASAL_BODY_TEMPERATURE in grantedPermissions

    val hasAnyPermission: Boolean
        get() = hasWeightPermission || hasNutritionPermission || hasCyclePermission

    val hasAllPermissions: Boolean
        get() = grantedPermissions.containsAll(HealthConnectManager.REQUIRED_PERMISSIONS)
}

data class HealthConnectSyncSummary(
    val weightDaysSynced: Int = 0,
    val mealsSynced: Int = 0,
    val cycleEventsSynced: Int = 0
) {
    val totalItems: Int
        get() = weightDaysSynced + mealsSynced + cycleEventsSynced
}

@Singleton
class HealthConnectManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: NutritionRepository
) {
    private val syncMutex = Mutex()

    suspend fun getStatus(): HealthConnectStatus {
        val sdkStatus = runCatching {
            HealthConnectClient.getSdkStatus(context)
        }.getOrDefault(HealthConnectClient.SDK_UNAVAILABLE)

        return when (sdkStatus) {
            HealthConnectClient.SDK_AVAILABLE -> {
                val client = HealthConnectClient.getOrCreate(context)
                val granted = runCatching {
                    client.permissionController.getGrantedPermissions()
                }.getOrDefault(emptySet())
                HealthConnectStatus(
                    availability = HealthConnectAvailability.AVAILABLE,
                    grantedPermissions = granted
                )
            }
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
                HealthConnectStatus(availability = HealthConnectAvailability.UPDATE_REQUIRED)
            }
            else -> {
                HealthConnectStatus(availability = HealthConnectAvailability.UNAVAILABLE)
            }
        }
    }

    /**
     * Quietly syncs Health Connect data when the app opens or resumes,
     * throttled by [minIntervalMillis] so frequent tab/activity resumes stay lightweight.
     */
    suspend fun syncIfConnected(minIntervalMillis: Long = DEFAULT_AUTO_SYNC_INTERVAL_MS): Result<HealthConnectSyncSummary>? {
        val lastSync = repository.observeLastHealthConnectSyncMillis().first()
        val nowMillis = System.currentTimeMillis()
        if (lastSync != null && (nowMillis - lastSync) < minIntervalMillis) {
            return null
        }

        val status = getStatus()
        if (status.availability != HealthConnectAvailability.AVAILABLE || !status.hasAnyPermission) {
            return null
        }

        return syncLast30Days()
    }

    suspend fun syncLast30Days(): Result<HealthConnectSyncSummary> {
        if (!syncMutex.tryLock()) {
            return Result.success(HealthConnectSyncSummary())
        }
        return try {
            performSync()
        } finally {
            syncMutex.unlock()
        }
    }

    private suspend fun performSync(): Result<HealthConnectSyncSummary> = runCatching {
        val status = getStatus()
        require(status.availability == HealthConnectAvailability.AVAILABLE) {
            "Health Connect is not available on this device."
        }
        require(status.hasAnyPermission) {
            "Grant at least one Health Connect permission before syncing."
        }

        val client = HealthConnectClient.getOrCreate(context)
        val now = Instant.now()
        val thirtyDaysAgo = now.minus(30, ChronoUnit.DAYS)
        // Small forward buffer avoids missing a weigh-in logged right now due to minor clock skew
        val timeRange = TimeRangeFilter.between(thirtyDaysAgo, now.plus(1, ChronoUnit.HOURS))
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)

        var weightDaysSynced = 0
        var mealsSynced = 0
        var cycleEventsSynced = 0

        // 1. Sync scale weights (latest measurement per day, updating Today's weigh-in & Metrics trend)
        if (status.hasWeightPermission) {
            val weightRecords = readAllRecords(client, WeightRecord::class, timeRange)
            val latestByDate = weightRecords
                .groupBy { record -> record.time.atZone(zoneId).toLocalDate() }
                .mapValues { (_, dayRecords) -> dayRecords.maxBy { it.time } }
                .toSortedMap()

            for ((date, record) in latestByDate) {
                val weightKg = record.weight.inKilograms
                if (weightKg in 20.0..350.0) {
                    repository.logScaleWeight(date = date, weightKg = weightKg)
                    weightDaysSynced++
                }
            }
        }

        // 2. Sync meals & macros (e.g., MyFitnessPal, Cronometer, Lose It!)
        if (status.hasNutritionPermission) {
            val nutritionRecords = readAllRecords(client, NutritionRecord::class, timeRange)
            val samples = nutritionRecords.mapNotNull { record ->
                val protein = record.protein?.inGrams?.roundToInt()?.coerceAtLeast(0) ?: 0
                val carbs = record.totalCarbohydrate?.inGrams?.roundToInt()?.coerceAtLeast(0) ?: 0
                val fat = record.totalFat?.inGrams?.roundToInt()?.coerceAtLeast(0) ?: 0
                if (protein == 0 && carbs == 0 && fat == 0) {
                    return@mapNotNull null
                }
                val date = record.startZoneOffset
                    ?.let { offset -> record.startTime.atOffset(offset).toLocalDate() }
                    ?: record.startTime.atZone(zoneId).toLocalDate()
                HealthConnectNutritionSample(
                    recordId = record.metadata.id,
                    dataOriginPackage = record.metadata.dataOrigin.packageName,
                    date = date,
                    startTimeMillis = record.startTime.toEpochMilli(),
                    endTimeMillis = record.endTime.toEpochMilli(),
                    lastModifiedMillis = record.metadata.lastModifiedTime.toEpochMilli(),
                    mealType = record.mealType,
                    rawName = record.name,
                    proteinGrams = protein,
                    carbsGrams = carbs,
                    fatGrams = fat
                )
            }
            val mappedMeals = HealthConnectNutritionMapper.deduplicateToMealEntries(samples)
            val syncWindowStartDate = thirtyDaysAgo.atZone(zoneId).toLocalDate()
            mealsSynced = repository.upsertSyncedMealEntries(
                meals = mappedMeals,
                syncedFromDate = syncWindowStartDate
            )
        }

        // 3. Sync cycle data (periods, daily flow, ovulation tests, and BBT from apps like Natural Cycles)
        if (status.hasCyclePermission) {
            val periods = if (PERMISSION_READ_MENSTRUATION in status.grantedPermissions) {
                readAllRecords(client, MenstruationPeriodRecord::class, timeRange).map { record ->
                    HealthConnectPeriodInterval(
                        startDate = record.startTime.atZone(zoneId).toLocalDate(),
                        endDate = record.endTime.atZone(zoneId).toLocalDate(),
                        recordedAtMillis = record.startTime.toEpochMilli()
                    )
                }
            } else {
                emptyList()
            }

            val flowSamples = if (PERMISSION_READ_MENSTRUATION in status.grantedPermissions) {
                readAllRecords(client, MenstruationFlowRecord::class, timeRange)
                    .filter { it.flow != MenstruationFlowRecord.FLOW_UNKNOWN }
                    .map { record ->
                        HealthConnectFlowSample(
                            date = record.time.atZone(zoneId).toLocalDate(),
                            recordedAtMillis = record.time.toEpochMilli()
                        )
                    }
            } else {
                emptyList()
            }

            val ovulationSamples = if (PERMISSION_READ_OVULATION_TEST in status.grantedPermissions) {
                readAllRecords(client, OvulationTestRecord::class, timeRange).map { record ->
                    val isPositive = record.result == OvulationTestRecord.RESULT_POSITIVE ||
                        record.result == OvulationTestRecord.RESULT_HIGH
                    HealthConnectOvulationSample(
                        date = record.time.atZone(zoneId).toLocalDate(),
                        isPositive = isPositive,
                        recordedAtMillis = record.time.toEpochMilli()
                    )
                }
            } else {
                emptyList()
            }

            val bbtSamples = if (PERMISSION_READ_BASAL_BODY_TEMPERATURE in status.grantedPermissions) {
                readAllRecords(client, BasalBodyTemperatureRecord::class, timeRange).map { record ->
                    HealthConnectBbtSample(
                        date = record.time.atZone(zoneId).toLocalDate(),
                        celsius = record.temperature.inCelsius,
                        recordedAtMillis = record.time.toEpochMilli()
                    )
                }
            } else {
                emptyList()
            }

            val cycleEvents = HealthConnectCycleMapper.mapToCyclePhaseEvents(
                periods = periods,
                flowSamples = flowSamples,
                ovulationSamples = ovulationSamples,
                bbtSamples = bbtSamples,
                today = today
            )
            cycleEventsSynced = repository.upsertSyncedCycleEvents(cycleEvents)
        }

        repository.setLastHealthConnectSyncMillis(System.currentTimeMillis())

        HealthConnectSyncSummary(
            weightDaysSynced = weightDaysSynced,
            mealsSynced = mealsSynced,
            cycleEventsSynced = cycleEventsSynced
        )
    }

    private suspend fun <T : Record> readAllRecords(
        client: HealthConnectClient,
        recordType: KClass<T>,
        timeRangeFilter: TimeRangeFilter
    ): List<T> {
        val all = mutableListOf<T>()
        var pageToken: String? = null
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = recordType,
                    timeRangeFilter = timeRangeFilter,
                    pageToken = pageToken
                )
            )
            all.addAll(response.records)
            pageToken = response.pageToken
        } while (pageToken != null)
        return all
    }

    companion object {
        private const val DEFAULT_AUTO_SYNC_INTERVAL_MS = 60_000L

        val PERMISSION_READ_WEIGHT = HealthPermission.getReadPermission(WeightRecord::class)
        val PERMISSION_READ_NUTRITION = HealthPermission.getReadPermission(NutritionRecord::class)
        val PERMISSION_READ_MENSTRUATION = HealthPermission.getReadPermission(MenstruationPeriodRecord::class)
        val PERMISSION_READ_OVULATION_TEST = HealthPermission.getReadPermission(OvulationTestRecord::class)
        val PERMISSION_READ_BASAL_BODY_TEMPERATURE =
            HealthPermission.getReadPermission(BasalBodyTemperatureRecord::class)

        val REQUIRED_PERMISSIONS: Set<String> = setOf(
            PERMISSION_READ_WEIGHT,
            PERMISSION_READ_NUTRITION,
            PERMISSION_READ_MENSTRUATION,
            PERMISSION_READ_OVULATION_TEST,
            PERMISSION_READ_BASAL_BODY_TEMPERATURE
        )
    }
}
