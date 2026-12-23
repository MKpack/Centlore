package com.centlore.app.feature.event.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.data.CentloreLedgerStore
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class EventListRowUi(
    val id: String,
    val name: String,
    val isDefault: Boolean,
    val subtitle: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val spendCents: Long,
    val txCount: Int,
)

data class EventListUiState(
    val avatarUri: String? = null,
    val items: List<EventListRowUi> = emptyList(),
    val isCreateDialogOpen: Boolean = false,
    val draftEventName: String = "",
)

@HiltViewModel
class EventListViewModel @Inject constructor(
    private val store: CentloreLedgerStore,
) : ViewModel() {

    private val dialogOpen = MutableStateFlow(false)
    private val draft = MutableStateFlow("")

    val uiState: StateFlow<EventListUiState> = combine(
        store.snapshot,
        dialogOpen,
        draft,
    ) { snap, open, draftText ->
        EventListUiState(
            avatarUri = snap.userProfile.avatarUri,
            items = snap.resolvedEvents.map { ev ->
                EventListRowUi(
                    id = ev.id,
                    name = ev.name,
                    isDefault = ev.isDefault,
                    subtitle = ev.dateLocationSubtitle,
                    glyph = ev.glyph,
                    tone = ev.tone,
                    spendCents = ev.spendCents,
                    txCount = ev.displayTxCount,
                )
            },
            isCreateDialogOpen = open,
            draftEventName = draftText,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EventListUiState(),
    )

    fun openCreateDialog() {
        draft.value = ""
        dialogOpen.value = true
    }

    fun dismissCreateDialog() {
        dialogOpen.value = false
    }

    fun onDraftChanged(value: String) {
        draft.value = value.take(16)
    }

    fun confirmCreate(onCreated: (String) -> Unit) {
        val name = draft.value.trim()
        dialogOpen.value = false
        draft.value = ""
        if (name.isNotEmpty()) {
            onCreated(store.createEvent(name))
        }
    }
}
