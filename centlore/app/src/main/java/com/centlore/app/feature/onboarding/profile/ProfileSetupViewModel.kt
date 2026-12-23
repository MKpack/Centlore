package com.centlore.app.feature.onboarding.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.data.CentloreLedgerStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
    private val store: CentloreLedgerStore,
) : ViewModel() {

    // 同步本地输入草稿：杜绝 TextField 经过异步 DataStore 回流导致的光标回跳至倒数第二位 Bug
    private val localNicknameDraft = MutableStateFlow<String?>(null)
    var nicknameInput by mutableStateOf(store.snapshot.value.userProfile.nickname)
        private set

    val uiState: StateFlow<ProfileSetupUiState> = combine(
        store.snapshot,
        localNicknameDraft,
    ) { snap, draft ->
        val resolvedNickname = draft ?: snap.userProfile.nickname
        if (draft == null && nicknameInput != resolvedNickname) {
            nicknameInput = resolvedNickname
        }
        ProfileSetupUiState(
            nickname = resolvedNickname,
            avatarUri = snap.userProfile.avatarUri,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileSetupUiState(
            nickname = store.snapshot.value.userProfile.nickname,
            avatarUri = store.snapshot.value.userProfile.avatarUri,
        ),
    )

    fun onNicknameChanged(value: String) {
        val limited = value.take(MAX_NICKNAME_LENGTH)
        nicknameInput = limited
        localNicknameDraft.value = limited
        store.updateNickname(limited)
    }

    fun onAvatarSelected(uriString: String?) {
        if (!uriString.isNullOrBlank()) {
            store.updateAvatarUri(uriString)
        }
    }
}
