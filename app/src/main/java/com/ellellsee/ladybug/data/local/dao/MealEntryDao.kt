package com.ellellsee.ladybug.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.ellellsee.ladybug.data.local.entity.MealEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MealEntryDao {
    @Query("SELECT * FROM meal_entries WHERE epochDay = :epochDay ORDER BY createdAtMillis DESC, id DESC")
    fun observeMealsByDay(epochDay: Long): Flow<List<MealEntryEntity>>

    @Query("SELECT * FROM meal_entries WHERE epochDay = :epochDay ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getMealsByDay(epochDay: Long): List<MealEntryEntity>

    @Query("SELECT * FROM meal_entries ORDER BY epochDay ASC, createdAtMillis ASC")
    suspend fun getAllMeals(): List<MealEntryEntity>

    @Query("SELECT * FROM meal_entries WHERE externalId = :externalId LIMIT 1")
    suspend fun getMealByExternalId(externalId: String): MealEntryEntity?

    @Query("SELECT * FROM meal_entries WHERE externalId LIKE 'hc:%' AND epochDay >= :minEpochDay")
    suspend fun getHealthConnectMealsSince(minEpochDay: Long): List<MealEntryEntity>

    @Query("SELECT COUNT(*) FROM meal_entries")
    fun observeMealCount(): Flow<Int>

    @Upsert
    suspend fun upsertMeal(meal: MealEntryEntity)

    @Upsert
    suspend fun upsertMeals(meals: List<MealEntryEntity>)

    @Query("DELETE FROM meal_entries WHERE id = :id")
    suspend fun deleteMealById(id: Long)

    @Query("DELETE FROM meal_entries WHERE id IN (:ids)")
    suspend fun deleteMealsByIds(ids: List<Long>)

    @Query("DELETE FROM meal_entries")
    suspend fun deleteAllMeals()
}
