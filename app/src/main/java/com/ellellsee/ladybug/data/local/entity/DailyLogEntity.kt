package com.ellellsee.ladybug.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.DailyLog
import java.time.LocalDate

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey val epochDay: Long,
    val caloriesConsumed: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val scaleWeightKg: Double?,
    val energyLevel: Int?,
    val activePhaseName: String,
    val isManualRecoveryDay: Boolean,
    val notes: String
)

fun DailyLogEntity.toDomain(): DailyLog = DailyLog(
    date = LocalDate.ofEpochDay(epochDay),
    caloriesConsumed = caloriesConsumed,
    proteinGrams = proteinGrams,
    carbsGrams = carbsGrams,
    fatGrams = fatGrams,
    scaleWeightKg = scaleWeightKg,
    energyLevel = energyLevel,
    activePhase = runCatching { CyclePhase.valueOf(activePhaseName) }.getOrDefault(CyclePhase.FOLLICULAR),
    isManualRecoveryDay = isManualRecoveryDay,
    notes = notes
)

fun DailyLog.toEntity(): DailyLogEntity = DailyLogEntity(
    epochDay = date.toEpochDay(),
    caloriesConsumed = caloriesConsumed,
    proteinGrams = proteinGrams,
    carbsGrams = carbsGrams,
    fatGrams = fatGrams,
    scaleWeightKg = scaleWeightKg,
    energyLevel = energyLevel,
    activePhaseName = activePhase.name,
    isManualRecoveryDay = isManualRecoveryDay,
    notes = notes
)
