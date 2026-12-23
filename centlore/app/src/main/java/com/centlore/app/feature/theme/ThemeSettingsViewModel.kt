package com.centlore.app.feature.theme

import androidx.lifecycle.ViewModel
import com.centlore.app.core.data.CentloreLedgerStore
import com.centlore.app.core.data.LedgerSnapshot
import com.centlore.app.core.designsystem.theme.AppearanceMode
import com.centlore.app.core.designsystem.theme.CentlorePalettePreset
import com.centlore.app.core.designsystem.theme.CentloreThemeSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class ThemeSettingsViewModel @Inject constructor(
    private val store: CentloreLedgerStore,
) : ViewModel() {
    val themeSettings: StateFlow<CentloreThemeSettings> = store.themeSettings
    val snapshot: StateFlow<LedgerSnapshot> = store.snapshot

    fun setAppearanceMode(mode: AppearanceMode) {
        store.setAppearanceMode(mode)
    }

    fun selectPreset(preset: CentlorePalettePreset) {
        store.selectPalettePreset(preset)
    }

    fun updateCustomHue(hue: Float) {
        store.updateCustomHue(hue)
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        store.setDynamicColorEnabled(enabled)
    }
}
