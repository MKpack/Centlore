package com.centlore.app.feature.memories

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.Transaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class MemoriesMode(@StringRes val labelRes: Int) {
    BY_EVENT(R.string.memories_mode_by_event),
    BY_TIMELINE(R.string.memories_mode_timeline),
}

data class MemoriesUiState(
    val avatarUri: String? = null,
    val mode: MemoriesMode = MemoriesMode.BY_EVENT,
    val defaultEventName: String = "我的日常",
    val events: List<LifeEvent> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
)

class MemoriesViewModel(
    private val repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    private val mode = MutableStateFlow(MemoriesMode.BY_EVENT)

    private fun buildMemoriesState(
        snap: com.centlore.app.core.data.LedgerSnapshot,
        currentMode: MemoriesMode,
    ) = MemoriesUiState(
        avatarUri = snap.userProfile.avatarUri,
        mode = currentMode,
        defaultEventName = snap.defaultEventName.trim().ifEmpty { "我的日常" },
        events = snap.resolvedEvents,
        transactions = snap.transactions,
    )

    val uiState: StateFlow<MemoriesUiState> = combine(
        repository.snapshot,
        mode,
    ) { snap, currentMode ->
        buildMemoriesState(snap, currentMode)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = buildMemoriesState(repository.snapshot.value, MemoriesMode.BY_EVENT),
    )

    fun setMode(next: MemoriesMode) {
        mode.value = next
    }

    fun createEvent(
        name: String,
        glyph: GlyphKind = GlyphKind.SPARKLE_STAR,
        tone: FlowerSemanticTone = FlowerSemanticTone.PRIMARY_CONTAINER,
        iconKind: String = "GLYPH",
        iconValue: String = "",
        startDateIso: String? = null,
        endDateIso: String? = null,
    ) {
        repository.createEvent(
            name = name,
            glyph = glyph,
            tone = tone,
            iconKind = iconKind,
            iconValue = iconValue,
            startDateIso = startDateIso,
            endDateIso = endDateIso,
        )
    }
}
