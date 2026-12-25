package com.centlore.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.designsystem.theme.AppearanceMode
import com.centlore.app.core.designsystem.theme.CentloreThemeSettings
import com.centlore.app.core.model.toUiThemeSettings
import com.centlore.domain.repository.LedgerDataRepository
import com.centlore.domain.repository.SecurityLockRepository
import com.centlore.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    private val ledgerDataRepository: LedgerDataRepository,
    private val securityLockRepository: SecurityLockRepository,
) : ViewModel() {

    init {
        // 仅在尚未完成首登引导时执行一次预置分类与门店单品初始化，已登录后绝不覆盖用户删改
        viewModelScope.launch {
            val alreadyLoggedIn = userPreferencesRepository
                .observeUserProfile()
                .first()
                .onboardingCompleted
            if (!alreadyLoggedIn) {
                ledgerDataRepository.seedInitialDataIfEmpty()
            }
        }
    }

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
            themeSettings = cfg.toUiThemeSettings(),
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

    fun onAppBackgrounded() {
        securityLockRepository.onAppBackgrounded()
    }

    fun onAppForegrounded() {
        securityLockRepository.onAppForegrounded()
    }
}
