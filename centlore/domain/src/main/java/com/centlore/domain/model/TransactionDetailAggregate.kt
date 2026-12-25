package com.centlore.domain.model

// 账单完整聚合视图（主账单 + 内部点单/购物明细 + 关联影像附件）
data class TransactionDetailAggregate(
    val transaction: TransactionRecord,                             // 主账单记录
    val items: List<TransactionItemRecord> = emptyList(),           // 账单内购物拆账或门店点单明细
    val attachments: List<TransactionAttachmentRecord> = emptyList(),// 账单关联照片/视频附件
)
