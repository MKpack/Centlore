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
        // 严格等待 DataStore 真实落盘数据读取完成后再判断首登状态，杜绝 initialValue 竞态误判
        viewModelScope.launch {
            userPreferencesRepository.observePreferencesLoaded().first { it }
            val alreadyLoggedIn = userPreferencesRepository
                .observeUserProfile()
                .first()
                .onboardingCompleted
            if (!alreadyLoggedIn) {
                ledgerDataRepository.seedInitialDataIfEmpty()
            }
        }
    }

    val uiState: StateFlow<MainUiState> = combine(
        userPreferencesRepository.observeThemeConfig(),
        userPreferencesRepository.observeUserProfile(),
        userPreferencesRepository.observePreferencesLoaded(),
        ledgerDataRepository.observeDatabaseLoaded(),
        ledgerDataRepository.observeAccounts(),
    ) { cfg, profile, prefsLoaded, dbLoaded, accounts ->
        val ready = prefsLoaded && dbLoaded
        val effectiveOnboarded = if (ready) {
            profile.onboardingCompleted || accounts.isNotEmpty()
        } else {
            null
        }
        MainUiState(
            themeSettings = cfg.toUiThemeSettings(),
            startupReady = ready,
            onboardingCompleted = effectiveOnboarded,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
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
