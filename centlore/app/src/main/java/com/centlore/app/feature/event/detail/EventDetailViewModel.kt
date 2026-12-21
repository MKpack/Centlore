package com.centlore.app.feature.event.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Locale
import kotlin.math.roundToInt

data class EventDetailUiState(
    val eventId: String = "ev_default",
    val title: String = "我的日常",
    val dateLocationSubtitle: String = "",
    val glyph: GlyphKind = GlyphKind.DAILY_JOURNAL,
    val tone: FlowerSemanticTone = FlowerSemanticTone.WHITE_TRANSLUCENT,
    val spendCents: Long = 0L,
    val dailyAverageCents: Long = 0L,
    val topCategoryName: String = "",
    val topCategoryPercent: Int = 0,
    val budgetCents: Long = 500_000L,
    val dailyAverageText: String = "¥ 0.00",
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

        val items = ev.eventTransactions
        val expenseTxs = items.filter { it.kind == TransactionKind.EXPENSE && it.amountCents > 0L }
        val activeDays = if (ev.isDefault) {
            ev.elapsedDays.coerceAtLeast(1)
        } else {
            expenseTxs.map { it.dateGroupLabel }.distinct().size.coerceAtLeast(1)
        }
        val dailyAvgCents = if (ev.spendCents > 0L) ev.spendCents / activeDays else 0L
        val avgText = String.format(Locale.US, "¥ %.2f", dailyAvgCents / 100.0)

        // 计算事件内真实最大开销去向（优先按拆账明细归类，无明细按主分类分组）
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
        val topEntry = groupSums.entries.maxByOrNull { it.value }
        val topCatName = topEntry?.key.orEmpty()
        val topCatPct = if (topEntry != null && ev.spendCents > 0L) {
            ((topEntry.value * 100.0) / ev.spendCents).roundToInt().coerceIn(1, 100)
        } else {
            0
        }

        val days = ev.durationDays.coerceAtLeast(1)

        EventDetailUiState(
            eventId = ev.id,
            title = ev.name,
            dateLocationSubtitle = ev.dateLocationSubtitle,
            glyph = ev.glyph,
            tone = FlowerSemanticTone.WHITE_TRANSLUCENT,
            spendCents = ev.spendCents,
            dailyAverageCents = dailyAvgCents,
            topCategoryName = topCatName,
            topCategoryPercent = topCatPct,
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
