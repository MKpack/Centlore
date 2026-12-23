package com.centlore.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LedgerSnapshot
import com.centlore.app.core.model.toUiSnapshot
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.repository.UserPreferencesRepository
import com.centlore.domain.usecase.ManageAccountUseCase
import com.centlore.domain.usecase.ManageQuickTemplateUseCase
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    observeLedgerDomainSnapshot: ObserveLedgerDomainSnapshotUseCase,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val manageAccountUseCase: ManageAccountUseCase,
    private val manageQuickTemplateUseCase: ManageQuickTemplateUseCase,
) : ViewModel() {

    private val initialDomain = observeLedgerDomainSnapshot.currentSnapshotOrDefault()

    val snapshot: StateFlow<LedgerSnapshot> =
        observeLedgerDomainSnapshot()
            .map { it.toUiSnapshot() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.toUiSnapshot())

    val categories: StateFlow<List<CategoryRecord>> =
        observeLedgerDomainSnapshot()
            .map { it.categories }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.categories)

    val currencyCode: StateFlow<String> =
        observeLedgerDomainSnapshot()
            .map { it.userProfile.currencyCode }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.userProfile.currencyCode)

    val hideAssetsByDefault: StateFlow<Boolean> =
        observeLedgerDomainSnapshot()
            .map { it.userProfile.hideAssetsByDefault }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.userProfile.hideAssetsByDefault)

    fun setHideAssetsByDefault(hidden: Boolean) {
        viewModelScope.launch { userPreferencesRepository.setHideAssetsByDefault(hidden) }
    }

    fun addAccount(
        name: String,
        initialRawBalance: String,
        subtitle: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        isCreditCard: Boolean,
    ) {
        viewModelScope.launch {
            manageAccountUseCase.addAccount(
                name = name,
                initialRawBalance = initialRawBalance,
                subtitle = subtitle,
                glyphKey = glyph.name,
                toneKey = tone.name,
                isCreditCard = isCreditCard,
            )
        }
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
        viewModelScope.launch {
            manageAccountUseCase.updateAccount(
                accountId = accountId,
                name = name,
                initialRawBalance = initialRawBalance,
                subtitle = subtitle,
                glyphKey = glyph.name,
                toneKey = tone.name,
                isCreditCard = isCreditCard,
            )
        }
    }

    fun deleteAccount(accountId: String) {
        viewModelScope.launch { manageAccountUseCase.deleteAccount(accountId) }
    }

    fun reorderAccounts(orderedIds: List<String>) {
        viewModelScope.launch { manageAccountUseCase.reorderAccounts(orderedIds) }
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
