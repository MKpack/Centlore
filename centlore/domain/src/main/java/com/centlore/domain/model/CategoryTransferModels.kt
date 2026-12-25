package com.centlore.domain.model

// 分类配置导入策略
enum class CategoryImportMode {
    MERGE,      // 合并导入：保留现有分类，按 ID 或同级同名增量新增与更新
    REPLACE,    // 覆盖导入：归档不在导入文件中的旧分类，再同步写入导入配置
}

// 分类配置（JSON）导出结果摘要
data class CategoryExportResult(
    val level1Count: Int,           // 导出的一级大类数量
    val subCategoryCount: Int,      // 导出的二级细项/门店贴纸数量
    val merchantProductCount: Int,  // 导出的门店商品菜单项数量
    val fileSizeBytes: Long,        // 导出的 JSON 文件体积（字节）
)

// 分类配置（JSON）导入结果摘要
data class CategoryImportResult(
    val addedCategoryCount: Int,    // 本次新增的分类数量
    val updatedCategoryCount: Int,  // 本次更新的分类数量
    val addedProductCount: Int,     // 本次新增的门店商品数量
    val updatedProductCount: Int,   // 本次更新的门店商品数量
)
