package com.centlore.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.centlore.domain.model.MerchantProductRecord

// 表 7：门店商品 / 个人常点菜单库（外键关联表 3 门店节点）
@Entity(
    tableName = "merchant_products",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["merchantCategoryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["merchantCategoryId", "isArchived", "usageCount", "lastUsedAtEpochMs"]),
    ],
)
internal data class MerchantProductEntity(
    @PrimaryKey val id: String,
    val merchantCategoryId: String,
    val name: String,
    val defaultPriceCents: Long? = null,
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
    val usageCount: Int = 0,
    val lastUsedAtEpochMs: Long = 0L,
    val isPreset: Boolean = false,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

internal fun MerchantProductEntity.toDomain() = MerchantProductRecord(
    id = id,
    merchantCategoryId = merchantCategoryId,
    name = name,
    defaultPriceCents = defaultPriceCents,
    stickerKind = stickerKind,
    stickerValue = stickerValue,
    usageCount = usageCount,
    lastUsedAtEpochMs = lastUsedAtEpochMs,
    isPreset = isPreset,
    isArchived = isArchived,
    createdAtEpochMs = createdAtEpochMs,
)

internal fun MerchantProductRecord.toEntity() = MerchantProductEntity(
    id = id,
    merchantCategoryId = merchantCategoryId,
    name = name,
    defaultPriceCents = defaultPriceCents,
    stickerKind = stickerKind,
    stickerValue = stickerValue,
    usageCount = usageCount,
    lastUsedAtEpochMs = lastUsedAtEpochMs,
    isPreset = isPreset,
    isArchived = isArchived,
    createdAtEpochMs = createdAtEpochMs,
)
