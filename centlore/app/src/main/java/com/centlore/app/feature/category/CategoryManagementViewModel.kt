package com.centlore.app.feature.category

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.data.CentloreLedgerStore
import com.centlore.app.core.data.CentloreLocalMediaStore
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.TransactionKind
import com.centlore.domain.model.CategoryNodeType
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.MerchantProductRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CategoryManagementViewModel @Inject constructor(
    private val store: CentloreLedgerStore,
    private val mediaStore: CentloreLocalMediaStore,
) : ViewModel() {
    val categories: StateFlow<List<CategoryRecord>> = store.categories
    val merchantProducts: StateFlow<List<MerchantProductRecord>> = store.merchantProducts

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
        store.addCustomCategory(
            name = name,
            kind = kind,
            glyph = glyph,
            tone = tone,
            parentId = parentId,
            stickerKind = stickerKind,
            stickerValue = stickerValue,
            statsGroupOverride = statsGroupOverride,
            nodeType = nodeType,
        )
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
        store.updateCustomCategory(
            categoryId = categoryId,
            name = name,
            glyph = glyph,
            tone = tone,
            stickerKind = stickerKind,
            stickerValue = stickerValue,
            nodeType = nodeType,
        )
    }

    fun archiveCategory(categoryId: String) {
        store.deleteCustomCategory(categoryId)
    }

    fun addMerchantProduct(
        merchantCategoryId: String,
        name: String,
        defaultPriceCents: Long? = null,
        stickerKind: String = "EMOJI_TEXT",
        stickerValue: String = "🍽️",
    ) {
        viewModelScope.launch {
            store.addMerchantProduct(
                merchantCategoryId = merchantCategoryId,
                name = name,
                defaultPriceCents = defaultPriceCents,
                stickerKind = stickerKind,
                stickerValue = stickerValue,
            )
        }
    }

    fun deleteMerchantProduct(productId: String) {
        store.deleteMerchantProduct(productId)
    }

    suspend fun persistStickerImage(uri: Uri): String? = mediaStore.persistStickerImage(uri)
}
