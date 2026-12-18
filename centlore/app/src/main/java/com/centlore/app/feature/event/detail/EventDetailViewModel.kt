package com.centlore.app.feature.event.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.Transaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Locale

data class EventDetailUiState(
    val eventId: String = "ev_grad_trip",
    val title: String = "毕业旅行",
    val dateLocationSubtitle: String = "10月18日 — 10月24日 · 大理 & 丽江",
    val glyph: GlyphKind = GlyphKind.PLANE,
    val tone: FlowerSemanticTone = FlowerSemanticTone.WHITE_TRANSLUCENT,
    val spendCents: Long = 268_000L,
    val budgetCents: Long = 320_000L,
    val dailyAverageText: String = "¥ 382.9",
    val elapsedDays: Int = 7,
    val totalDays: Int = 7,
    val dateProgress: Float = 1f,
    val txCount: Int = 6,
    val photoCount: Int = 18,
    val transactions: List<Transaction> = emptyList(),
)

class EventDetailViewModel(
    repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    private val boundId = MutableStateFlow("ev_grad_trip")

    val uiState: StateFlow<EventDetailUiState> = combine(
        repository.snapshot,
        boundId,
    ) { snap, id ->
        val ev = snap.resolvedEvents.firstOrNull { it.id == id }
            ?: snap.resolvedEvents.firstOrNull { !it.isDefault }
            ?: snap.resolvedEvents.first()

        val days = ev.durationDays.coerceAtLeast(1)
        val avgYuan = (ev.spendCents.toDouble() / 100.0) / days.toDouble()
        val avgText = String.format(Locale.US, "¥ %.1f", avgYuan)

        val items = if (ev.isDefault) {
            snap.transactions.take(6)
        } else {
            ev.eventTransactions
        }

        EventDetailUiState(
            eventId = ev.id,
            title = ev.name,
            dateLocationSubtitle = ev.dateLocationSubtitle,
            glyph = ev.glyph,
            tone = FlowerSemanticTone.WHITE_TRANSLUCENT,
            spendCents = ev.spendCents,
            budgetCents = ev.budgetCents,
            dailyAverageText = avgText,
            elapsedDays = ev.elapsedDays,
            totalDays = days,
            dateProgress = ev.dateProgress,
            txCount = ev.displayTxCount,
            photoCount = ev.photoCount,
            transactions = items,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EventDetailUiState(),
    )

    fun bindEvent(eventId: String) {
        boundId.value = eventId
    }
}
