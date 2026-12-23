package com.centlore.app.feature.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.centlore.app.core.data.CentloreLedgerStore
import com.centlore.app.core.data.CentloreLocalMediaStore
import com.centlore.app.core.data.LedgerSnapshot
import com.centlore.app.core.model.CustomEventIconItem
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.domain.model.CategoryRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class ProfileSettingsViewModel @Inject constructor(
    private val store: CentloreLedgerStore,
    private val mediaStore: CentloreLocalMediaStore,
) : ViewModel() {
    val hideAssetsByDefault: StateFlow<Boolean> = store.hideAssetsByDefault
    val hideMonthlyExpenseByDefault: StateFlow<Boolean> = store.hideMonthlyExpenseByDefault
    val snapshot: StateFlow<LedgerSnapshot> = store.snapshot
    val categories: StateFlow<List<CategoryRecord>> = store.categories
    val customEventIcons: StateFlow<List<CustomEventIconItem>> = store.customEventIcons

    fun setHideAssetsByDefault(hidden: Boolean) {
        store.setHideAssetsByDefault(hidden)
    }

    fun setHideMonthlyExpenseByDefault(hidden: Boolean) {
        store.setHideMonthlyExpenseByDefault(hidden)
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

    suspend fun persistStickerImage(uri: Uri): String? = mediaStore.persistStickerImage(uri)

    fun addCustomEventIcon(
        label: String,
        iconKind: String,
        iconValue: String,
        tone: FlowerSemanticTone,
    ) {
        store.addCustomEventIcon(label = label, iconKind = iconKind, iconValue = iconValue, tone = tone)
    }

    fun deleteCustomEventIcon(iconId: String) {
        store.deleteCustomEventIcon(iconId)
    }
}
