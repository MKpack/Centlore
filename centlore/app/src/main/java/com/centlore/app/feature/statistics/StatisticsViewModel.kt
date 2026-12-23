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
import kotlin.math.roundToInt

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

data class MonthlyBarPoint(
    val year: Int,
    val monthOrYearValue: Int,
    val label: String,
    val heightFraction: Float,
    val isActive: Boolean,
    val isCurrentPeriod: Boolean = false,
    val isSelectable: Boolean = true,
)

data class SubItemAtlasEntry(
    val name: String,
    val count: Int,
    val amountCents: Long,
    val barFraction: Float,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val stickerKind: String,
    val stickerValue: String,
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

private val STATS_MONTH_REGEX = Regex("(\\d{1,2})月")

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
        val scopedTxs = if (period == StatsPeriodTab.MONTH) {
            allKindWithDate
                .filter { (_, d) -> d.year == effectiveYm.year && d.monthValue == effectiveYm.monthValue }
                .map { it.first }
        } else {
            allKindWithDate
                .filter { (_, d) -> d.year == effectiveYm.year }
                .map { it.first }
        }
        val rawTotal = scopedTxs.sumOf { it.amountCents }

        val monthsWithAnyRecord = allDates
            .map { (_, d) -> YearMonth.of(d.year, d.monthValue) }
            .toSet()
        val yearsWithAnyRecord = allDates
            .map { (_, d) -> d.year }
            .toSet()

        // 6 栏滚动窗口：最旧止于 minYm，最新仅可选到当前月/年，未来及无记录柱体置灰不可点击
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
                    label = "${m.monthValue}月",
                    heightFraction = frac,
                    isActive = m == effectiveYm,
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
                    label = "${y % 100}年",
                    heightFraction = frac,
                    isActive = y == effectiveYm.year,
                    isCurrentPeriod = isCurrent,
                    isSelectable = isSelectable,
                )
            }
        }

        val slices = if (dim == StatsDimensionTab.BY_CATEGORY) {
            buildCategorySlices(scopedTxs, kind, rawTotal)
        } else {
            buildEventSlices(scopedTxs, snap.resolvedEvents, rawTotal)
        }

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
        observeLedgerDomainSnapshot(),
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

    private data class StatSplitUnit(
        val sourceTx: Transaction,
        val effectiveCents: Long,
        val itemName: String,
        val statsGroup: String,
        val glyph: GlyphKind,
        val tone: FlowerSemanticTone,
        val stickerKind: String,
        val stickerValue: String,
    )

    // 「有明细按明细算，无明细按主分类算」精准拆账引擎：
    // - 购物拆账含明细时：外部「购物」不再重复计数，按各商品二级分类归集；
    // - 明细小计 < 实付金额：差额自动归入父账单原分组兜底；
    // - 明细小计 > 实付金额（满减/优惠券）：按占比自动折算实付，确保汇总总额与实付 100% 守恒。
    private fun expandTransactionsForStats(txs: List<Transaction>): List<StatSplitUnit> {
        val units = mutableListOf<StatSplitUnit>()
        txs.forEach { tx ->
            val validItems = tx.items.filter { it.subtotalCents > 0L && it.statsGroup.isNotBlank() }
            if (validItems.isEmpty()) {
                units += StatSplitUnit(
                    sourceTx = tx,
                    effectiveCents = tx.amountCents,
                    itemName = tx.categoryName.ifBlank { tx.title },
                    statsGroup = tx.statsGroup.ifBlank { tx.categoryName },
                    glyph = tx.glyph,
                    tone = tx.tone,
                    stickerKind = tx.stickerKind,
                    stickerValue = tx.stickerValue,
                )
            } else {
                val itemsSum = validItems.sumOf { it.subtotalCents }
                if (itemsSum > tx.amountCents && tx.amountCents > 0L) {
                    val scaled = validItems.map { item ->
                        (item.subtotalCents * tx.amountCents) / itemsSum
                    }.toMutableList()
                    val rem = tx.amountCents - scaled.sum()
                    if (rem != 0L && scaled.isNotEmpty()) {
                        val maxIdx = validItems.indices.maxByOrNull { validItems[it].subtotalCents } ?: 0
                        scaled[maxIdx] = (scaled[maxIdx] + rem).coerceAtLeast(0L)
                    }
                    validItems.forEachIndexed { idx, item ->
                        val eff = scaled[idx]
                        if (eff > 0L) {
                            units += StatSplitUnit(
                                sourceTx = tx,
                                effectiveCents = eff,
                                itemName = item.name.ifBlank { item.categoryName },
                                statsGroup = item.statsGroup.ifBlank { item.categoryName },
                                glyph = runCatching { GlyphKind.valueOf(item.glyphKey) }.getOrDefault(tx.glyph),
                                tone = runCatching { FlowerSemanticTone.valueOf(item.toneKey) }.getOrDefault(tx.tone),
                                stickerKind = item.stickerKind,
                                stickerValue = item.stickerValue,
                            )
                        }
                    }
                } else {
                    validItems.forEach { item ->
                        units += StatSplitUnit(
                            sourceTx = tx,
                            effectiveCents = item.subtotalCents,
                            itemName = item.name.ifBlank { item.categoryName },
                            statsGroup = item.statsGroup.ifBlank { item.categoryName },
                            glyph = runCatching { GlyphKind.valueOf(item.glyphKey) }.getOrDefault(tx.glyph),
                            tone = runCatching { FlowerSemanticTone.valueOf(item.toneKey) }.getOrDefault(tx.tone),
                            stickerKind = item.stickerKind,
                            stickerValue = item.stickerValue,
                        )
                    }
                    val remainder = tx.amountCents - itemsSum
                    if (remainder > 0L) {
                        units += StatSplitUnit(
                            sourceTx = tx,
                            effectiveCents = remainder,
                            itemName = tx.categoryName.ifBlank { tx.title },
                            statsGroup = tx.statsGroup.ifBlank { tx.categoryName },
                            glyph = tx.glyph,
                            tone = tx.tone,
                            stickerKind = tx.stickerKind,
                            stickerValue = tx.stickerValue,
                        )
                    }
                }
            }
        }
        return units
    }

    private fun buildCategorySlices(
        txs: List<Transaction>,
        kind: StatsKindTab,
        total: Long,
    ): List<CategoryRankSliceUi> {
        val presetOrder = if (kind == StatsKindTab.EXPENSE) {
            listOf(
                Triple("餐饮美食", GlyphKind.DINING_BOWL, FlowerSemanticTone.DINING),
                Triple("日常购物", GlyphKind.SHOPPING_BAG, FlowerSemanticTone.SHOPPING_AMBER),
                Triple("交通出行", GlyphKind.TRANSIT, FlowerSemanticTone.TRANSIT),
                Triple("居住生活", GlyphKind.HOUSE_HOME, FlowerSemanticTone.PRIMARY_CONTAINER),
                Triple("休闲玩乐", GlyphKind.GAMEPAD_PLAY, FlowerSemanticTone.SALAD_WECHAT),
                Triple("运动健康", GlyphKind.FITNESS_DUMBBELL, FlowerSemanticTone.FITNESS_BANK),
                Triple("人情往来", GlyphKind.GIFT_SOCIAL, FlowerSemanticTone.DINING),
            )
        } else {
            listOf(
                Triple("工资收入", GlyphKind.DOLLAR_INCOME, FlowerSemanticTone.PRIMARY_CONTAINER),
                Triple("理财收益", GlyphKind.TREND_INVEST, FlowerSemanticTone.TRANSIT),
                Triple("兼职副业", GlyphKind.BRIEFCASE_WORK, FlowerSemanticTone.SALAD_WECHAT),
                Triple("报销退款", GlyphKind.RECEIPT_CHECK, FlowerSemanticTone.DINING),
            )
        }

        val splitUnits = expandTransactionsForStats(txs)
        val grouped = splitUnits.groupBy { it.statsGroup.ifBlank { it.itemName } }
        val extraKeys = grouped.keys.filter { key -> presetOrder.none { it.first == key } }
        val allMeta = presetOrder + extraKeys.map { key ->
            val sample = grouped[key]?.firstOrNull()
            Triple(
                key,
                sample?.glyph ?: if (kind == StatsKindTab.INCOME) GlyphKind.DOLLAR_INCOME else GlyphKind.COFFEE,
                sample?.tone ?: FlowerSemanticTone.PRIMARY_CONTAINER,
            )
        }

        val nonZeroOrPreset = allMeta.filter { (name, _, _) ->
            (grouped[name]?.sumOf { it.effectiveCents } ?: 0L) > 0L
        }
        val maxAmount = nonZeroOrPreset.maxOfOrNull { (k, _, _) ->
            grouped[k]?.sumOf { it.effectiveCents } ?: 0L
        }?.coerceAtLeast(1L) ?: 1L

        return nonZeroOrPreset
            .sortedByDescending { (name, _, _) -> grouped[name]?.sumOf { it.effectiveCents } ?: 0L }
            .mapIndexed { idx, (name, glyph, tone) ->
                val unitList = grouped[name].orEmpty()
                val cents = unitList.sumOf { it.effectiveCents }
                val pct = if (total > 0L) ((cents * 100.0) / total).roundToInt() else 0
                val bar = if (cents > 0L && total > 0L) {
                    (cents.toFloat() / total.toFloat()).coerceIn(0.06f, 1.0f)
                } else {
                    0.04f
                }
                CategoryRankSliceUi(
                    name = name,
                    amountCents = cents,
                    percent = pct,
                    barFraction = bar,
                    glyph = glyph,
                    tone = tone,
                    colorSlot = idx % 4,
                    transactions = unitList.map { it.sourceTx }.distinctBy { it.id },
                    subItemRanking = buildSubItemAtlasFromUnits(unitList),
                )
            }
    }

    private fun buildSubItemAtlasFromUnits(units: List<StatSplitUnit>): List<SubItemAtlasEntry> {
        if (units.isEmpty()) return emptyList()
        val grouped = units.groupBy { it.itemName }
        val sorted = grouped.entries.sortedWith(
            compareByDescending<Map.Entry<String, List<StatSplitUnit>>> { e -> e.value.sumOf { it.effectiveCents } }
                .thenByDescending { it.value.size },
        )
        val maxCents = sorted.firstOrNull()?.value?.sumOf { it.effectiveCents }?.coerceAtLeast(1L) ?: 1L
        return sorted.map { (itemName, list) ->
            val cents = list.sumOf { it.effectiveCents }
            val rep = list.firstOrNull { it.stickerKind != "GLYPH" && it.stickerValue.isNotBlank() } ?: list.first()
            SubItemAtlasEntry(
                name = itemName,
                count = list.size,
                amountCents = cents,
                barFraction = (cents.toFloat() / maxCents.toFloat()).coerceIn(0.12f, 1f),
                glyph = rep.glyph,
                tone = rep.tone,
                stickerKind = rep.stickerKind,
                stickerValue = rep.stickerValue,
            )
        }
    }

    // 聚合大类下的二级单品 / 品牌排行榜（按 categoryName 归并：如瑞幸咖啡、康师傅冰红茶、牛肉面等）
    private fun buildSubItemAtlas(txs: List<Transaction>): List<SubItemAtlasEntry> {
        if (txs.isEmpty()) return emptyList()
        val grouped = txs.groupBy { it.categoryName.ifBlank { it.title } }
        val sorted = grouped.entries.sortedWith(
            compareByDescending<Map.Entry<String, List<Transaction>>> { e -> e.value.sumOf { it.amountCents } }
                .thenByDescending { it.value.size },
        )
        val maxCents = sorted.firstOrNull()?.value?.sumOf { it.amountCents }?.coerceAtLeast(1L) ?: 1L
        return sorted.map { (itemName, list) ->
            val cents = list.sumOf { it.amountCents }
            val rep = list.firstOrNull { it.stickerKind != "GLYPH" && it.stickerValue.isNotBlank() } ?: list.first()
            SubItemAtlasEntry(
                name = itemName,
                count = list.size,
                amountCents = cents,
                barFraction = (cents.toFloat() / maxCents.toFloat()).coerceIn(0.12f, 1f),
                glyph = rep.glyph,
                tone = rep.tone,
                stickerKind = rep.stickerKind,
                stickerValue = rep.stickerValue,
            )
        }
    }

    private fun buildEventSlices(
        txs: List<Transaction>,
        events: List<com.centlore.app.core.model.LifeEvent>,
        total: Long,
    ): List<CategoryRankSliceUi> {
        val byEvent = txs.groupBy { it.eventId }
        val evMap = events.associateBy { it.id }
        val entries = byEvent.entries.sortedByDescending { e -> e.value.sumOf { it.amountCents } }
        val maxAmount = entries.firstOrNull()?.value?.sumOf { it.amountCents }?.coerceAtLeast(1L) ?: 1L
        return entries.mapIndexed { idx, (evId, list) ->
            val ev = evMap[evId]
            val cents = list.sumOf { it.amountCents }
            val pct = if (total > 0L) ((cents * 100.0) / total).roundToInt() else 0
            val bar = if (cents > 0L && total > 0L) {
                (cents.toFloat() / total.toFloat()).coerceIn(0.06f, 1.0f)
            } else {
                0.04f
            }
            CategoryRankSliceUi(
                name = ev?.name ?: "我的日常",
                amountCents = cents,
                percent = pct,
                barFraction = bar,
                glyph = ev?.glyph ?: GlyphKind.DAILY_JOURNAL,
                tone = ev?.tone ?: FlowerSemanticTone.PRIMARY_CONTAINER,
                colorSlot = idx % 4,
                transactions = list,
                subItemRanking = buildSubItemAtlas(list),
            )
        }
    }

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
