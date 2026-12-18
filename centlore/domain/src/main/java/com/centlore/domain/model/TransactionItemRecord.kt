package com.centlore.domain.model

// 表 5：账单内部点单/商品明细表（一笔账单可关联多条点单子项）
data class TransactionItemRecord(
    val id: String,
    val transactionId: String,
    val name: String,
    val quantity: Int = 1,
    val unitPriceCents: Long,
    val subtotalCents: Long = unitPriceCents * quantity,
    val note: String = "",
    val sortOrder: Int = 0,
)
