package com.centlore.app.feature.statistics

import com.centlore.app.core.locale.PresetTextLocalizer
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LedgerSnapshot
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.feature.ledger.resolveTransactionLocalDate
import com.centlore.app.feature.statistics.components.computeExactPercentages
import java.time.YearMonth

internal data class StatSplitUnit(
    val sourceTx: Transaction,
    val effectiveCents: Long,
    val itemName: String,
    val statsGroup: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val stickerKind: String,
    val stickerValue: String,
)

internal object StatsAggregationEngine {

    private val EN_MONTH_SHORT = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    fun formatMonthAxisLabel(month: Int): String {
        val m = month.coerceIn(1, 12)
        return if (PresetTextLocalizer.isEnglish()) EN_MONTH_SHORT[m - 1] else "${m}月"
    }

    fun formatYearAxisLabel(year: Int): String =
        if (PresetTextLocalizer.isEnglish()) "'${year % 100}" else "${year % 100}年"

    // 「有明细按明细算，无明细按主分类算」精准拆账引擎
    fun expandTransactionsForStats(txs: List<Transaction>): List<StatSplitUnit> {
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
                            val localizedGroup = PresetTextLocalizer.statsGroup(item.statsGroup.ifBlank { item.categoryName })
                            val localizedItem = PresetTextLocalizer.merchantProductName(
                                item.productId,
                                item.name.ifBlank { PresetTextLocalizer.categoryName(item.categoryId, item.categoryName) },
                            )
                            units += StatSplitUnit(
                                sourceTx = tx,
                                effectiveCents = eff,
                                itemName = localizedItem,
                                statsGroup = localizedGroup,
                                glyph = runCatching { GlyphKind.valueOf(item.glyphKey) }.getOrDefault(tx.glyph),
                                tone = runCatching { FlowerSemanticTone.valueOf(item.toneKey) }.getOrDefault(tx.tone),
                                stickerKind = item.stickerKind,
                                stickerValue = item.stickerValue,
                            )
                        }
                    }
                } else {
                    validItems.forEach { item ->
                        val localizedGroup = PresetTextLocalizer.statsGroup(item.statsGroup.ifBlank { item.categoryName })
                        val localizedItem = PresetTextLocalizer.merchantProductName(
                            item.productId,
                            item.name.ifBlank { PresetTextLocalizer.categoryName(item.categoryId, item.categoryName) },
                        )
                        units += StatSplitUnit(
                            sourceTx = tx,
                            effectiveCents = item.subtotalCents,
                            itemName = localizedItem,
                            statsGroup = localizedGroup,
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

    fun scopedTransactions(
        snap: LedgerSnapshot,
        period: StatsPeriodTab,
        kind: StatsKindTab,
        ym: YearMonth,
    ): List<Transaction> {
        val targetTxKind = if (kind == StatsKindTab.EXPENSE) TransactionKind.EXPENSE else TransactionKind.INCOME
        val allKindWithDate = snap.transactions
            .filter { it.kind == targetTxKind }
            .map { tx -> tx to resolveTransactionLocalDate(tx) }
        return if (period == StatsPeriodTab.MONTH) {
            allKindWithDate
                .filter { (_, d) -> d.year == ym.year && d.monthValue == ym.monthValue }
                .map { it.first }
        } else {
            allKindWithDate
                .filter { (_, d) -> d.year == ym.year }
                .map { it.first }
        }
    }

    fun buildSlices(
        snap: LedgerSnapshot,
        scopedTxs: List<Transaction>,
        kind: StatsKindTab,
        dim: StatsDimensionTab,
    ): List<CategoryRankSliceUi> {
        val total = scopedTxs.sumOf { it.amountCents }
        return if (dim == StatsDimensionTab.BY_CATEGORY) {
            buildCategorySlices(scopedTxs, kind, total)
        } else {
            buildEventSlices(scopedTxs, snap.resolvedEvents, total)
        }
    }

    private fun buildCategorySlices(
        txs: List<Transaction>,
        kind: StatsKindTab,
        total: Long,
    ): List<CategoryRankSliceUi> {
        val presetOrder = if (kind == StatsKindTab.EXPENSE) {
            listOf(
                Triple(PresetTextLocalizer.statsGroup("餐饮美食"), GlyphKind.DINING_BOWL, FlowerSemanticTone.DINING),
                Triple(PresetTextLocalizer.statsGroup("日常购物"), GlyphKind.SHOPPING_BAG, FlowerSemanticTone.SHOPPING_AMBER),
                Triple(PresetTextLocalizer.statsGroup("交通出行"), GlyphKind.TRANSIT, FlowerSemanticTone.TRANSIT),
                Triple(PresetTextLocalizer.statsGroup("厨房物品"), GlyphKind.DINING_BOWL, FlowerSemanticTone.DINING),
                Triple(PresetTextLocalizer.statsGroup("生活用品"), GlyphKind.HOUSE_HOME, FlowerSemanticTone.PRIMARY_CONTAINER),
                Triple(PresetTextLocalizer.statsGroup("生活缴费"), GlyphKind.HOUSE_HOME, FlowerSemanticTone.TRANSIT),
                Triple(PresetTextLocalizer.statsGroup("休闲玩乐"), GlyphKind.GAMEPAD_PLAY, FlowerSemanticTone.SALAD_WECHAT),
                Triple(PresetTextLocalizer.statsGroup("运动健康"), GlyphKind.FITNESS_DUMBBELL, FlowerSemanticTone.FITNESS_BANK),
                Triple(PresetTextLocalizer.statsGroup("人情往来"), GlyphKind.GIFT_SOCIAL, FlowerSemanticTone.DINING),
            )
        } else {
            listOf(
                Triple(PresetTextLocalizer.statsGroup("工资收入"), GlyphKind.DOLLAR_INCOME, FlowerSemanticTone.PRIMARY_CONTAINER),
                Triple(PresetTextLocalizer.statsGroup("理财收益"), GlyphKind.TREND_INVEST, FlowerSemanticTone.TRANSIT),
                Triple(PresetTextLocalizer.statsGroup("兼职副业"), GlyphKind.BRIEFCASE_WORK, FlowerSemanticTone.SALAD_WECHAT),
                Triple(PresetTextLocalizer.statsGroup("报销退款"), GlyphKind.RECEIPT_CHECK, FlowerSemanticTone.DINING),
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

        val sorted = allMeta
            .filter { (name, _, _) -> (grouped[name]?.sumOf { it.effectiveCents } ?: 0L) > 0L }
            .sortedByDescending { (name, _, _) -> grouped[name]?.sumOf { it.effectiveCents } ?: 0L }

        val amounts = sorted.map { (name, _, _) -> grouped[name]?.sumOf { it.effectiveCents } ?: 0L }
        val exactPercents = computeExactPercentages(amounts)

        return sorted.mapIndexed { idx, (name, glyph, tone) ->
            val unitList = grouped[name].orEmpty()
            val cents = amounts[idx]
            val bar = if (cents > 0L && total > 0L) {
                (cents.toFloat() / total.toFloat()).coerceIn(0.04f, 1.0f)
            } else {
                0.04f
            }
            CategoryRankSliceUi(
                name = name,
                amountCents = cents,
                percent = exactPercents[idx],
                barFraction = bar,
                glyph = glyph,
                tone = tone,
                colorSlot = idx % 8,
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
        val amounts = sorted.map { e -> e.value.sumOf { it.effectiveCents } }
        val total = amounts.sum().coerceAtLeast(1L)
        val exactPercents = computeExactPercentages(amounts)

        return sorted.mapIndexed { idx, (itemName, list) ->
            val cents = amounts[idx]
            val rep = list.firstOrNull { it.stickerKind != "GLYPH" && it.stickerValue.isNotBlank() } ?: list.first()
            SubItemAtlasEntry(
                name = itemName,
                count = list.size,
                amountCents = cents,
                percent = exactPercents[idx],
                barFraction = (cents.toFloat() / total.toFloat()).coerceIn(0.04f, 1f),
                colorSlot = idx % 8,
                glyph = rep.glyph,
                tone = rep.tone,
                stickerKind = rep.stickerKind,
                stickerValue = rep.stickerValue,
                transactions = list.map { it.sourceTx }.distinctBy { it.id },
            )
        }
    }

    private fun buildEventSlices(
        txs: List<Transaction>,
        events: List<LifeEvent>,
        total: Long,
    ): List<CategoryRankSliceUi> {
        val byEvent = txs.groupBy { it.eventId }
        val evMap = events.associateBy { it.id }
        val entries = byEvent.entries.sortedByDescending { e -> e.value.sumOf { it.amountCents } }
        val amounts = entries.map { e -> e.value.sumOf { it.amountCents } }
        val exactPercents = computeExactPercentages(amounts)

        return entries.mapIndexed { idx, (evId, list) ->
            val ev = evMap[evId]
            val cents = amounts[idx]
            val bar = if (cents > 0L && total > 0L) {
                (cents.toFloat() / total.toFloat()).coerceIn(0.04f, 1.0f)
            } else {
                0.04f
            }
            CategoryRankSliceUi(
                name = ev?.name ?: "我的日常",
                amountCents = cents,
                percent = exactPercents[idx],
                barFraction = bar,
                glyph = ev?.glyph ?: GlyphKind.DAILY_JOURNAL,
                tone = ev?.tone ?: FlowerSemanticTone.PRIMARY_CONTAINER,
                colorSlot = idx % 8,
                transactions = list,
                subItemRanking = buildSubItemAtlasFromUnits(expandTransactionsForStats(list)),
            )
        }
    }

    /**
     * 计算指定分类/事件在近 6 个月（截至 activeYm）的月度金额折线序列。
     */
    fun buildSliceMonthlyTrend(
        snap: LedgerSnapshot,
        kind: StatsKindTab,
        dim: StatsDimensionTab,
        sliceName: String,
        activeYm: YearMonth,
    ): List<MonthlyBarPoint> {
        val targetTxKind = if (kind == StatsKindTab.EXPENSE) TransactionKind.EXPENSE else TransactionKind.INCOME
        val currentYm = YearMonth.now()
        val windowMonths = (-5..0).map { offset -> activeYm.plusMonths(offset.toLong()) }
        val evNameById = snap.resolvedEvents.associate { it.id to it.name }

        val allKindWithDate = snap.transactions
            .filter { it.kind == targetTxKind }
            .map { tx -> tx to resolveTransactionLocalDate(tx) }

        val totals = windowMonths.map { ym ->
            val monthTxs = allKindWithDate
                .filter { (_, d) -> d.year == ym.year && d.monthValue == ym.monthValue }
                .map { it.first }
            if (dim == StatsDimensionTab.BY_CATEGORY) {
                expandTransactionsForStats(monthTxs)
                    .filter { it.statsGroup.ifBlank { it.itemName } == sliceName }
                    .sumOf { it.effectiveCents }
            } else {
                monthTxs
                    .filter { (evNameById[it.eventId] ?: "我的日常") == sliceName }
                    .sumOf { it.amountCents }
            }
        }
        val maxCents = totals.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        return windowMonths.mapIndexed { idx, m ->
            val cents = totals[idx]
            val frac = if (cents > 0L) (cents.toFloat() / maxCents.toFloat()).coerceIn(0.14f, 0.96f) else 0.08f
            MonthlyBarPoint(
                year = m.year,
                monthOrYearValue = m.monthValue,
                label = formatMonthAxisLabel(m.monthValue),
                amountCents = cents,
                heightFraction = frac,
                isActive = m == activeYm,
                isCurrentPeriod = m == currentYm,
                isSelectable = true,
            )
        }
    }
}
