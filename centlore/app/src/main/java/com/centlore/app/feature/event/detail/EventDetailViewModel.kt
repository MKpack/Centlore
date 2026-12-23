package com.centlore.app.feature.event.detail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.model.CustomEventIconItem
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LedgerSnapshot
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.StandaloneEventPhoto
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.core.model.toUiCustomEventIcons
import com.centlore.app.core.model.toUiSnapshot
import com.centlore.app.core.model.toUiStandaloneEventPhotos
import com.centlore.domain.model.MediaPersistInput
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.repository.MediaRepository
import com.centlore.domain.usecase.ManageEventUseCase
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

data class EventSpectrumSegment(
    val name: String,
    val percent: Int,
    val fraction: Float,
    val colorSlot: Int,
)

data class EventHighlightStamp(
    val txId: String,
    val label: String,
    val amountCents: Long,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val stickerKind: String,
    val stickerValue: String,
)

data class EventDetailUiState(
    val eventId: String = "ev_default",
    val event: LifeEvent? = null,
    val title: String = "我的日常",
    val dateLocationSubtitle: String = "",
    val glyph: GlyphKind = GlyphKind.DAILY_JOURNAL,
    val tone: FlowerSemanticTone = FlowerSemanticTone.PRIMARY_CONTAINER,
    val iconKind: String = "GLYPH",
    val iconValue: String = "",
    val hasDateRange: Boolean = false,
    val spendCents: Long = 0L,
    val spectrumSegments: List<EventSpectrumSegment> = emptyList(),
    val highlightStamp: EventHighlightStamp? = null,
    val budgetCents: Long = 500_000L,
    val dailyAverageText: String = "¥ 0.00",
    val elapsedDays: Int = 1,
    val totalDays: Int = 30,
    val dateProgress: Float = 0f,
    val txCount: Int = 0,
    val photoCount: Int = 0,
    val transactions: List<Transaction> = emptyList(),
)

@HiltViewModel
class EventDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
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

    private val boundId = MutableStateFlow(
        savedStateHandle.get<String>("eventId")?.takeIf { it.isNotBlank() } ?: "ev_default",
    )

    private fun buildState(
        snap: LedgerSnapshot,
        id: String,
    ): EventDetailUiState {
        val ev = snap.resolvedEvents.firstOrNull { it.id == id }
            ?: snap.resolvedEvents.firstOrNull()
            ?: return EventDetailUiState(eventId = id)

        val items = ev.eventTransactions
        val expenseTxs = items.filter { it.kind == TransactionKind.EXPENSE && it.amountCents > 0L }

        // 消费色带光谱：按真实消费去向（优先购物拆账明细，无明细按主分类分组）生成多段色彩占比条
        val groupSums = LinkedHashMap<String, Long>()
        expenseTxs.forEach { tx ->
            val validItems = tx.items.filter { it.subtotalCents > 0L && it.statsGroup.isNotBlank() }
            if (validItems.isEmpty()) {
                val g = tx.statsGroup.ifBlank { tx.categoryName }
                if (g.isNotBlank()) groupSums[g] = (groupSums[g] ?: 0L) + tx.amountCents
            } else {
                val sum = validItems.sumOf { it.subtotalCents }
                validItems.forEach { itRec ->
                    val eff = if (sum > tx.amountCents) (itRec.subtotalCents * tx.amountCents) / sum else itRec.subtotalCents
                    val g = itRec.statsGroup
                    groupSums[g] = (groupSums[g] ?: 0L) + eff
                }
                if (sum < tx.amountCents) {
                    val remGroup = tx.statsGroup.ifBlank { tx.categoryName }
                    groupSums[remGroup] = (groupSums[remGroup] ?: 0L) + (tx.amountCents - sum)
                }
            }
        }
        val sortedGroups = groupSums.entries.sortedByDescending { it.value }
        val totalSpend = ev.spendCents.coerceAtLeast(1L)
        val spectrumSegments = if (sortedGroups.isEmpty() || ev.spendCents <= 0L) {
            emptyList()
        } else {
            val topThree = sortedGroups.take(3)
            val restSum = sortedGroups.drop(3).sumOf { it.value }
            val merged = buildList {
                topThree.forEachIndexed { idx, entry ->
                    add(Triple(entry.key, entry.value, idx))
                }
                if (restSum > 0L) {
                    add(Triple("其他", restSum, 3))
                }
            }
            merged.map { (name, cents, slot) ->
                val frac = (cents.toFloat() / totalSpend.toFloat()).coerceIn(0.06f, 1f)
                val pct = ((cents * 100.0) / totalSpend).roundToInt().coerceIn(1, 100)
                EventSpectrumSegment(
                    name = name,
                    percent = pct,
                    fraction = frac,
                    colorSlot = slot,
                )
            }
        }

        // 本篇高光印记：找出本事件单笔最大消费（附真实品牌/分类贴纸，点击直达该笔账单）
        val topTx = expenseTxs.maxByOrNull { it.amountCents }
        val highlightStamp = topTx?.let { tx ->
            EventHighlightStamp(
                txId = tx.id,
                label = tx.categoryName.ifBlank { tx.title },
                amountCents = tx.amountCents,
                glyph = tx.glyph,
                tone = tx.tone,
                stickerKind = tx.stickerKind,
                stickerValue = tx.stickerValue,
            )
        }

        val days = ev.durationDays.coerceAtLeast(1)

        return EventDetailUiState(
            eventId = ev.id,
            event = ev,
            title = ev.name,
            dateLocationSubtitle = ev.dateLocationSubtitle,
            glyph = ev.glyph,
            tone = ev.tone,
            iconKind = ev.iconKind,
            iconValue = ev.iconValue,
            hasDateRange = ev.hasDateRange,
            spendCents = ev.spendCents,
            spectrumSegments = spectrumSegments,
            highlightStamp = highlightStamp,
            budgetCents = ev.budgetCents,
            dailyAverageText = String.format(Locale.US, "¥ %.1f", (ev.spendCents / 100.0) / days),
            elapsedDays = ev.elapsedDays,
            totalDays = days,
            dateProgress = ev.dateProgress,
            txCount = ev.displayTxCount,
            photoCount = ev.photoCount,
            transactions = items,
        )
    }

    val uiState: StateFlow<EventDetailUiState> = combine(
        observeLedgerDomainSnapshot(),
        boundId,
    ) { domainSnap, id ->
        buildState(domainSnap.toUiSnapshot(), id)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = buildState(initialDomain.toUiSnapshot(), boundId.value),
    )

    fun bindEvent(eventId: String) {
        if (eventId.isNotBlank()) {
            boundId.value = eventId
        }
    }

    fun updateEvent(
        name: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        iconKind: String,
        iconValue: String,
        startDateIso: String?,
        endDateIso: String?,
    ) {
        viewModelScope.launch {
            manageEventUseCase.updateEvent(
                eventId = uiState.value.eventId,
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

    fun createPrivateCameraOutputUri(): Uri? =
        mediaRepository.createPrivateCameraCaptureTarget()?.let { Uri.parse(it.contentUriString) }

    fun addStandaloneMediaInputs(inputs: List<MediaPersistInput>) {
        viewModelScope.launch {
            mediaRepository.addStandaloneEventPhotos(uiState.value.eventId, inputs)
        }
    }

    suspend fun extractCaptureEpochMs(uri: Uri, isVideo: Boolean): Long =
        mediaRepository.extractCaptureEpochMs(uri.toString(), isVideo)

    fun deleteStandalonePhoto(eventId: String, photoId: String) {
        viewModelScope.launch {
            mediaRepository.deleteStandaloneEventPhoto(eventId, photoId)
        }
    }
}
