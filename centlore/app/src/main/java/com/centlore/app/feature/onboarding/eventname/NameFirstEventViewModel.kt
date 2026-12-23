package com.centlore.app.feature.onboarding.eventname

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

data class NameFirstEventUiState(
    val eventName: String = "我的日常",
    val suggestions: List<String> = listOf("我的日常", "生活点滴", "日常开销"),
) {
    val canContinue: Boolean
        get() = eventName.trim().isNotEmpty()
}

@HiltViewModel
class NameFirstEventViewModel @Inject constructor(
    private val store: CentloreLedgerStore,
) : ViewModel() {

    // 同步 Compose 输入状态，彻底避免经由异步 DataStore/Flow 回流导致光标回跳
    private val localEventNameDraft = MutableStateFlow<String?>(null)
    var eventNameInput by mutableStateOf(store.snapshot.value.defaultEventName)
        private set

    val uiState: StateFlow<NameFirstEventUiState> = combine(
        store.snapshot,
        localEventNameDraft,
    ) { snap, draft ->
        val resolved = draft ?: snap.defaultEventName
        if (draft == null && eventNameInput != resolved) {
            eventNameInput = resolved
        }
        NameFirstEventUiState(eventName = resolved)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NameFirstEventUiState(eventName = store.snapshot.value.defaultEventName),
    )

    fun onEventNameChanged(value: String) {
        val limited = value.take(16)
        eventNameInput = limited
        localEventNameDraft.value = limited
        store.updateDefaultEventName(limited)
    }

    fun completeOnboarding(finalEventName: String) {
        store.completeOnboarding(finalEventName)
    }
}
