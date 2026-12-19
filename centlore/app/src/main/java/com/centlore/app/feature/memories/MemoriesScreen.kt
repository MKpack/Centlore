package com.centlore.app.feature.memories

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CentloreBottomBar
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.EyeVisibilityIcon
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.MainTab
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.component.TicketNotchCard
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.designsystem.util.formatWholeGrouped
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.MemoryStoryItem
import kotlin.math.roundToInt

// 08a_回忆（Apple Wallet 叠卡）& 08b_回忆_时间线（单张 32dp 全图画幅 + 底部磨砂拖拽日期标尺 + 隐藏金额）
@Composable
fun MemoriesRoute(
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onEventClick: (String) -> Unit,
    onAvatarClick: () -> Unit,
    initialMode: MemoriesMode = MemoriesMode.BY_EVENT,
    showBottomBar: Boolean = true,
    showTopAvatar: Boolean = true,
    viewModel: MemoriesViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialMode) {
        viewModel.setMode(initialMode)
    }

    MemoriesScreen(
        uiState = uiState,
        onSelectMode = viewModel::setMode,
        onSelectStoryIndex = viewModel::selectStoryIndex,
        onSetMediaOnly = viewModel::setMediaOnly,
        onToggleHideAmount = viewModel::toggleHideAmount,
        onOpenCreateEvent = { showCreateDialog = true },
        onSelectTab = onSelectTab,
        onAddTransactionClick = onAddTransactionClick,
        onEventClick = onEventClick,
        onAvatarClick = onAvatarClick,
        showBottomBar = showBottomBar,
        showTopAvatar = showTopAvatar,
    )

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            modifier = Modifier.centloreClearFocusOnTap(),
            title = { Text(stringResource(R.string.memories_new_event_dialog_title), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(16) },
                    label = { Text(stringResource(R.string.memories_new_event_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.createEvent(name.trim())
                        showCreateDialog = false
                    },
                ) {
                    Text(stringResource(R.string.common_create), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }
}

@Composable
fun MemoriesScreen(
    uiState: MemoriesUiState,
    onSelectMode: (MemoriesMode) -> Unit,
    onSelectStoryIndex: (Int) -> Unit,
    onSetMediaOnly: (Boolean) -> Unit,
    onToggleHideAmount: () -> Unit,
    onOpenCreateEvent: () -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onEventClick: (String) -> Unit,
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
                // 顶栏：「回忆」+ 「按事件 | 按时间线」切换 + 右侧 + / 头像
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.memories_title),
                            style = TextStyle(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.8).sp,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )

                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceContainerLow)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            MemoriesMode.entries.forEach { m ->
                                val active = m == uiState.mode
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) cs.surface else Color.Transparent)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Tab,
                                            onClick = { onSelectMode(m) },
                                        )
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = stringResource(m.labelRes),
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) cs.onSurface else cs.onSurfaceVariant,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (uiState.mode == MemoriesMode.BY_EVENT) {
                            CircleIconButton(
                                onClick = onOpenCreateEvent,
                                contentDescription = stringResource(R.string.memories_new_event),
                            ) {
                                PlusGlyphIcon(tint = cs.primary, size = 18.dp, strokeWidthDp = 2.4.dp)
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
                }

                AnimatedContent(
                    targetState = uiState.mode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "memories_mode_switch",
                    modifier = Modifier.weight(1f),
                ) { mode ->
                    if (mode == MemoriesMode.BY_EVENT) {
                        WalletStackedEventsView(
                            events = uiState.events,
                            onEventClick = onEventClick,
                        )
                    } else {
                        TimelineFullFrameMemoryView(
                            stories = uiState.stories,
                            activeIndex = uiState.activeStoryIndex,
                            mediaOnly = uiState.mediaOnlyFilter,
                            hideAmount = uiState.hideAmount,
                            onSelectStoryIndex = onSelectStoryIndex,
                            onSetMediaOnly = onSetMediaOnly,
                            onToggleHideAmount = onToggleHideAmount,
                            onOpenEvent = onEventClick,
                        )
                    }
                }
            }

            if (showBottomBar) {
                CentloreBottomBar(
                    currentTab = MainTab.MEMORIES,
                    onSelectTab = onSelectTab,
                    onAddClick = onAddTransactionClick,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}

// 08a_回忆：Apple Wallet 纵向叠卡 + 前景事件票根卡
@Composable
private fun WalletStackedEventsView(
    events: List<LifeEvent>,
    onEventClick: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val featured = events.lastOrNull()
    val backCards = events.filter { it.id != featured?.id }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 112.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // 后排叠卡（每张纵向露出 74dp）
            backCards.forEachIndexed { idx, ev ->
                val bgBrush = Brush.linearGradient(
                    listOf(Color(ev.coverGradientHex.first), Color(ev.coverGradientHex.second)),
                )
                val isDarkCard = ev.id == "ev_nanjing" || (idx == backCards.lastIndex && backCards.size >= 4)
                val textColor = if (isDarkCard) Color.White else Color(0xFF141E1D)
                val subColor = if (isDarkCard) Color.White.copy(alpha = 0.78f) else Color(0xFF4F5D5B)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = (idx * 72).dp)
                        .height(126.dp)
                        .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.14f))
                        .clip(RoundedCornerShape(28.dp))
                        .background(bgBrush)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onEventClick(ev.id) },
                        )
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FlowerDiscIcon(
                            glyph = ev.glyph,
                            tone = ev.tone,
                            size = 42.dp,
                            iconSize = 18.dp,
                            overrideContainerColor = Color.White.copy(alpha = if (isDarkCard) 0.22f else 0.85f),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = ev.name,
                                style = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textColor,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = ev.eventTypeLabel,
                                style = TextStyle(fontSize = 11.5.sp, color = subColor),
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "¥ ${formatWholeGrouped(ev.spendCents / 100L)}",
                            style = TextStyle(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = textColor,
                                fontFeatureSettings = TABULAR_NUMS,
                            ),
                        )
                        Text(
                            text = stringResource(R.string.common_photo_memory_count_format, ev.photoCount),
                            style = TextStyle(fontSize = 11.sp, color = subColor),
                        )
                    }
                }
            }

            // 前景主展开事件票根卡（毕业旅行）
            if (featured != null) {
                val topOffset = (backCards.size * 72).dp
                TicketNotchCard(
                    modifier = Modifier
                        .padding(top = topOffset)
                        .shadow(14.dp, RoundedCornerShape(30.dp), ambientColor = Color.Black.copy(alpha = 0.22f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onEventClick(featured.id) },
                        ),
                    cornerRadius = 30.dp,
                    notchRadius = 11.dp,
                    containerBrush = Brush.linearGradient(
                        0.0f to Color(0xFF194E54),
                        0.45f to Color(0xFF2C6364),
                        0.82f to Color(0xFF6B857B),
                        1.0f to Color(0xFFA79A7E),
                    ),
                    perforationColor = Color.White.copy(alpha = 0.28f),
                    upperContent = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .padding(horizontal = 11.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = featured.eventTypeLabel,
                                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .padding(horizontal = 11.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.common_photo_memory_count_format, featured.photoCount),
                                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White),
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = featured.name,
                            style = TextStyle(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = featured.dateLocationSubtitle,
                            style = TextStyle(fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.78f)),
                        )

                        Spacer(Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "¥ ${formatCentsGrouped(featured.spendCents)}",
                                style = TextStyle(
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = stringResource(R.string.memories_total_tx_format, featured.displayTxCount),
                                modifier = Modifier.padding(bottom = 3.dp),
                                style = TextStyle(fontSize = 12.sp, color = Color.White.copy(alpha = 0.78f)),
                            )
                        }
                    },
                    lowerContent = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val thumbs = listOf(
                                    Color(0xFF477880) to Color(0xFF8EA9A4),
                                    Color(0xFF6B8A72) to Color(0xFFA7BFA6),
                                    Color(0xFF9E6E52) to Color(0xFFD5A888),
                                )
                                thumbs.forEach { (c1, c2) ->
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Brush.linearGradient(listOf(c1, c2)))
                                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(13.dp)),
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.memories_expand_cta),
                                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White),
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}

// 08b_回忆_时间线：单张 32dp 全图画幅卡 + 叠层故事 + 底部磨砂拖拽日期标尺 + 隐藏金额
@Composable
private fun TimelineFullFrameMemoryView(
    stories: List<MemoryStoryItem>,
    activeIndex: Int,
    mediaOnly: Boolean,
    hideAmount: Boolean,
    onSelectStoryIndex: (Int) -> Unit,
    onSetMediaOnly: (Boolean) -> Unit,
    onToggleHideAmount: () -> Unit,
    onOpenEvent: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val story = stories.getOrNull(activeIndex)
    if (story == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 110.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(cs.surfaceContainerLow)
                    .padding(horizontal = 24.dp, vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.memories_timeline_empty_title),
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = stringResource(R.string.memories_timeline_empty_sub),
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        color = cs.onSurfaceVariant,
                        lineHeight = 18.sp,
                    ),
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 104.dp),
    ) {
        // 顶部筛选胶囊 + 隐藏金额开关
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChipPill(stringResource(R.string.memories_filter_all), selected = !mediaOnly, onClick = { onSetMediaOnly(false) })
                FilterChipPill(stringResource(R.string.memories_filter_media_only), selected = mediaOnly, onClick = { onSetMediaOnly(true) })
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (hideAmount) cs.primaryContainer else cs.surfaceContainerLow)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onToggleHideAmount,
                    )
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                EyeVisibilityIcon(
                    masked = hideAmount,
                    tint = if (hideAmount) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    size = 14.dp,
                )
                Text(
                    text = stringResource(if (hideAmount) R.string.memories_show_amount else R.string.memories_hide_amount),
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (hideAmount) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    ),
                )
            }
        }

        // 单张全图 32dp 画幅故事卡（含暖金光晕与远山湖面层）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(32.dp))
                .background(Brush.verticalGradient(story.gradientColors.map { Color(it) })),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x4AE6E0AE), Color.Transparent),
                        center = Offset(size.width * 0.72f, size.height * 0.34f),
                        radius = size.width * 0.62f,
                    ),
                    radius = size.width * 0.62f,
                    center = Offset(size.width * 0.72f, size.height * 0.34f),
                )
                val ridge = androidx.compose.ui.graphics.Path().apply {
                    moveTo(0f, size.height * 0.60f)
                    cubicTo(
                        size.width * 0.28f, size.height * 0.49f,
                        size.width * 0.56f, size.height * 0.63f,
                        size.width, size.height * 0.54f,
                    )
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(ridge, color = Color(0x33121E1D))
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
            ) {
            // 顶部媒体徽章 + 序号
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.36f))
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "▸ ${story.mediaBadge}",
                        style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White),
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.36f))
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "${activeIndex + 1} / ${stories.size}",
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontFeatureSettings = TABULAR_NUMS,
                        ),
                    )
                }
            }

            // 底部叠层故事文本 + 磨砂拖拽日期标尺
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = story.dateBig,
                        style = TextStyle(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = (-1.2).sp,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = story.dateLocationMeta,
                        modifier = Modifier.padding(bottom = 5.dp),
                        style = TextStyle(fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.84f)),
                    )
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = story.title,
                    style = TextStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    ),
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = story.storyQuote,
                    style = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = Color.White.copy(alpha = 0.80f),
                    ),
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.primaryContainer)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onOpenEvent(story.eventId) },
                            )
                            .padding(horizontal = 13.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "${story.eventName} →",
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimaryContainer,
                            ),
                        )
                    }

                    AnimatedVisibility(visible = !hideAmount, enter = fadeIn(), exit = fadeOut()) {
                        Text(
                            text = "¥ ${formatCentsGrouped(story.amountCents)}",
                            style = TextStyle(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                fontFeatureSettings = TABULAR_NUMS,
                            ),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // 磨砂拖拽日期标尺（支持点按/水平拖拽切换故事 + 刻度触觉反馈）
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.34f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                        .pointerInput(stories.size) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val next = (frac * (stories.size - 1)).roundToInt().coerceIn(0, stories.lastIndex)
                                if (next != activeIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectStoryIndex(next)
                                }
                            }
                        }
                        .pointerInput(stories.size) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val next = (frac * (stories.size - 1)).roundToInt().coerceIn(0, stories.lastIndex)
                                if (next != activeIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectStoryIndex(next)
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val activeFrac = if (stories.size <= 1) {
                        0.75f
                    } else {
                        val reversePos = (stories.lastIndex - activeIndex).toFloat() / stories.lastIndex.toFloat()
                        0.12f + reversePos * 0.63f
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                    ) {
                        val ticks = 17
                        val step = size.width / (ticks - 1)
                        val activeTick = (activeFrac * (ticks - 1)).roundToInt()
                        for (i in 0 until ticks) {
                            val x = i * step
                            val isActiveTick = i == activeTick
                            val isMajor = i % 4 == 0
                            val h = when {
                                isActiveTick -> size.height
                                isMajor -> size.height * 0.55f
                                else -> size.height * 0.32f
                            }
                            drawLine(
                                color = if (isActiveTick) Color(0xFF8AD5CE) else Color.White.copy(alpha = if (isMajor) 0.55f else 0.28f),
                                start = Offset(x, (size.height - h) / 2f),
                                end = Offset(x, (size.height + h) / 2f),
                                strokeWidth = if (isActiveTick) 3.5.dp.toPx() else 1.8.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val labels = listOf(
                            stringResource(R.string.common_month_format, 8),
                            stringResource(R.string.common_month_format, 9),
                            stringResource(R.string.common_month_format, 10),
                            story.monthTickLabel,
                            stringResource(R.string.common_month_format, 12),
                        )
                        labels.forEachIndexed { idx, lbl ->
                            val isHighlighted = idx == 3
                            Text(
                                text = lbl,
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isHighlighted) Color(0xFF8AD5CE) else Color.White.copy(alpha = 0.65f),
                                ),
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) cs.primaryContainer else cs.surfaceContainerLow)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 13.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
            ),
        )
    }
}
