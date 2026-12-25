package com.centlore.domain.model

// 表 4：主账单大表（通过 accountId、targetAccountId、eventId、categoryId 关联账户/事件/分类表）
data class TransactionRecord(
    val id: String,                                         // 账单唯一 ID
    val title: String,                                      // 账单主标题
    val kind: DomainTransactionKind,                        // 交易类型（支出 / 收入 / 转账）
    val categoryId: String = "cat_dining",                  // 关联分类或二级细项 ID（转账为空）
    val categoryName: String,                               // 分类或二级贴纸展示名
    val statsGroup: String,                                 // 统计外层汇总分组名
    val glyphKey: String,                                   // 线稿图标键值
    val toneKey: String,                                    // 花盘语义配色键值
    val accountId: String,                                  // 扣款/入账主账户 ID（转账时为转出账户）
    val accountName: String,                                // 账户展示名称快照
    val targetAccountId: String? = null,                    // 转账目标转入账户 ID（非转账为 null）
    val eventId: String,                                    // 归属生活事件 ID
    val amountCents: Long,                                  // 交易金额（分，恒为正整数）
    val timestampEpochMs: Long = System.currentTimeMillis(),// 实际写入时间戳（毫秒）
    val timeOrDateLabel: String = "",                       // 写入时生成的兜底时间文案
    val dateGroupLabel: String = "",                        // 写入时生成的兜底日期分组文案
    val isToday: Boolean = false,                           // 写入时标记（展示层按 timestampEpochMs 动态计算）
    val inCurrentMonth: Boolean = true,                     // 写入时标记（展示层按 timestampEpochMs 动态计算）
    val note: String = "",                                  // 用户补充备注
    val stickerKind: String = "GLYPH",                      // 贴纸渲染类型
    val stickerValue: String = "",                          // 贴纸值或路径
)
