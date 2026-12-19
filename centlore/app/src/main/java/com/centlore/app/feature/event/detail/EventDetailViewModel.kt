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
    val eventId: String = "ev_default",
    val title: String = "我的日常",
    val dateLocationSubtitle: String = "常驻生活事件 · 每日日常归档",
    val glyph: GlyphKind = GlyphKind.DAILY_JOURNAL,
    val tone: FlowerSemanticTone = FlowerSemanticTone.WHITE_TRANSLUCENT,
    val spendCents: Long = 0L,
    val budgetCents: Long = 500_000L,
    val dailyAverageText: String = "¥ 0.0",
    val elapsedDays: Int = 1,
    val totalDays: Int = 30,
    val dateProgress: Float = 0f,
    val txCount: Int = 0,
    val photoCount: Int = 0,
    val transactions: List<Transaction> = emptyList(),
)

class EventDetailViewModel(
    repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    private val boundId = MutableStateFlow("ev_default")

    val uiState: StateFlow<EventDetailUiState> = combine(
        repository.snapshot,
        boundId,
    ) { snap, id ->
        val ev = snap.resolvedEvents.firstOrNull { it.id == id }
            ?: snap.resolvedEvents.firstOrNull()
            ?: return@combine EventDetailUiState()

        val days = ev.durationDays.coerceAtLeast(1)
        val avgYuan = (ev.spendCents.toDouble() / 100.0) / days.toDouble()
        val avgText = String.format(Locale.US, "¥ %.1f", avgYuan)

        val items = ev.eventTransactions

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
