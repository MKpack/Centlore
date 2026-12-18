package com.centlore.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.centlore.domain.model.TransactionAttachmentRecord

// 表 6：账单关联图片地址表（存 App 私有目录相对路径 attachments/yyyy-MM/<uuid>.jpg，删除主账单时级联清理）
@Entity(
    tableName = "transaction_attachments",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["transactionId", "sortOrder"]),
    ],
)
internal data class TransactionAttachmentEntity(
    @PrimaryKey val id: String,
    val transactionId: String,
    val relativePath: String,
    val caption: String,
    val sortOrder: Int,
    val createdAtEpochMs: Long,
)

internal fun TransactionAttachmentEntity.toDomain() = TransactionAttachmentRecord(
    id = id,
    transactionId = transactionId,
    relativePath = relativePath,
    caption = caption,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
)

internal fun TransactionAttachmentRecord.toEntity() = TransactionAttachmentEntity(
    id = id,
    transactionId = transactionId,
    relativePath = relativePath,
    caption = caption,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
)
