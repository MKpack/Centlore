package com.centlore.app.feature.statistics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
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
import com.centlore.app.feature.statistics.components.resolveStatsSlotColor

// 07_统计（对齐 2026-12-12 定稿 07_统计.png）：
// - 顶栏：「统计」+ 「月 | 年」切换胶囊 + 40dp 头像
// - 30dp 大圆角趋势卡（总支出 + 较上月胶囊 + 近 6 个月大圆角柱状图）
// - 「按分类 | 按事件」总额守恒双维度切换 + 构成排行连续列表
@Composable
fun StatisticsRoute(
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onAvatarClick: () -> Unit,
    showBottomBar: Boolean = true,
    showTopAvatar: Boolean = true,
    viewModel: StatisticsViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    StatisticsScreen(
        uiState = uiState,
        onSelectPeriod = viewModel::onSelectPeriod,
        onSelectDimension = viewModel::onSelectDimension,
        onSelectBar = viewModel::onSelectBar,
        onSelectTab = onSelectTab,
        onAddTransactionClick = onAddTransactionClick,
        onAvatarClick = onAvatarClick,
        showBottomBar = showBottomBar,
        showTopAvatar = showTopAvatar,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatisticsScreen(
    uiState: StatisticsUiState,
    onSelectPeriod: (StatsPeriodTab) -> Unit,
    onSelectDimension: (Int) -> Unit,
    onSelectBar: (Int) -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onAvatarClick: () -> Unit,
    showBottomBar: Boolean = true,
    showTopAvatar: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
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

                // 6 个月柱状趋势卡片
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(cs.surfaceContainerLow)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = uiState.periodTitle,
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                color = cs.onSurfaceVariant,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.primaryContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = uiState.deltaText,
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

                    Text(
                        text = "¥ ${formatCentsGrouped(uiState.totalCents)}",
                        style = TextStyle(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-1.2).sp,
                            color = cs.onSurface,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )

                    Spacer(Modifier.height(18.dp))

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
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onSelectBar(idx) },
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
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = bar.label,
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        fontWeight = if (bar.isActive) FontWeight.Bold else FontWeight.Medium,
                                        color = if (bar.isActive) cs.primary else cs.onSurfaceVariant,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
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
                            if (uiState.dimension == StatsDimensionTab.BY_CATEGORY) {
                                R.string.stats_breakdown_category
                            } else {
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
                        text = stringResource(R.string.stats_total_reconcile_format, formatCentsGrouped(uiState.totalCents)),
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = cs.onSurfaceVariant,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }

                Spacer(Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    uiState.slices.forEachIndexed { idx, item ->
                        val shape = contiguousGroupItemShape(idx, uiState.slices.size)
                        val barColor = resolveStatsSlotColor(item.colorSlot)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(cs.surfaceContainerLow)
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FlowerDiscIcon(
                                glyph = item.glyph,
                                tone = item.tone,
                                size = 42.dp,
                                iconSize = 18.dp,
                                onClick = {},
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
                                        text = "¥ ${formatCentsGrouped(item.amountCents)}",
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
