package com.ellellsee.ladybug.data.repository

import com.ellellsee.ladybug.data.local.UserPreferencesDataStore
import com.ellellsee.ladybug.data.local.dao.CyclePhaseEventDao
import com.ellellsee.ladybug.data.local.dao.DailyLogDao
import com.ellellsee.ladybug.data.local.dao.MealEntryDao
import com.ellellsee.ladybug.data.local.entity.toDomain
import com.ellellsee.ladybug.data.local.entity.toEntity
import com.ellellsee.ladybug.domain.model.CycleEventSource
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.CyclePhaseEvent
import com.ellellsee.ladybug.domain.model.DailyLog
import com.ellellsee.ladybug.domain.model.LadybugBackup
import com.ellellsee.ladybug.domain.model.LocalDataStats
import com.ellellsee.ladybug.domain.model.MealEntry
import com.ellellsee.ladybug.domain.model.MetricsPreferences
import com.ellellsee.ladybug.domain.model.PhaseEditScope
import com.ellellsee.ladybug.domain.model.ThemeMode
import com.ellellsee.ladybug.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

interface NutritionRepository {
    fun observeOnboardingCompleted(): Flow<Boolean>
    fun observeThemeMode(): Flow<ThemeMode>
    fun observeUserProfile(): Flow<UserProfile>
    fun observeMetricsPreferences(): Flow<MetricsPreferences>
    fun observeDailyLog(date: LocalDate): Flow<DailyLog>
    fun observeMealsForDay(date: LocalDate): Flow<List<MealEntry>>
    fun observeRecentLogs(limit: Int = 30): Flow<List<DailyLog>>
    fun observeLogsSince(startDate: LocalDate): Flow<List<DailyLog>>
    fun observeCyclePhaseEvents(): Flow<List<CyclePhaseEvent>>
    fun observeLocalDataStats(): Flow<LocalDataStats>
    fun observeLastHealthConnectSyncMillis(): Flow<Long?>
    suspend fun saveDailyLog(log: DailyLog)
    suspend fun saveMealEntry(meal: MealEntry)
    suspend fun upsertSyncedMealEntries(
        meals: List<MealEntry>,
        syncedFromDate: LocalDate? = null
    ): Int
    suspend fun deleteMealEntry(meal: MealEntry)
    suspend fun logScaleWeight(date: LocalDate, weightKg: Double)
    suspend fun updateStartWeight(weightKg: Double)
    suspend fun updateProteinGramsPerKg(gramsPerKg: Double)
    suspend fun updateMetricsPreferences(preferences: MetricsPreferences)
    suspend fun setLutealMaintenanceEnabled(enabled: Boolean)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setLastHealthConnectSyncMillis(millis: Long)
    suspend fun setCyclePhase(
        date: LocalDate,
        phase: CyclePhase,
        scope: PhaseEditScope = PhaseEditScope.FROM_THIS_DAY,
        changedAtMillis: Long = System.currentTimeMillis()
    )
    suspend fun upsertSyncedCycleEvents(events: List<CyclePhaseEvent>): Int
    suspend fun clearCyclePhaseChange(date: LocalDate)
    suspend fun updateUserProfile(profile: UserProfile)
    suspend fun completeOnboarding(profile: UserProfile)
    suspend fun exportBackup(): LadybugBackup
    suspend fun importBackup(backup: LadybugBackup)
    suspend fun resetAllUserData()
}

@Singleton
class LocalNutritionRepository @Inject constructor(
    private val dailyLogDao: DailyLogDao,
    private val mealEntryDao: MealEntryDao,
    private val cyclePhaseEventDao: CyclePhaseEventDao,
    private val userPreferences: UserPreferencesDataStore
) : NutritionRepository {

    override fun observeOnboardingCompleted(): Flow<Boolean> =
        userPreferences.isOnboardingCompleted

    override fun observeThemeMode(): Flow<ThemeMode> =
        userPreferences.themeMode

    override fun observeUserProfile(): Flow<UserProfile> = userPreferences.userProfile

    override fun observeMetricsPreferences(): Flow<MetricsPreferences> =
        userPreferences.metricsPreferences

    override fun observeDailyLog(date: LocalDate): Flow<DailyLog> =
        dailyLogDao.observeLogByDay(date.toEpochDay()).map { entity ->
            entity?.toDomain() ?: DailyLog(date = date)
        }

    override fun observeMealsForDay(date: LocalDate): Flow<List<MealEntry>> =
        mealEntryDao.observeMealsByDay(date.toEpochDay()).map { list ->
            list.map { it.toDomain() }
        }

    override fun observeRecentLogs(limit: Int): Flow<List<DailyLog>> =
        dailyLogDao.observeRecentLogs(limit).map { list ->
            list.map { it.toDomain() }
        }

    override fun observeLogsSince(startDate: LocalDate): Flow<List<DailyLog>> =
        dailyLogDao.observeLogsSince(startDate.toEpochDay()).map { list ->
            list.map { it.toDomain() }
        }

    override fun observeCyclePhaseEvents(): Flow<List<CyclePhaseEvent>> =
        cyclePhaseEventDao.observeAllEvents().map { list ->
            list.map { it.toDomain() }
        }

    override fun observeLocalDataStats(): Flow<LocalDataStats> = combine(
        dailyLogDao.observeLogCount(),
        mealEntryDao.observeMealCount(),
        cyclePhaseEventDao.observeEventCount()
    ) { logs, meals, events ->
        LocalDataStats(
            dailyLogCount = logs,
            mealCount = meals,
            cycleEventCount = events
        )
    }

    override fun observeLastHealthConnectSyncMillis(): Flow<Long?> =
        userPreferences.lastHealthConnectSyncMillis

    override suspend fun saveDailyLog(log: DailyLog) {
        dailyLogDao.upsertLog(log.toEntity())
    }

    override suspend fun saveMealEntry(meal: MealEntry) {
        mealEntryDao.upsertMeal(meal.toEntity())
        recalculateDailyTotals(meal.date)
    }

    override suspend fun upsertSyncedMealEntries(
        meals: List<MealEntry>,
        syncedFromDate: LocalDate?
    ): Int {
        val affectedDates = mutableSetOf<LocalDate>()

        val incomingExternalIds = meals.mapNotNull { it.externalId }.toSet()
        val pruneStartDate = syncedFromDate ?: meals.minOfOrNull { it.date }
        if (pruneStartDate != null) {
            val existingSynced = mealEntryDao.getHealthConnectMealsSince(pruneStartDate.toEpochDay())
            val staleMeals = existingSynced.filter { entity ->
                val extId = entity.externalId
                extId != null && extId !in incomingExternalIds
            }
            if (staleMeals.isNotEmpty()) {
                mealEntryDao.deleteMealsByIds(staleMeals.map { it.id })
                staleMeals.forEach { affectedDates.add(LocalDate.ofEpochDay(it.epochDay)) }
            }
        }

        var syncedCount = 0
        for (meal in meals) {
            val externalId = meal.externalId
            val existing = externalId?.let { mealEntryDao.getMealByExternalId(it) }
            val entityToSave = if (existing != null) {
                if (existing.epochDay != meal.date.toEpochDay()) {
                    affectedDates.add(LocalDate.ofEpochDay(existing.epochDay))
                }
                meal.copy(id = existing.id).toEntity()
            } else {
                meal.toEntity()
            }
            mealEntryDao.upsertMeal(entityToSave)
            affectedDates.add(meal.date)
            syncedCount++
        }

        affectedDates.forEach { date -> recalculateDailyTotals(date) }
        return syncedCount
    }

    override suspend fun deleteMealEntry(meal: MealEntry) {
        mealEntryDao.deleteMealById(meal.id)
        recalculateDailyTotals(meal.date)
    }

    override suspend fun logScaleWeight(date: LocalDate, weightKg: Double) {
        val epochDay = date.toEpochDay()
        val existingLog = dailyLogDao.getLogByDay(epochDay)?.toDomain() ?: DailyLog(date = date)
        dailyLogDao.upsertLog(existingLog.copy(scaleWeightKg = weightKg).toEntity())

        val latest = dailyLogDao.getLatestWeightedLog()
        if (latest == null || latest.epochDay <= epochDay) {
            userPreferences.updateCurrentWeight(weightKg)
        }
    }

    override suspend fun updateStartWeight(weightKg: Double) {
        userPreferences.updateStartWeight(weightKg)
    }

    override suspend fun updateProteinGramsPerKg(gramsPerKg: Double) {
        userPreferences.updateProteinGramsPerKg(gramsPerKg)
    }

    override suspend fun updateMetricsPreferences(preferences: MetricsPreferences) {
        userPreferences.updateMetricsPreferences(preferences)
    }

    override suspend fun setLutealMaintenanceEnabled(enabled: Boolean) {
        userPreferences.setLutealMaintenanceEnabled(enabled)
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        userPreferences.setThemeMode(mode)
    }

    override suspend fun setLastHealthConnectSyncMillis(millis: Long) {
        userPreferences.setLastHealthConnectSyncMillis(millis)
    }

    override suspend fun setCyclePhase(
        date: LocalDate,
        phase: CyclePhase,
        scope: PhaseEditScope,
        changedAtMillis: Long
    ) {
        val existingEvents = cyclePhaseEventDao.getAllEvents().map { it.toDomain() }
        val nextDay = date.plusDays(1)
        val hasExplicitNextDayEvent = existingEvents.any { it.date == nextDay }
        val priorPhaseOnNextDay = existingEvents.lastOrNull { !it.date.isAfter(nextDay) }

        cyclePhaseEventDao.upsertEvent(
            CyclePhaseEvent(
                date = date,
                phase = phase,
                changedAtMillis = changedAtMillis,
                source = CycleEventSource.MANUAL
            ).toEntity()
        )

        if (scope == PhaseEditScope.SINGLE_DAY_ONLY &&
            !hasExplicitNextDayEvent &&
            priorPhaseOnNextDay != null &&
            priorPhaseOnNextDay.phase != phase
        ) {
            cyclePhaseEventDao.upsertEvent(
                CyclePhaseEvent(
                    date = nextDay,
                    phase = priorPhaseOnNextDay.phase,
                    changedAtMillis = priorPhaseOnNextDay.changedAtMillis,
                    source = priorPhaseOnNextDay.source
                ).toEntity()
            )
        }

        syncDailyLogPhaseForDate(date, phase)
        syncTodayDailyLogWithTimeline()
    }

    override suspend fun upsertSyncedCycleEvents(events: List<CyclePhaseEvent>): Int {
        if (events.isEmpty()) return 0
        val sortedSynced = events.sortedBy { it.date }
        val earliestSyncedEpoch = sortedSynced.first().date.toEpochDay()

        // Remove stale DEFAULT onboarding seeds and superseded HEALTH_CONNECT events
        // so the newly synced timeline carries cleanly through today.
        cyclePhaseEventDao.deleteNonManualEventsFrom(earliestSyncedEpoch)

        val remainingManualDates = cyclePhaseEventDao.getAllEvents()
            .filter { it.source == CycleEventSource.MANUAL.name }
            .map { LocalDate.ofEpochDay(it.epochDay) }
            .toSet()

        val eventsToUpsert = sortedSynced
            .filterNot { it.date in remainingManualDates }
            .map { it.copy(source = CycleEventSource.HEALTH_CONNECT) }

        if (eventsToUpsert.isNotEmpty()) {
            cyclePhaseEventDao.upsertEvents(eventsToUpsert.map { it.toEntity() })
            eventsToUpsert.forEach { event -> syncDailyLogPhaseForDate(event.date, event.phase) }
        }

        syncTodayDailyLogWithTimeline()
        return eventsToUpsert.size
    }

    override suspend fun clearCyclePhaseChange(date: LocalDate) {
        cyclePhaseEventDao.deleteEventByDay(date.toEpochDay())
        syncTodayDailyLogWithTimeline()
    }

    override suspend fun updateUserProfile(profile: UserProfile) {
        userPreferences.updateProfile(profile)
    }

    override suspend fun completeOnboarding(profile: UserProfile) {
        userPreferences.completeOnboarding(profile)
        val today = LocalDate.now()
        val existing = dailyLogDao.getLogByDay(today.toEpochDay())?.toDomain() ?: DailyLog(date = today)
        if (existing.scaleWeightKg == null) {
            dailyLogDao.upsertLog(existing.copy(scaleWeightKg = profile.weightKg).toEntity())
        }
        if (cyclePhaseEventDao.getAllEvents().isEmpty()) {
            cyclePhaseEventDao.upsertEvent(
                CyclePhaseEvent(
                    date = today,
                    phase = existing.activePhase,
                    changedAtMillis = System.currentTimeMillis(),
                    source = CycleEventSource.DEFAULT
                ).toEntity()
            )
        }
    }

    override suspend fun exportBackup(): LadybugBackup {
        return LadybugBackup(
            schemaVersion = LadybugBackup.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = System.currentTimeMillis(),
            onboardingCompleted = userPreferences.isOnboardingCompleted.first(),
            themeMode = userPreferences.themeMode.first(),
            userProfile = userPreferences.userProfile.first(),
            metricsPreferences = userPreferences.metricsPreferences.first(),
            dailyLogs = dailyLogDao.getAllLogs().map { it.toDomain() },
            mealEntries = mealEntryDao.getAllMeals().map { it.toDomain() },
            cyclePhaseEvents = cyclePhaseEventDao.getAllEvents().map { it.toDomain() }
        )
    }

    override suspend fun importBackup(backup: LadybugBackup) {
        mealEntryDao.deleteAllMeals()
        dailyLogDao.deleteAllLogs()
        cyclePhaseEventDao.deleteAllEvents()

        if (backup.dailyLogs.isNotEmpty()) {
            dailyLogDao.upsertLogs(backup.dailyLogs.map { it.toEntity() })
        }
        if (backup.mealEntries.isNotEmpty()) {
            mealEntryDao.upsertMeals(backup.mealEntries.map { it.toEntity() })
        }
        if (backup.cyclePhaseEvents.isNotEmpty()) {
            cyclePhaseEventDao.upsertEvents(backup.cyclePhaseEvents.map { it.toEntity() })
        }

        userPreferences.restoreFromBackup(
            profile = backup.userProfile,
            metricsPreferences = backup.metricsPreferences,
            onboardingCompleted = backup.onboardingCompleted,
            themeMode = backup.themeMode
        )
    }

    override suspend fun resetAllUserData() {
        mealEntryDao.deleteAllMeals()
        dailyLogDao.deleteAllLogs()
        cyclePhaseEventDao.deleteAllEvents()
        userPreferences.clearAll()
    }

    private suspend fun syncDailyLogPhaseForDate(date: LocalDate, phase: CyclePhase) {
        val existing = dailyLogDao.getLogByDay(date.toEpochDay())?.toDomain()
        if (existing != null) {
            dailyLogDao.upsertLog(existing.copy(activePhase = phase).toEntity())
        }
    }

    private suspend fun syncTodayDailyLogWithTimeline() {
        val today = LocalDate.now()
        val events = cyclePhaseEventDao.getAllEvents().map { it.toDomain() }
        val effectiveTodayPhase = events.lastOrNull { !it.date.isAfter(today) }?.phase ?: return
        val existingToday = dailyLogDao.getLogByDay(today.toEpochDay())?.toDomain()
            ?: DailyLog(date = today)
        if (existingToday.activePhase != effectiveTodayPhase) {
            dailyLogDao.upsertLog(existingToday.copy(activePhase = effectiveTodayPhase).toEntity())
        }
    }

    private suspend fun recalculateDailyTotals(date: LocalDate) {
        val epochDay = date.toEpochDay()
        val meals = mealEntryDao.getMealsByDay(epochDay).map { it.toDomain() }
        val existingLog = dailyLogDao.getLogByDay(epochDay)?.toDomain() ?: DailyLog(date = date)
        val updatedLog = existingLog.copy(
            caloriesConsumed = meals.sumOf { it.calories },
            proteinGrams = meals.sumOf { it.proteinGrams },
            carbsGrams = meals.sumOf { it.carbsGrams },
            fatGrams = meals.sumOf { it.fatGrams }
        )
        dailyLogDao.upsertLog(updatedLog.toEntity())
    }
}
