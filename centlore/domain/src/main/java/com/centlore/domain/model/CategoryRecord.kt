package com.centlore.domain.model

// 表 3：预置 + 用户可扩展分类表（通勤、吃饭等预置项，支持用户持续新增）
data class CategoryRecord(
    val id: String,
    val name: String,
    val kind: DomainTransactionKind = DomainTransactionKind.EXPENSE,
    val statsGroup: String,
    val glyphKey: String,
    val toneKey: String,
    val isPreset: Boolean = true,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)
