package com.centlore.domain.model

// 表 1：账户余额记录（银行卡、信用卡、微信、支付宝、现金等）
data class AccountRecord(
    val id: String,                                         // 账户唯一 ID
    val name: String,                                       // 账户展示名称
    val onboardingName: String = name,                      // 首次引导页展示名称
    val subtitle: String = "",                              // 备注或副标题（如尾号、卡别）
    val glyphKey: String = "ALIPAY_CARD",                   // 图标键值（对应 GlyphKind）
    val toneKey: String = "PRIMARY_CONTAINER",              // 花盘语义配色键值
    val balanceCents: Long = 0L,                            // 当前账户余额（分；信用卡消费后为负）
    val onboardingBalanceCents: Long = balanceCents,        // 初始录入余额（分）
    val isCreditCard: Boolean = false,                      // 是否为信用卡账户
    val showInOnboarding: Boolean = true,                   // 是否在引导页展示
    val sortOrder: Int = 0,                                 // 列表排序序号（支持长按拖动排序）
    val createdAtEpochMs: Long = System.currentTimeMillis(),// 创建时间戳（毫秒）
)
