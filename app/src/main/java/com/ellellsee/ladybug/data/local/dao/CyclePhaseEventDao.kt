package com.ellellsee.ladybug.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.ellellsee.ladybug.data.local.entity.CyclePhaseEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CyclePhaseEventDao {
    @Query("SELECT * FROM cycle_phase_events ORDER BY epochDay ASC")
    fun observeAllEvents(): Flow<List<CyclePhaseEventEntity>>

    @Query("SELECT * FROM cycle_phase_events ORDER BY epochDay ASC")
    suspend fun getAllEvents(): List<CyclePhaseEventEntity>

    @Query("SELECT COUNT(*) FROM cycle_phase_events")
    fun observeEventCount(): Flow<Int>

    @Upsert
    suspend fun upsertEvent(event: CyclePhaseEventEntity)

    @Upsert
    suspend fun upsertEvents(events: List<CyclePhaseEventEntity>)

    @Query("DELETE FROM cycle_phase_events WHERE epochDay = :epochDay")
    suspend fun deleteEventByDay(epochDay: Long)

    @Query("DELETE FROM cycle_phase_events WHERE source != 'MANUAL' AND epochDay >= :minEpochDay")
    suspend fun deleteNonManualEventsFrom(minEpochDay: Long)

    @Query("DELETE FROM cycle_phase_events")
    suspend fun deleteAllEvents()
}
