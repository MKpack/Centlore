package com.centlore.app.feature.profile

import androidx.lifecycle.ViewModel
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.data.LedgerSnapshot
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.domain.model.CategoryRecord
import kotlinx.coroutines.flow.StateFlow

class ProfileViewModel : ViewModel() {
    val snapshot: StateFlow<LedgerSnapshot> = LedgerRepository.snapshot
    val categories: StateFlow<List<CategoryRecord>> = LedgerRepository.categories
    val currencyCode: StateFlow<String> = LedgerRepository.currencyCode
    val hideAssetsByDefault: StateFlow<Boolean> = LedgerRepository.hideAssetsByDefault

    fun setHideAssetsByDefault(hidden: Boolean) {
        LedgerRepository.setHideAssetsByDefault(hidden)
    }

    fun deleteAccount(accountId: String) {
        LedgerRepository.deleteAccount(accountId)
    }

    fun reorderAccounts(orderedIds: List<String>) {
        LedgerRepository.reorderAccounts(orderedIds)
    }

    fun addQuickTemplate(
        title: String,
        amountCents: Long,
        categoryName: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        accountName: String,
    ) {
        LedgerRepository.addQuickTemplate(
            title = title,
            amountCents = amountCents,
            categoryName = categoryName,
            glyph = glyph,
            tone = tone,
            accountName = accountName,
        )
    }

    fun deleteQuickTemplate(templateId: String) {
        LedgerRepository.deleteQuickTemplate(templateId)
    }
}
