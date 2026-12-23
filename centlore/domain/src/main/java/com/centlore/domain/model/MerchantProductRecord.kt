package com.centlore.domain.model

// 表 7：门店商品 / 个人常点菜单库（外键关联表 3 中 nodeType = MERCHANT 的门店节点）
data class MerchantProductRecord(
    val id: String,
    val merchantCategoryId: String,
    val name: String,
    val defaultPriceCents: Long? = null,
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
    val usageCount: Int = 0,
    val lastUsedAtEpochMs: Long = 0L,
    val isPreset: Boolean = false,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)
