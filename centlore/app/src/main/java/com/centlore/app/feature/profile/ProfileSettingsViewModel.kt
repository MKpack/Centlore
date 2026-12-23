package com.centlore.app.feature.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.model.CustomEventIconItem
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LedgerSnapshot
import com.centlore.app.core.model.toUiCustomEventIcons
import com.centlore.app.core.model.toUiSnapshot
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.repository.MediaRepository
import com.centlore.domain.repository.UserPreferencesRepository
import com.centlore.domain.usecase.ManageEventUseCase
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
class ProfileSettingsViewModel @Inject constructor(
    observeLedgerDomainSnapshot: ObserveLedgerDomainSnapshotUseCase,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val manageQuickTemplateUseCase: ManageQuickTemplateUseCase,
    private val manageEventUseCase: ManageEventUseCase,
    private val mediaRepository: MediaRepository,
) : ViewModel() {

    private val initialDomain = observeLedgerDomainSnapshot.currentSnapshotOrDefault()

    val hideAssetsByDefault: StateFlow<Boolean> =
        observeLedgerDomainSnapshot()
            .map { it.userProfile.hideAssetsByDefault }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.userProfile.hideAssetsByDefault)

    val hideMonthlyExpenseByDefault: StateFlow<Boolean> =
        observeLedgerDomainSnapshot()
            .map { it.userProfile.hideMonthlyExpenseByDefault }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.userProfile.hideMonthlyExpenseByDefault)

    val snapshot: StateFlow<LedgerSnapshot> =
        observeLedgerDomainSnapshot()
            .map { it.toUiSnapshot() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.toUiSnapshot())

    val categories: StateFlow<List<CategoryRecord>> =
        observeLedgerDomainSnapshot()
            .map { it.categories }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.categories)

    val customEventIcons: StateFlow<List<CustomEventIconItem>> =
        observeLedgerDomainSnapshot()
            .map { it.customEventIcons.toUiCustomEventIcons() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                initialDomain.customEventIcons.toUiCustomEventIcons(),
            )

    fun setHideAssetsByDefault(hidden: Boolean) {
        viewModelScope.launch { userPreferencesRepository.setHideAssetsByDefault(hidden) }
    }

    fun setHideMonthlyExpenseByDefault(hidden: Boolean) {
        viewModelScope.launch { userPreferencesRepository.setHideMonthlyExpenseByDefault(hidden) }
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

    suspend fun persistStickerImage(uri: Uri): String? =
        mediaRepository.persistStickerImage(uri.toString())

    fun addCustomEventIcon(
        label: String,
        iconKind: String,
        iconValue: String,
        tone: FlowerSemanticTone,
    ) {
        viewModelScope.launch {
            manageEventUseCase.addCustomEventIcon(
                label = label,
                iconKind = iconKind,
                iconValue = iconValue,
                toneKey = tone.name,
            )
        }
    }

    fun deleteCustomEventIcon(iconId: String) {
        viewModelScope.launch { manageEventUseCase.deleteCustomEventIcon(iconId) }
    }
}
