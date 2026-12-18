package com.centlore.app.feature.onboarding.eventname

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.data.LedgerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class NameFirstEventUiState(
    val eventName: String = "我的日常",
    val suggestions: List<String> = listOf("我的日常", "生活点滴", "日常开销"),
) {
    val canContinue: Boolean
        get() = eventName.trim().isNotEmpty()
}

class NameFirstEventViewModel(
    private val repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    val uiState: StateFlow<NameFirstEventUiState> = repository.snapshot
        .map { snap -> NameFirstEventUiState(eventName = snap.defaultEventName) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = NameFirstEventUiState(),
        )

    fun onEventNameChanged(value: String) {
        repository.updateDefaultEventName(value)
    }
}
