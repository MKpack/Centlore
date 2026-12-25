package com.centlore.domain.model

// 表 8：结构化快捷记账模板（长按底部 + 一键入账预设）
data class QuickTemplateRecord(
    val id: String,                                         // 模板唯一 ID
    val title: String,                                      // 模板标题（如地铁、早咖）
    val subtitle: String,                                   // 展示副标题（大类 · 账户）
    val categoryName: String,                               // 对应分类或贴纸名称
    val accountName: String,                                // 默认扣款账户名称
    val amountCents: Long,                                  // 预设固定金额（分）
    val glyphKey: String,                                   // 线稿图标键值
    val toneKey: String,                                    // 花盘语义配色键值
    val stickerKind: String = "GLYPH",                      // 贴纸渲染类型
    val stickerValue: String = "",                          // 贴纸键值或路径
    val sortOrder: Int = 0,                                 // 展示排序序号
    val createdAtEpochMs: Long = System.currentTimeMillis(),// 创建时间戳（毫秒）
)

// 表 9：结构化自定义事件图标（供新建/编辑生活事件选用）
data class CustomEventIconRecord(
    val id: String,                                         // 图标唯一 ID
    val label: String,                                      // 图标名称标签
    val iconKind: String,                                   // 图标类型（EMOJI / TEXT / IMAGE）
    val iconValue: String,                                  // Emoji 文本、单字或本地裁切图片路径
    val toneKey: String,                                    // 花盘背景语义色键值
    val sortOrder: Int = 0,                                 // 排序序号
    val createdAtEpochMs: Long = System.currentTimeMillis(),// 创建时间戳（毫秒）
)
