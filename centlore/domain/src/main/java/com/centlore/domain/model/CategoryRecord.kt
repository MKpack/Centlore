package com.centlore.domain.model

// 表 3：预置 + 用户可扩展分类表（支持一级大类 parentId == null 与二级细项/品牌贴纸 parentId != null）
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
) {
    val isSubCategory: Boolean get() = !parentId.isNullOrBlank()
}
