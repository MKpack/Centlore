package com.centlore.domain.model

// 表 2：生活事件表（含默认常驻日常事件与用户新建的专属事件）
data class LifeEventRecord(
    val id: String,                                         // 事件唯一 ID
    val name: String,                                       // 事件名称
    val isDefault: Boolean = false,                         // 是否为默认常驻日常事件
    val dateLocationSubtitle: String = "",                  // 日期区间或地点副标题
    val glyphKey: String = "SPARKLE_STAR",                  // 默认线稿图标键值
    val toneKey: String = "PRIMARY_CONTAINER",              // 花盘语义配色键值
    val budgetCents: Long = 200_000L,                       // 事件预算（分）
    val durationDays: Int = 30,                             // 持续天数
    val createdAtEpochMs: Long = System.currentTimeMillis(),// 创建时间戳（毫秒）
    val startDateIso: String? = null,                       // 起止区间开始日期（ISO yyyy-MM-dd，长期事件为 null）
    val endDateIso: String? = null,                         // 起止区间结束日期（ISO yyyy-MM-dd，长期事件为 null）
    val iconKind: String = "GLYPH",                         // 图标渲染类型（GLYPH / EMOJI / TEXT / IMAGE）
    val iconValue: String = "",                             // 自定义图标值或本地图片路径
)
