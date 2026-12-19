package com.centlore.domain.model

// 表 5：账单内部点单/商品明细表（一笔购物账单可拆分为多条带二级分类的真实消费子项）
data class TransactionItemRecord(
    val id: String,
    val transactionId: String,
    val name: String,
    val quantity: Int = 1,
    val unitPriceCents: Long,
    val subtotalCents: Long = unitPriceCents * quantity,
    val note: String = "",
    val sortOrder: Int = 0,
    val categoryId: String = "",
    val categoryName: String = "",
    val statsGroup: String = "",
    val glyphKey: String = "SHOPPING_BAG",
    val toneKey: String = "SHOPPING_AMBER",
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
)
