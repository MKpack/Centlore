package com.centlore.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.centlore.domain.model.LifeEventRecord

@Entity(tableName = "life_events")
internal data class LifeEventEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isDefault: Boolean,
    val dateLocationSubtitle: String,
    val glyphKey: String,
    val toneKey: String,
    val budgetCents: Long,
    val durationDays: Int,
    val createdAtEpochMs: Long,
    val startDateIso: String? = null,
    val endDateIso: String? = null,
    val iconKind: String = "GLYPH",
    val iconValue: String = "",
)

internal fun LifeEventEntity.toDomain() = LifeEventRecord(
    id = id,
    name = name,
    isDefault = isDefault,
    dateLocationSubtitle = dateLocationSubtitle,
    glyphKey = glyphKey,
    toneKey = toneKey,
    budgetCents = budgetCents,
    durationDays = durationDays,
    createdAtEpochMs = createdAtEpochMs,
    startDateIso = startDateIso,
    endDateIso = endDateIso,
    iconKind = iconKind,
    iconValue = iconValue,
)

internal fun LifeEventRecord.toEntity() = LifeEventEntity(
    id = id,
    name = name,
    isDefault = isDefault,
    dateLocationSubtitle = dateLocationSubtitle,
    glyphKey = glyphKey,
    toneKey = toneKey,
    budgetCents = budgetCents,
    durationDays = durationDays,
    createdAtEpochMs = createdAtEpochMs,
    startDateIso = startDateIso,
    endDateIso = endDateIso,
    iconKind = iconKind,
    iconValue = iconValue,
)
