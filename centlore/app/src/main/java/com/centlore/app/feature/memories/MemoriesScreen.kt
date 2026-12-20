package com.centlore.app.feature.memories

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centlore.app.R
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CentloreBottomBar
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreMediaViewerDialog
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.CentloreWavyProgress
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.LocalMediaThumbnail
import com.centlore.app.core.designsystem.component.MainTab
import com.centlore.app.core.designsystem.component.MediaViewerItem
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.component.SplitAmountText
import com.centlore.app.core.designsystem.component.TicketNotchCard
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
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
        CreateLifeEventExpressiveDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { createdName ->
                viewModel.createEvent(createdName)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun CreateLifeEventExpressiveDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var name by remember { mutableStateOf("") }
    val presetNames = listOf(
        stringResource(R.string.memories_preset_trip),
        stringResource(R.string.memories_preset_renovation),
        stringResource(R.string.memories_preset_fitness),
        stringResource(R.string.memories_preset_study),
        stringResource(R.string.memories_preset_pet),
        stringResource(R.string.memories_preset_upgrade),
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(cs.surface)
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(30.dp))
                .centloreClearFocusOnTap()
                .padding(horizontal = 22.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            FlowerDiscIcon(
                glyph = GlyphKind.SPARKLE_STAR,
                tone = FlowerSemanticTone.PRIMARY_CONTAINER,
                size = 58.dp,
                iconSize = 26.dp,
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = stringResource(R.string.memories_new_event_dialog_title),
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = stringResource(R.string.memories_new_event_dialog_subtitle),
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = cs.onSurfaceVariant,
                    ),
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LabeledExpressiveInputField(
                    label = stringResource(R.string.memories_new_event_input_label),
                    value = name,
                    onValueChange = { name = it.take(16) },
                    placeholder = stringResource(R.string.memories_new_event_hint),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "${name.length} / 16",
                    modifier = Modifier.align(Alignment.End),
                    style = TextStyle(
                        fontSize = 11.sp,
                        color = cs.onSurfaceVariant,
                        fontFeatureSettings = TABULAR_NUMS,
                    ),
                )
            }

            // 灵感快捷词条（轻点一键填入）
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(
                    text = stringResource(R.string.memories_new_event_presets_label),
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurfaceVariant,
                    ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    presetNames.forEach { preset ->
                        val active = name.trim() == preset
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) cs.primaryContainer else cs.surfaceContainerLow)
                                .border(
                                    width = 1.dp,
                                    color = if (active) cs.primary else cs.outlineVariant.copy(alpha = 0.45f),
                                    shape = CircleShape,
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { name = preset },
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = preset,
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) cs.primary else cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLow)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onDismiss,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.common_cancel),
                        style = TextStyle(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant,
                        ),
                    )
                }
                ExpressivePrimaryPillButton(
                    text = stringResource(R.string.memories_new_event_confirm_btn),
                    enabled = name.isNotBlank(),
                    heightDp = 48,
                    modifier = Modifier.weight(1.35f),
                    onClick = { onCreate(name.trim()) },
                )
            }
        }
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

// 按事件（零假数据）：主题色原生 M3E 票根主卡 + 专属生活事件卡片列表 + 空事件引导创建卡
@Composable
private fun CleanRealEventsView(
    events: List<LifeEvent>,
    attachmentsByTx: Map<String, List<Pair<TransactionAttachmentRecord, File>>>,
    onEventClick: (String) -> Unit,
    onOpenCreateEvent: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalCentloreSemanticPalettes.current.isDark
    val pillBg = if (isDark) cs.surface.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.72f)
    val standaloneByEvent by LedgerRepository.standaloneEventPhotos.collectAsState()

    val defaultEvent = events.firstOrNull { it.isDefault } ?: events.firstOrNull()
    val customEvents = events.filter { !it.isDefault }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 114.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 默认常驻事件主票根卡（合并直接添加的事件相册照 + 账单附图，独立照置前）
        if (defaultEvent != null) {
            val standaloneThumbs = standaloneByEvent[defaultEvent.id]
                .orEmpty()
                .sortedByDescending { it.createdAtEpochMs }
                .map { it.file to it.isVideo }
            val billThumbs = defaultEvent.eventTransactions
                .flatMap { attachmentsByTx[it.id].orEmpty() }
                .sortedByDescending { it.first.createdAtEpochMs }
                .map { (att, file) -> file to (att.caption == "VIDEO" || isVideoFilePath(file.name)) }
            val realMedia = standaloneThumbs + billThumbs
            val interaction = remember { MutableInteractionSource() }
            TicketNotchCard(
                modifier = Modifier
                    .centlorePressScale(interaction, pressedScale = 0.985f)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = { onEventClick(defaultEvent.id) },
                    ),
                cornerRadius = 30.dp,
                notchRadius = 11.dp,
                upperContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FlowerDiscIcon(
                                glyph = defaultEvent.glyph,
                                tone = FlowerSemanticTone.WHITE_TRANSLUCENT,
                                size = 46.dp,
                                iconSize = 20.dp,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = defaultEvent.name,
                                    style = TextStyle(
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-0.5).sp,
                                        color = cs.onPrimaryContainer,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                Text(
                                    text = defaultEvent.eventTypeLabel,
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(pillBg)
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.memories_album_count_format, realMedia.size),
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

                    Spacer(Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SplitAmountText(
                            cents = defaultEvent.spendCents,
                            currencySize = 18.sp,
                            wholeSize = 34.sp,
                            decimalSize = 17.sp,
                        )
                        Text(
                            text = stringResource(R.string.memories_total_tx_format, defaultEvent.displayTxCount),
                            modifier = Modifier.padding(bottom = 4.dp),
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                                fontFeatureSettings = TABULAR_NUMS,
                            ),
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    CentloreWavyProgress(targetProgress = defaultEvent.dateProgress)
                },
                lowerContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (realMedia.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                realMedia.take(3).forEach { (file, isVideo) ->
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(11.dp)),
                                    ) {
                                        LocalMediaThumbnail(
                                            file = file,
                                            isVideo = isVideo,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.memories_event_card_no_photos_yet),
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.68f),
                                ),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(pillBg)
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.memories_open_event_cta),
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.primary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                },
            )
        }

        // 专属生活事件标题栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = stringResource(R.string.memories_custom_events_section),
                style = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Text(
                text = stringResource(R.string.select_event_count_format, customEvents.size),
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = cs.onSurfaceVariant,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }

        if (customEvents.isEmpty()) {
            // 零假数据时的清爽引导卡：直接邀请用户新建第一个专属生活事件
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(cs.surfaceContainerLow)
                    .border(1.dp, cs.outlineVariant.copy(alpha = 0.55f), RoundedCornerShape(26.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onOpenCreateEvent,
                    )
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(cs.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    PlusGlyphIcon(tint = cs.primary, size = 20.dp, strokeWidthDp = 2.4.dp)
                }
                Text(
                    text = stringResource(R.string.memories_custom_events_empty_title),
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = stringResource(R.string.memories_custom_events_empty_sub),
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        color = cs.onSurfaceVariant,
                        lineHeight = 18.sp,
                    ),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                customEvents.forEach { ev ->
                    val evStandalone = standaloneByEvent[ev.id]
                        .orEmpty()
                        .sortedByDescending { it.createdAtEpochMs }
                        .map { it.file to it.isVideo }
                    val evBill = ev.eventTransactions
                        .flatMap { attachmentsByTx[it.id].orEmpty() }
                        .sortedByDescending { it.first.createdAtEpochMs }
                        .map { (att, file) -> file to (att.caption == "VIDEO" || isVideoFilePath(file.name)) }
                    val evMedia = evStandalone + evBill
                    val cardInteraction = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .centlorePressScale(cardInteraction, pressedScale = 0.985f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(cs.surfaceContainerLow)
                            .clickable(
                                interactionSource = cardInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = { onEventClick(ev.id) },
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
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
                                FlowerDiscIcon(
                                    glyph = ev.glyph,
                                    tone = ev.tone,
                                    size = 44.dp,
                                    iconSize = 19.dp,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = ev.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = cs.onSurface,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                    Text(
                                        text = ev.dateLocationSubtitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(fontSize = 11.5.sp, color = cs.onSurfaceVariant),
                                    )
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "¥ ${formatCentsGrouped(ev.spendCents)}",
                                    style = TextStyle(
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = cs.onSurface,
                                        fontFeatureSettings = TABULAR_NUMS,
                                    ),
                                )
                                Text(
                                    text = "${ev.displayTxCount} 笔 · ${evMedia.size} 张",
                                    style = TextStyle(
                                        fontSize = 11.sp,
                                        color = cs.onSurfaceVariant,
                                        fontFeatureSettings = TABULAR_NUMS,
                                    ),
                                )
                            }
                        }

                        if (evMedia.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                evMedia.take(4).forEach { (file, isVideo) ->
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(14.dp)),
                                    ) {
                                        LocalMediaThumbnail(
                                            file = file,
                                            isVideo = isVideo,
                                            modifier = Modifier.fillMaxSize(),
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
