package com.centlore.app.feature.onboarding.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.data.LedgerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ProfileSetupUiState(
    val nickname: String = "",
    val avatarUri: String? = null,
) {
    val canContinue: Boolean
        get() = nickname.trim().isNotEmpty()
}

class ProfileSetupViewModel(
    private val repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    val uiState: StateFlow<ProfileSetupUiState> = repository.snapshot
        .map { snap ->
            ProfileSetupUiState(
                nickname = snap.userProfile.nickname,
                avatarUri = snap.userProfile.avatarUri,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProfileSetupUiState(),
        )

    fun onNicknameChanged(value: String) {
        repository.updateNickname(value)
    }

    fun onAvatarSelected(uriString: String?) {
        if (!uriString.isNullOrBlank()) {
            repository.updateAvatarUri(uriString)
        }
    }
}
