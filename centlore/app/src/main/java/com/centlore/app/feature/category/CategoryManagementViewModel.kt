package com.centlore.app.feature.category

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.TransactionKind
import com.centlore.domain.model.CategoryNodeType
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.MerchantProductRecord
import com.centlore.domain.repository.LedgerDataRepository
import com.centlore.domain.repository.MediaRepository
import com.centlore.domain.usecase.ManageCategoryAndProductUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CategoryManagementViewModel @Inject constructor(
    ledgerDataRepository: LedgerDataRepository,
    private val manageCategoryAndProductUseCase: ManageCategoryAndProductUseCase,
    private val mediaRepository: MediaRepository,
) : ViewModel() {

    private val initialCats =
        (ledgerDataRepository.observeCategories(includeArchived = false) as? StateFlow<List<CategoryRecord>>)?.value
            ?: emptyList()
    private val initialProducts =
        (ledgerDataRepository.observeAllMerchantProducts(includeArchived = false) as? StateFlow<List<MerchantProductRecord>>)?.value
            ?: emptyList()

    val categories: StateFlow<List<CategoryRecord>> =
        ledgerDataRepository.observeCategories(includeArchived = false)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialCats)

    val merchantProducts: StateFlow<List<MerchantProductRecord>> =
        ledgerDataRepository.observeAllMerchantProducts(includeArchived = false)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialProducts)

    fun addCustomCategory(
        name: String,
        kind: TransactionKind,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        parentId: String? = null,
        stickerKind: String = "GLYPH",
        stickerValue: String = "",
        statsGroupOverride: String? = null,
        nodeType: CategoryNodeType = if (parentId.isNullOrBlank()) CategoryNodeType.CATEGORY else CategoryNodeType.GENERIC,
    ) {
        val domainKind = if (kind == TransactionKind.INCOME) DomainTransactionKind.INCOME else DomainTransactionKind.EXPENSE
        viewModelScope.launch {
            manageCategoryAndProductUseCase.addCategory(
                name = name,
                kind = domainKind,
                glyphKey = glyph.name,
                toneKey = tone.name,
                parentId = parentId,
                stickerKind = stickerKind,
                stickerValue = stickerValue,
                statsGroupOverride = statsGroupOverride,
                nodeType = nodeType,
            )
        }
    }

    fun updateCategory(
        categoryId: String,
        name: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        stickerKind: String,
        stickerValue: String,
        nodeType: CategoryNodeType? = null,
    ) {
        viewModelScope.launch {
            manageCategoryAndProductUseCase.updateCategory(
                categoryId = categoryId,
                name = name,
                glyphKey = glyph.name,
                toneKey = tone.name,
                stickerKind = stickerKind,
                stickerValue = stickerValue,
                nodeType = nodeType,
            )
        }
    }

    fun archiveCategory(categoryId: String) {
        viewModelScope.launch { manageCategoryAndProductUseCase.archiveCategory(categoryId) }
    }

    fun addMerchantProduct(
        merchantCategoryId: String,
        name: String,
        defaultPriceCents: Long? = null,
        stickerKind: String = "EMOJI_TEXT",
        stickerValue: String = "🍽️",
    ) {
        viewModelScope.launch {
            manageCategoryAndProductUseCase.addMerchantProduct(
                merchantCategoryId = merchantCategoryId,
                name = name,
                defaultPriceCents = defaultPriceCents,
                stickerKind = stickerKind,
                stickerValue = stickerValue,
            )
        }
    }

    fun deleteMerchantProduct(productId: String) {
        viewModelScope.launch { manageCategoryAndProductUseCase.deleteMerchantProduct(productId) }
    }

    suspend fun persistStickerImage(uri: Uri): String? =
        mediaRepository.persistStickerImage(uri.toString())
}
