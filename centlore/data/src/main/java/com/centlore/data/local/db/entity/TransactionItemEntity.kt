package com.centlore.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.centlore.domain.model.TransactionItemRecord

// 表 5：账单内部点单/商品明细表（删除主账单时级联自动清理；可关联表 7 门店商品）
@Entity(
    tableName = "transaction_items",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MerchantProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["transactionId", "sortOrder"]),
        Index(value = ["productId"]),
    ],
)
internal data class TransactionItemEntity(
    @PrimaryKey val id: String,
    val transactionId: String,
    val name: String,
    val quantity: Int,
    val unitPriceCents: Long,
    val subtotalCents: Long,
    val note: String,
    val sortOrder: Int,
    val categoryId: String = "",
    val categoryName: String = "",
    val statsGroup: String = "",
    val glyphKey: String = "SHOPPING_BAG",
    val toneKey: String = "SHOPPING_AMBER",
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
    val productId: String? = null,
)

internal fun TransactionItemEntity.toDomain() = TransactionItemRecord(
    id = id,
    transactionId = transactionId,
    name = name,
    quantity = quantity,
    unitPriceCents = unitPriceCents,
    subtotalCents = subtotalCents,
    note = note,
    sortOrder = sortOrder,
    categoryId = categoryId,
    categoryName = categoryName,
    statsGroup = statsGroup,
    glyphKey = glyphKey,
    toneKey = toneKey,
    stickerKind = stickerKind,
    stickerValue = stickerValue,
    productId = productId,
)

internal fun TransactionItemRecord.toEntity() = TransactionItemEntity(
    id = id,
    transactionId = transactionId,
    name = name,
    quantity = quantity,
    unitPriceCents = unitPriceCents,
    subtotalCents = subtotalCents,
    note = note,
    sortOrder = sortOrder,
    categoryId = categoryId,
    categoryName = categoryName,
    statsGroup = statsGroup,
    glyphKey = glyphKey,
    toneKey = toneKey,
    stickerKind = stickerKind,
    stickerValue = stickerValue,
    productId = productId?.takeIf { it.isNotBlank() },
)
