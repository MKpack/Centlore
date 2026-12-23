package com.centlore.domain.usecase

import com.centlore.domain.model.CategoryNodeType
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.MerchantProductRecord
import com.centlore.domain.repository.LedgerDataRepository
import kotlinx.coroutines.flow.first
import java.util.UUID

class ManageCategoryAndProductUseCase(
    private val ledgerDataRepository: LedgerDataRepository,
) {
    suspend fun addCategory(
        name: String,
        kind: DomainTransactionKind,
        glyphKey: String,
        toneKey: String,
        parentId: String? = null,
        stickerKind: String = "GLYPH",
        stickerValue: String = "",
        statsGroupOverride: String? = null,
        nodeType: CategoryNodeType = if (parentId.isNullOrBlank()) CategoryNodeType.CATEGORY else CategoryNodeType.GENERIC,
    ): String? {
        val trimmed = name.trim().take(12)
        if (trimmed.isEmpty()) return null
        val allCats = ledgerDataRepository.observeCategories(includeArchived = false).first()
        val normalizedParentId = parentId?.takeIf { it.isNotBlank() }
        val parentCat = normalizedParentId?.let { pid -> allCats.firstOrNull { it.id == pid } }
        val resolvedStatsGroup = statsGroupOverride?.takeIf { it.isNotBlank() }
            ?: parentCat?.statsGroup?.takeIf { it.isNotBlank() }
            ?: trimmed
        val resolvedNodeType = if (normalizedParentId == null) CategoryNodeType.CATEGORY else nodeType
        val newId = "cat_custom_${System.currentTimeMillis()}"
        ledgerDataRepository.upsertCategory(
            CategoryRecord(
                id = newId,
                name = trimmed,
                kind = kind,
                statsGroup = resolvedStatsGroup,
                glyphKey = glyphKey,
                toneKey = toneKey,
                isPreset = false,
                sortOrder = (allCats.maxOfOrNull { it.sortOrder } ?: 100) + 1,
                isArchived = false,
                parentId = normalizedParentId,
                stickerKind = stickerKind,
                stickerValue = stickerValue,
                nodeType = resolvedNodeType,
            ),
        )
        return newId
    }

    suspend fun updateCategory(
        categoryId: String,
        name: String,
        glyphKey: String,
        toneKey: String,
        stickerKind: String = "GLYPH",
        stickerValue: String = "",
        nodeType: CategoryNodeType? = null,
    ) {
        val allCats = ledgerDataRepository.observeCategories(includeArchived = false).first()
        val existing = allCats.firstOrNull { it.id == categoryId } ?: return
        val trimmed = name.trim().take(12)
        if (trimmed.isEmpty()) return
        ledgerDataRepository.upsertCategory(
            existing.copy(
                name = trimmed,
                glyphKey = glyphKey,
                toneKey = toneKey,
                stickerKind = stickerKind,
                stickerValue = stickerValue,
                nodeType = if (existing.parentId.isNullOrBlank()) {
                    CategoryNodeType.CATEGORY
                } else {
                    nodeType ?: existing.nodeType
                },
            ),
        )
    }

    suspend fun archiveCategory(categoryId: String) {
        ledgerDataRepository.setCategoryArchived(categoryId, true)
    }

    suspend fun addMerchantProduct(
        merchantCategoryId: String,
        name: String,
        defaultPriceCents: Long? = null,
        stickerKind: String = "EMOJI_TEXT",
        stickerValue: String = "🍽️",
    ): MerchantProductRecord? {
        val trimmed = name.trim().take(20)
        if (merchantCategoryId.isBlank() || trimmed.isEmpty()) return null
        val record = MerchantProductRecord(
            id = "prod_${UUID.randomUUID()}",
            merchantCategoryId = merchantCategoryId,
            name = trimmed,
            defaultPriceCents = defaultPriceCents?.takeIf { it > 0L },
            stickerKind = stickerKind,
            stickerValue = stickerValue,
            usageCount = 0,
            lastUsedAtEpochMs = System.currentTimeMillis(),
            isPreset = false,
            isArchived = false,
        )
        ledgerDataRepository.upsertMerchantProduct(record)
        return record
    }

    suspend fun deleteMerchantProduct(productId: String) {
        ledgerDataRepository.setMerchantProductArchived(productId, true)
    }
}
