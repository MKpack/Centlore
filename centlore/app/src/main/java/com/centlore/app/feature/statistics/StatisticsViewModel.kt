package com.centlore.app.feature.statistics

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LedgerSnapshot
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.core.model.observeLocalized
import com.centlore.app.core.model.toUiSnapshot
import com.centlore.app.feature.ledger.resolveTransactionLocalDate
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

enum class StatsPeriodTab(@StringRes val labelRes: Int) {
    MONTH(R.string.stats_period_month),
    YEAR(R.string.stats_period_year),
}

enum class StatsKindTab(@StringRes val labelRes: Int) {
    EXPENSE(R.string.stats_kind_expense),
    INCOME(R.string.stats_kind_income),
}

enum class StatsDimensionTab(@StringRes val labelRes: Int) {
    BY_CATEGORY(R.string.stats_dim_category),
    BY_EVENT(R.string.stats_dim_event),
}

enum class StatsTrendChartMode(@StringRes val labelRes: Int) {
    BAR(R.string.stats_chart_bar),
    LINE(R.string.stats_chart_line),
}

data class MonthlyBarPoint(
    val year: Int,
    val monthOrYearValue: Int,
    val label: String,
    val heightFraction: Float,
    val isActive: Boolean,
    val amountCents: Long = 0L,
    val isCurrentPeriod: Boolean = false,
    val isSelectable: Boolean = true,
)

data class SubItemAtlasEntry(
    val name: String,
    val count: Int,
    val amountCents: Long,
    val percent: Int = 0,
    val barFraction: Float,
    val colorSlot: Int = 0,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val stickerKind: String,
    val stickerValue: String,
    val transactions: List<Transaction> = emptyList(),
)

data class CategoryRankSliceUi(
    val name: String,
    val amountCents: Long,
    val percent: Int,
    val barFraction: Float,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val colorSlot: Int,
    val transactions: List<Transaction> = emptyList(),
    val subItemRanking: List<SubItemAtlasEntry> = emptyList(),
)

data class StatisticsUiState(
    val avatarUri: String? = null,
    val period: StatsPeriodTab = StatsPeriodTab.MONTH,
    val kind: StatsKindTab = StatsKindTab.EXPENSE,
    val dimension: StatsDimensionTab = StatsDimensionTab.BY_CATEGORY,
    val activeYear: Int = YearMonth.now().year,
    val activeMonth: Int = YearMonth.now().monthValue,
    val minYearMonth: YearMonth = YearMonth.now(),
    val maxSelectableYearMonth: YearMonth = YearMonth.now(),
    val canStepPrev: Boolean = false,
    val canStepNext: Boolean = false,
    val deltaPercentText: String = "--",
    val totalCents: Long = 0L,
    val trendBars: List<MonthlyBarPoint> = emptyList(),
    val slices: List<CategoryRankSliceUi> = emptyList(),
)

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    observeLedgerDomainSnapshot: ObserveLedgerDomainSnapshotUseCase,
) : ViewModel() {

    private val initialDomain = observeLedgerDomainSnapshot.currentSnapshotOrDefault()

    val allTransactionAttachments: StateFlow<List<TransactionAttachmentRecord>> =
        observeLedgerDomainSnapshot()
            .map { it.allAttachments }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.allAttachments)

    val categories: StateFlow<List<CategoryRecord>> =
        observeLedgerDomainSnapshot()
            .map { it.categories }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.categories)

    private val periodTab = MutableStateFlow(StatsPeriodTab.MONTH)
    private val kindTab = MutableStateFlow(StatsKindTab.EXPENSE)
    private val dimensionTab = MutableStateFlow(StatsDimensionTab.BY_CATEGORY)
    private val activeYearMonth = MutableStateFlow(YearMonth.now())

    private fun buildStatsState(
        snap: LedgerSnapshot,
        period: StatsPeriodTab,
        kind: StatsKindTab,
        dim: StatsDimensionTab,
        ym: YearMonth,
    ): StatisticsUiState {
        val targetTxKind = if (kind == StatsKindTab.EXPENSE) {
            TransactionKind.EXPENSE
        } else {
            TransactionKind.INCOME
        }
        val currentYm = YearMonth.now()

        val allDates = snap.transactions.map { tx -> tx to resolveTransactionLocalDate(tx) }
        val minYm = allDates
            .minOfOrNull { (_, d) -> YearMonth.of(d.year, d.monthValue) }
            ?.let { if (it.isAfter(currentYm)) currentYm else it }
            ?: currentYm

        val effectiveYm = when {
            ym.isBefore(minYm) -> minYm
            ym.isAfter(currentYm) -> currentYm
            else -> ym
        }

        val allKindWithDate = allDates.filter { (tx, _) -> tx.kind == targetTxKind }
        val scopedTxs = StatsAggregationEngine.scopedTransactions(snap, period, kind, effectiveYm)
        val rawTotal = scopedTxs.sumOf { it.amountCents }

        val monthsWithAnyRecord = allDates
            .map { (_, d) -> YearMonth.of(d.year, d.monthValue) }
            .toSet()
        val yearsWithAnyRecord = allDates
            .map { (_, d) -> d.year }
            .toSet()

        // 6 栏滚动窗口：同时支撑柱状图与月度折线图
        val bars = if (period == StatsPeriodTab.MONTH) {
            val windowMonths = (-4..1).map { offset -> effectiveYm.plusMonths(offset.toLong()) }
            val totals = windowMonths.map { m ->
                allKindWithDate
                    .filter { (_, d) -> d.year == m.year && d.monthValue == m.monthValue }
                    .sumOf { it.first.amountCents }
            }
            val maxCents = totals.maxOrNull()?.coerceAtLeast(1L) ?: 1L
            windowMonths.mapIndexed { idx, m ->
                val cents = totals[idx]
                val frac = if (cents > 0L) {
                    (cents.toFloat() / maxCents.toFloat()).coerceIn(0.16f, 0.96f)
                } else {
                    0.10f
                }
                val isCurrent = m == currentYm
                val isSelectable = !m.isBefore(minYm) && !m.isAfter(currentYm) && (m in monthsWithAnyRecord || isCurrent)
                MonthlyBarPoint(
                    year = m.year,
                    monthOrYearValue = m.monthValue,
                    label = StatsAggregationEngine.formatMonthAxisLabel(m.monthValue),
                    heightFraction = frac,
                    isActive = m == effectiveYm,
                    amountCents = cents,
                    isCurrentPeriod = isCurrent,
                    isSelectable = isSelectable,
                )
            }
        } else {
            val years = ((effectiveYm.year - 4)..(effectiveYm.year + 1)).toList()
            val yearTotals = years.map { y ->
                allKindWithDate.filter { (_, d) -> d.year == y }.sumOf { it.first.amountCents }
            }
            val maxYearCents = yearTotals.maxOrNull()?.coerceAtLeast(1L) ?: 1L
            years.mapIndexed { idx, y ->
                val cents = yearTotals[idx]
                val frac = if (cents > 0L) {
                    (cents.toFloat() / maxYearCents.toFloat()).coerceIn(0.16f, 0.96f)
                } else {
                    0.10f
                }
                val isCurrent = y == currentYm.year
                val isSelectable = y in minYm.year..currentYm.year && (y in yearsWithAnyRecord || isCurrent)
                MonthlyBarPoint(
                    year = y,
                    monthOrYearValue = y,
                    label = StatsAggregationEngine.formatYearAxisLabel(y),
                    heightFraction = frac,
                    isActive = y == effectiveYm.year,
                    amountCents = cents,
                    isCurrentPeriod = isCurrent,
                    isSelectable = isSelectable,
                )
            }
        }

        val slices = StatsAggregationEngine.buildSlices(snap, scopedTxs, kind, dim)

        val prevYm = effectiveYm.minusMonths(1)
        val prevMonthTotal = allKindWithDate
            .filter { (_, d) -> d.year == prevYm.year && d.monthValue == prevYm.monthValue }
            .sumOf { it.first.amountCents }
        val deltaText = when {
            period == StatsPeriodTab.YEAR -> "--"
            prevMonthTotal > 0L && rawTotal > 0L -> {
                val pct = ((rawTotal - prevMonthTotal) * 100.0) / prevMonthTotal
                val sign = if (pct >= 0) "+" else ""
                String.format("%s%.1f%%", sign, pct)
            }
            rawTotal == 0L -> "0.0%"
            else -> "--"
        }

        val canStepPrev = if (period == StatsPeriodTab.MONTH) {
            effectiveYm.isAfter(minYm)
        } else {
            effectiveYm.year > minYm.year
        }
        val canStepNext = if (period == StatsPeriodTab.MONTH) {
            effectiveYm.isBefore(currentYm)
        } else {
            effectiveYm.year < currentYm.year
        }

        return StatisticsUiState(
            avatarUri = snap.userProfile.avatarUri,
            period = period,
            kind = kind,
            dimension = dim,
            activeYear = effectiveYm.year,
            activeMonth = effectiveYm.monthValue,
            minYearMonth = minYm,
            maxSelectableYearMonth = currentYm,
            canStepPrev = canStepPrev,
            canStepNext = canStepNext,
            deltaPercentText = deltaText,
            totalCents = rawTotal,
            trendBars = bars,
            slices = slices,
        )
    }

    val uiState: StateFlow<StatisticsUiState> = combine(
        observeLedgerDomainSnapshot.observeLocalized(),
        periodTab,
        kindTab,
        dimensionTab,
        activeYearMonth,
    ) { domainSnap, period, kind, dim, ym ->
        buildStatsState(domainSnap.toUiSnapshot(), period, kind, dim, ym)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = buildStatsState(
            snap = initialDomain.toUiSnapshot(),
            period = StatsPeriodTab.MONTH,
            kind = StatsKindTab.EXPENSE,
            dim = StatsDimensionTab.BY_CATEGORY,
            ym = YearMonth.now(),
        ),
    )

    fun onSelectPeriod(tab: StatsPeriodTab) {
        periodTab.value = tab
    }

    fun onSelectKind(tab: StatsKindTab) {
        kindTab.value = tab
    }

    fun onSelectDimension(index: Int) {
        dimensionTab.value = StatsDimensionTab.entries.getOrElse(index) { StatsDimensionTab.BY_CATEGORY }
    }

    fun onStepPeriod(delta: Int) {
        val state = uiState.value
        val cur = YearMonth.of(state.activeYear, state.activeMonth)
        val candidate = if (periodTab.value == StatsPeriodTab.MONTH) {
            cur.plusMonths(delta.toLong())
        } else {
            cur.plusYears(delta.toLong())
        }
        val clamped = when {
            candidate.isBefore(state.minYearMonth) -> state.minYearMonth
            candidate.isAfter(state.maxSelectableYearMonth) -> state.maxSelectableYearMonth
            else -> candidate
        }
        activeYearMonth.value = clamped
    }

    fun onSelectBar(bar: MonthlyBarPoint) {
        if (!bar.isSelectable) return
        val state = uiState.value
        val candidate = if (periodTab.value == StatsPeriodTab.MONTH) {
            YearMonth.of(bar.year, bar.monthOrYearValue.coerceIn(1, 12))
        } else {
            YearMonth.of(bar.year, state.activeMonth.coerceIn(1, 12))
        }
        if (candidate.isBefore(state.minYearMonth) || candidate.isAfter(state.maxSelectableYearMonth)) return
        activeYearMonth.value = candidate
    }
}
