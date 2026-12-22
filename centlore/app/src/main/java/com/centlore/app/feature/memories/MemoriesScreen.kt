package com.centlore.app.feature.memories

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centlore.app.R
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CentloreBottomBar
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreMediaViewerDialog
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.LocalMediaThumbnail
import com.centlore.app.core.designsystem.component.MainTab
import com.centlore.app.core.designsystem.component.MediaViewerItem
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.component.SplitAmountText
import com.centlore.app.core.designsystem.component.TicketNotchCard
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import java.io.File
import java.time.DayOfWeek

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
        onOpenCreateEvent = { showCreateDialog = true },
        onSelectTab = onSelectTab,
        onAddTransactionClick = onAddTransactionClick,
        onEventClick = onEventClick,
        onTransactionClick = onTransactionClick,
        onAvatarClick = onAvatarClick,
        showBottomBar = showBottomBar,
        showTopAvatar = showTopAvatar,
    )

    if (showCreateDialog) {
        EventEditorDialog(
            editingEvent = null,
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
    onSelectMode: (MemoriesMode) -> Unit,
    onOpenCreateEvent: () -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onEventClick: (String) -> Unit,
    onTransactionClick: (String) -> Unit = {},
    onAvatarClick: () -> Unit,
    showBottomBar: Boolean = true,
    showTopAvatar: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current

    // 实时聚合所有真实账单的本地图片/视频附件（按 transactionId 映射，供事件卡与时间线共用）
    val allAttachmentsFlow = remember(uiState.transactions) {
        val flows = uiState.transactions.take(100).map { tx ->
            LedgerRepository.observeTransactionAttachments(tx.id)
        }
        if (flows.isEmpty()) flowOf(emptyList()) else combine(flows) { arrays -> arrays.flatMap { it } }
    }
    val rawAttachments: List<TransactionAttachmentRecord> by allAttachmentsFlow.collectAsState(initial = emptyList())
    val existingAttachmentsByTx = remember(rawAttachments) {
        rawAttachments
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
                        CleanRealEventsView(
                            events = uiState.events,
                            attachmentsByTx = existingAttachmentsByTx,
                            onEventClick = onEventClick,
                            onOpenCreateEvent = onOpenCreateEvent,
                        )
                    } else {
                        TimelineAlbumProgressView(
                            defaultEventName = uiState.defaultEventName,
                            events = uiState.events,
                            transactions = uiState.transactions,
                            attachmentsByTx = existingAttachmentsByTx,
                            onTransactionClick = onTransactionClick,
                            onEventClick = onEventClick,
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

// 按事件：NFC 折叠卡包模式
// - 初始全部卡片收起叠放（NFC 卡包堆叠）
// - 轻点任意一张卡片：该卡片置顶展开为焦点主卡，其余卡片整齐折叠收放至下方卡叠
// - 再次轻点置顶的焦点主卡：进入该事件详情页；点击下方任意折叠卡可即时切换置顶
private data class NfcCardColors(
    val container: Color,
    val content: Color,
    val secondaryContent: Color,
    val border: Color,
    val badgeBg: Color,
)

@Composable
private fun resolveNfcCardColors(event: LifeEvent, paletteIndex: Int): NfcCardColors {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalCentloreSemanticPalettes.current.isDark
    if (event.isDefault) {
        return NfcCardColors(
            container = cs.primaryContainer,
            content = cs.onPrimaryContainer,
            secondaryContent = cs.onPrimaryContainer.copy(alpha = 0.72f),
            border = cs.primary.copy(alpha = if (isDark) 0.35f else 0.22f),
            badgeBg = if (isDark) cs.surface.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.65f),
        )
    }
    val customPalettes = listOf(
        NfcCardColors(
            container = cs.secondaryContainer,
            content = cs.onSecondaryContainer,
            secondaryContent = cs.onSecondaryContainer.copy(alpha = 0.72f),
            border = cs.secondary.copy(alpha = if (isDark) 0.32f else 0.22f),
            badgeBg = if (isDark) cs.surface.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.62f),
        ),
        NfcCardColors(
            container = cs.tertiaryContainer,
            content = cs.onTertiaryContainer,
            secondaryContent = cs.onTertiaryContainer.copy(alpha = 0.72f),
            border = cs.tertiary.copy(alpha = if (isDark) 0.32f else 0.22f),
            badgeBg = if (isDark) cs.surface.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.62f),
        ),
        NfcCardColors(
            container = cs.surfaceContainerHigh,
            content = cs.onSurface,
            secondaryContent = cs.onSurfaceVariant,
            border = cs.outlineVariant.copy(alpha = 0.75f),
            badgeBg = cs.surface.copy(alpha = 0.68f),
        ),
        NfcCardColors(
            container = cs.surfaceContainerHighest,
            content = cs.onSurface,
            secondaryContent = cs.onSurfaceVariant,
            border = cs.outlineVariant.copy(alpha = 0.85f),
            badgeBg = cs.surface.copy(alpha = 0.68f),
        ),
    )
    return customPalettes[paletteIndex % customPalettes.size]
}

@Composable
private fun CleanRealEventsView(
    events: List<LifeEvent>,
    attachmentsByTx: Map<String, List<Pair<TransactionAttachmentRecord, File>>>,
    onEventClick: (String) -> Unit,
    onOpenCreateEvent: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val standaloneByEvent by LedgerRepository.standaloneEventPhotos.collectAsState()

    val orderedEvents = remember(events) {
        val def = events.firstOrNull { it.isDefault }
        val custom = events.filter { !it.isDefault }
        listOfNotNull(def) + custom
    }
    val customEvents = remember(events) { events.filter { !it.isDefault } }

    // 初始为 null：所有事件卡片全部收起呈 NFC 卡包叠放态
    var focusedEventId by remember { mutableStateOf<String?>(null) }
    val activeFocusedEvent = remember(focusedEventId, orderedEvents) {
        focusedEventId?.let { id -> orderedEvents.firstOrNull { it.id == id } }
    }

    fun collectEventMedia(ev: LifeEvent): List<Pair<File, Boolean>> {
        val standaloneThumbs = standaloneByEvent[ev.id]
            .orEmpty()
            .sortedByDescending { it.createdAtEpochMs }
            .map { it.file to it.isVideo }
        val billThumbs = ev.eventTransactions
            .flatMap { attachmentsByTx[it.id].orEmpty() }
            .sortedByDescending { it.first.createdAtEpochMs }
            .map { (att, file) -> file to (att.caption == "VIDEO" || isVideoFilePath(file.name)) }
        return standaloneThumbs + billThumbs
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AnimatedContent(
            targetState = activeFocusedEvent?.id,
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
            },
            label = "nfc_wallet_focus_transition",
        ) { targetFocusedId ->
            val focusedEv = targetFocusedId?.let { id -> orderedEvents.firstOrNull { it.id == id } }
            if (focusedEv == null) {
                // 态 1：全部卡片收起，NFC 卡包层叠展示；轻点任一张置顶展开
                val cardHeight = 166.dp
                val stackStep = 66.dp
                val totalHeight = if (orderedEvents.isEmpty()) 0.dp else (stackStep * (orderedEvents.size - 1)) + cardHeight
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(totalHeight),
                ) {
                    orderedEvents.forEachIndexed { idx, ev ->
                        val palette = resolveNfcCardColors(ev, idx)
                        val isFrontmost = idx == orderedEvents.lastIndex
                        val media = remember(ev.id, standaloneByEvent, attachmentsByTx) { collectEventMedia(ev) }
                        val interaction = remember(ev.id) { MutableInteractionSource() }
                        val cardShape = RoundedCornerShape(28.dp)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(cardHeight)
                                .offset(y = stackStep * idx)
                                .zIndex(idx.toFloat())
                                .centlorePressScale(interaction, pressedScale = 0.988f)
                                .shadow(
                                    elevation = (3 + idx.coerceAtMost(4)).dp,
                                    shape = cardShape,
                                    ambientColor = Color.Black.copy(alpha = 0.14f),
                                    spotColor = Color.Black.copy(alpha = 0.14f),
                                )
                                .clip(cardShape)
                                .background(palette.container)
                                .border(1.dp, palette.border, cardShape)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { focusedEventId = ev.id },
                                )
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            // 卡片顶部露出条（每张折叠卡均清晰可见：图标 + 名称 + 日期区间标签 + 金额）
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
                                        tone = if (ev.iconKind == "GLYPH" && ev.isDefault) {
                                            FlowerSemanticTone.WHITE_TRANSLUCENT
                                        } else {
                                            ev.tone
                                        },
                                        stickerKind = ev.iconKind,
                                        stickerValue = ev.iconValue,
                                        size = 40.dp,
                                        iconSize = 18.dp,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = ev.name,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(
                                                fontSize = 16.5.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = (-0.3).sp,
                                                color = palette.content,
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
                                                    color = palette.secondaryContent,
                                                    fontFeatureSettings = TABULAR_NUMS,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                ),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "¥ ${formatCentsGrouped(ev.spendCents)}",
                                    style = TextStyle(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black,
                                        color = palette.content,
                                        fontFeatureSettings = TABULAR_NUMS,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }

                            if (isFrontmost) {
                                if (media.isNotEmpty()) {
                                    EventCardFivePhotoStrip(media = media)
                                } else {
                                    Text(
                                        text = stringResource(R.string.memories_nfc_collapsed_hint),
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            color = palette.secondaryContent,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // 态 2：选中卡片置顶展开为焦点主卡（再次点击进入事件详情），其余卡片折叠放至下方
                val focusedIdx = orderedEvents.indexOfFirst { it.id == focusedEv.id }.coerceAtLeast(0)
                val focusedPalette = resolveNfcCardColors(focusedEv, focusedIdx)
                val focusedMedia = remember(focusedEv.id, standaloneByEvent, attachmentsByTx) {
                    collectEventMedia(focusedEv)
                }
                val otherEvents = orderedEvents.filter { it.id != focusedEv.id }
                val heroInteraction = remember(focusedEv.id) { MutableInteractionSource() }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    // 置顶焦点主卡（二次点击直接进入 EventDetailScreen）
                    TicketNotchCard(
                        modifier = Modifier
                            .centlorePressScale(heroInteraction, pressedScale = 0.985f)
                            .clickable(
                                interactionSource = heroInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = { onEventClick(focusedEv.id) },
                            ),
                        cornerRadius = 30.dp,
                        notchRadius = 11.dp,
                        containerColor = focusedPalette.container,
                        perforationColor = focusedPalette.content.copy(alpha = 0.16f),
                        upperContent = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    CategoryStickerBadge(
                                        glyph = focusedEv.glyph,
                                        tone = if (focusedEv.iconKind == "GLYPH" && focusedEv.isDefault) {
                                            FlowerSemanticTone.WHITE_TRANSLUCENT
                                        } else {
                                            focusedEv.tone
                                        },
                                        stickerKind = focusedEv.iconKind,
                                        stickerValue = focusedEv.iconValue,
                                        size = 46.dp,
                                        iconSize = 20.dp,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = focusedEv.name,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(
                                                fontSize = 21.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = (-0.5).sp,
                                                color = focusedPalette.content,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                        if (focusedEv.hasDateRange) {
                                            Text(
                                                text = focusedEv.dateLocationSubtitle,
                                                style = TextStyle(
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = focusedPalette.secondaryContent,
                                                    fontFeatureSettings = TABULAR_NUMS,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                ),
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(focusedPalette.badgeBg)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.memories_nfc_tap_to_enter),
                                        style = TextStyle(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = focusedPalette.content,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            SplitAmountText(
                                cents = focusedEv.spendCents,
                                currencySize = 18.sp,
                                wholeSize = 34.sp,
                                decimalSize = 17.sp,
                                currencyColor = focusedPalette.content.copy(alpha = 0.78f),
                                wholeColor = focusedPalette.content,
                                decimalColor = focusedPalette.secondaryContent,
                            )
                        },
                        lowerContent = {
                            if (focusedMedia.isNotEmpty()) {
                                EventCardFivePhotoStrip(media = focusedMedia)
                            } else {
                                Text(
                                    text = stringResource(R.string.memories_event_card_no_photos_yet),
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        color = focusedPalette.secondaryContent,
                                    ),
                                )
                            }
                        },
                    )

                    // 其余卡片折叠区 + 一键全部收起控制
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (otherEvents.isNotEmpty()) {
                                stringResource(R.string.memories_nfc_other_cards_format, otherEvents.size)
                            } else {
                                stringResource(R.string.select_event_count_format, orderedEvents.size)
                            },
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurfaceVariant,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceContainerLow)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { focusedEventId = null },
                                )
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.memories_nfc_collapse_all),
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.primary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }

                    if (otherEvents.isNotEmpty()) {
                        val foldedHeight = 104.dp
                        val foldedStep = 56.dp
                        val deckHeight = (foldedStep * (otherEvents.size - 1)) + foldedHeight
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(deckHeight),
                        ) {
                            otherEvents.forEachIndexed { idx, ev ->
                                val origIdx = orderedEvents.indexOfFirst { it.id == ev.id }.coerceAtLeast(0)
                                val palette = resolveNfcCardColors(ev, origIdx)
                                val cardInteraction = remember(ev.id) { MutableInteractionSource() }
                                val cardShape = RoundedCornerShape(24.dp)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(foldedHeight)
                                        .offset(y = foldedStep * idx)
                                        .zIndex(idx.toFloat())
                                        .centlorePressScale(cardInteraction, pressedScale = 0.985f)
                                        .shadow(
                                            elevation = (2 + idx.coerceAtMost(3)).dp,
                                            shape = cardShape,
                                            ambientColor = Color.Black.copy(alpha = 0.12f),
                                            spotColor = Color.Black.copy(alpha = 0.12f),
                                        )
                                        .clip(cardShape)
                                        .background(palette.container)
                                        .border(1.dp, palette.border, cardShape)
                                        .clickable(
                                            interactionSource = cardInteraction,
                                            indication = null,
                                            role = Role.Button,
                                            onClick = { focusedEventId = ev.id },
                                        )
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        CategoryStickerBadge(
                                            glyph = ev.glyph,
                                            tone = if (ev.iconKind == "GLYPH" && ev.isDefault) {
                                                FlowerSemanticTone.WHITE_TRANSLUCENT
                                            } else {
                                                ev.tone
                                            },
                                            stickerKind = ev.iconKind,
                                            stickerValue = ev.iconValue,
                                            size = 34.dp,
                                            iconSize = 16.dp,
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = ev.name,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = TextStyle(
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = palette.content,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                ),
                                            )
                                            if (ev.hasDateRange) {
                                                Text(
                                                    text = ev.dateLocationSubtitle,
                                                    maxLines = 1,
                                                    style = TextStyle(
                                                        fontSize = 10.5.sp,
                                                        color = palette.secondaryContent,
                                                        fontFeatureSettings = TABULAR_NUMS,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "¥ ${formatCentsGrouped(ev.spendCents)}",
                                        style = TextStyle(
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = palette.content,
                                            fontFeatureSettings = TABULAR_NUMS,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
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
    attachmentsByTx: Map<String, List<Pair<TransactionAttachmentRecord, File>>>,
    onTransactionClick: (String) -> Unit,
    onEventClick: (String) -> Unit,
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

    val standaloneByEvent by LedgerRepository.standaloneEventPhotos.collectAsState()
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
                )
            }
        val billDated = transactions.flatMap { tx ->
            val mediaList = attachmentsByTx[tx.id].orEmpty()
            if (mediaList.isEmpty()) {
                emptyList()
            } else {
                val date = resolveTransactionLocalDate(tx)
                val evName = eventNameById[tx.eventId] ?: defaultEventName
                mediaList.map { (att, file) ->
                    date to TimelinePhotoTile(
                        id = att.id,
                        caption = tx.note.trim(),
                        eventId = tx.eventId,
                        eventName = evName,
                        transactionId = tx.id,
                        localFile = file,
                        isVideo = att.caption == "VIDEO" || isVideoFilePath(file.name),
                    )
                }
            }
        }
        // 同日内事件独立风景照严格置于账单备注照片之前
        (standaloneDated + billDated)
            .groupBy { it.first }
            .entries
            .sortedByDescending { it.key }
            .map { (date, pairs) ->
                val tiles = pairs.map { it.second }
                val wk = weekdayLabels[date.dayOfWeek].orEmpty()
                TimelineDateMilestone(
                    id = "real_${date}",
                    dateTitle = "${date.monthValue}月${date.dayOfMonth}日",
                    dateSubtitle = "${date.year} · $wk",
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
                    dateLabel = ms.dateTitle,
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
                LedgerRepository.deleteStandaloneEventPhoto(context, evId, photoId)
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
