package com.centlore.domain.model

// 账单完整聚合视图（主账单 + 内部点单明细 + 关联图片）
data class TransactionDetailAggregate(
    val transaction: TransactionRecord,
    val items: List<TransactionItemRecord> = emptyList(),
    val attachments: List<TransactionAttachmentRecord> = emptyList(),
)
