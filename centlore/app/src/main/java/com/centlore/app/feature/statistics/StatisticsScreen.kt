package com.centlore.app.feature.statistics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CentloreBottomBar
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.ConnectedExpressiveFilterGroup
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.MainTab
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.feature.statistics.components.ExpressiveMonthlyLineChart
import com.centlore.app.feature.statistics.components.StackedSpectrumBar
import com.centlore.app.feature.statistics.components.resolveStatsSlotColor

// 07_统计（对齐 2026-12-12 定稿 07_统计.png）：
// - 顶栏：「统计」+ 「月 | 年」切换胶囊 + 40dp 头像
// - 30dp 大圆角趋势卡（总支出 + 较上月胶囊 + 近 6 个月大圆角柱状图）
// - 「按分类 | 按事件」总额守恒双维度切换 + 构成排行连续列表
@Composable
fun StatisticsRoute(
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onOpenCategoryDetail: (
        kind: StatsKindTab,
        period: StatsPeriodTab,
        dimension: StatsDimensionTab,
        year: Int,
        month: Int,
        sliceName: String,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onTransactionClick: (String) -> Unit = {},
    onAvatarClick: () -> Unit,
    showBottomBar: Boolean = true,
    showTopAvatar: Boolean = true,
    viewModel: StatisticsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val allAttachments by viewModel.allTransactionAttachments.collectAsState()
    StatisticsScreen(
        uiState = uiState,
        allTransactionAttachments = allAttachments,
        onSelectPeriod = viewModel::onSelectPeriod,
        onSelectKind = viewModel::onSelectKind,
        onSelectDimension = viewModel::onSelectDimension,
        onStepPeriod = viewModel::onStepPeriod,
        onSelectBar = viewModel::onSelectBar,
        onSliceClick = { slice ->
            onOpenCategoryDetail(
                uiState.kind,
                uiState.period,
                uiState.dimension,
                uiState.activeYear,
                uiState.activeMonth,
                slice.name,
            )
        },
        onSelectTab = onSelectTab,
        onAddTransactionClick = onAddTransactionClick,
        onTransactionClick = onTransactionClick,
        onAvatarClick = onAvatarClick,
        showBottomBar = showBottomBar,
        showTopAvatar = showTopAvatar,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatisticsScreen(
    uiState: StatisticsUiState,
    allTransactionAttachments: List<TransactionAttachmentRecord> = emptyList(),
    onSelectPeriod: (StatsPeriodTab) -> Unit,
    onSelectKind: (StatsKindTab) -> Unit = {},
    onSelectDimension: (Int) -> Unit,
    onStepPeriod: (Int) -> Unit = {},
    onSelectBar: (MonthlyBarPoint) -> Unit = {},
    onSliceClick: (CategoryRankSliceUi) -> Unit = {},
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onTransactionClick: (String) -> Unit = {},
    onAvatarClick: () -> Unit,
    showBottomBar: Boolean = true,
    showTopAvatar: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var chartMode by remember { mutableStateOf(StatsTrendChartMode.LINE) }
    CentloreCanvas {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.stats_title),
                            style = TextStyle(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.8).sp,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )

                        // 月 | 年 切换胶囊
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceContainerLow)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            StatsPeriodTab.entries.forEach { tab ->
                                val active = tab == uiState.period
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) cs.surface else Color.Transparent)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Tab,
                                            onClick = { onSelectPeriod(tab) },
                                        )
                                        .padding(horizontal = 14.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = TextStyle(
                                            fontSize = 12.5.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) cs.onSurface else cs.onSurfaceVariant,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    if (showTopAvatar) {
                        CentloreUserAvatar(
                            avatarUri = uiState.avatarUri,
                            size = 40.dp,
                            frameKind = AvatarFrameKind.CIRCLE_TOP_BAR,
                            onClick = onAvatarClick,
                        )
                    } else {
                        Spacer(Modifier.size(40.dp))
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {

                // 支出 / 收入 分类切换胶囊 + 左右滑动切换月份提示
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surfaceContainerLow)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        StatsKindTab.entries.forEach { kTab ->
                            val active = kTab == uiState.kind
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) cs.primary else Color.Transparent)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Tab,
                                        onClick = { onSelectKind(kTab) },
                                    )
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = stringResource(kTab.labelRes),
                                    style = TextStyle(
                                        fontSize = 12.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) cs.onPrimary else cs.onSurfaceVariant,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.stats_swipe_month_hint),
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            color = cs.onSurfaceVariant.copy(alpha = 0.72f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }

                Spacer(Modifier.height(12.dp))

                // 6 个月柱状趋势卡片（支持在卡片上左右滑动直接切换上/下月）
                var accumulatedDragX by remember { mutableFloatStateOf(0f) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(cs.surfaceContainerLow)
                        .pointerInput(uiState.period, uiState.canStepPrev, uiState.canStepNext) {
                            detectHorizontalDragGestures(
                                onDragStart = { accumulatedDragX = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    accumulatedDragX += dragAmount
                                },
                                onDragEnd = {
                                    val thresholdPx = 56.dp.toPx()
                                    when {
                                        accumulatedDragX <= -thresholdPx && uiState.canStepNext -> {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStepPeriod(1)
                                        }
                                        accumulatedDragX >= thresholdPx && uiState.canStepPrev -> {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStepPeriod(-1)
                                        }
                                    }
                                    accumulatedDragX = 0f
                                },
                                onDragCancel = { accumulatedDragX = 0f },
                            )
                        }
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    val periodHeadline = when {
                        uiState.period == StatsPeriodTab.MONTH && uiState.kind == StatsKindTab.EXPENSE ->
                            stringResource(R.string.stats_period_month_expense_format, uiState.activeYear, uiState.activeMonth)
                        uiState.period == StatsPeriodTab.MONTH && uiState.kind == StatsKindTab.INCOME ->
                            stringResource(R.string.stats_period_month_income_format, uiState.activeYear, uiState.activeMonth)
                        uiState.kind == StatsKindTab.EXPENSE ->
                            stringResource(R.string.stats_period_year_expense_format, uiState.activeYear)
                        else ->
                            stringResource(R.string.stats_period_year_income_format, uiState.activeYear)
                    }
                    val deltaBadgeText = if (uiState.period == StatsPeriodTab.MONTH) {
                        stringResource(R.string.stats_delta_month_format, uiState.deltaPercentText)
                    } else {
                        stringResource(R.string.stats_delta_year_format, uiState.deltaPercentText)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "‹",
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .alpha(if (uiState.canStepPrev) 1f else 0.30f)
                                    .then(
                                        if (uiState.canStepPrev) {
                                            Modifier.clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                role = Role.Button,
                                                onClick = { onStepPeriod(-1) },
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                            )
                            Text(
                                text = periodHeadline,
                                style = TextStyle(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurfaceVariant,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = "›",
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .alpha(if (uiState.canStepNext) 1f else 0.30f)
                                    .then(
                                        if (uiState.canStepNext) {
                                            Modifier.clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                role = Role.Button,
                                                onClick = { onStepPeriod(1) },
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.primaryContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = deltaBadgeText,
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

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val animKey = uiState.activeYear * 100 + uiState.activeMonth
                        AnimatedContent(
                            targetState = Triple(animKey, uiState.kind, uiState.totalCents),
                            transitionSpec = {
                                val forward = targetState.first >= initialState.first
                                (slideInHorizontally(tween(200)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(180)))
                                    .togetherWith(slideOutHorizontally(tween(160)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(140)))
                            },
                            label = "stats_month_total_anim",
                        ) { (_, _, cents) ->
                            Text(
                                text = "¥ ${formatCentsGrouped(cents)}",
                                style = TextStyle(
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-1.2).sp,
                                    color = cs.onSurface,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }

                        // 折线图 | 柱状图 一键切换胶囊
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surface)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            listOf(StatsTrendChartMode.LINE, StatsTrendChartMode.BAR).forEach { mode ->
                                val active = chartMode == mode
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) cs.primaryContainer else Color.Transparent)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Tab,
                                            onClick = { chartMode = mode },
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = stringResource(mode.labelRes),
                                        style = TextStyle(
                                            fontSize = 11.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) cs.primary else cs.onSurfaceVariant,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    AnimatedContent(
                        targetState = chartMode,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "stats_trend_chart_mode",
                    ) { mode ->
                        if (mode == StatsTrendChartMode.LINE) {
                            ExpressiveMonthlyLineChart(
                                points = uiState.trendBars,
                                accentColor = cs.primary,
                                onSelectPoint = onSelectBar,
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(114.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                uiState.trendBars.forEachIndexed { idx, bar ->
                                    val animFrac by animateFloatAsState(
                                        targetValue = bar.heightFraction,
                                        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                        label = "stats_bar_$idx",
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .alpha(if (bar.isSelectable || bar.isActive) 1f else 0.42f)
                                            .then(
                                                if (bar.isSelectable) {
                                                    Modifier.clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        onClick = { onSelectBar(bar) },
                                                    )
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            contentAlignment = Alignment.BottomCenter,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .fillMaxHeight(animFrac)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (bar.isActive) cs.primary else cs.surfaceContainerHigh),
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = bar.label,
                                            style = TextStyle(
                                                fontSize = 11.5.sp,
                                                fontWeight = if (bar.isActive || bar.isCurrentPeriod) FontWeight.Bold else FontWeight.Medium,
                                                color = if (bar.isActive || bar.isCurrentPeriod) cs.primary else cs.onSurfaceVariant,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 3.dp)
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(if (bar.isCurrentPeriod) cs.primary else Color.Transparent),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // 按分类 | 按事件 总额守恒双维度切换
                ConnectedExpressiveFilterGroup(
                    options = StatsDimensionTab.entries.map { stringResource(it.labelRes) },
                    selectedIndex = uiState.dimension.ordinal,
                    onSelect = onSelectDimension,
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = stringResource(
                            when {
                                uiState.kind == StatsKindTab.INCOME && uiState.dimension == StatsDimensionTab.BY_CATEGORY ->
                                    R.string.stats_breakdown_income_category
                                uiState.kind == StatsKindTab.INCOME ->
                                    R.string.stats_breakdown_income_event
                                uiState.dimension == StatsDimensionTab.BY_CATEGORY ->
                                    R.string.stats_breakdown_category
                                else ->
                                    R.string.stats_breakdown_event
                            },
                        ),
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = stringResource(R.string.stats_drilldown_hint),
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }

                Spacer(Modifier.height(8.dp))

                if (uiState.slices.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(cs.surfaceContainerLow)
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.stats_empty_period),
                            style = TextStyle(
                                fontSize = 13.5.sp,
                                color = cs.onSurfaceVariant,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                } else {
                // 顶部 100% 多色构成总进度条
                val spectrumSegments = uiState.slices.map { slice ->
                    resolveStatsSlotColor(slice.colorSlot) to slice.amountCents.toFloat()
                }
                StackedSpectrumBar(
                    segments = spectrumSegments,
                    height = 12.dp,
                    modifier = Modifier.padding(bottom = 10.dp),
                )

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    uiState.slices.forEachIndexed { idx, item ->
                        val shape = contiguousGroupItemShape(idx, uiState.slices.size)
                        val barColor = resolveStatsSlotColor(item.colorSlot)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(cs.surfaceContainerLow)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onSliceClick(item) },
                                )
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FlowerDiscIcon(
                                glyph = item.glyph,
                                tone = item.tone,
                                size = 42.dp,
                                iconSize = 18.dp,
                                onClick = { onSliceClick(item) },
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
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        Text(
                                            text = item.name,
                                            style = TextStyle(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onSurface,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                        Text(
                                            text = "${item.percent}%",
                                            style = TextStyle(
                                                fontSize = 12.sp,
                                                color = cs.onSurfaceVariant,
                                                fontFeatureSettings = TABULAR_NUMS,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                    Text(
                                        text = "¥ ${formatCentsGrouped(item.amountCents)} ›",
                                        style = TextStyle(
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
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
                                            .fillMaxWidth(item.barFraction)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(barColor),
                                    )
                                }
                            }
                        }
                    }
                }
                }

                Spacer(Modifier.height(110.dp))
                }
            }

            if (showBottomBar) {
                CentloreBottomBar(
                    currentTab = MainTab.STATS,
                    onSelectTab = onSelectTab,
                    onAddClick = onAddTransactionClick,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "Statistics Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "Statistics Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun StatisticsScreenPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        StatisticsScreen(
            uiState = StatisticsUiState(
                totalCents = 248_600L,
                deltaPercentText = "-12%",
                trendBars = listOf(
                    MonthlyBarPoint(2026, 7, "7月", 0.45f, false),
                    MonthlyBarPoint(2026, 8, "8月", 0.62f, false),
                    MonthlyBarPoint(2026, 9, "9月", 0.54f, false),
                    MonthlyBarPoint(2026, 10, "10月", 0.78f, false),
                    MonthlyBarPoint(2026, 11, "11月", 0.85f, false),
                    MonthlyBarPoint(2026, 12, "12月", 0.70f, true, isCurrentPeriod = true),
                ),
                slices = listOf(
                    CategoryRankSliceUi(
                        name = "餐饮",
                        amountCents = 112_000L,
                        percent = 45,
                        barFraction = 0.45f,
                        glyph = com.centlore.app.core.model.GlyphKind.DINING_BOWL,
                        tone = com.centlore.app.core.model.FlowerSemanticTone.DINING,
                        colorSlot = 0,
                    ),
                    CategoryRankSliceUi(
                        name = "购物",
                        amountCents = 86_600L,
                        percent = 35,
                        barFraction = 0.35f,
                        glyph = com.centlore.app.core.model.GlyphKind.SHOPPING_BAG,
                        tone = com.centlore.app.core.model.FlowerSemanticTone.SHOPPING_AMBER,
                        colorSlot = 1,
                    ),
                    CategoryRankSliceUi(
                        name = "交通",
                        amountCents = 50_000L,
                        percent = 20,
                        barFraction = 0.20f,
                        glyph = com.centlore.app.core.model.GlyphKind.TRANSIT,
                        tone = com.centlore.app.core.model.FlowerSemanticTone.TRANSIT,
                        colorSlot = 2,
                    ),
                ),
            ),
            onSelectPeriod = {},
            onSelectDimension = {},
            onSelectTab = {},
            onAddTransactionClick = {},
            onAvatarClick = {},
        )
    }
}
