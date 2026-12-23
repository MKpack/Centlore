package com.centlore.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.data.CentloreLedgerStore
import com.centlore.app.core.data.LedgerSnapshot
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.QuickTemplateItem
import com.centlore.app.core.model.TransactionKind
import com.centlore.domain.model.CategoryRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainTabsViewModel @Inject constructor(
    private val store: CentloreLedgerStore,
) : ViewModel() {
    val snapshot: StateFlow<LedgerSnapshot> = store.snapshot
    val categories: StateFlow<List<CategoryRecord>> = store.categories

    fun applyQuickTemplate(tpl: QuickTemplateItem, eventIdOverride: String? = null) {
        val snap = store.snapshot.value
        val matchedAcc = snap.accounts.firstOrNull { it.profileName == tpl.accountName }
            ?: snap.accounts.firstOrNull()
        val targetEventId = eventIdOverride?.takeIf { it.isNotBlank() }
            ?: snap.resolvedEvents.firstOrNull { it.isDefault }?.id
            ?: snap.resolvedEvents.firstOrNull()?.id
            ?: "ev_default"
        viewModelScope.launch {
            store.recordTransactionSuspend(
                kind = TransactionKind.EXPENSE,
                amountCents = tpl.amountCents,
                categoryName = tpl.categoryName,
                glyph = tpl.glyph,
                tone = tpl.tone,
                accountName = matchedAcc?.profileName ?: tpl.accountName.ifBlank { "未指定账户" },
                eventId = targetEventId,
                note = tpl.title,
                accountId = matchedAcc?.id,
                stickerKind = tpl.stickerKind,
                stickerValue = tpl.stickerValue,
            )
        }
    }

    fun addQuickTemplate(
        title: String,
        amountCents: Long,
        categoryName: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        accountName: String,
        stickerKind: String,
        stickerValue: String,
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
