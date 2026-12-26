package com.centlore.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.centlore.data.local.prefs.centloreUserDataStore
import com.centlore.domain.model.ThemeConfigData
import com.centlore.domain.model.UserProfileData
import com.centlore.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal class DataStoreUserPreferencesRepository(
    private val context: Context,
) : UserPreferencesRepository {

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _prefsLoaded = MutableStateFlow(false)

    private val userProfileState: StateFlow<UserProfileData> =
        context.centloreUserDataStore.data.map { prefs ->
            UserProfileData(
                nickname = prefs[KEY_NICKNAME] ?: "",
                avatarUri = prefs[KEY_AVATAR_URI]?.takeIf { it.isNotBlank() },
                defaultEventName = prefs[KEY_DEFAULT_EVENT_NAME] ?: "我的日常",
                currencyCode = prefs[KEY_CURRENCY_CODE] ?: "CNY",
                pendingLiabilityCents = prefs[KEY_PENDING_LIABILITY_CENTS] ?: 0L,
                onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
                hideAssetsByDefault = prefs[KEY_HIDE_ASSETS_BY_DEFAULT] ?: true,
                hideMonthlyExpenseByDefault = prefs[KEY_HIDE_MONTHLY_EXPENSE_BY_DEFAULT] ?: false,
                backupExportDirUri = prefs[KEY_BACKUP_EXPORT_DIR_URI]?.takeIf { it.isNotBlank() },
                backupExportDirLabel = prefs[KEY_BACKUP_EXPORT_DIR_LABEL] ?: "",
            ).also {
                _prefsLoaded.value = true
            }
        }.stateIn(
            scope = repoScope,
            started = SharingStarted.Eagerly,
            initialValue = UserProfileData(),
        )

    private val themeConfigState: StateFlow<ThemeConfigData> =
        context.centloreUserDataStore.data.map { prefs ->
            ThemeConfigData(
                appearanceModeKey = prefs[KEY_APPEARANCE_MODE] ?: "LIGHT",
                presetKey = prefs[KEY_THEME_PRESET] ?: "NORDIC_TEAL",
                useCustomSeed = prefs[KEY_USE_CUSTOM_SEED] ?: false,
                customHue = prefs[KEY_CUSTOM_HUE] ?: 186f,
                useDynamicColor = prefs[KEY_USE_DYNAMIC_COLOR] ?: false,
            )
        }.stateIn(
            scope = repoScope,
            started = SharingStarted.Eagerly,
            initialValue = ThemeConfigData(),
        )

    override fun observePreferencesLoaded(): Flow<Boolean> = _prefsLoaded

    override fun observeUserProfile(): Flow<UserProfileData> = userProfileState

    override fun observeThemeConfig(): Flow<ThemeConfigData> = themeConfigState

    override suspend fun updateNickname(nickname: String) {
        context.centloreUserDataStore.edit { it[KEY_NICKNAME] = nickname.take(50) }
    }

    override suspend fun updateAvatarUri(avatarUri: String?) {
        context.centloreUserDataStore.edit { prefs ->
            if (avatarUri.isNullOrBlank()) prefs.remove(KEY_AVATAR_URI) else prefs[KEY_AVATAR_URI] = avatarUri
        }
    }

    override suspend fun updateDefaultEventName(name: String) {
        context.centloreUserDataStore.edit { it[KEY_DEFAULT_EVENT_NAME] = name.take(16) }
    }

    override suspend fun updateCurrencyCode(currencyCode: String) {
        context.centloreUserDataStore.edit { it[KEY_CURRENCY_CODE] = currencyCode }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.centloreUserDataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    override suspend fun setHideAssetsByDefault(hidden: Boolean) {
        context.centloreUserDataStore.edit { it[KEY_HIDE_ASSETS_BY_DEFAULT] = hidden }
    }

    override suspend fun setHideMonthlyExpenseByDefault(hidden: Boolean) {
        context.centloreUserDataStore.edit { it[KEY_HIDE_MONTHLY_EXPENSE_BY_DEFAULT] = hidden }
    }

    override suspend fun updateBackupExportDirectory(treeUri: String?, displayLabel: String) {
        context.centloreUserDataStore.edit { prefs ->
            if (treeUri.isNullOrBlank()) {
                prefs.remove(KEY_BACKUP_EXPORT_DIR_URI)
                prefs.remove(KEY_BACKUP_EXPORT_DIR_LABEL)
            } else {
                prefs[KEY_BACKUP_EXPORT_DIR_URI] = treeUri
                prefs[KEY_BACKUP_EXPORT_DIR_LABEL] = displayLabel.trim()
            }
        }
    }

    override suspend fun updateThemeConfig(transform: (ThemeConfigData) -> ThemeConfigData) {
        context.centloreUserDataStore.edit { prefs ->
            val current = ThemeConfigData(
                appearanceModeKey = prefs[KEY_APPEARANCE_MODE] ?: "LIGHT",
                presetKey = prefs[KEY_THEME_PRESET] ?: "NORDIC_TEAL",
                useCustomSeed = prefs[KEY_USE_CUSTOM_SEED] ?: false,
                customHue = prefs[KEY_CUSTOM_HUE] ?: 186f,
                useDynamicColor = prefs[KEY_USE_DYNAMIC_COLOR] ?: false,
            )
            val next = transform(current)
            prefs[KEY_APPEARANCE_MODE] = next.appearanceModeKey
            prefs[KEY_THEME_PRESET] = next.presetKey
            prefs[KEY_USE_CUSTOM_SEED] = next.useCustomSeed
            prefs[KEY_CUSTOM_HUE] = next.customHue
            prefs[KEY_USE_DYNAMIC_COLOR] = next.useDynamicColor
        }
    }

    override suspend fun replaceProfileAndTheme(profile: UserProfileData, theme: ThemeConfigData) {
        context.centloreUserDataStore.edit { prefs ->
            prefs[KEY_NICKNAME] = profile.nickname.take(50)
            val avatar = profile.avatarUri
            if (avatar.isNullOrBlank()) {
                prefs.remove(KEY_AVATAR_URI)
            } else {
                prefs[KEY_AVATAR_URI] = avatar
            }
            prefs[KEY_DEFAULT_EVENT_NAME] = profile.defaultEventName.take(16).ifEmpty { "我的日常" }
            prefs[KEY_CURRENCY_CODE] = profile.currencyCode.ifBlank { "CNY" }
            prefs[KEY_PENDING_LIABILITY_CENTS] = profile.pendingLiabilityCents
            prefs[KEY_ONBOARDING_COMPLETED] = profile.onboardingCompleted
            prefs[KEY_HIDE_ASSETS_BY_DEFAULT] = profile.hideAssetsByDefault
            prefs[KEY_HIDE_MONTHLY_EXPENSE_BY_DEFAULT] = profile.hideMonthlyExpenseByDefault

            prefs[KEY_APPEARANCE_MODE] = theme.appearanceModeKey
            prefs[KEY_THEME_PRESET] = theme.presetKey
            prefs[KEY_USE_CUSTOM_SEED] = theme.useCustomSeed
            prefs[KEY_CUSTOM_HUE] = theme.customHue
            prefs[KEY_USE_DYNAMIC_COLOR] = theme.useDynamicColor
        }
    }

    companion object {
        private val KEY_NICKNAME = stringPreferencesKey("user_nickname")
        private val KEY_AVATAR_URI = stringPreferencesKey("user_avatar_uri")
        private val KEY_DEFAULT_EVENT_NAME = stringPreferencesKey("default_event_name")
        private val KEY_CURRENCY_CODE = stringPreferencesKey("currency_code")
        private val KEY_PENDING_LIABILITY_CENTS = longPreferencesKey("pending_liability_cents")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_HIDE_ASSETS_BY_DEFAULT = booleanPreferencesKey("hide_assets_by_default")
        private val KEY_HIDE_MONTHLY_EXPENSE_BY_DEFAULT = booleanPreferencesKey("hide_monthly_expense_by_default")
        private val KEY_BACKUP_EXPORT_DIR_URI = stringPreferencesKey("backup_export_dir_uri")
        private val KEY_BACKUP_EXPORT_DIR_LABEL = stringPreferencesKey("backup_export_dir_label")

        private val KEY_APPEARANCE_MODE = stringPreferencesKey("theme_appearance_mode")
        private val KEY_THEME_PRESET = stringPreferencesKey("theme_preset")
        private val KEY_USE_CUSTOM_SEED = booleanPreferencesKey("theme_use_custom_seed")
        private val KEY_CUSTOM_HUE = floatPreferencesKey("theme_custom_hue")
        private val KEY_USE_DYNAMIC_COLOR = booleanPreferencesKey("theme_use_dynamic_color")
    }
}
