package com.centlore.domain.repository

import com.centlore.domain.model.ThemeConfigData
import com.centlore.domain.model.UserProfileData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface UserPreferencesRepository {
    fun observePreferencesLoaded(): Flow<Boolean> = flowOf(true)
    fun observeThemeConfig(): Flow<ThemeConfigData>
    fun observeUserProfile(): Flow<UserProfileData>
    suspend fun updateThemeConfig(transform: (ThemeConfigData) -> ThemeConfigData)
    suspend fun updateNickname(nickname: String)
    suspend fun updateAvatarUri(avatarUri: String?)
    suspend fun updateDefaultEventName(name: String)
    suspend fun updateCurrencyCode(currencyCode: String)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setHideAssetsByDefault(hidden: Boolean)
    suspend fun setHideMonthlyExpenseByDefault(hidden: Boolean)
    suspend fun updateBackupExportDirectory(treeUri: String?, displayLabel: String)
    suspend fun replaceProfileAndTheme(profile: UserProfileData, theme: ThemeConfigData)
}
