package com.centlore.app.feature.memories

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
import com.centlore.app.core.model.CustomEventIconItem
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LedgerSnapshot
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.StandaloneEventPhoto
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.toUiCustomEventIcons
import com.centlore.app.core.model.observeLocalized
import com.centlore.app.core.model.toUiSnapshot
import com.centlore.app.core.model.toUiStandaloneEventPhotos
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.repository.MediaRepository
import com.centlore.domain.usecase.ManageEventUseCase
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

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

@HiltViewModel
class MemoriesViewModel @Inject constructor(
    observeLedgerDomainSnapshot: ObserveLedgerDomainSnapshotUseCase,
    private val mediaRepository: MediaRepository,
    private val manageEventUseCase: ManageEventUseCase,
) : ViewModel() {

    private val initialDomain = observeLedgerDomainSnapshot.currentSnapshotOrDefault()

    val allTransactionAttachments: StateFlow<List<TransactionAttachmentRecord>> =
        observeLedgerDomainSnapshot()
            .map { it.allAttachments }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.allAttachments)

    val standaloneEventPhotos: StateFlow<Map<String, List<StandaloneEventPhoto>>> =
        mediaRepository.observeStandaloneEventPhotos()
            .map { it.toUiStandaloneEventPhotos() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val customEventIcons: StateFlow<List<CustomEventIconItem>> =
        observeLedgerDomainSnapshot()
            .map { it.customEventIcons.toUiCustomEventIcons() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                initialDomain.customEventIcons.toUiCustomEventIcons(),
            )

    private val mode = MutableStateFlow(MemoriesMode.BY_EVENT)

    private fun buildMemoriesState(
        snap: LedgerSnapshot,
        currentMode: MemoriesMode,
    ) = MemoriesUiState(
        avatarUri = snap.userProfile.avatarUri,
        mode = currentMode,
        defaultEventName = snap.defaultEventName.trim().ifEmpty { "我的日常" },
        events = snap.resolvedEvents,
        transactions = snap.transactions,
    )

    val uiState: StateFlow<MemoriesUiState> = combine(
        observeLedgerDomainSnapshot.observeLocalized(),
        mode,
    ) { domainSnap, currentMode ->
        buildMemoriesState(domainSnap.toUiSnapshot(), currentMode)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = buildMemoriesState(initialDomain.toUiSnapshot(), MemoriesMode.BY_EVENT),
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
        viewModelScope.launch {
            manageEventUseCase.createEvent(
                name = name,
                glyphKey = glyph.name,
                toneKey = tone.name,
                iconKind = iconKind,
                iconValue = iconValue,
                startDateIso = startDateIso,
                endDateIso = endDateIso,
            )
        }
    }

    fun deleteStandaloneEventPhoto(eventId: String, photoId: String) {
        viewModelScope.launch { mediaRepository.deleteStandaloneEventPhoto(eventId, photoId) }
    }
}
