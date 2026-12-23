package com.centlore.app.feature.onboarding.eventname

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.domain.model.UserProfileData
import com.centlore.domain.repository.UserPreferencesRepository
import com.centlore.domain.usecase.ManageEventUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NameFirstEventUiState(
    val eventName: String = "我的日常",
    val suggestions: List<String> = listOf("我的日常", "生活点滴", "日常开销"),
) {
    val canContinue: Boolean
        get() = eventName.trim().isNotEmpty()
}

@HiltViewModel
class NameFirstEventViewModel @Inject constructor(
    userPreferencesRepository: UserPreferencesRepository,
    private val manageEventUseCase: ManageEventUseCase,
) : ViewModel() {

    private val initialEventName: String =
        (userPreferencesRepository.observeUserProfile() as? StateFlow<UserProfileData>)?.value?.defaultEventName
            ?: "我的日常"

    private val localEventNameDraft = MutableStateFlow<String?>(null)
    var eventNameInput by mutableStateOf(initialEventName)
        private set

    val uiState: StateFlow<NameFirstEventUiState> = combine(
        userPreferencesRepository.observeUserProfile(),
        localEventNameDraft,
    ) { profile, draft ->
        val resolved = draft ?: profile.defaultEventName
        if (draft == null && eventNameInput != resolved) {
            eventNameInput = resolved
        }
        NameFirstEventUiState(eventName = resolved)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NameFirstEventUiState(eventName = initialEventName),
    )

    fun onEventNameChanged(value: String) {
        val limited = value.take(16)
        eventNameInput = limited
        localEventNameDraft.value = limited
        viewModelScope.launch { manageEventUseCase.updateDefaultEventName(limited) }
    }

    fun completeOnboarding(finalEventName: String) {
        viewModelScope.launch { manageEventUseCase.completeOnboarding(finalEventName) }
    }
}
