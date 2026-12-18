package com.centlore.app.feature.theme

import androidx.lifecycle.ViewModel
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.data.LedgerSnapshot
import com.centlore.app.core.designsystem.theme.AppearanceMode
import com.centlore.app.core.designsystem.theme.CentlorePalettePreset
import com.centlore.app.core.designsystem.theme.CentloreThemeSettings
import kotlinx.coroutines.flow.StateFlow

class ThemeSettingsViewModel : ViewModel() {
    val themeSettings: StateFlow<CentloreThemeSettings> = LedgerRepository.themeSettings
    val snapshot: StateFlow<LedgerSnapshot> = LedgerRepository.snapshot

    fun setAppearanceMode(mode: AppearanceMode) {
        LedgerRepository.setAppearanceMode(mode)
    }

    fun selectPreset(preset: CentlorePalettePreset) {
        LedgerRepository.selectPalettePreset(preset)
    }

    fun updateCustomHue(hue: Float) {
        LedgerRepository.updateCustomHue(hue)
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        LedgerRepository.setDynamicColorEnabled(enabled)
    }
}
