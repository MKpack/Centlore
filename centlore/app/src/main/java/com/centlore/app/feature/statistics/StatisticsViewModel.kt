package com.centlore.app.feature.statistics

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.TransactionKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.math.roundToInt

enum class StatsPeriodTab(@StringRes val labelRes: Int) {
    MONTH(R.string.stats_period_month),
    YEAR(R.string.stats_period_year),
}

enum class StatsDimensionTab(@StringRes val labelRes: Int) {
    BY_CATEGORY(R.string.stats_dim_category),
    BY_EVENT(R.string.stats_dim_event),
}

data class MonthlyBarPoint(
    val label: String,
    val heightFraction: Float,
    val isActive: Boolean,
)

data class CategoryRankSliceUi(
    val name: String,
    val amountCents: Long,
    val percent: Int,
    val barFraction: Float,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val colorSlot: Int,
)

data class StatisticsUiState(
    val avatarUri: String? = null,
    val period: StatsPeriodTab = StatsPeriodTab.MONTH,
    val dimension: StatsDimensionTab = StatsDimensionTab.BY_CATEGORY,
    val periodTitle: String = "2026年11月 · 总支出",
    val deltaText: String = "较上月 -8.4%",
    val totalCents: Long = 0L,
    val trendBars: List<MonthlyBarPoint> = emptyList(),
    val slices: List<CategoryRankSliceUi> = emptyList(),
)

class StatisticsViewModel(
    repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    private val periodTab = MutableStateFlow(StatsPeriodTab.MONTH)
    private val dimensionTab = MutableStateFlow(StatsDimensionTab.BY_CATEGORY)
    private val selectedBarIndex = MutableStateFlow(5)

    val uiState: StateFlow<StatisticsUiState> = combine(
        repository.snapshot,
        periodTab,
        dimensionTab,
        selectedBarIndex,
    ) { snap, period, dim, activeIdx ->
        val monthExpenses = snap.transactions.filter {
            it.inCurrentMonth && it.kind == TransactionKind.EXPENSE
        }
        val total = monthExpenses.sumOf { it.amountCents }

        val bars = if (period == StatsPeriodTab.MONTH) {
            listOf("6月" to 0.62f, "7月" to 0.78f, "8月" to 0.56f, "9月" to 0.94f, "10月" to 0.88f, "11月" to 0.76f)
        } else {
            listOf("21年" to 0.55f, "22年" to 0.68f, "23年" to 0.74f, "24年" to 0.86f, "25年" to 0.92f, "26年" to 0.80f)
        }.mapIndexed { idx, (lbl, frac) ->
            MonthlyBarPoint(label = lbl, heightFraction = frac, isActive = idx == activeIdx)
        }

        val slices = if (dim == StatsDimensionTab.BY_CATEGORY) {
            val orderMeta = listOf(
                Triple("餐饮美食", GlyphKind.COFFEE, FlowerSemanticTone.DINING),
                Triple("日常购物", GlyphKind.SHOPPING_BAG, FlowerSemanticTone.SHOPPING_AMBER),
                Triple("交通出行", GlyphKind.TRANSIT, FlowerSemanticTone.TRANSIT),
                Triple("居住生活", GlyphKind.HOUSE_HOME, FlowerSemanticTone.PRIMARY_CONTAINER),
            )
            val grouped = monthExpenses.groupBy { it.statsGroup }
            val maxAmount = orderMeta.maxOfOrNull { (k, _, _) ->
                grouped[k]?.sumOf { it.amountCents } ?: 0L
            }?.coerceAtLeast(1L) ?: 1L
            orderMeta.mapIndexed { idx, (name, glyph, tone) ->
                val cents = grouped[name]?.sumOf { it.amountCents } ?: 0L
                val pct = if (total > 0L) ((cents * 100.0) / total).roundToInt() else 0
                val bar = ((cents.toFloat() / maxAmount.toFloat()) * 0.82f).coerceIn(0.12f, 0.92f)
                CategoryRankSliceUi(name, cents, pct, bar, glyph, tone, idx)
            }
        } else {
            val byEvent = monthExpenses.groupBy { it.eventId }
            val evMap = snap.resolvedEvents.associateBy { it.id }
            val entries = byEvent.entries.sortedByDescending { e -> e.value.sumOf { it.amountCents } }
            val maxAmount = entries.firstOrNull()?.value?.sumOf { it.amountCents }?.coerceAtLeast(1L) ?: 1L
            entries.mapIndexed { idx, (evId, txs) ->
                val ev = evMap[evId]
                val cents = txs.sumOf { it.amountCents }
                val pct = if (total > 0L) ((cents * 100.0) / total).roundToInt() else 0
                val bar = ((cents.toFloat() / maxAmount.toFloat()) * 0.82f).coerceIn(0.14f, 0.92f)
                CategoryRankSliceUi(
                    name = ev?.name ?: "我的日常",
                    amountCents = cents,
                    percent = pct,
                    barFraction = bar,
                    glyph = ev?.glyph ?: GlyphKind.SPARKLE_STAR,
                    tone = ev?.tone ?: FlowerSemanticTone.PRIMARY_CONTAINER,
                    colorSlot = idx % 4,
                )
            }
        }

        StatisticsUiState(
            avatarUri = snap.userProfile.avatarUri,
            period = period,
            dimension = dim,
            periodTitle = if (period == StatsPeriodTab.MONTH) "2026年11月 · 总支出" else "2026年 · 年度总支出",
            deltaText = if (period == StatsPeriodTab.MONTH) "较上月 -8.4%" else "较去年 -3.2%",
            totalCents = if (period == StatsPeriodTab.MONTH) total else total * 11L,
            trendBars = bars,
            slices = slices,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatisticsUiState(),
    )

    fun onSelectPeriod(tab: StatsPeriodTab) {
        periodTab.value = tab
    }

    fun onSelectDimension(index: Int) {
        dimensionTab.value = StatsDimensionTab.entries.getOrElse(index) { StatsDimensionTab.BY_CATEGORY }
    }

    fun onSelectBar(index: Int) {
        selectedBarIndex.value = index
    }
}
