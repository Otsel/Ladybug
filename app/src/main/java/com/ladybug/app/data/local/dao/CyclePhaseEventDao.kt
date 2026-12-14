package com.ladybug.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.ladybug.app.data.local.entity.CyclePhaseEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CyclePhaseEventDao {
    @Query("SELECT * FROM cycle_phase_events ORDER BY epochDay ASC")
    fun observeAllEvents(): Flow<List<CyclePhaseEventEntity>>

    @Query("SELECT * FROM cycle_phase_events ORDER BY epochDay ASC")
    suspend fun getAllEvents(): List<CyclePhaseEventEntity>

    @Upsert
    suspend fun upsertEvent(event: CyclePhaseEventEntity)

    @Query("DELETE FROM cycle_phase_events WHERE epochDay = :epochDay")
    suspend fun deleteEventByDay(epochDay: Long)
}
