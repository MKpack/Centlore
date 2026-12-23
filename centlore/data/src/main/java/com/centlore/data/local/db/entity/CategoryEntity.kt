package com.centlore.data.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.centlore.domain.model.CategoryNodeType
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind

// 表 3：预置与用户可扩展分类表（支持一级大类 CATEGORY、二级通称 GENERIC、二级门店/连锁品牌 MERCHANT）
@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["kind", "isArchived", "sortOrder"]),
        Index(value = ["parentId"]),
    ],
)
internal data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String,
    val statsGroup: String,
    val glyphKey: String,
    val toneKey: String,
    val isPreset: Boolean,
    val sortOrder: Int,
    val isArchived: Boolean,
    val createdAtEpochMs: Long,
    val parentId: String? = null,
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
    val nodeType: String = if (parentId.isNullOrBlank()) CategoryNodeType.CATEGORY.name else CategoryNodeType.GENERIC.name,
)

internal fun CategoryEntity.toDomain() = CategoryRecord(
    id = id,
    name = name,
    kind = runCatching { DomainTransactionKind.valueOf(kind) }.getOrDefault(DomainTransactionKind.EXPENSE),
    statsGroup = statsGroup,
    glyphKey = glyphKey,
    toneKey = toneKey,
    isPreset = isPreset,
    sortOrder = sortOrder,
    isArchived = isArchived,
    createdAtEpochMs = createdAtEpochMs,
    parentId = parentId,
    stickerKind = stickerKind,
    stickerValue = stickerValue,
    nodeType = runCatching { CategoryNodeType.valueOf(nodeType) }.getOrElse {
        if (parentId.isNullOrBlank()) CategoryNodeType.CATEGORY else CategoryNodeType.GENERIC
    },
)

internal fun CategoryRecord.toEntity() = CategoryEntity(
    id = id,
    name = name,
    kind = kind.name,
    statsGroup = statsGroup,
    glyphKey = glyphKey,
    toneKey = toneKey,
    isPreset = isPreset,
    sortOrder = sortOrder,
    isArchived = isArchived,
    createdAtEpochMs = createdAtEpochMs,
    parentId = parentId,
    stickerKind = stickerKind,
    stickerValue = stickerValue,
    nodeType = nodeType.name,
)
