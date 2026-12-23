package com.centlore.data.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.centlore.domain.model.CustomEventIconRecord
import com.centlore.domain.model.QuickTemplateRecord

// 表 8：快捷记账模板表（结构化入库，替代 DataStore | 字符串拼接）
@Entity(
    tableName = "quick_templates",
    indices = [Index(value = ["sortOrder", "createdAtEpochMs"])],
)
internal data class QuickTemplateEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val categoryName: String,
    val accountName: String,
    val amountCents: Long,
    val glyphKey: String,
    val toneKey: String,
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

internal fun QuickTemplateEntity.toDomain() = QuickTemplateRecord(
    id = id,
    title = title,
    subtitle = subtitle,
    categoryName = categoryName,
    accountName = accountName,
    amountCents = amountCents,
    glyphKey = glyphKey,
    toneKey = toneKey,
    stickerKind = stickerKind,
    stickerValue = stickerValue,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
)

internal fun QuickTemplateRecord.toEntity() = QuickTemplateEntity(
    id = id,
    title = title,
    subtitle = subtitle,
    categoryName = categoryName,
    accountName = accountName,
    amountCents = amountCents,
    glyphKey = glyphKey,
    toneKey = toneKey,
    stickerKind = stickerKind,
    stickerValue = stickerValue,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
)

// 表 9：用户自定义事件图标表（结构化入库，替代 DataStore | 字符串拼接）
@Entity(
    tableName = "custom_event_icons",
    indices = [Index(value = ["sortOrder", "createdAtEpochMs"])],
)
internal data class CustomEventIconEntity(
    @PrimaryKey val id: String,
    val label: String,
    val iconKind: String,
    val iconValue: String,
    val toneKey: String,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

internal fun CustomEventIconEntity.toDomain() = CustomEventIconRecord(
    id = id,
    label = label,
    iconKind = iconKind,
    iconValue = iconValue,
    toneKey = toneKey,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
)

internal fun CustomEventIconRecord.toEntity() = CustomEventIconEntity(
    id = id,
    label = label,
    iconKind = iconKind,
    iconValue = iconValue,
    toneKey = toneKey,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
)
