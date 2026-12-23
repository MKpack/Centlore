package com.centlore.app.feature.profile

import androidx.lifecycle.ViewModel
import com.centlore.app.core.data.CentloreLedgerStore
import com.centlore.app.core.data.LedgerSnapshot
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.domain.model.CategoryRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val store: CentloreLedgerStore,
) : ViewModel() {
    val snapshot: StateFlow<LedgerSnapshot> = store.snapshot
    val categories: StateFlow<List<CategoryRecord>> = store.categories
    val currencyCode: StateFlow<String> = store.currencyCode
    val hideAssetsByDefault: StateFlow<Boolean> = store.hideAssetsByDefault

    fun setHideAssetsByDefault(hidden: Boolean) {
        store.setHideAssetsByDefault(hidden)
    }

    fun addAccount(
        name: String,
        initialRawBalance: String,
        subtitle: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        isCreditCard: Boolean,
    ) {
        store.addAccount(
            name = name,
            initialRawBalance = initialRawBalance,
            subtitle = subtitle,
            glyph = glyph,
            tone = tone,
            isCreditCard = isCreditCard,
        )
    }

    fun updateAccount(
        accountId: String,
        name: String,
        initialRawBalance: String,
        subtitle: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        isCreditCard: Boolean,
    ) {
        store.updateAccount(
            accountId = accountId,
            name = name,
            initialRawBalance = initialRawBalance,
            subtitle = subtitle,
            glyph = glyph,
            tone = tone,
            isCreditCard = isCreditCard,
        )
    }

    fun deleteAccount(accountId: String) {
        store.deleteAccount(accountId)
    }

    fun reorderAccounts(orderedIds: List<String>) {
        store.reorderAccounts(orderedIds)
    }

    fun addQuickTemplate(
        title: String,
        amountCents: Long,
        categoryName: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        accountName: String,
        stickerKind: String = "GLYPH",
        stickerValue: String = "",
    ) {
        store.addQuickTemplate(
            title = title,
            amountCents = amountCents,
            categoryName = categoryName,
            glyph = glyph,
            tone = tone,
            accountName = accountName,
            stickerKind = stickerKind,
            stickerValue = stickerValue,
        )
    }

    fun deleteQuickTemplate(templateId: String) {
        store.deleteQuickTemplate(templateId)
    }
}
