package com.centlore.data.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind

// 表 3：预置与用户可扩展分类表（支持一级大类与二级细项/品牌贴纸关联）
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
)
