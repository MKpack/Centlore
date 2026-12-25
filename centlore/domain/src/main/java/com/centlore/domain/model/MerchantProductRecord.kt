package com.centlore.domain.model

// 表 7：门店商品 / 个人常点菜单库（外键关联表 3 中 nodeType = MERCHANT 的门店节点）
data class MerchantProductRecord(
    val id: String,                                         // 商品唯一 ID
    val merchantCategoryId: String,                         // 归属门店/连锁品牌分类 ID
    val name: String,                                       // 商品/菜品名称
    val defaultPriceCents: Long? = null,                    // 参考单价（分，可选）
    val stickerKind: String = "GLYPH",                      // 图标渲染类型
    val stickerValue: String = "",                          // 图标值或贴纸路径
    val usageCount: Int = 0,                                // 累计点单频次（用于常点排序与榜单）
    val lastUsedAtEpochMs: Long = 0L,                       // 最近一次点单时间戳（毫秒）
    val isPreset: Boolean = false,                          // 是否为系统预置招牌菜品
    val isArchived: Boolean = false,                        // 是否已归档隐藏
    val createdAtEpochMs: Long = System.currentTimeMillis(),// 创建时间戳（毫秒）
)
