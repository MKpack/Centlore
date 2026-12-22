package com.centlore.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.designsystem.theme.AppearanceMode
import com.centlore.app.core.designsystem.theme.CentlorePalettePreset
import com.centlore.app.core.designsystem.theme.CentloreThemeSettings
import com.centlore.domain.repository.LedgerDataRepository
import com.centlore.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MainUiState(
    val themeSettings: CentloreThemeSettings = CentloreThemeSettings(),
    val startupReady: Boolean = false,
    val onboardingCompleted: Boolean? = null,
) {
    val dataHydrated: Boolean
        get() = startupReady && onboardingCompleted != null
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    ledgerDataRepository: LedgerDataRepository,
) : ViewModel() {

    // 等待加密 Room 核心表完成首次读取即标记就绪，直接托管在 MainViewModel 中，不再依赖全局 LedgerRepository
    private val roomHydratedFlow = combine(
        ledgerDataRepository.observeAccounts(),
        ledgerDataRepository.observeEvents(),
        ledgerDataRepository.observeTransactions(),
    ) { _, _, _ -> true }.take(1)

    val uiState: StateFlow<MainUiState> = combine(
        userPreferencesRepository.observeThemeConfig(),
        userPreferencesRepository.observeUserProfile(),
        roomHydratedFlow,
    ) { cfg, profile, roomReady ->
        MainUiState(
            themeSettings = CentloreThemeSettings(
                appearanceMode = runCatching { AppearanceMode.valueOf(cfg.appearanceModeKey) }
                    .getOrDefault(AppearanceMode.LIGHT),
                preset = runCatching { CentlorePalettePreset.valueOf(cfg.presetKey) }
                    .getOrDefault(CentlorePalettePreset.NORDIC_TEAL),
                useCustomSeed = cfg.useCustomSeed,
                customHue = cfg.customHue,
                useDynamicColor = cfg.useDynamicColor,
            ),
            startupReady = roomReady,
            onboardingCompleted = profile.onboardingCompleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(),
    )

    fun applyIntentAppearanceMode(rawMode: String?) {
        val mode = when (rawMode?.lowercase()) {
            "dark" -> AppearanceMode.DARK
            "light" -> AppearanceMode.LIGHT
            "system" -> AppearanceMode.SYSTEM
            else -> return
        }
        viewModelScope.launch {
            userPreferencesRepository.updateThemeConfig { it.copy(appearanceModeKey = mode.name) }
        }
    }
}
