package com.centlore.domain.model

// 表 3 分类节点语义类型：
// - CATEGORY：一级大类（餐饮、饮品、零食、购物、交通等）
// - GENERIC：二级通称品类（粉面、盖饭、火锅、咖啡等，选完一步记账）
// - MERCHANT：二级门店/连锁品牌（肯德基、麦当劳、瑞幸、海底捞等，支持展开记录具体吃了/买了什么商品）
enum class CategoryNodeType {
    CATEGORY,   // 一级大类
    GENERIC,    // 二级品类通称
    MERCHANT,   // 二级门店/连锁品牌
}

// 表 3：预置 + 用户可扩展分类表（支持一级大类、二级通称与二级门店/连锁品牌）
data class CategoryRecord(
    val id: String,                                         // 分类唯一 ID
    val name: String,                                       // 分类或贴纸展示名称
    val kind: DomainTransactionKind = DomainTransactionKind.EXPENSE, // 归属收支类型（支出/收入）
    val statsGroup: String,                                 // 统计归类分组名（细记粗统外层汇总键）
    val glyphKey: String,                                   // 默认线稿图标键值
    val toneKey: String,                                    // 花盘语义配色键值
    val isPreset: Boolean = true,                           // 是否为系统预置分类
    val sortOrder: Int = 0,                                 // 排序序号
    val isArchived: Boolean = false,                        // 是否已归档隐藏
    val createdAtEpochMs: Long = System.currentTimeMillis(),// 创建时间戳（毫秒）
    val parentId: String? = null,                           // 所属一级大类 ID（一级分类为 null）
    val stickerKind: String = "GLYPH",                      // 贴纸渲染类型（GLYPH / BRAND_STICKER / EMOJI / TEXT / IMAGE）
    val stickerValue: String = "",                          // 贴纸值（品牌键值、Emoji、单字或图片路径）
    val nodeType: CategoryNodeType = if (parentId.isNullOrBlank()) CategoryNodeType.CATEGORY else CategoryNodeType.GENERIC, // 节点语义类型
) {
    val isSubCategory: Boolean get() = !parentId.isNullOrBlank()                                // 是否为二级细项
    val isMerchant: Boolean get() = isSubCategory && nodeType == CategoryNodeType.MERCHANT      // 是否为连锁门店/品牌节点
    val isGenericSub: Boolean get() = isSubCategory && nodeType != CategoryNodeType.MERCHANT    // 是否为二级品类通称
}
