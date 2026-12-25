package com.centlore.domain.model

// 表 5：账单内部点单/商品明细表（统一承载「购物拆账清单」与「门店具体点单/吃了什么」）
data class TransactionItemRecord(
    val id: String,                                 // 明细行唯一 ID
    val transactionId: String,                      // 所属主账单 ID
    val name: String,                               // 商品或菜品名称
    val quantity: Int = 1,                          // 购买或点单数量
    val unitPriceCents: Long,                       // 单价（分）
    val subtotalCents: Long = unitPriceCents * quantity, // 明细小计金额（分）
    val note: String = "",                          // 单项补充备注
    val sortOrder: Int = 0,                         // 展示排序序号
    val categoryId: String = "",                    // 拆账归属分类 ID
    val categoryName: String = "",                  // 拆账归属分类名
    val statsGroup: String = "",                    // 拆账统计归类分组
    val glyphKey: String = "SHOPPING_BAG",          // 线稿图标键值
    val toneKey: String = "SHOPPING_AMBER",         // 花盘语义配色键值
    val stickerKind: String = "GLYPH",              // 贴纸渲染类型
    val stickerValue: String = "",                  // 贴纸值或路径
    val productId: String? = null,                  // 关联的门店商品库 ID（可选）
)
