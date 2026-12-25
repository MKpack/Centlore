package com.centlore.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.TransactionRecord

// 表 4：主账单大表（外键关联 表 1 账户、表 2 事件、表 3 分类）
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = LifeEventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["eventId"]),
        Index(value = ["categoryId"]),
        Index(value = ["timestampEpochMs"]),
    ],
)
internal data class TransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val kind: String,
    val categoryId: String?,
    val categoryName: String,
    val statsGroup: String,
    val glyphKey: String,
    val toneKey: String,
    val accountId: String?,
    val accountName: String,
    val targetAccountId: String?,
    val eventId: String?,
    val amountCents: Long,
    val timestampEpochMs: Long,
    val timeOrDateLabel: String,
    val dateGroupLabel: String,
    val isToday: Boolean,
    val inCurrentMonth: Boolean,
    val note: String,
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
)

internal fun TransactionEntity.toDomain(): TransactionRecord {
    val resolvedKind = if (
        kind == DomainTransactionKind.TRANSFER.name ||
        categoryName == "转账" ||
        statsGroup == "账户转账" ||
        !targetAccountId.isNullOrBlank()
    ) {
        DomainTransactionKind.TRANSFER
    } else {
        runCatching { DomainTransactionKind.valueOf(kind) }.getOrDefault(DomainTransactionKind.EXPENSE)
    }
    return TransactionRecord(
        id = id,
        title = title,
        kind = resolvedKind,
        categoryId = categoryId ?: if (resolvedKind == DomainTransactionKind.TRANSFER) "" else "cat_other",
        categoryName = categoryName,
        statsGroup = statsGroup,
        glyphKey = glyphKey,
        toneKey = toneKey,
        accountId = accountId.orEmpty(),
        accountName = accountName,
        targetAccountId = targetAccountId,
        eventId = eventId ?: "ev_default",
        amountCents = amountCents,
        timestampEpochMs = timestampEpochMs,
        timeOrDateLabel = timeOrDateLabel,
        dateGroupLabel = dateGroupLabel,
        isToday = isToday,
        inCurrentMonth = inCurrentMonth,
        note = note,
        stickerKind = stickerKind,
        stickerValue = stickerValue,
    )
}

internal fun TransactionRecord.toEntity() = TransactionEntity(
    id = id,
    title = title,
    kind = kind.name,
    categoryId = categoryId.takeIf { it.isNotBlank() },
    categoryName = categoryName,
    statsGroup = statsGroup,
    glyphKey = glyphKey,
    toneKey = toneKey,
    accountId = accountId.takeIf { it.isNotBlank() },
    accountName = accountName,
    targetAccountId = targetAccountId?.takeIf { it.isNotBlank() },
    eventId = eventId.takeIf { it.isNotBlank() },
    amountCents = amountCents,
    timestampEpochMs = timestampEpochMs,
    timeOrDateLabel = timeOrDateLabel,
    dateGroupLabel = dateGroupLabel,
    isToday = isToday,
    inCurrentMonth = inCurrentMonth,
    note = note,
    stickerKind = stickerKind,
    stickerValue = stickerValue,
)
