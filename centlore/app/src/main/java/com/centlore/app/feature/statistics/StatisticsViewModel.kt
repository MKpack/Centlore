package com.centlore.app.feature.statistics

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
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
import java.time.LocalDate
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
    val deltaPercentText: String = "--",
    val totalCents: Long = 0L,
    val trendBars: List<MonthlyBarPoint> = emptyList(),
    val slices: List<CategoryRankSliceUi> = emptyList(),
)

private val STATS_MONTH_REGEX = Regex("(\\d{1,2})月")

class StatisticsViewModel(
    repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    private val periodTab = MutableStateFlow(StatsPeriodTab.MONTH)
    private val kindTab = MutableStateFlow(StatsKindTab.EXPENSE)
    private val dimensionTab = MutableStateFlow(StatsDimensionTab.BY_CATEGORY)
    private val activeYearMonth = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<StatisticsUiState> = combine(
        repository.snapshot,
        periodTab,
        kindTab,
        dimensionTab,
        activeYearMonth,
    ) { snap, period, kind, dim, ym ->
        val targetTxKind = if (kind == StatsKindTab.EXPENSE) {
            TransactionKind.EXPENSE
        } else {
            TransactionKind.INCOME
        }
        val today = LocalDate.now()

        fun resolveMonth(tx: Transaction): Int {
            return STATS_MONTH_REGEX.find(tx.dateGroupLabel)?.groupValues?.get(1)?.toIntOrNull()
                ?: today.monthValue
        }

        val allKindTxs = snap.transactions.filter { it.kind == targetTxKind }
        val scopedTxs = if (period == StatsPeriodTab.MONTH) {
            allKindTxs.filter { resolveMonth(it) == ym.monthValue }
        } else {
            allKindTxs
        }
        val rawTotal = scopedTxs.sumOf { it.amountCents }

        // 6 栏滚动窗口：始终以当前选中的月份/年份为主焦点，支持左右滑动或点击任意柱体自由切换
        val bars = if (period == StatsPeriodTab.MONTH) {
            val windowMonths = (-4..1).map { offset -> ym.plusMonths(offset.toLong()) }
            val totals = windowMonths.map { m ->
                allKindTxs.filter { resolveMonth(it) == m.monthValue }.sumOf { it.amountCents }
            }
            val maxCents = totals.maxOrNull()?.coerceAtLeast(1L) ?: 1L
            windowMonths.mapIndexed { idx, m ->
                val cents = totals[idx]
                val frac = if (cents > 0L) {
                    (cents.toFloat() / maxCents.toFloat()).coerceIn(0.16f, 0.96f)
                } else {
                    0.10f
                }
                MonthlyBarPoint(
                    year = m.year,
                    monthOrYearValue = m.monthValue,
                    label = "${m.monthValue}月",
                    heightFraction = frac,
                    isActive = m == ym,
                )
            }
        } else {
            val years = ((ym.year - 4)..(ym.year + 1)).toList()
            val curYear = today.year
            val yearTotals = years.map { y ->
                if (y == curYear) allKindTxs.sumOf { it.amountCents } else 0L
            }
            val maxYearCents = yearTotals.maxOrNull()?.coerceAtLeast(1L) ?: 1L
            years.mapIndexed { idx, y ->
                val cents = yearTotals[idx]
                val frac = if (cents > 0L) {
                    (cents.toFloat() / maxYearCents.toFloat()).coerceIn(0.16f, 0.96f)
                } else {
                    0.10f
                }
                MonthlyBarPoint(
                    year = y,
                    monthOrYearValue = y,
                    label = "${y % 100}年",
                    heightFraction = frac,
                    isActive = y == ym.year,
                )
            }
        }

        val slices = if (dim == StatsDimensionTab.BY_CATEGORY) {
            buildCategorySlices(scopedTxs, kind, rawTotal)
        } else {
            buildEventSlices(scopedTxs, snap.resolvedEvents, rawTotal)
        }

        val prevMonthTotal = allKindTxs
            .filter { resolveMonth(it) == ym.minusMonths(1).monthValue }
            .sumOf { it.amountCents }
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

        StatisticsUiState(
            avatarUri = snap.userProfile.avatarUri,
            period = period,
            kind = kind,
            dimension = dim,
            activeYear = ym.year,
            activeMonth = ym.monthValue,
            deltaPercentText = deltaText,
            totalCents = rawTotal,
            trendBars = bars,
            slices = slices,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatisticsUiState(),
    )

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

        val grouped = txs.groupBy { it.statsGroup.ifBlank { it.categoryName } }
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
            (grouped[name]?.sumOf { it.amountCents } ?: 0L) > 0L
        }
        val maxAmount = nonZeroOrPreset.maxOfOrNull { (k, _, _) ->
            grouped[k]?.sumOf { it.amountCents } ?: 0L
        }?.coerceAtLeast(1L) ?: 1L

        return nonZeroOrPreset
            .sortedByDescending { (name, _, _) -> grouped[name]?.sumOf { it.amountCents } ?: 0L }
            .mapIndexed { idx, (name, glyph, tone) ->
                val list = grouped[name].orEmpty()
                val cents = list.sumOf { it.amountCents }
                val pct = if (total > 0L) ((cents * 100.0) / total).roundToInt() else 0
                val bar = if (cents > 0L) {
                    ((cents.toFloat() / maxAmount.toFloat()) * 0.86f).coerceIn(0.10f, 0.92f)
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
                    transactions = list,
                    subItemRanking = buildSubItemAtlas(list),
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
            val bar = ((cents.toFloat() / maxAmount.toFloat()) * 0.86f).coerceIn(0.12f, 0.92f)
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
        val cur = activeYearMonth.value
        activeYearMonth.value = if (periodTab.value == StatsPeriodTab.MONTH) {
            cur.plusMonths(delta.toLong())
        } else {
            cur.plusYears(delta.toLong())
        }
    }

    fun onSelectBar(bar: MonthlyBarPoint) {
        activeYearMonth.value = if (periodTab.value == StatsPeriodTab.MONTH) {
            YearMonth.of(bar.year, bar.monthOrYearValue.coerceIn(1, 12))
        } else {
            YearMonth.of(bar.year, activeYearMonth.value.monthValue)
        }
    }
}
