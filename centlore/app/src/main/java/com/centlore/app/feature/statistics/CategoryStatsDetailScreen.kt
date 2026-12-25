package com.centlore.app.feature.statistics

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.observeLocalized
import com.centlore.app.core.model.toUiSnapshot
import com.centlore.app.feature.statistics.components.ExpressiveMonthlyLineChart
import com.centlore.app.feature.statistics.components.ExpressiveSectorPieChart
import com.centlore.app.feature.statistics.components.PieSectorUi
import com.centlore.app.feature.statistics.components.StackedSpectrumBar
import com.centlore.app.feature.statistics.components.resolveStatsSlotColor
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth
import javax.inject.Inject

data class CategoryStatsDetailUiState(
    val sliceName: String = "",
    val kind: StatsKindTab = StatsKindTab.EXPENSE,
    val period: StatsPeriodTab = StatsPeriodTab.MONTH,
    val dimension: StatsDimensionTab = StatsDimensionTab.BY_CATEGORY,
    val year: Int = YearMonth.now().year,
    val month: Int = YearMonth.now().monthValue,
    val glyph: GlyphKind = GlyphKind.DINING_BOWL,
    val tone: FlowerSemanticTone = FlowerSemanticTone.DINING,
    val totalCents: Long = 0L,
    val overallPercent: Int = 0,
    val subItemRanking: List<SubItemAtlasEntry> = emptyList(),
    val monthlyTrend: List<MonthlyBarPoint> = emptyList(),
)

@HiltViewModel
class CategoryStatsDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeLedgerDomainSnapshot: ObserveLedgerDomainSnapshotUseCase,
) : ViewModel() {

    private val kind: StatsKindTab = runCatching {
        StatsKindTab.valueOf(savedStateHandle["kind"] ?: StatsKindTab.EXPENSE.name)
    }.getOrDefault(StatsKindTab.EXPENSE)

    private val period: StatsPeriodTab = runCatching {
        StatsPeriodTab.valueOf(savedStateHandle["period"] ?: StatsPeriodTab.MONTH.name)
    }.getOrDefault(StatsPeriodTab.MONTH)

    private val dimension: StatsDimensionTab = runCatching {
        StatsDimensionTab.valueOf(savedStateHandle["dimension"] ?: StatsDimensionTab.BY_CATEGORY.name)
    }.getOrDefault(StatsDimensionTab.BY_CATEGORY)

    private val initialYear: Int = savedStateHandle["year"] ?: YearMonth.now().year
    private val initialMonth: Int = (savedStateHandle["month"] ?: YearMonth.now().monthValue).coerceIn(1, 12)
    private val sliceName: String = Uri.decode(savedStateHandle["sliceName"] ?: "")

    private val inspectedYm = MutableStateFlow(YearMonth.of(initialYear, initialMonth))
    private val initialDomain = observeLedgerDomainSnapshot.currentSnapshotOrDefault()

    private fun composeState(
        snap: com.centlore.app.core.model.LedgerSnapshot,
        selectedTrendYm: YearMonth,
    ): CategoryStatsDetailUiState {
        val anchorYm = YearMonth.of(initialYear, initialMonth)
        val scopedTxs = StatsAggregationEngine.scopedTransactions(snap, period, kind, anchorYm)
        val slices = StatsAggregationEngine.buildSlices(snap, scopedTxs, kind, dimension)
        val target = slices.firstOrNull { it.name == sliceName }
        val rawTrend = StatsAggregationEngine.buildSliceMonthlyTrend(
            snap = snap,
            kind = kind,
            dim = dimension,
            sliceName = sliceName,
            activeYm = anchorYm,
        )
        val interactiveTrend = rawTrend.map { pt ->
            pt.copy(isActive = pt.year == selectedTrendYm.year && pt.monthOrYearValue == selectedTrendYm.monthValue)
        }
        return CategoryStatsDetailUiState(
            sliceName = target?.name ?: sliceName,
            kind = kind,
            period = period,
            dimension = dimension,
            year = initialYear,
            month = initialMonth,
            glyph = target?.glyph ?: GlyphKind.DINING_BOWL,
            tone = target?.tone ?: FlowerSemanticTone.PRIMARY_CONTAINER,
            totalCents = target?.amountCents ?: 0L,
            overallPercent = target?.percent ?: 0,
            subItemRanking = target?.subItemRanking.orEmpty(),
            monthlyTrend = interactiveTrend,
        )
    }

    val uiState: StateFlow<CategoryStatsDetailUiState> = combine(
        observeLedgerDomainSnapshot.observeLocalized(),
        inspectedYm,
    ) { domainSnap, trendYm ->
        composeState(domainSnap.toUiSnapshot(), trendYm)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = composeState(initialDomain.toUiSnapshot(), YearMonth.of(initialYear, initialMonth)),
    )

    fun onInspectTrendMonth(pt: MonthlyBarPoint) {
        inspectedYm.value = YearMonth.of(pt.year, pt.monthOrYearValue.coerceIn(1, 12))
    }
}

@Composable
fun CategoryStatsDetailRoute(
    onBack: () -> Unit,
    onOpenSubItemBills: (
        kind: StatsKindTab,
        period: StatsPeriodTab,
        dimension: StatsDimensionTab,
        year: Int,
        month: Int,
        sliceName: String,
        subItemName: String,
    ) -> Unit,
    viewModel: CategoryStatsDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    CategoryStatsDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onSelectTrendPoint = viewModel::onInspectTrendMonth,
        onSubItemClick = { entry ->
            onOpenSubItemBills(
                uiState.kind,
                uiState.period,
                uiState.dimension,
                uiState.year,
                uiState.month,
                uiState.sliceName,
                entry.name,
            )
        },
    )
}

@Composable
fun CategoryStatsDetailScreen(
    uiState: CategoryStatsDetailUiState,
    onBack: () -> Unit,
    onSelectTrendPoint: (MonthlyBarPoint) -> Unit = {},
    onSubItemClick: (SubItemAtlasEntry) -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    var selectedSectorIdx by remember { mutableStateOf<Int?>(null) }

    val periodBadge = if (uiState.period == StatsPeriodTab.MONTH) {
        stringResource(R.string.ledger_calendar_year_month_format, uiState.year, uiState.month)
    } else {
        stringResource(R.string.stats_year_only_format, uiState.year)
    }

    val spectrumSegments = uiState.subItemRanking.map { entry ->
        resolveStatsSlotColor(entry.colorSlot) to entry.amountCents.toFloat()
    }
    val pieSectors = remember(uiState.subItemRanking) {
        uiState.subItemRanking.map { entry ->
            PieSectorUi(
                name = entry.name,
                amountCents = entry.amountCents,
                percent = entry.percent,
                colorSlot = entry.colorSlot,
            )
        }
    }

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            // 顶栏
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp),
            ) {
                CircleIconButton(
                    onClick = onBack,
                    contentDescription = stringResource(R.string.common_back),
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }

                Text(
                    text = uiState.sliceName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 56.dp),
                    style = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLow)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = periodBadge,
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1) 顶部总览主卡 + 100% 多色构成进度条
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(cs.primaryContainer)
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FlowerDiscIcon(
                            glyph = uiState.glyph,
                            tone = uiState.tone,
                            size = 48.dp,
                            iconSize = 21.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.stats_category_detail_total_label),
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.76f),
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = "¥ ${formatCentsGrouped(uiState.totalCents)}",
                                style = TextStyle(
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-1.0).sp,
                                    color = cs.onPrimaryContainer,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                        if (uiState.overallPercent > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(cs.surface.copy(alpha = 0.78f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.stats_category_share_overall_format, uiState.overallPercent),
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary,
                                        fontFeatureSettings = TABULAR_NUMS,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }
                    }

                    if (spectrumSegments.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.stats_category_spectrum_label),
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onPrimaryContainer.copy(alpha = 0.76f),
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                Text(
                                    text = "100%",
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = cs.primary,
                                        fontFeatureSettings = TABULAR_NUMS,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                            StackedSpectrumBar(
                                segments = spectrumSegments,
                                height = 14.dp,
                            )
                        }
                    }
                }

                // 2) 构成扇形图卡片（总和严格 100%，点按扇区高亮）
                if (pieSectors.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(cs.surfaceContainerLow)
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.stats_category_pie_title),
                                style = TextStyle(
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = stringResource(R.string.stats_category_pie_hint),
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    color = cs.onSurfaceVariant,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                        ExpressiveSectorPieChart(
                            sectors = pieSectors,
                            totalCents = uiState.totalCents,
                            selectedIndex = selectedSectorIdx,
                            onSelectSector = { selectedSectorIdx = it },
                        )
                    }
                }

                // 3) 月度趋势折线图卡片
                if (uiState.monthlyTrend.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(cs.surfaceContainerLow)
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.stats_category_line_title),
                            style = TextStyle(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        ExpressiveMonthlyLineChart(
                            points = uiState.monthlyTrend,
                            accentColor = cs.primary,
                            onSelectPoint = onSelectTrendPoint,
                        )
                    }
                }

                // 4) 可点击的细分排行列表（不显示次数、不展示相关账单明细，每项占比严格合计 100%，点击进入专属账单页）
                if (uiState.subItemRanking.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(cs.surfaceContainerLow)
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.stats_drilldown_empty),
                            style = TextStyle(fontSize = 13.5.sp, color = cs.onSurfaceVariant),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.stats_drilldown_ranking_title),
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = stringResource(R.string.stats_category_rank_tap_hint),
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.primary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            uiState.subItemRanking.forEachIndexed { idx, entry ->
                                val rowShape = contiguousGroupItemShape(idx, uiState.subItemRanking.size)
                                val slotColor = resolveStatsSlotColor(entry.colorSlot)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(rowShape)
                                        .background(cs.surfaceContainerLow)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button,
                                            onClick = { onSubItemClick(entry) },
                                        )
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(slotColor),
                                    )

                                    CategoryStickerBadge(
                                        glyph = entry.glyph,
                                        tone = entry.tone,
                                        stickerKind = entry.stickerKind,
                                        stickerValue = entry.stickerValue,
                                        size = 42.dp,
                                        iconSize = 19.dp,
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Bottom,
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.Bottom,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = entry.name,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = TextStyle(
                                                        fontSize = 14.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = cs.onSurface,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                    ),
                                                )
                                                Text(
                                                    text = "${entry.percent}%",
                                                    style = TextStyle(
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = slotColor,
                                                        fontFeatureSettings = TABULAR_NUMS,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                    ),
                                                )
                                            }
                                            Text(
                                                text = "¥ ${formatCentsGrouped(entry.amountCents)} ›",
                                                style = TextStyle(
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = cs.onSurface,
                                                    fontFeatureSettings = TABULAR_NUMS,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                ),
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(cs.surfaceContainer),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(entry.barFraction)
                                                    .height(6.dp)
                                                    .clip(CircleShape)
                                                    .background(slotColor),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "Category Detail Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "Category Detail Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun CategoryStatsDetailPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        CategoryStatsDetailScreen(
            uiState = CategoryStatsDetailUiState(
                sliceName = "餐饮美食",
                totalCents = 128_000L,
                overallPercent = 45,
                subItemRanking = listOf(
                    SubItemAtlasEntry("肯德基", 3, 51_200L, 40, 0.40f, 0, GlyphKind.DINING_BOWL, FlowerSemanticTone.DINING, "GLYPH", ""),
                    SubItemAtlasEntry("瑞幸咖啡", 5, 38_400L, 30, 0.30f, 1, GlyphKind.COFFEE, FlowerSemanticTone.DINING, "GLYPH", ""),
                    SubItemAtlasEntry("粉面", 4, 25_600L, 20, 0.20f, 2, GlyphKind.DINING_BOWL, FlowerSemanticTone.SHOPPING_AMBER, "GLYPH", ""),
                    SubItemAtlasEntry("早餐", 3, 12_800L, 10, 0.10f, 3, GlyphKind.DINING_BOWL, FlowerSemanticTone.SALAD_WECHAT, "GLYPH", ""),
                ),
                monthlyTrend = listOf(
                    MonthlyBarPoint(2026, 7, "7月", 0.5f, false, 88_000L),
                    MonthlyBarPoint(2026, 8, "8月", 0.7f, false, 104_000L),
                    MonthlyBarPoint(2026, 9, "9月", 0.6f, false, 95_000L),
                    MonthlyBarPoint(2026, 10, "10月", 0.85f, false, 132_000L),
                    MonthlyBarPoint(2026, 11, "11月", 0.78f, false, 116_000L),
                    MonthlyBarPoint(2026, 12, "12月", 0.82f, true, 128_000L, isCurrentPeriod = true),
                ),
            ),
            onBack = {},
        )
    }
}
