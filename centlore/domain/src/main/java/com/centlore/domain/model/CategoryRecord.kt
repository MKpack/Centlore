package com.centlore.domain.model

// 表 3 分类节点语义类型：
// - CATEGORY：一级大类（餐饮、饮品、零食、购物、交通等）
// - GENERIC：二级通称品类（粉面、盖饭、火锅、咖啡等，选完一步记账）
// - MERCHANT：二级门店/连锁品牌（肯德基、麦当劳、瑞幸、海底捞等，支持展开记录具体吃了/买了什么商品）
enum class CategoryNodeType {
    CATEGORY,
    GENERIC,
    MERCHANT,
}

// 表 3：预置 + 用户可扩展分类表（支持一级大类、二级通称与二级门店/连锁品牌）
data class CategoryRecord(
    val id: String,
    val name: String,
    val kind: DomainTransactionKind = DomainTransactionKind.EXPENSE,
    val statsGroup: String,
    val glyphKey: String,
    val toneKey: String,
    val isPreset: Boolean = true,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val parentId: String? = null,
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
    val nodeType: CategoryNodeType = if (parentId.isNullOrBlank()) CategoryNodeType.CATEGORY else CategoryNodeType.GENERIC,
) {
    val isSubCategory: Boolean get() = !parentId.isNullOrBlank()
    val isMerchant: Boolean get() = isSubCategory && nodeType == CategoryNodeType.MERCHANT
    val isGenericSub: Boolean get() = isSubCategory && nodeType != CategoryNodeType.MERCHANT
}
