package com.centlore.domain.model

// 表 4：主账单大表（通过 accountId、targetAccountId、eventId、categoryId 关联账户/事件/分类表）
data class TransactionRecord(
    val id: String,
    val title: String,
    val kind: DomainTransactionKind,
    val categoryId: String = "cat_dining",
    val categoryName: String,
    val statsGroup: String,
    val glyphKey: String,
    val toneKey: String,
    val accountId: String,
    val accountName: String,
    val targetAccountId: String? = null, // 预留账户间转账目标账户
    val eventId: String,
    val amountCents: Long,
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val timeOrDateLabel: String = "",
    val dateGroupLabel: String = "",
    val isToday: Boolean = false,
    val inCurrentMonth: Boolean = true,
    val note: String = "",
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
)
