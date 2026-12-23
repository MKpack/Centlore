package com.centlore.app.feature.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.designsystem.theme.AppearanceMode
import com.centlore.app.core.designsystem.theme.CentlorePalettePreset
import com.centlore.app.core.designsystem.theme.CentloreThemeSettings
import com.centlore.app.core.model.LedgerSnapshot
import com.centlore.app.core.model.toUiSnapshot
import com.centlore.app.core.model.toUiThemeSettings
import com.centlore.domain.repository.UserPreferencesRepository
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThemeSettingsViewModel @Inject constructor(
    observeLedgerDomainSnapshot: ObserveLedgerDomainSnapshotUseCase,
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val initialDomain = observeLedgerDomainSnapshot.currentSnapshotOrDefault()

    val themeSettings: StateFlow<CentloreThemeSettings> =
        userPreferencesRepository.observeThemeConfig()
            .map { it.toUiThemeSettings() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                initialDomain.themeConfig.toUiThemeSettings(),
            )

    val snapshot: StateFlow<LedgerSnapshot> =
        observeLedgerDomainSnapshot()
            .map { it.toUiSnapshot() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.toUiSnapshot())

    fun setAppearanceMode(mode: AppearanceMode) {
        viewModelScope.launch {
            userPreferencesRepository.updateThemeConfig { it.copy(appearanceModeKey = mode.name) }
        }
    }

    fun selectPreset(preset: CentlorePalettePreset) {
        viewModelScope.launch {
            userPreferencesRepository.updateThemeConfig {
                it.copy(presetKey = preset.name, useCustomSeed = false, useDynamicColor = false)
            }
        }
    }

    fun updateCustomHue(hue: Float) {
        val clamped = hue.coerceIn(0f, 360f)
        viewModelScope.launch {
            userPreferencesRepository.updateThemeConfig {
                it.copy(customHue = clamped, useCustomSeed = true, useDynamicColor = false)
            }
        }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.updateThemeConfig { it.copy(useDynamicColor = enabled) }
        }
    }
}
