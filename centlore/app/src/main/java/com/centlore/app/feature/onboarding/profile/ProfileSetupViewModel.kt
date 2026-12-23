package com.centlore.app.feature.onboarding.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.domain.model.UserProfileData
import com.centlore.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

const val MAX_NICKNAME_LENGTH = 50

data class ProfileSetupUiState(
    val nickname: String = "",
    val avatarUri: String? = null,
) {
    val canContinue: Boolean
        get() = nickname.trim().isNotEmpty()
}

@HiltViewModel
class ProfileSetupViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val initialProfile: UserProfileData =
        (userPreferencesRepository.observeUserProfile() as? StateFlow<UserProfileData>)?.value
            ?: UserProfileData()

    private val localNicknameDraft = MutableStateFlow<String?>(null)
    var nicknameInput by mutableStateOf(initialProfile.nickname)
        private set

    val uiState: StateFlow<ProfileSetupUiState> = combine(
        userPreferencesRepository.observeUserProfile(),
        localNicknameDraft,
    ) { profile, draft ->
        val resolvedNickname = draft ?: profile.nickname
        if (draft == null && nicknameInput != resolvedNickname) {
            nicknameInput = resolvedNickname
        }
        ProfileSetupUiState(
            nickname = resolvedNickname,
            avatarUri = profile.avatarUri,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileSetupUiState(
            nickname = initialProfile.nickname,
            avatarUri = initialProfile.avatarUri,
        ),
    )

    fun onNicknameChanged(value: String) {
        val limited = value.take(MAX_NICKNAME_LENGTH)
        nicknameInput = limited
        localNicknameDraft.value = limited
        viewModelScope.launch { userPreferencesRepository.updateNickname(limited) }
    }

    fun onAvatarSelected(uriString: String?) {
        if (!uriString.isNullOrBlank()) {
            viewModelScope.launch { userPreferencesRepository.updateAvatarUri(uriString) }
        }
    }
}
