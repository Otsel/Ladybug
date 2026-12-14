package com.ladybug.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.ladybug.app.data.local.entity.MealEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MealEntryDao {
    @Query("SELECT * FROM meal_entries WHERE epochDay = :epochDay ORDER BY createdAtMillis DESC, id DESC")
    fun observeMealsByDay(epochDay: Long): Flow<List<MealEntryEntity>>

    @Query("SELECT * FROM meal_entries WHERE epochDay = :epochDay ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getMealsByDay(epochDay: Long): List<MealEntryEntity>

    @Upsert
    suspend fun upsertMeal(meal: MealEntryEntity)

    @Query("DELETE FROM meal_entries WHERE id = :id")
    suspend fun deleteMealById(id: Long)
}
