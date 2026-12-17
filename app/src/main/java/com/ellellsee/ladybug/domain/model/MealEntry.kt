package com.ellellsee.ladybug.domain.model

import java.time.LocalDate

data class MealEntry(
    val id: Long = 0L,
    val date: LocalDate,
    val name: String,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val externalId: String? = null
) {
    val calories: Int
        get() = calculateCaloriesFromMacros(
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = fatGrams
        )
}

fun calculateCaloriesFromMacros(
    proteinGrams: Int,
    carbsGrams: Int,
    fatGrams: Int
): Int = (proteinGrams.coerceAtLeast(0) * 4) +
    (carbsGrams.coerceAtLeast(0) * 4) +
    (fatGrams.coerceAtLeast(0) * 9)
