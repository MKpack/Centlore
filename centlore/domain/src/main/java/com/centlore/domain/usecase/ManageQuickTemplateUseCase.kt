package com.centlore.domain.usecase

import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.QuickTemplateRecord
import com.centlore.domain.repository.LedgerDataRepository
import kotlinx.coroutines.flow.first

class ManageQuickTemplateUseCase(
    private val ledgerDataRepository: LedgerDataRepository,
) {
    suspend fun addQuickTemplate(
        title: String,
        amountCents: Long,
        categoryName: String,
        glyphKey: String,
        toneKey: String,
        accountName: String,
        stickerKind: String = "GLYPH",
        stickerValue: String = "",
    ) {
        val cleanTitle = title.trim().take(12)
        if (cleanTitle.isEmpty() || amountCents <= 0L) return
        val allCategories = ledgerDataRepository.observeCategories(includeArchived = false).first()
        val existingCount = ledgerDataRepository.observeQuickTemplates().first().size
        val displayCatLabel = resolveParentCategoryLabel(
            allCategories = allCategories,
            categoryName = categoryName,
            stickerKind = stickerKind,
            stickerValue = stickerValue,
        )
        ledgerDataRepository.upsertQuickTemplate(
            QuickTemplateRecord(
                id = "tpl_${System.currentTimeMillis()}",
                title = cleanTitle,
                subtitle = if (accountName.isNotBlank()) "$displayCatLabel · $accountName" else displayCatLabel,
                categoryName = categoryName,
                accountName = accountName,
                amountCents = amountCents,
                glyphKey = glyphKey,
                toneKey = toneKey,
                stickerKind = stickerKind,
                stickerValue = stickerValue,
                sortOrder = existingCount,
            ),
        )
    }

    suspend fun deleteQuickTemplate(templateId: String) {
        ledgerDataRepository.deleteQuickTemplate(templateId)
    }

    private fun resolveParentCategoryLabel(
        allCategories: List<CategoryRecord>,
        categoryName: String,
        stickerKind: String,
        stickerValue: String,
    ): String {
        val matched = if (stickerKind != "GLYPH" && stickerValue.isNotBlank()) {
            allCategories.firstOrNull { !it.isArchived && it.stickerValue == stickerValue }
        } else {
            null
        } ?: allCategories.firstOrNull { !it.isArchived && it.name == categoryName }
        val parent = matched?.parentId
            ?.takeIf { it.isNotBlank() }
            ?.let { pid -> allCategories.firstOrNull { it.id == pid } }
        return parent?.name ?: matched?.name ?: categoryName
    }
}
