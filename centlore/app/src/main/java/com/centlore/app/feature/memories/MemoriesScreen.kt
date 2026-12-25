package com.centlore.app.feature.memories

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.model.StandaloneEventPhoto
import com.centlore.app.core.model.formatPhotoCompactTimestamp
import com.centlore.app.core.model.formatPhotoDateTimeLabel
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CentloreBottomBar
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreMediaViewerDialog
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ExpressiveActionChip
import com.centlore.app.core.designsystem.component.ExpressiveActionChipStyle
import com.centlore.app.core.designsystem.component.LocalMediaThumbnail
import com.centlore.app.core.designsystem.component.MainTab
import com.centlore.app.core.designsystem.component.MediaViewerItem
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.component.SplitAmountText
import com.centlore.app.core.designsystem.component.isVideoFilePath
import com.centlore.app.core.designsystem.theme.LocalCentloreSemanticPalettes
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.feature.ledger.resolveTransactionLocalDate
import com.centlore.app.feature.memories.components.EventEditorDialog
import com.centlore.app.feature.memories.components.SampleTimelinePhotoArt
import com.centlore.app.feature.memories.components.TimelineDateMilestone
import com.centlore.app.feature.memories.components.TimelinePhotoTile
import com.centlore.app.feature.memories.components.buildPreviewSampleTimelineMilestones
import com.centlore.domain.model.TransactionAttachmentRecord
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate

// 08_回忆：
// - 按事件（零假数据）：主题色原生 M3E 默认常驻事件票根卡 + 专属生活事件列表 + 真实本地相册缩略图
// - 按时间线（相册进度线）：左侧贯通时间进度线与日期节点，右侧 3 列相册平铺展示全部照片（尚无真实照片时提供示例相册预览）
@Composable
fun MemoriesRoute(
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onEventClick: (String) -> Unit,
    onAvatarClick: () -> Unit,
    onTransactionClick: (String) -> Unit = {},
    initialMode: MemoriesMode = MemoriesMode.BY_EVENT,
    showBottomBar: Boolean = true,
    showTopAvatar: Boolean = true,
    viewModel: MemoriesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val rawAttachments by viewModel.allTransactionAttachments.collectAsState()
    val standaloneByEvent by viewModel.standaloneEventPhotos.collectAsState()
    val customEventIcons by viewModel.customEventIcons.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialMode) {
        viewModel.setMode(initialMode)
    }

    MemoriesScreen(
        uiState = uiState,
        allTransactionAttachments = rawAttachments,
        standaloneEventPhotos = standaloneByEvent,
        onSelectMode = viewModel::setMode,
        onOpenCreateEvent = { showCreateDialog = true },
        onSelectTab = onSelectTab,
        onAddTransactionClick = onAddTransactionClick,
        onEventClick = onEventClick,
        onTransactionClick = onTransactionClick,
        onDeleteStandalonePhoto = viewModel::deleteStandaloneEventPhoto,
        onAvatarClick = onAvatarClick,
        showBottomBar = showBottomBar,
        showTopAvatar = showTopAvatar,
    )

    if (showCreateDialog) {
        EventEditorDialog(
            editingEvent = null,
            customIcons = customEventIcons,
            onDismiss = { showCreateDialog = false },
            onConfirm = { draft ->
                viewModel.createEvent(
                    name = draft.name,
                    glyph = draft.glyph,
                    tone = draft.tone,
                    iconKind = draft.iconKind,
                    iconValue = draft.iconValue,
                    startDateIso = draft.startDateIso,
                    endDateIso = draft.endDateIso,
                )
                showCreateDialog = false
            },
        )
    }
}

@Composable
fun MemoriesScreen(
    uiState: MemoriesUiState,
    allTransactionAttachments: List<TransactionAttachmentRecord> = emptyList(),
    standaloneEventPhotos: Map<String, List<StandaloneEventPhoto>> = emptyMap(),
    onSelectMode: (MemoriesMode) -> Unit,
    onOpenCreateEvent: () -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onEventClick: (String) -> Unit,
    onTransactionClick: (String) -> Unit = {},
    onDeleteStandalonePhoto: (String, String) -> Unit = { _, _ -> },
    onAvatarClick: () -> Unit,
    showBottomBar: Boolean = true,
    showTopAvatar: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current

    // 直连 ViewModel 热附件流，返回相册页首帧即有完整照片清单，彻底消除闪烁
    val existingAttachmentsByTx = remember(allTransactionAttachments) {
        allTransactionAttachments
            .mapNotNull { att ->
                val f = File(context.filesDir, att.relativePath)
                if (f.exists()) att to f else null
            }
            .groupBy { it.first.transactionId }
    }

    CentloreCanvas {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp),
            ) {
                // 顶栏：「回忆」+ 「按事件 | 按时间线」切换 + 右侧新建事件 / 头像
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
                            ExpressiveActionChip(
                                label = stringResource(R.string.common_new_short),
                                style = ExpressiveActionChipStyle.TOP_BAR_PRIMARY,
                                leadingPlus = true,
                                onClick = onOpenCreateEvent,
                            )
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
                        CleanRealEventsView(
                            events = uiState.events,
                            standaloneByEvent = standaloneEventPhotos,
                            attachmentsByTx = existingAttachmentsByTx,
                            onEventClick = onEventClick,
                            onOpenCreateEvent = onOpenCreateEvent,
                        )
                    } else {
                        TimelineAlbumProgressView(
                            defaultEventName = uiState.defaultEventName,
                            events = uiState.events,
                            transactions = uiState.transactions,
                            standaloneByEvent = standaloneEventPhotos,
                            attachmentsByTx = existingAttachmentsByTx,
                            onTransactionClick = onTransactionClick,
                            onEventClick = onEventClick,
                            onDeleteStandalonePhoto = onDeleteStandalonePhoto,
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

// 按事件：Apple Wallet 风格物理 NFC 折叠卡包
// - 单一常驻卡叠容器（零 AnimatedContent 卸载重建，点击零闪烁、缩略图零重载）
// - 标准 NFC / 银行卡黄金纵横比（226dp 高度，与原「日常开销」主卡体量一致），含金属丝绸光泽、顶部高光棱线与极简非接触 NFC 波纹
// - 初始全部收起呈 3D 纵深叠放；轻点任一卡片弹簧平滑抽拉置顶，其余卡片流畅滑落叠放至下方；再次轻点置顶卡片直达详情（无冗余「再点进入」按钮）
private data class AppleNfcCardFinish(
    val gradientStart: Color,
    val gradientEnd: Color,
    val radialGlow: Color,
    val content: Color,
    val secondaryContent: Color,
    val topRimHighlight: Color,
    val border: Color,
    val divider: Color,
    val badgeToneOverride: FlowerSemanticTone?,
)

@Composable
private fun resolveAppleNfcFinish(event: LifeEvent, paletteIndex: Int): AppleNfcCardFinish {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalCentloreSemanticPalettes.current.isDark

    if (event.isDefault) {
        // 默认事件：跟随用户当前主题色的丝绸 NFC 主卡
        val base = cs.primaryContainer
        val deeper = if (isDark) lerp(base, Color.Black, 0.24f) else lerp(base, cs.primary, 0.16f)
        return AppleNfcCardFinish(
            gradientStart = base,
            gradientEnd = deeper,
            radialGlow = if (isDark) cs.primary.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.42f),
            content = cs.onPrimaryContainer,
            secondaryContent = cs.onPrimaryContainer.copy(alpha = 0.68f),
            topRimHighlight = Color.White.copy(alpha = if (isDark) 0.18f else 0.52f),
            border = cs.primary.copy(alpha = if (isDark) 0.34f else 0.20f),
            divider = cs.onPrimaryContainer.copy(alpha = 0.14f),
            badgeToneOverride = FlowerSemanticTone.WHITE_TRANSLUCENT,
        )
    }

    // 专属事件：Apple Wallet 级克制高级质感卡面（深黑曜石 / 暖青瓷 / 琥珀金陶 / 雾海深蓝 / 丝绒梅果）
    val finishes = listOf(
        // 1) 钛黑曜石（Apple Card / 交通卡经典深色卡面）
        AppleNfcCardFinish(
            gradientStart = Color(0xFF2B2F36),
            gradientEnd = Color(0xFF171A1F),
            radialGlow = Color(0xFF8AA4C8).copy(alpha = 0.18f),
            content = Color(0xFFF6F7F9),
            secondaryContent = Color(0xFFF6F7F9).copy(alpha = 0.64f),
            topRimHighlight = Color.White.copy(alpha = 0.22f),
            border = Color.White.copy(alpha = 0.12f),
            divider = Color.White.copy(alpha = 0.12f),
            badgeToneOverride = FlowerSemanticTone.WHITE_TRANSLUCENT,
        ),
        // 2) 深海钴蓝（Apple Transit Pass 质感）
        AppleNfcCardFinish(
            gradientStart = Color(0xFF234B7A),
            gradientEnd = Color(0xFF153052),
            radialGlow = Color(0xFF7CB8FF).copy(alpha = 0.22f),
            content = Color(0xFFF3F8FF),
            secondaryContent = Color(0xFFF3F8FF).copy(alpha = 0.68f),
            topRimHighlight = Color.White.copy(alpha = 0.24f),
            border = Color.White.copy(alpha = 0.14f),
            divider = Color.White.copy(alpha = 0.14f),
            badgeToneOverride = FlowerSemanticTone.WHITE_TRANSLUCENT,
        ),
        // 3) 暖阳陶金（Apple Pay 金属暖沙卡面）
        AppleNfcCardFinish(
            gradientStart = Color(0xFF8C5338),
            gradientEnd = Color(0xFF613623),
            radialGlow = Color(0xFFFFCA99).copy(alpha = 0.22f),
            content = Color(0xFFFFF6F0),
            secondaryContent = Color(0xFFFFF6F0).copy(alpha = 0.70f),
            topRimHighlight = Color.White.copy(alpha = 0.24f),
            border = Color.White.copy(alpha = 0.14f),
            divider = Color.White.copy(alpha = 0.14f),
            badgeToneOverride = FlowerSemanticTone.WHITE_TRANSLUCENT,
        ),
        // 4) 苔藓墨绿（松林质感通行卡）
        AppleNfcCardFinish(
            gradientStart = Color(0xFF265A4A),
            gradientEnd = Color(0xFF173B30),
            radialGlow = Color(0xFF7FE0BE).copy(alpha = 0.20f),
            content = Color(0xFFF1FCF7),
            secondaryContent = Color(0xFFF1FCF7).copy(alpha = 0.68f),
            topRimHighlight = Color.White.copy(alpha = 0.22f),
            border = Color.White.copy(alpha = 0.14f),
            divider = Color.White.copy(alpha = 0.14f),
            badgeToneOverride = FlowerSemanticTone.WHITE_TRANSLUCENT,
        ),
        // 5) 丝绒无花果（温润浆果卡面）
        AppleNfcCardFinish(
            gradientStart = Color(0xFF633B59),
            gradientEnd = Color(0xFF42243B),
            radialGlow = Color(0xFFE7A9D8).copy(alpha = 0.20f),
            content = Color(0xFFFFF4FC),
            secondaryContent = Color(0xFFFFF4FC).copy(alpha = 0.68f),
            topRimHighlight = Color.White.copy(alpha = 0.22f),
            border = Color.White.copy(alpha = 0.14f),
            divider = Color.White.copy(alpha = 0.14f),
            badgeToneOverride = FlowerSemanticTone.WHITE_TRANSLUCENT,
        ),
    )
    return finishes[(paletteIndex - 1).coerceAtLeast(0) % finishes.size]
}

@Composable
private fun CleanRealEventsView(
    events: List<LifeEvent>,
    standaloneByEvent: Map<String, List<StandaloneEventPhoto>>,
    attachmentsByTx: Map<String, List<Pair<TransactionAttachmentRecord, File>>>,
    onEventClick: (String) -> Unit,
    onOpenCreateEvent: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme

    val orderedEvents = remember(events) {
        val def = events.firstOrNull { it.isDefault }
        val custom = events.filter { !it.isDefault }
        listOfNotNull(def) + custom
    }
    val customEvents = remember(events) { events.filter { !it.isDefault } }

    // 初始为 null：所有卡片整齐折叠成 Apple Wallet NFC 卡包
    var focusedEventId by remember { mutableStateOf<String?>(null) }
    val validFocusedId = remember(focusedEventId, orderedEvents) {
        focusedEventId?.takeIf { id -> orderedEvents.any { it.id == id } }
    }
    val otherEvents = remember(validFocusedId, orderedEvents) {
        if (validFocusedId == null) emptyList() else orderedEvents.filter { it.id != validFocusedId }
    }

    // 标准实体 NFC 卡高度（与原「日常开销」主票根卡体量齐平，226dp）
    val cardHeight = 226.dp
    val collapsedStep = 64.dp
    val bottomDockStartY = cardHeight + 40.dp
    val foldedStep = 46.dp

    val targetDeckHeight = when {
        orderedEvents.isEmpty() -> 0.dp
        validFocusedId == null -> collapsedStep * (orderedEvents.size - 1) + cardHeight
        otherEvents.isEmpty() -> cardHeight + 12.dp
        else -> bottomDockStartY + foldedStep * (otherEvents.size - 1) + cardHeight
    }
    val animatedDeckHeight by animateDpAsState(
        targetValue = targetDeckHeight,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
        label = "nfc_deck_height",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(animatedDeckHeight),
        ) {
            // 抽拉置顶时在主卡与下方折叠卡叠之间提供轻巧的「收起卡片」微胶囊（零侵入主卡本身）
            if (validFocusedId != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = cardHeight + 8.dp)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (otherEvents.isNotEmpty()) {
                            stringResource(R.string.memories_nfc_other_cards_format, otherEvents.size)
                        } else {
                            ""
                        },
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurfaceVariant,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    ExpressiveActionChip(
                        label = stringResource(R.string.memories_nfc_collapse_all),
                        style = ExpressiveActionChipStyle.SECONDARY_NAV,
                        onClick = { focusedEventId = null },
                    )
                }
            }

            // 全部 NFC 卡片在同一容器内持久化挂载，通过弹簧动画平滑切换位置/缩放/层级，绝不闪屏
            orderedEvents.forEachIndexed { origIdx, ev ->
                key(ev.id) {
                    val isFocused = validFocusedId == ev.id
                    val isAnyFocused = validFocusedId != null
                    val otherIdx = if (isAnyFocused && !isFocused) {
                        otherEvents.indexOfFirst { it.id == ev.id }.coerceAtLeast(0)
                    } else {
                        -1
                    }
                    val isExposedCard = isFocused ||
                        (!isAnyFocused && origIdx == orderedEvents.lastIndex) ||
                        (isAnyFocused && !isFocused && otherIdx == otherEvents.lastIndex)

                    val targetY = when {
                        !isAnyFocused -> collapsedStep * origIdx
                        isFocused -> 0.dp
                        else -> bottomDockStartY + foldedStep * otherIdx
                    }
                    val targetScale = when {
                        isFocused -> 1f
                        !isAnyFocused -> (1f - (orderedEvents.lastIndex - origIdx) * 0.014f).coerceAtLeast(0.93f)
                        else -> (0.97f - (otherEvents.lastIndex - otherIdx) * 0.012f).coerceAtLeast(0.92f)
                    }
                    val targetElevation = when {
                        isFocused -> 14.dp
                        !isAnyFocused -> (3 + origIdx.coerceAtMost(5)).dp
                        else -> (2 + otherIdx.coerceAtMost(4)).dp
                    }
                    val zOrder = when {
                        isFocused -> 100f
                        !isAnyFocused -> origIdx.toFloat()
                        else -> (otherIdx + 1).toFloat()
                    }

                    val animY by animateDpAsState(
                        targetValue = targetY,
                        animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
                        label = "nfc_y_${ev.id}",
                    )
                    val animScale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
                        label = "nfc_scale_${ev.id}",
                    )
                    val animElevation by animateDpAsState(
                        targetValue = targetElevation,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 400f),
                        label = "nfc_elev_${ev.id}",
                    )

                    val finish = resolveAppleNfcFinish(ev, origIdx)
                    val media = remember(ev.id, standaloneByEvent, attachmentsByTx, ev.eventTransactions) {
                        val standaloneThumbs = standaloneByEvent[ev.id]
                            .orEmpty()
                            .sortedByDescending { it.createdAtEpochMs }
                            .map { it.file to it.isVideo }
                        val billThumbs = ev.eventTransactions
                            .flatMap { attachmentsByTx[it.id].orEmpty() }
                            .sortedByDescending { it.first.createdAtEpochMs }
                            .map { (att, file) -> file to (att.caption == "VIDEO" || isVideoFilePath(file.name)) }
                        standaloneThumbs + billThumbs
                    }

                    val cardInteraction = remember(ev.id) { MutableInteractionSource() }
                    val cardShape = RoundedCornerShape(26.dp)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardHeight)
                            .offset(y = animY)
                            .zIndex(zOrder)
                            .graphicsLayer {
                                scaleX = animScale
                                scaleY = animScale
                            }
                            .centlorePressScale(cardInteraction, pressedScale = 0.986f)
                            .shadow(
                                elevation = animElevation,
                                shape = cardShape,
                                ambientColor = Color.Black.copy(alpha = 0.22f),
                                spotColor = Color.Black.copy(alpha = 0.22f),
                            )
                            .clip(cardShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(finish.gradientStart, finish.gradientEnd),
                                ),
                            )
                            .border(1.dp, finish.border, cardShape)
                            .clickable(
                                interactionSource = cardInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    if (isFocused) {
                                        onEventClick(ev.id)
                                    } else {
                                        focusedEventId = ev.id
                                    }
                                },
                            ),
                    ) {
                        // Apple Wallet 实体卡片光泽与顶部高光棱线
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // 右上柔光晕（模拟实体卡面斜向反光）
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(finish.radialGlow, Color.Transparent),
                                    center = Offset(size.width * 0.86f, size.height * 0.14f),
                                    radius = size.width * 0.62f,
                                ),
                                radius = size.width * 0.62f,
                                center = Offset(size.width * 0.86f, size.height * 0.14f),
                            )
                            // 顶部 1.2dp 镜面高光棱线（让每张叠放卡边缘都拥有真实卡片厚度）
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        finish.topRimHighlight,
                                        finish.topRimHighlight,
                                        Color.Transparent,
                                    ),
                                ),
                                start = Offset(size.width * 0.06f, 1.dp.toPx()),
                                end = Offset(size.width * 0.94f, 1.dp.toPx()),
                                strokeWidth = 1.2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                        ) {
                            // 卡片顶栏露出区（折叠或置顶均清晰呈现：图标 + 名称/日期 + 紧凑金额 + NFC 非接触波纹）
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    CategoryStickerBadge(
                                        glyph = ev.glyph,
                                        tone = if (ev.iconKind == "GLYPH") {
                                            finish.badgeToneOverride ?: ev.tone
                                        } else {
                                            ev.tone
                                        },
                                        stickerKind = ev.iconKind,
                                        stickerValue = ev.iconValue,
                                        size = 38.dp,
                                        iconSize = 17.dp,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = ev.name,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = (-0.3).sp,
                                                color = finish.content,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                        if (ev.hasDateRange) {
                                            Text(
                                                text = ev.dateLocationSubtitle,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = TextStyle(
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = finish.secondaryContent,
                                                    fontFeatureSettings = TABULAR_NUMS,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                ),
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (!isExposedCard) {
                                        Text(
                                            text = "¥ ${formatCentsGrouped(ev.spendCents)}",
                                            style = TextStyle(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = finish.content,
                                                fontFeatureSettings = TABULAR_NUMS,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                    NfcContactlessWavesIcon(
                                        tint = finish.content.copy(alpha = 0.44f),
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            // 上部分（金额）与下部分（相册预览条）无论是否点开均始终完整渲染、固定高度不折叠
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SplitAmountText(
                                    cents = ev.spendCents,
                                    currencySize = 17.sp,
                                    wholeSize = 32.sp,
                                    decimalSize = 16.sp,
                                    currencyColor = finish.content.copy(alpha = 0.78f),
                                    wholeColor = finish.content,
                                    decimalColor = finish.secondaryContent,
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(finish.divider),
                                )

                                if (media.isNotEmpty()) {
                                    EventCardFivePhotoStrip(media = media)
                                } else {
                                    Text(
                                        text = stringResource(R.string.memories_event_card_no_photos_yet),
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            color = finish.secondaryContent,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (customEvents.isEmpty()) {
            // 零自定义事件时的清爽引导卡
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cs.surfaceContainerLow)
                    .border(1.dp, cs.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onOpenCreateEvent,
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(cs.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    PlusGlyphIcon(tint = cs.primary, size = 18.dp, strokeWidthDp = 2.4.dp)
                }
                Text(
                    text = stringResource(R.string.memories_new_event),
                    style = TextStyle(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}

// Apple Wallet 风格极简 NFC 非接触波纹标识（3 道同心弧线）
@Composable
private fun NfcContactlessWavesIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        val cx = size.width * 0.22f
        val cy = size.height * 0.50f
        listOf(0.24f, 0.48f, 0.72f).forEach { factor ->
            val r = size.width * factor
            drawArc(
                color = tint,
                startAngle = -42f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = stroke,
            )
        }
    }
}

@Composable
private fun EventCardFivePhotoStrip(media: List<Pair<File, Boolean>>) {
    val slots = 5
    val shown = media.take(slots)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        shown.forEach { (file, isVideo) ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(13.dp)),
            ) {
                LocalMediaThumbnail(
                    file = file,
                    isVideo = isVideo,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        repeat((slots - shown.size).coerceAtLeast(0)) {
            Spacer(Modifier.weight(1f))
        }
    }
}

// 按时间线：左侧贯通垂直时间进度线 + 右侧相册式 3 列全部图片平铺（优先展示真实附件，暂无时呈现示例时间线相册）
@Composable
private fun TimelineAlbumProgressView(
    defaultEventName: String,
    events: List<LifeEvent>,
    transactions: List<Transaction>,
    standaloneByEvent: Map<String, List<StandaloneEventPhoto>>,
    attachmentsByTx: Map<String, List<Pair<TransactionAttachmentRecord, File>>>,
    onTransactionClick: (String) -> Unit,
    onEventClick: (String) -> Unit,
    onDeleteStandalonePhoto: (String, String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val eventById = remember(events) { events.associateBy { it.id } }
    val eventNameById = remember(events, defaultEventName) {
        events.associate { it.id to it.name } + ("ev_default" to defaultEventName)
    }

    val weekdayLabels = mapOf(
        DayOfWeek.MONDAY to stringResource(R.string.weekday_mon),
        DayOfWeek.TUESDAY to stringResource(R.string.weekday_tue),
        DayOfWeek.WEDNESDAY to stringResource(R.string.weekday_wed),
        DayOfWeek.THURSDAY to stringResource(R.string.weekday_thu),
        DayOfWeek.FRIDAY to stringResource(R.string.weekday_fri),
        DayOfWeek.SATURDAY to stringResource(R.string.weekday_sat),
        DayOfWeek.SUNDAY to stringResource(R.string.weekday_sun),
    )

    val txById = remember(transactions) { transactions.associateBy { it.id } }

    val realMilestones = remember(standaloneByEvent, transactions, attachmentsByTx, eventNameById) {
        val standaloneDated = standaloneByEvent.values.flatten()
            .sortedByDescending { it.createdAtEpochMs }
            .map { sp ->
                val date = java.time.Instant.ofEpochMilli(sp.createdAtEpochMs)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()
                val evName = eventNameById[sp.eventId] ?: defaultEventName
                date to TimelinePhotoTile(
                    id = sp.id,
                    caption = evName,
                    eventId = sp.eventId,
                    eventName = evName,
                    transactionId = null,
                    localFile = sp.file,
                    isVideo = sp.isVideo,
                    capturedAtEpochMs = sp.createdAtEpochMs,
                )
            }
        val billDated = transactions.flatMap { tx ->
            val mediaList = attachmentsByTx[tx.id].orEmpty()
            if (mediaList.isEmpty()) {
                emptyList()
            } else {
                val evName = eventNameById[tx.eventId] ?: defaultEventName
                mediaList.map { (att, file) ->
                    val capturedMs = att.createdAtEpochMs.takeIf { it > 0L } ?: tx.timestampEpochMs
                    val date = if (capturedMs > 0L) {
                        java.time.Instant.ofEpochMilli(capturedMs)
                            .atZone(java.time.ZoneId.systemDefault())
                            .toLocalDate()
                    } else {
                        resolveTransactionLocalDate(tx)
                    }
                    date to TimelinePhotoTile(
                        id = att.id,
                        caption = tx.note.trim(),
                        eventId = tx.eventId,
                        eventName = evName,
                        transactionId = tx.id,
                        localFile = file,
                        isVideo = att.caption == "VIDEO" || isVideoFilePath(file.name),
                        capturedAtEpochMs = capturedMs,
                    )
                }
            }
        }
        // 同日内事件独立风景照严格置于账单备注照片之前
        val today = LocalDate.now()
        (standaloneDated + billDated)
            .groupBy { it.first }
            .entries
            .sortedByDescending { it.key }
            .map { (date, pairs) ->
                val tiles = pairs.map { it.second }
                val wk = weekdayLabels[date.dayOfWeek].orEmpty()
                val isToday = date == today
                TimelineDateMilestone(
                    id = "real_${date}",
                    dateTitle = if (isToday) "今天" else "${date.monthValue}月${date.dayOfMonth}日",
                    dateSubtitle = if (isToday) wk else "${date.year} · $wk",
                    eventName = tiles.firstOrNull()?.eventName ?: defaultEventName,
                    photos = tiles,
                )
            }
    }

    val isUsingSamplePreview = realMilestones.isEmpty()
    val milestones = if (isUsingSamplePreview) {
        remember(defaultEventName) { buildPreviewSampleTimelineMilestones(defaultEventName) }
    } else {
        realMilestones
    }
    val totalPhotos = remember(milestones) { milestones.sumOf { it.photos.size } }
    val flattenedViewerItems = remember(milestones, txById, eventById) {
        milestones.flatMap { ms ->
            ms.photos.map { photo ->
                val tx = photo.transactionId?.let { txById[it] }
                val ev = eventById[photo.eventId]
                val amtText = tx?.let {
                    val sign = when (it.kind) {
                        TransactionKind.INCOME -> "+"
                        TransactionKind.EXPENSE -> "-"
                        TransactionKind.TRANSFER -> ""
                    }
                    "${sign}¥${formatCentsGrouped(it.amountCents)}"
                }.orEmpty()
                MediaViewerItem(
                    id = photo.id,
                    file = photo.localFile,
                    isVideo = photo.isVideo,
                    title = if (tx != null) tx.note.trim() else photo.eventName,
                    dateLabel = if (photo.capturedAtEpochMs > 0L) {
                        formatPhotoDateTimeLabel(photo.capturedAtEpochMs)
                    } else {
                        ms.dateTitle
                    },
                    amountLabel = amtText,
                    glyph = tx?.glyph ?: ev?.glyph ?: GlyphKind.DAILY_JOURNAL,
                    tone = tx?.tone ?: FlowerSemanticTone.PRIMARY_CONTAINER,
                    stickerKind = tx?.stickerKind ?: "GLYPH",
                    stickerValue = tx?.stickerValue.orEmpty(),
                    transactionId = tx?.id,
                    standaloneEventId = if (tx == null && photo.localFile != null) photo.eventId else null,
                    sampleArtKey = photo.sampleArtKey,
                )
            }
        }
    }
    var viewerStartIndex by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 114.dp),
    ) {
        // 顶部相册时间线摘要条
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.memories_timeline_summary_format, milestones.size, totalPhotos),
                style = TextStyle(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurfaceVariant,
                    fontFeatureSettings = TABULAR_NUMS,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            if (isUsingSamplePreview) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.primaryContainer.copy(alpha = 0.7f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.memories_timeline_sample_badge),
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }
        }

        // 贯通式时间进度线 + 3 列相册网格
        milestones.forEachIndexed { idx, milestone ->
            val isFirst = idx == 0
            val isLast = idx == milestones.lastIndex

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 左侧贯通时间进度线与节点
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .fillMaxHeight(),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val centerX = size.width / 2f
                        val nodeY = 10.dp.toPx()
                        val lineColor = cs.primary.copy(alpha = 0.28f)
                        val lineWidth = 2.4.dp.toPx()

                        if (!isFirst) {
                            drawLine(
                                color = lineColor,
                                start = Offset(centerX, 0f),
                                end = Offset(centerX, nodeY),
                                strokeWidth = lineWidth,
                                cap = StrokeCap.Round,
                            )
                        }
                        if (!isLast) {
                            drawLine(
                                color = lineColor,
                                start = Offset(centerX, nodeY),
                                end = Offset(centerX, size.height),
                                strokeWidth = lineWidth,
                                cap = StrokeCap.Round,
                            )
                        }

                        // 外圈柔和光晕 + 实心主题色时间节点
                        drawCircle(
                            color = cs.primary.copy(alpha = if (isFirst) 0.26f else 0.16f),
                            radius = (if (isFirst) 9.dp else 7.dp).toPx(),
                            center = Offset(centerX, nodeY),
                        )
                        drawCircle(
                            color = cs.primary,
                            radius = (if (isFirst) 4.6.dp else 3.8.dp).toPx(),
                            center = Offset(centerX, nodeY),
                        )
                    }
                }

                // 右侧日期标题 + 3 列照片网格
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (isLast) 4.dp else 22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = milestone.dateTitle,
                                style = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cs.onSurface,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = milestone.dateSubtitle,
                                modifier = Modifier.padding(bottom = 1.dp),
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    color = cs.onSurfaceVariant,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceContainerLow)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "${milestone.eventName} · ${milestone.photos.size} 张",
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurfaceVariant,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }

                    // 相册 3 列照片网格
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        milestone.photos.chunked(3).forEach { rowPhotos ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rowPhotos.forEach { photo ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                role = Role.Button,
                                                onClick = {
                                                    val flatIdx = flattenedViewerItems.indexOfFirst { it.id == photo.id }
                                                    if (flatIdx >= 0) {
                                                        viewerStartIndex = flatIdx
                                                    }
                                                },
                                            ),
                                    ) {
                                        if (photo.localFile != null) {
                                            LocalMediaThumbnail(
                                                file = photo.localFile,
                                                isVideo = photo.isVideo,
                                                timestampLabel = photo.capturedAtEpochMs
                                                    .takeIf { it > 0L }
                                                    ?.let { formatPhotoCompactTimestamp(it) },
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            SampleTimelinePhotoArt(
                                                artKey = photo.sampleArtKey.orEmpty(),
                                                caption = photo.caption,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                }
                                repeat(3 - rowPhotos.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 相册级全屏查看器：支持左右滑遍整条时间线、直接删除事件照 / 引导去账单删除备注照
    viewerStartIndex?.let { startIdx ->
        CentloreMediaViewerDialog(
            items = flattenedViewerItems,
            initialIndex = startIdx,
            onDismiss = { viewerStartIndex = null },
            onDeleteStandalonePhoto = { evId, photoId ->
                onDeleteStandalonePhoto(evId, photoId)
            },
            onNavigateToTransaction = onTransactionClick,
            sampleArtContent = { artKey, caption, mod ->
                SampleTimelinePhotoArt(
                    artKey = artKey,
                    caption = caption,
                    modifier = mod,
                    showCaptionOverlay = false,
                )
            },
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "Memories Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "Memories Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun MemoriesScreenPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        MemoriesScreen(
            uiState = MemoriesUiState(
                mode = MemoriesMode.BY_EVENT,
                defaultEventName = "日常开销",
                events = listOf(
                    LifeEvent(
                        id = "ev_default",
                        name = "日常开销",
                        isDefault = true,
                        dateLocationSubtitle = "本月常驻",
                        glyph = GlyphKind.DAILY_JOURNAL,
                        tone = FlowerSemanticTone.PRIMARY_CONTAINER,
                        budgetCents = 500_000L,
                        durationDays = 30,
                        displayTxCount = 12,
                        spendCents = 248_600L,
                    ),
                    LifeEvent(
                        id = "ev_p1",
                        name = "周末南京行",
                        isDefault = false,
                        dateLocationSubtitle = "12.20 — 12.22",
                        glyph = GlyphKind.SPARKLE_STAR,
                        tone = FlowerSemanticTone.TRANSIT,
                        budgetCents = 200_000L,
                        durationDays = 3,
                        displayTxCount = 6,
                        spendCents = 128_000L,
                        dateRangeShort = "12.20 — 12.22",
                    ),
                ),
            ),
            onSelectMode = {},
            onOpenCreateEvent = {},
            onSelectTab = {},
            onAddTransactionClick = {},
            onEventClick = {},
            onAvatarClick = {},
        )
    }
}
