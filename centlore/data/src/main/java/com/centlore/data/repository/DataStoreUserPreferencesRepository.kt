package com.centlore.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.centlore.data.local.prefs.centloreUserDataStore
import com.centlore.domain.model.ThemeConfigData
import com.centlore.domain.model.UserProfileData
import com.centlore.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class DataStoreUserPreferencesRepository(
    private val context: Context,
) : UserPreferencesRepository {

    override fun observeUserProfile(): Flow<UserProfileData> =
        context.centloreUserDataStore.data.map { prefs ->
            UserProfileData(
                nickname = prefs[KEY_NICKNAME] ?: "",
                avatarUri = prefs[KEY_AVATAR_URI]?.takeIf { it.isNotBlank() },
                recordedDays = prefs[KEY_RECORDED_DAYS] ?: 1,
                defaultEventName = prefs[KEY_DEFAULT_EVENT_NAME] ?: "我的日常",
                currencyCode = prefs[KEY_CURRENCY_CODE] ?: "CNY",
                monthlyBudgetCents = prefs[KEY_MONTHLY_BUDGET_CENTS] ?: 500_000L,
                pendingLiabilityCents = prefs[KEY_PENDING_LIABILITY_CENTS] ?: 0L,
                onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
                hideAssetsByDefault = prefs[KEY_HIDE_ASSETS_BY_DEFAULT] ?: true,
                hideMonthlyExpenseByDefault = prefs[KEY_HIDE_MONTHLY_EXPENSE_BY_DEFAULT] ?: false,
                quickTemplatesSerialized = prefs[KEY_QUICK_TEMPLATES] ?: "",
                customEventIconsSerialized = prefs[KEY_CUSTOM_EVENT_ICONS] ?: "",
            )
        }

    override fun observeThemeConfig(): Flow<ThemeConfigData> =
        context.centloreUserDataStore.data.map { prefs ->
            ThemeConfigData(
                appearanceModeKey = prefs[KEY_APPEARANCE_MODE] ?: "LIGHT",
                presetKey = prefs[KEY_THEME_PRESET] ?: "NORDIC_TEAL",
                useCustomSeed = prefs[KEY_USE_CUSTOM_SEED] ?: false,
                customHue = prefs[KEY_CUSTOM_HUE] ?: 186f,
                useDynamicColor = prefs[KEY_USE_DYNAMIC_COLOR] ?: false,
            )
        }

    override suspend fun updateNickname(nickname: String) {
        context.centloreUserDataStore.edit { it[KEY_NICKNAME] = nickname.take(50) }
    }

    override suspend fun updateAvatarUri(uri: String?) {
        context.centloreUserDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(KEY_AVATAR_URI) else prefs[KEY_AVATAR_URI] = uri
        }
    }

    override suspend fun updateDefaultEventName(name: String) {
        context.centloreUserDataStore.edit { it[KEY_DEFAULT_EVENT_NAME] = name.take(16) }
    }

    override suspend fun updateCurrencyCode(code: String) {
        context.centloreUserDataStore.edit { it[KEY_CURRENCY_CODE] = code }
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

    override suspend fun updateQuickTemplatesSerialized(serialized: String) {
        context.centloreUserDataStore.edit { it[KEY_QUICK_TEMPLATES] = serialized }
    }

    override suspend fun updateCustomEventIconsSerialized(serialized: String) {
        context.centloreUserDataStore.edit { it[KEY_CUSTOM_EVENT_ICONS] = serialized }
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

    companion object {
        private val KEY_NICKNAME = stringPreferencesKey("user_nickname")
        private val KEY_AVATAR_URI = stringPreferencesKey("user_avatar_uri")
        private val KEY_RECORDED_DAYS = intPreferencesKey("user_recorded_days")
        private val KEY_DEFAULT_EVENT_NAME = stringPreferencesKey("default_event_name")
        private val KEY_CURRENCY_CODE = stringPreferencesKey("currency_code")
        private val KEY_MONTHLY_BUDGET_CENTS = longPreferencesKey("monthly_budget_cents")
        private val KEY_PENDING_LIABILITY_CENTS = longPreferencesKey("pending_liability_cents")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_HIDE_ASSETS_BY_DEFAULT = booleanPreferencesKey("hide_assets_by_default")
        private val KEY_HIDE_MONTHLY_EXPENSE_BY_DEFAULT = booleanPreferencesKey("hide_monthly_expense_by_default")
        private val KEY_QUICK_TEMPLATES = stringPreferencesKey("quick_templates_v1")
        private val KEY_CUSTOM_EVENT_ICONS = stringPreferencesKey("custom_event_icons_v1")

        private val KEY_APPEARANCE_MODE = stringPreferencesKey("theme_appearance_mode")
        private val KEY_THEME_PRESET = stringPreferencesKey("theme_preset")
        private val KEY_USE_CUSTOM_SEED = booleanPreferencesKey("theme_use_custom_seed")
        private val KEY_CUSTOM_HUE = floatPreferencesKey("theme_custom_hue")
        private val KEY_USE_DYNAMIC_COLOR = booleanPreferencesKey("theme_use_dynamic_color")
    }
}
