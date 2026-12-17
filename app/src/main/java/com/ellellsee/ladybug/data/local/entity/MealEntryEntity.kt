package com.ellellsee.ladybug.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ellellsee.ladybug.domain.model.MealEntry
import java.time.LocalDate

@Entity(
    tableName = "meal_entries",
    indices = [
        Index(value = ["epochDay"]),
        Index(value = ["externalId"])
    ]
)
data class MealEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val epochDay: Long,
    val name: String,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val createdAtMillis: Long,
    val externalId: String? = null
)

fun MealEntryEntity.toDomain(): MealEntry = MealEntry(
    id = id,
    date = LocalDate.ofEpochDay(epochDay),
    name = name,
    proteinGrams = proteinGrams,
    carbsGrams = carbsGrams,
    fatGrams = fatGrams,
    createdAtMillis = createdAtMillis,
    externalId = externalId
)

fun MealEntry.toEntity(): MealEntryEntity = MealEntryEntity(
    id = id,
    epochDay = date.toEpochDay(),
    name = name,
    proteinGrams = proteinGrams,
    carbsGrams = carbsGrams,
    fatGrams = fatGrams,
    createdAtMillis = createdAtMillis,
    externalId = externalId
)
