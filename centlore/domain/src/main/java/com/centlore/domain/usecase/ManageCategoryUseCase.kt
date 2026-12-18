package com.centlore.domain.usecase

import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.repository.LedgerDataRepository

// 管理表 3（预置与用户自定义分类）的业务用例
class ManageCategoryUseCase(
    private val ledgerRepository: LedgerDataRepository,
) {
    suspend fun addCustomCategory(
        name: String,
        kind: DomainTransactionKind = DomainTransactionKind.EXPENSE,
        statsGroup: String = "日常购物",
        glyphKey: String = "MORE_DOTS",
        toneKey: String = "PRIMARY_CONTAINER",
        sortOrder: Int = 100,
    ): Result<CategoryRecord> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("分类名称不能为空"))
        }
        val record = CategoryRecord(
            id = "cat_custom_${System.currentTimeMillis()}",
            name = trimmed.take(10),
            kind = kind,
            statsGroup = statsGroup,
            glyphKey = glyphKey,
            toneKey = toneKey,
            isPreset = false,
            sortOrder = sortOrder,
            isArchived = false,
        )
        ledgerRepository.upsertCategory(record)
        return Result.success(record)
    }

    suspend fun archiveCategory(categoryId: String) {
        ledgerRepository.setCategoryArchived(categoryId, archived = true)
    }
}
