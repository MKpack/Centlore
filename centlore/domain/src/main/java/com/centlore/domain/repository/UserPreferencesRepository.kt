package com.centlore.domain.repository

import com.centlore.domain.model.ThemeConfigData
import com.centlore.domain.model.UserProfileData
import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    fun observeUserProfile(): Flow<UserProfileData>
    fun observeThemeConfig(): Flow<ThemeConfigData>

    suspend fun updateNickname(nickname: String)
    suspend fun updateAvatarUri(uri: String?)
    suspend fun updateDefaultEventName(name: String)
    suspend fun updateCurrencyCode(code: String)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setHideAssetsByDefault(hidden: Boolean)
    suspend fun setHideMonthlyExpenseByDefault(hidden: Boolean)
    suspend fun updateQuickTemplatesSerialized(serialized: String)
    suspend fun updateCustomEventIconsSerialized(serialized: String)
    suspend fun updateThemeConfig(transform: (ThemeConfigData) -> ThemeConfigData)
}
