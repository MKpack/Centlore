package com.centlore.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LedgerSnapshot
import com.centlore.app.core.model.QuickTemplateItem
import com.centlore.app.core.model.observeLocalized
import com.centlore.app.core.model.toUiSnapshot
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.usecase.ManageQuickTemplateUseCase
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import com.centlore.domain.usecase.SubmitTransactionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainTabsViewModel @Inject constructor(
    private val observeLedgerDomainSnapshot: ObserveLedgerDomainSnapshotUseCase,
    private val submitTransactionUseCase: SubmitTransactionUseCase,
    private val manageQuickTemplateUseCase: ManageQuickTemplateUseCase,
) : ViewModel() {

    private val initialDomain = observeLedgerDomainSnapshot.currentSnapshotOrDefault()

    val snapshot: StateFlow<LedgerSnapshot> =
        observeLedgerDomainSnapshot.observeLocalized()
            .map { it.toUiSnapshot() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.toUiSnapshot())

    val categories: StateFlow<List<CategoryRecord>> =
        observeLedgerDomainSnapshot()
            .map { it.categories }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.categories)

    fun applyQuickTemplate(tpl: QuickTemplateItem, eventIdOverride: String? = null) {
        val snap = snapshot.value
        val matchedAcc = snap.accounts.firstOrNull { it.profileName == tpl.accountName }
            ?: snap.accounts.firstOrNull()
        val targetEventId = eventIdOverride?.takeIf { it.isNotBlank() }
            ?: snap.resolvedEvents.firstOrNull { it.isDefault }?.id
            ?: snap.resolvedEvents.firstOrNull()?.id
            ?: "ev_default"
        viewModelScope.launch {
            submitTransactionUseCase.submit(
                kind = DomainTransactionKind.EXPENSE,
                amountCents = tpl.amountCents,
                categoryName = tpl.categoryName,
                glyphKey = tpl.glyph.name,
                toneKey = tpl.tone.name,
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
        viewModelScope.launch {
            manageQuickTemplateUseCase.addQuickTemplate(
                title = title,
                amountCents = amountCents,
                categoryName = categoryName,
                glyphKey = glyph.name,
                toneKey = tone.name,
                accountName = accountName,
                stickerKind = stickerKind,
                stickerValue = stickerValue,
            )
        }
    }

    fun deleteQuickTemplate(templateId: String) {
        viewModelScope.launch { manageQuickTemplateUseCase.deleteQuickTemplate(templateId) }
    }
}
