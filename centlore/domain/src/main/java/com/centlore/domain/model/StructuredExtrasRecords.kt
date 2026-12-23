package com.centlore.domain.model

// 表 8：结构化快捷记账模板（彻底替代 DataStore 中的 | 拼接字符串）
data class QuickTemplateRecord(
    val id: String,
    val title: String,
    val subtitle: String,
    val categoryName: String,
    val accountName: String,
    val amountCents: Long,
    val glyphKey: String,
    val toneKey: String,
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

// 表 9：结构化自定义事件图标（彻底替代 DataStore 中的 | 拼接字符串）
data class CustomEventIconRecord(
    val id: String,
    val label: String,
    val iconKind: String,
    val iconValue: String,
    val toneKey: String,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)
