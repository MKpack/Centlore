package com.centlore.app.feature.memories

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.MemoryStoryItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

enum class MemoriesMode(@StringRes val labelRes: Int) {
    BY_EVENT(R.string.memories_mode_by_event),
    BY_TIMELINE(R.string.memories_mode_timeline),
}

data class MemoriesUiState(
    val avatarUri: String? = null,
    val mode: MemoriesMode = MemoriesMode.BY_EVENT,
    val events: List<LifeEvent> = emptyList(),
    val stories: List<MemoryStoryItem> = emptyList(),
    val activeStoryIndex: Int = 0,
    val mediaOnlyFilter: Boolean = false,
    val hideAmount: Boolean = false,
)

class MemoriesViewModel(
    private val repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    private val mode = MutableStateFlow(MemoriesMode.BY_EVENT)
    private val activeStoryIndex = MutableStateFlow(0)
    private val mediaOnlyFilter = MutableStateFlow(false)
    private val hideAmount = MutableStateFlow(false)

    val uiState: StateFlow<MemoriesUiState> = combine(
        repository.snapshot,
        mode,
        activeStoryIndex,
        mediaOnlyFilter,
        hideAmount,
    ) { snap, currentMode, storyIdx, mediaOnly, hideAmt ->
        val filteredStories = if (mediaOnly) {
            snap.memoryStories.filter { it.hasMedia }
        } else {
            snap.memoryStories
        }
        val safeIdx = storyIdx.coerceIn(0, (filteredStories.size - 1).coerceAtLeast(0))
        MemoriesUiState(
            avatarUri = snap.userProfile.avatarUri,
            mode = currentMode,
            events = snap.resolvedEvents,
            stories = filteredStories,
            activeStoryIndex = safeIdx,
            mediaOnlyFilter = mediaOnly,
            hideAmount = hideAmt,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MemoriesUiState(),
    )

    fun setMode(next: MemoriesMode) {
        mode.value = next
    }

    fun selectStoryIndex(index: Int) {
        activeStoryIndex.value = index
    }

    fun setMediaOnly(only: Boolean) {
        mediaOnlyFilter.value = only
    }

    fun toggleHideAmount() {
        hideAmount.update { !it }
    }

    fun createEvent(name: String) {
        repository.createEvent(name)
    }
}
