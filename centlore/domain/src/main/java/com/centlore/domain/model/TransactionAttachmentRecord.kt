package com.centlore.domain.model

// 表 6：账单关联图片/视频地址表（存 App 私有目录相对路径，如 attachments/2026-12/<uuid>.jpg）
data class TransactionAttachmentRecord(
    val id: String,                                         // 附件唯一 ID
    val transactionId: String,                              // 所属主账单 ID
    val relativePath: String,                               // 相对 filesDir 的私有存储路径
    val caption: String = "",                               // 附件类型标记或说明（如 VIDEO）
    val sortOrder: Int = 0,                                 // 附件展示顺序
    val createdAtEpochMs: Long = System.currentTimeMillis(),// 拍摄或添加时间戳（毫秒）
)
