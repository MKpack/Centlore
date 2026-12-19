package com.centlore.app.feature.event.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreWavyProgress
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ConnectedExpressiveFilterGroup
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.SplitAmountText
import com.centlore.app.core.designsystem.component.TicketNotchCard
import com.centlore.app.core.designsystem.component.TransactionRowItem
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.theme.LocalCentloreSemanticPalettes
import com.centlore.app.core.designsystem.theme.centloreSharedEventBadge
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.LifeEvent

// 08_事件详情（对齐 2026-12-12 15:52 定稿 08_事件详情.png）：
// - 日期波浪进度条票根总览（持续时长 7 / 7 天 + 影像回忆 18 张 2 项票根胶囊）
// - 「回忆 | 账目 | 统计」三视图挤压切换
// - 影像缩略图横排 + 事件账目时间线 + 底部固定「+ 记一笔到此事件」主按钮
@Composable
fun EventDetailRoute(
    eventId: String,
    initialSubTab: Int = 1,
    onBack: () -> Unit,
    onRecordIntoEvent: (String) -> Unit,
    onTransactionClick: (String) -> Unit = {},
    viewModel: EventDetailViewModel = viewModel(),
) {
    androidx.compose.runtime.LaunchedEffect(eventId) {
        viewModel.bindEvent(eventId)
    }
    val uiState by viewModel.uiState.collectAsState()
    EventDetailScreen(
        uiState = uiState,
        initialSubTab = initialSubTab,
        onBack = onBack,
        onRecordIntoEvent = { onRecordIntoEvent(uiState.eventId) },
        onTransactionClick = onTransactionClick,
    )
}

@Composable
fun EventDetailScreen(
    uiState: EventDetailUiState,
    initialSubTab: Int = 1,
    onBack: () -> Unit,
    onRecordIntoEvent: () -> Unit,
    onTransactionClick: (String) -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalCentloreSemanticPalettes.current.isDark
    val stubBg = if (isDark) cs.surface.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.62f)
    var selectedSubTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab.coerceIn(0, 2)) }

    CentloreCanvas {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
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
                    CircleIconButton(onClick = onBack, contentDescription = stringResource(R.string.common_back)) {
                        ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                    }
                    Text(
                        text = stringResource(R.string.event_detail_title),
                        style = TextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    CircleIconButton(onClick = {}, contentDescription = stringResource(R.string.common_more_actions)) {
                        VerticalMoreDotsIcon(tint = cs.onSurface)
                    }
                }

                // 无预算物理票根卡（记录笔数 / 日均花销 / 影像回忆）
                TicketNotchCard(
                    cornerRadius = 30.dp,
                    notchRadius = 11.dp,
                    upperContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FlowerDiscIcon(
                                glyph = uiState.glyph,
                                tone = FlowerSemanticTone.WHITE_TRANSLUCENT,
                                size = 50.dp,
                                iconSize = 22.dp,
                                modifier = Modifier.centloreSharedEventBadge(uiState.eventId),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = uiState.title,
                                    style = TextStyle(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-0.5).sp,
                                        color = cs.onPrimaryContainer,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                Text(
                                    text = uiState.dateLocationSubtitle,
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        SplitAmountText(
                            cents = uiState.spendCents,
                            currencySize = 18.sp,
                            wholeSize = 40.sp,
                            decimalSize = 20.sp,
                        )

                        Spacer(Modifier.height(10.dp))

                        CentloreWavyProgress(
                            targetProgress = uiState.dateProgress,
                        )
                    },
                    lowerContent = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            EventStatStubPill(
                                label = stringResource(R.string.event_detail_duration),
                                value = stringResource(R.string.common_duration_days_format, uiState.elapsedDays, uiState.totalDays),
                                backgroundColor = stubBg,
                                modifier = Modifier.weight(1f),
                            )
                            EventStatStubPill(
                                label = stringResource(R.string.event_detail_photos),
                                value = stringResource(R.string.common_photo_count_format, uiState.photoCount),
                                backgroundColor = stubBg,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    },
                )

                Spacer(Modifier.height(16.dp))

                // 回忆 | 账目 | 统计 三视图切换
                ConnectedExpressiveFilterGroup(
                    options = listOf(
                        stringResource(R.string.event_detail_tab_memories),
                        stringResource(R.string.event_detail_tab_ledger),
                        stringResource(R.string.event_detail_tab_stats),
                    ),
                    selectedIndex = selectedSubTab,
                    onSelect = { selectedSubTab = it },
                )

                Spacer(Modifier.height(14.dp))

                // 影像缩略图横排（回忆 / 账目 视图展示）
                val photoCards = listOf(
                    Triple(stringResource(R.string.home_sample_photo_erhai), Color(0xFF2D656D), Color(0xFF9EB5AD)),
                    Triple(stringResource(R.string.home_sample_photo_cangshan), Color(0xFF5C7564), Color(0xFFB1C4B1)),
                    Triple(stringResource(R.string.common_more_photos_format, (uiState.photoCount - 3).coerceAtLeast(1)), Color(0xFF8C624A), Color(0xFFD9AE8E)),
                )
                if (selectedSubTab == 0) {
                    // 回忆视图：两行完整影像网格
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            photoCards.forEach { (lbl, c1, c2) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(104.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Brush.linearGradient(listOf(c1, c2)))
                                        .padding(10.dp),
                                    contentAlignment = Alignment.BottomStart,
                                ) {
                                    Text(lbl, style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White))
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(
                                Triple(stringResource(R.string.event_detail_sample_hotpot), Color(0xFF7B5038), Color(0xFFC99B7B)),
                                Triple(stringResource(R.string.event_detail_sample_snow), Color(0xFF395970), Color(0xFF99B4C6)),
                                Triple(stringResource(R.string.event_detail_sample_bike), Color(0xFF426B5C), Color(0xFF95B8A8)),
                            ).forEach { (lbl, c1, c2) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(104.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Brush.linearGradient(listOf(c1, c2)))
                                        .padding(10.dp),
                                    contentAlignment = Alignment.BottomStart,
                                ) {
                                    Text(lbl, style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White))
                                }
                            }
                        }
                    }
                } else if (selectedSubTab == 2) {
                    // 统计视图：事件内分类构成
                    val grouped = uiState.transactions.groupBy { it.categoryName }
                    val total = uiState.spendCents.coerceAtLeast(1L)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        val entries = grouped.entries.sortedByDescending { e -> e.value.sumOf { it.amountCents } }
                        entries.forEachIndexed { idx, (catName, list) ->
                            val sum = list.sumOf { it.amountCents }
                            val frac = (sum.toFloat() / total.toFloat()).coerceIn(0.08f, 1f)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(contiguousGroupItemShape(idx, entries.size))
                                    .background(cs.surfaceContainerLow)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(catName, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.onSurface))
                                    Text(
                                        text = "¥ ${com.centlore.app.core.designsystem.util.formatCentsGrouped(sum)}",
                                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.onSurface, fontFeatureSettings = TABULAR_NUMS),
                                    )
                                }
                                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(cs.surfaceContainer)) {
                                    Box(Modifier.fillMaxWidth(frac).height(6.dp).clip(RoundedCornerShape(3.dp)).background(cs.primary))
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        photoCards.forEach { (lbl, c1, c2) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(84.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(listOf(c1, c2)))
                                    .padding(10.dp),
                                contentAlignment = Alignment.BottomStart,
                            ) {
                                Text(
                                    text = lbl,
                                    style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = stringResource(R.string.event_detail_records_title),
                            style = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Text(
                            text = stringResource(R.string.event_detail_sort_desc),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = cs.onSurfaceVariant,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        uiState.transactions.forEachIndexed { idx, tx ->
                            TransactionRowItem(
                                transaction = tx,
                                shape = contiguousGroupItemShape(idx, uiState.transactions.size),
                                showEventBadge = false,
                                onClick = { onTransactionClick(tx.id) },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(112.dp))
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0.0f to cs.surface.copy(alpha = 0f),
                            0.50f to cs.surface.copy(alpha = 0.94f),
                            1.0f to cs.surface,
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp),
            ) {
                ExpressivePrimaryPillButton(
                    text = stringResource(R.string.event_detail_record_cta),
                    onClick = onRecordIntoEvent,
                    heightDp = 56,
                    leadingPlus = true,
                )
            }
        }
    }
}

@Composable
private fun EventStatStubPill(
    label: String,
    value: String,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(fontSize = 10.5.sp, color = cs.onPrimaryContainer.copy(alpha = 0.65f)),
        )
        Text(
            text = value,
            style = TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onPrimaryContainer,
                fontFeatureSettings = TABULAR_NUMS,
            ),
        )
    }
}

@Composable
private fun VerticalMoreDotsIcon(tint: Color) {
    Canvas(Modifier.size(18.dp)) {
        val u = size.width / 24f
        val r = 1.8f * u
        drawCircle(tint, r, Offset(12f * u, 5f * u))
        drawCircle(tint, r, Offset(12f * u, 12f * u))
        drawCircle(tint, r, Offset(12f * u, 19f * u))
    }
}
