package com.ellellsee.ladybug.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ellellsee.ladybug.domain.model.CycleEventSource
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.CyclePhaseEvent
import java.time.LocalDate

@Entity(tableName = "cycle_phase_events")
data class CyclePhaseEventEntity(
    @PrimaryKey val epochDay: Long,
    val phaseName: String,
    val changedAtMillis: Long,
    val source: String = CycleEventSource.MANUAL.name
)

fun CyclePhaseEventEntity.toDomain(): CyclePhaseEvent = CyclePhaseEvent(
    date = LocalDate.ofEpochDay(epochDay),
    phase = runCatching { CyclePhase.valueOf(phaseName) }.getOrDefault(CyclePhase.FOLLICULAR),
    changedAtMillis = changedAtMillis,
    source = runCatching { CycleEventSource.valueOf(source) }.getOrDefault(CycleEventSource.MANUAL)
)

fun CyclePhaseEvent.toEntity(): CyclePhaseEventEntity = CyclePhaseEventEntity(
    epochDay = date.toEpochDay(),
    phaseName = phase.name,
    changedAtMillis = changedAtMillis,
    source = source.name
)
