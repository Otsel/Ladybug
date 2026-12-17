package com.ellellsee.ladybug.data.healthconnect

import androidx.health.connect.client.records.MealType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HealthConnectNutritionMapperTest {

    private val day = LocalDate.of(2026, 12, 16)
    private val dayStartMs = 1_797_379_200_000L
    private val hourMs = 3_600_000L

    @Test
    fun `deduplicates cross-app mirrored meals favoring dedicated nutrition tracker over aggregator`() {
        val samples = listOf(
            // MyFitnessPal individual meals (1,500 kcal total)
            sample(
                id = "mfp-1",
                origin = "com.myfitnesspal.android",
                start = dayStartMs + 8 * hourMs,
                end = dayStartMs + 8 * hourMs + 60_000L,
                mealType = MealType.MEAL_TYPE_BREAKFAST,
                protein = 30,
                carbs = 50,
                fat = 10 // 410 kcal
            ),
            sample(
                id = "mfp-2",
                origin = "com.myfitnesspal.android",
                start = dayStartMs + 13 * hourMs,
                end = dayStartMs + 13 * hourMs + 60_000L,
                mealType = MealType.MEAL_TYPE_LUNCH,
                protein = 45,
                carbs = 65,
                fat = 20 // 620 kcal
            ),
            sample(
                id = "mfp-3",
                origin = "com.myfitnesspal.android",
                start = dayStartMs + 19 * hourMs,
                end = dayStartMs + 19 * hourMs + 60_000L,
                mealType = MealType.MEAL_TYPE_DINNER,
                protein = 35,
                carbs = 45,
                fat = 17 // 473 kcal
            ),
            // Samsung Health mirrored copy of the same day
            sample(
                id = "shealth-1",
                origin = "com.sec.android.app.shealth",
                start = dayStartMs,
                end = dayStartMs + 23 * hourMs,
                mealType = MealType.MEAL_TYPE_UNKNOWN,
                protein = 110,
                carbs = 160,
                fat = 47
            ),
            // Google Fit mirrored copy of the same day
            sample(
                id = "gfit-1",
                origin = "com.google.android.apps.fitness",
                start = dayStartMs,
                end = dayStartMs + 23 * hourMs,
                mealType = MealType.MEAL_TYPE_UNKNOWN,
                protein = 110,
                carbs = 160,
                fat = 47
            )
        )

        val result = HealthConnectNutritionMapper.deduplicateToMealEntries(samples)
        assertEquals(3, result.size)
        assertEquals(410 + 620 + 473, result.sumOf { it.calories })
    }

    @Test
    fun `drops redundant full-day summary when individual meals exist for same origin`() {
        val samples = listOf(
            sample(
                id = "meal-1",
                origin = "com.myfitnesspal.android",
                start = dayStartMs + 8 * hourMs,
                end = dayStartMs + 8 * hourMs + 60_000L,
                mealType = MealType.MEAL_TYPE_BREAKFAST,
                protein = 25,
                carbs = 40,
                fat = 10 // 350 kcal
            ),
            sample(
                id = "meal-2",
                origin = "com.myfitnesspal.android",
                start = dayStartMs + 12 * hourMs,
                end = dayStartMs + 12 * hourMs + 60_000L,
                mealType = MealType.MEAL_TYPE_LUNCH,
                protein = 40,
                carbs = 55,
                fat = 15 // 515 kcal
            ),
            sample(
                id = "summary-1",
                origin = "com.myfitnesspal.android",
                start = dayStartMs,
                end = dayStartMs + 23 * hourMs + 59 * 60_000L,
                mealType = MealType.MEAL_TYPE_UNKNOWN,
                rawName = null,
                protein = 65,
                carbs = 95,
                fat = 25 // 865 kcal
            )
        )

        val result = HealthConnectNutritionMapper.deduplicateToMealEntries(samples)
        assertEquals(2, result.size)
        assertEquals(865, result.sumOf { it.calories })
    }

    @Test
    fun `collapses repeated re-uploaded snapshots for the same meal slot to latest version`() {
        val samples = listOf(
            sample(
                id = "b-v1",
                origin = "com.myfitnesspal.android",
                start = dayStartMs,
                end = dayStartMs + 23 * hourMs,
                lastModified = dayStartMs + 8 * hourMs,
                mealType = MealType.MEAL_TYPE_BREAKFAST,
                protein = 10,
                carbs = 20,
                fat = 5
            ),
            sample(
                id = "b-v2",
                origin = "com.myfitnesspal.android",
                start = dayStartMs,
                end = dayStartMs + 23 * hourMs,
                lastModified = dayStartMs + 9 * hourMs,
                mealType = MealType.MEAL_TYPE_BREAKFAST,
                protein = 28,
                carbs = 42,
                fat = 12 // 388 kcal
            ),
            // Separate typed meal with same full-day bounds must still be preserved
            sample(
                id = "l-v1",
                origin = "com.myfitnesspal.android",
                start = dayStartMs,
                end = dayStartMs + 23 * hourMs,
                lastModified = dayStartMs + 13 * hourMs,
                mealType = MealType.MEAL_TYPE_LUNCH,
                protein = 40,
                carbs = 50,
                fat = 15 // 495 kcal
            )
        )

        val result = HealthConnectNutritionMapper.deduplicateToMealEntries(samples)
        assertEquals(2, result.size)
        assertEquals(388 + 495, result.sumOf { it.calories })
        assertEquals(setOf("hc:b-v2", "hc:l-v1"), result.map { it.externalId }.toSet())
    }

    @Test
    fun `preserves distinct named foods at same timestamp and repeated snacks at different times`() {
        val samples = listOf(
            sample(
                id = "food-1",
                origin = "com.cronometer.android.gold",
                start = dayStartMs + 8 * hourMs,
                end = dayStartMs + 8 * hourMs,
                mealType = MealType.MEAL_TYPE_BREAKFAST,
                rawName = "Oatmeal",
                protein = 6,
                carbs = 27,
                fat = 3
            ),
            sample(
                id = "food-2",
                origin = "com.cronometer.android.gold",
                start = dayStartMs + 8 * hourMs,
                end = dayStartMs + 8 * hourMs,
                mealType = MealType.MEAL_TYPE_BREAKFAST,
                rawName = "Scrambled Eggs",
                protein = 18,
                carbs = 2,
                fat = 14
            ),
            sample(
                id = "snack-am",
                origin = "com.cronometer.android.gold",
                start = dayStartMs + 10 * hourMs,
                end = dayStartMs + 10 * hourMs,
                mealType = MealType.MEAL_TYPE_SNACK,
                rawName = "Protein Bar",
                protein = 20,
                carbs = 22,
                fat = 7
            ),
            sample(
                id = "snack-pm",
                origin = "com.cronometer.android.gold",
                start = dayStartMs + 15 * hourMs,
                end = dayStartMs + 15 * hourMs,
                mealType = MealType.MEAL_TYPE_SNACK,
                rawName = "Protein Bar",
                protein = 20,
                carbs = 22,
                fat = 7
            )
        )

        val result = HealthConnectNutritionMapper.deduplicateToMealEntries(samples)
        assertEquals(4, result.size)
    }

    @Test
    fun `keeps only latest full-day summary when app emits multiple daily snapshots`() {
        val samples = listOf(
            sample(
                id = "snap-1",
                origin = "com.loseit.android",
                start = dayStartMs,
                end = dayStartMs + 23 * hourMs,
                lastModified = dayStartMs + 9 * hourMs,
                mealType = MealType.MEAL_TYPE_UNKNOWN,
                protein = 25,
                carbs = 40,
                fat = 10
            ),
            sample(
                id = "snap-2",
                origin = "com.loseit.android",
                start = dayStartMs,
                end = dayStartMs + 23 * hourMs,
                lastModified = dayStartMs + 14 * hourMs,
                mealType = MealType.MEAL_TYPE_UNKNOWN,
                protein = 70,
                carbs = 120,
                fat = 35
            ),
            sample(
                id = "snap-3",
                origin = "com.loseit.android",
                start = dayStartMs,
                end = dayStartMs + 23 * hourMs,
                lastModified = dayStartMs + 20 * hourMs,
                mealType = MealType.MEAL_TYPE_UNKNOWN,
                protein = 110,
                carbs = 200,
                fat = 60 // 1,780 kcal
            )
        )

        val result = HealthConnectNutritionMapper.deduplicateToMealEntries(samples)
        assertEquals(1, result.size)
        assertEquals("hc:snap-3", result.first().externalId)
        assertEquals(1780, result.first().calories)
    }

    private fun sample(
        id: String,
        origin: String,
        start: Long,
        end: Long,
        lastModified: Long = end,
        mealType: Int,
        rawName: String? = null,
        protein: Int,
        carbs: Int,
        fat: Int
    ) = HealthConnectNutritionSample(
        recordId = id,
        dataOriginPackage = origin,
        date = day,
        startTimeMillis = start,
        endTimeMillis = end,
        lastModifiedMillis = lastModified,
        mealType = mealType,
        rawName = rawName,
        proteinGrams = protein,
        carbsGrams = carbs,
        fatGrams = fat
    )
}
