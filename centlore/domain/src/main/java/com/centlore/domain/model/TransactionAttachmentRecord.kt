package com.centlore.domain.model

// 表 6：账单关联图片地址表（存 App 私有目录相对路径，如 attachments/2026-12/<uuid>.jpg）
data class TransactionAttachmentRecord(
    val id: String,
    val transactionId: String,
    val relativePath: String,
    val caption: String = "",
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)
