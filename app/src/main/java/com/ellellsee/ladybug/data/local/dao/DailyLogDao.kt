package com.ellellsee.ladybug.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.ellellsee.ladybug.data.local.entity.DailyLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyLogDao {
    @Query("SELECT * FROM daily_logs WHERE epochDay = :epochDay LIMIT 1")
    fun observeLogByDay(epochDay: Long): Flow<DailyLogEntity?>

    @Query("SELECT * FROM daily_logs WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getLogByDay(epochDay: Long): DailyLogEntity?

    @Query("SELECT * FROM daily_logs ORDER BY epochDay DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 30): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs WHERE epochDay >= :minEpochDay ORDER BY epochDay ASC")
    fun observeLogsSince(minEpochDay: Long): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs ORDER BY epochDay ASC")
    suspend fun getAllLogs(): List<DailyLogEntity>

    @Query("SELECT COUNT(*) FROM daily_logs")
    fun observeLogCount(): Flow<Int>

    @Query("SELECT * FROM daily_logs WHERE scaleWeightKg IS NOT NULL ORDER BY epochDay DESC LIMIT 1")
    suspend fun getLatestWeightedLog(): DailyLogEntity?

    @Upsert
    suspend fun upsertLog(log: DailyLogEntity)

    @Upsert
    suspend fun upsertLogs(logs: List<DailyLogEntity>)

    @Query("DELETE FROM daily_logs")
    suspend fun deleteAllLogs()
}
