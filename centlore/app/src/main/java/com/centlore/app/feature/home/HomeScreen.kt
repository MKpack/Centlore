package com.centlore.app.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.model.StandaloneEventPhoto
import com.centlore.app.core.model.formatPhotoCompactTimestamp
import com.centlore.app.core.model.formatPhotoDateTimeLabel
import com.centlore.app.core.model.formatPhotoEpochDateLabel
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CentloreBottomBar
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreMediaViewerDialog
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.CentloreWavyProgress
import com.centlore.app.core.designsystem.component.ChevronDownSmallIcon
import com.centlore.app.core.designsystem.component.ExpressiveActionChip
import com.centlore.app.core.designsystem.component.ExpressiveActionChipStyle
import com.centlore.app.core.designsystem.component.EyeVisibilityIcon
import com.centlore.app.core.designsystem.component.LocalMediaThumbnail
import com.centlore.app.core.designsystem.component.MainTab
import com.centlore.app.core.designsystem.component.MediaViewerItem
import com.centlore.app.core.designsystem.component.QuickRecordFabMenuOverlay
import com.centlore.app.core.designsystem.component.SplitAmountText
import com.centlore.app.core.designsystem.component.TicketNotchCard
import com.centlore.app.core.designsystem.component.TransactionRowItem
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.component.dialog.SelectEventBottomSheet
import com.centlore.app.core.designsystem.component.isVideoFilePath
import com.centlore.app.core.designsystem.theme.LocalCentloreSemanticPalettes
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.EventScheduleStatus
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.feature.home.components.HomeRecentEventsGrid
import com.centlore.app.feature.memories.components.EventEditorDialog
import com.centlore.domain.model.TransactionAttachmentRecord
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate

// 05_首页 & 05b_首页_深色 & 05c_首页_事件视角 & 05d_长按模板菜单（严格对齐 2026-12-12 15:52 定稿）：
// - 默认常驻事件视角：我的日常 ⌄ + 11月徽章 + 隐私小眼睛 + 日期波浪进度条（第 18 / 30 天）+ 今日记录 + 最近事件
// - 事件视角（05c）：事件名 ⌄ + 日期波浪进度条（第 2 / 3 天）+ 起止日期/日均支出票根 + 事件记录 + 精选影像横排
// - 长按「+」呼出 05d 快捷模板菜单，轻触一键入账
@Composable
fun HomeRoute(
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: (String?) -> Unit,
    onEventClick: (String, Int) -> Unit,
    onTransactionClick: (String) -> Unit = {},
    onAvatarClick: () -> Unit,
    initialEventScopeId: String? = null,
    initialShowQuickMenu: Boolean = false,
    onScopeEventChanged: (String?) -> Unit = {},
    showBottomBar: Boolean = true,
    showTopAvatar: Boolean = true,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val standaloneMap by viewModel.standaloneEventPhotos.collectAsState()
    val allAttachments by viewModel.allTransactionAttachments.collectAsState()
    val customEventIcons by viewModel.customEventIcons.collectAsState()
    var showEventSelector by remember { mutableStateOf(false) }
    var showCreateEventDialog by remember { mutableStateOf(false) }
    var showQuickMenu by remember { mutableStateOf(initialShowQuickMenu) }

    androidx.compose.runtime.LaunchedEffect(initialEventScopeId) {
        if (initialEventScopeId != null) {
            viewModel.selectScopeEvent(initialEventScopeId)
        }
    }
    androidx.compose.runtime.LaunchedEffect(uiState.selectedScopeEventId) {
        onScopeEventChanged(uiState.selectedScopeEventId)
    }

    HomeScreen(
        uiState = uiState,
        standaloneEventPhotos = standaloneMap,
        allTransactionAttachments = allAttachments,
        showQuickMenu = showQuickMenu,
        showBottomBar = showBottomBar,
        showTopAvatar = showTopAvatar,
        onToggleMask = viewModel::toggleAmountMask,
        onOpenScopeSheet = { showEventSelector = true },
        onExitEventScope = { viewModel.selectScopeEvent(null) },
        onSelectTab = onSelectTab,
        onAddTransactionClick = { onAddTransactionClick(uiState.selectedScopeEventId) },
        onOpenQuickMenu = { showQuickMenu = true },
        onDismissQuickMenu = { showQuickMenu = false },
        onSelectQuickTemplate = { tpl ->
            viewModel.recordQuickTemplate(tpl)
            showQuickMenu = false
        },
        onEventClick = onEventClick,
        onOpenNewEventDialog = { showCreateEventDialog = true },
        onTransactionClick = onTransactionClick,
        onDeleteStandalonePhoto = viewModel::deleteStandaloneEventPhoto,
        onAvatarClick = onAvatarClick,
    )

    if (showEventSelector) {
        SelectEventBottomSheet(
            title = stringResource(R.string.home_switch_scope_title),
            events = uiState.allEvents,
            selectedEventId = uiState.selectedScopeEventId ?: "ev_default",
            includeAllOption = false,
            onSelectEvent = { evId ->
                viewModel.selectScopeEvent(evId)
                showEventSelector = false
            },
            onRequestCreateDialog = {
                showEventSelector = false
                showCreateEventDialog = true
            },
            onDismiss = { showEventSelector = false },
        )
    }

    if (showCreateEventDialog) {
        EventEditorDialog(
            editingEvent = null,
            customIcons = customEventIcons,
            onDismiss = { showCreateEventDialog = false },
            onConfirm = { draft ->
                viewModel.createEventAndSelect(
                    name = draft.name,
                    glyph = draft.glyph,
                    tone = draft.tone,
                    iconKind = draft.iconKind,
                    iconValue = draft.iconValue,
                    startDateIso = draft.startDateIso,
                    endDateIso = draft.endDateIso,
                )
                showCreateEventDialog = false
            },
        )
    }
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    standaloneEventPhotos: Map<String, List<StandaloneEventPhoto>> = emptyMap(),
    allTransactionAttachments: List<TransactionAttachmentRecord> = emptyList(),
    showQuickMenu: Boolean,
    onToggleMask: () -> Unit,
    onOpenScopeSheet: () -> Unit,
    onExitEventScope: () -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onOpenQuickMenu: () -> Unit,
    onDismissQuickMenu: () -> Unit,
    onSelectQuickTemplate: (com.centlore.app.core.model.QuickTemplateItem) -> Unit,
    onEventClick: (String, Int) -> Unit,
    onOpenNewEventDialog: () -> Unit = {},
    onTransactionClick: (String) -> Unit = {},
    onDeleteStandalonePhoto: (String, String) -> Unit = { _, _ -> },
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBottomBar: Boolean = true,
    showTopAvatar: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalCentloreSemanticPalettes.current.isDark
    val stubBg = if (isDark) cs.surface.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.64f)
    val pillBg = if (isDark) cs.surface.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.74f)
    val activeEvent = uiState.activeEvent

    CentloreCanvas(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blur(if (showQuickMenu) 14.dp else 0.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp),
            ) {
                // 固定顶栏（与全局 40dp 头像像素对齐，内容滚动不遮挡）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onOpenScopeSheet,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = activeEvent?.name ?: uiState.defaultEventName,
                                style = TextStyle(
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-0.8).sp,
                                    color = cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            ChevronDownSmallIcon(tint = cs.onSurfaceVariant, size = 18.dp)
                        }

                        if (activeEvent == null) {
                            val today = remember { LocalDate.now() }
                            val weekdayText = when (today.dayOfWeek) {
                                DayOfWeek.MONDAY -> stringResource(R.string.weekday_mon)
                                DayOfWeek.TUESDAY -> stringResource(R.string.weekday_tue)
                                DayOfWeek.WEDNESDAY -> stringResource(R.string.weekday_wed)
                                DayOfWeek.THURSDAY -> stringResource(R.string.weekday_thu)
                                DayOfWeek.FRIDAY -> stringResource(R.string.weekday_fri)
                                DayOfWeek.SATURDAY -> stringResource(R.string.weekday_sat)
                                DayOfWeek.SUNDAY -> stringResource(R.string.weekday_sun)
                            }
                            Row(
                                modifier = Modifier.padding(top = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(14.dp)
                                        .background(cs.outlineVariant.copy(alpha = 0.7f)),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = stringResource(
                                            R.string.home_today_date_badge_format,
                                            today.monthValue,
                                            today.dayOfMonth,
                                        ),
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.onSurface.copy(alpha = 0.78f),
                                            fontFeatureSettings = TABULAR_NUMS,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                    Text(
                                        text = weekdayText,
                                        style = TextStyle(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = cs.primary.copy(alpha = 0.88f),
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
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 116.dp),
                ) {

            if (activeEvent != null) {
                // 05c_首页_事件视角
                HomeEventScopeContent(
                    event = activeEvent,
                    standaloneEventPhotos = standaloneEventPhotos,
                    allTransactionAttachments = allTransactionAttachments,
                    isAmountMasked = uiState.isAmountMasked,
                    onToggleMask = onToggleMask,
                    stubBg = stubBg,
                    pillBg = pillBg,
                    onExitEventScope = onExitEventScope,
                    onOpenEventRecords = { onEventClick(activeEvent.id, 1) },
                    onOpenEventPhotos = { onEventClick(activeEvent.id, 0) },
                    onTransactionClick = onTransactionClick,
                    onDeleteStandalonePhoto = onDeleteStandalonePhoto,
                )
            } else {
                // 05_首页 / 05b_首页_深色（无预算纯票根总览 + 隐私小眼睛；轻点卡片进入该事件详情）
                TicketNotchCard(
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { onEventClick("ev_default", 1) },
                    ),
                    cornerRadius = 30.dp,
                    notchRadius = 12.dp,
                    upperContent = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onToggleMask,
                                ),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_monthly_expense),
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                EyeVisibilityIcon(
                                    masked = uiState.isAmountMasked,
                                    tint = cs.onPrimaryContainer.copy(alpha = 0.65f),
                                    size = 15.dp,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pillBg)
                                    .padding(horizontal = 11.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.common_day_progress_format, uiState.monthDayElapsed, uiState.monthDayTotal),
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

                        // 固定高度金额槽位：隐藏/显示切换时零高度跳动，不影响下方任何组件
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (uiState.isAmountMasked) {
                                Text(
                                    text = "¥ ****",
                                    maxLines = 1,
                                    style = TextStyle(
                                        fontSize = 38.sp,
                                        fontWeight = FontWeight.Black,
                                        color = cs.onPrimaryContainer,
                                        fontFeatureSettings = TABULAR_NUMS,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            } else {
                                SplitAmountText(
                                    cents = uiState.monthlyExpenseCents,
                                    currencySize = 20.sp,
                                    wholeSize = 42.sp,
                                    decimalSize = 21.sp,
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        CentloreWavyProgress(
                            targetProgress = uiState.monthDayElapsed.toFloat() / uiState.monthDayTotal.coerceAtLeast(1).toFloat(),
                        )
                    },
                    lowerContent = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HomeStubPill(
                                label = stringResource(R.string.home_monthly_income),
                                valueText = if (uiState.isAmountMasked) "¥ ****" else "¥ ${formatCentsGrouped(uiState.monthlyIncomeCents)}",
                                backgroundColor = stubBg,
                                modifier = Modifier.weight(1f),
                            )
                            HomeStubPill(
                                label = stringResource(R.string.home_monthly_balance),
                                valueText = if (uiState.isAmountMasked) "¥ ****" else "¥ ${formatCentsGrouped(uiState.monthlyBalanceCents)}",
                                backgroundColor = stubBg,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    },
                )

                Spacer(Modifier.height(20.dp))

                // 最近记录（可点击任意一条查看账单详情页）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.home_today_records),
                        style = TextStyle(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    HomeSectionActionPill(
                        label = stringResource(R.string.home_view_all_records),
                        onClick = { onEventClick("ev_default", 1) },
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (uiState.recentTransactions.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(cs.surfaceContainerLow)
                            .padding(horizontal = 18.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.home_recent_empty_title),
                            style = TextStyle(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Text(
                            text = stringResource(R.string.home_recent_empty_sub),
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = cs.onSurfaceVariant,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        uiState.recentTransactions.forEachIndexed { idx, tx ->
                            TransactionRowItem(
                                transaction = tx,
                                shape = contiguousGroupItemShape(idx, uiState.recentTransactions.size),
                                showDateWithTime = true,
                                isAmountMasked = uiState.isAmountMasked,
                                onClick = { onTransactionClick(tx.id) },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                // 最近事件
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.home_recent_events),
                            style = TextStyle(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        val ongoingCount = uiState.recentEvents.count {
                            it.scheduleStatus == EventScheduleStatus.ONGOING
                        }
                        val upcomingCount = uiState.recentEvents.count {
                            it.scheduleStatus == EventScheduleStatus.UPCOMING
                        }
                        val statusBadgeText = when {
                            ongoingCount > 0 -> stringResource(R.string.home_ongoing_events_format, ongoingCount)
                            upcomingCount > 0 -> stringResource(R.string.home_upcoming_events_format, upcomingCount)
                            uiState.recentEvents.isNotEmpty() -> stringResource(R.string.home_ended_events_format, uiState.recentEvents.size)
                            else -> null
                        }
                        if (statusBadgeText != null) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(cs.surfaceContainerLow)
                                    .padding(horizontal = 8.dp, vertical = 2.5.dp),
                            ) {
                                Text(
                                    text = statusBadgeText,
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
                    }
                    ExpressiveActionChip(
                        label = stringResource(R.string.memories_new_event),
                        style = ExpressiveActionChipStyle.SECONDARY_NAV,
                        leadingPlus = true,
                        onClick = onOpenNewEventDialog,
                    )
                }

                Spacer(Modifier.height(10.dp))

                val homeContext = LocalContext.current
                val recentEventMediaMap = remember(
                    uiState.allEvents,
                    standaloneEventPhotos,
                    allTransactionAttachments,
                ) {
                    val attachmentsByTx = allTransactionAttachments
                        .mapNotNull { att ->
                            val f = File(homeContext.filesDir, att.relativePath)
                            if (f.exists()) att to f else null
                        }
                        .groupBy { it.first.transactionId }

                    uiState.allEvents
                        .filter { !it.isDefault }
                        .associate { ev ->
                            val standaloneList = standaloneEventPhotos[ev.id]
                                .orEmpty()
                                .sortedByDescending { it.createdAtEpochMs }
                                .map { it.file to it.isVideo }
                            val billList = ev.eventTransactions
                                .flatMap { attachmentsByTx[it.id].orEmpty() }
                                .sortedByDescending { it.first.createdAtEpochMs }
                                .map { (att, file) -> file to (att.caption == "VIDEO" || isVideoFilePath(file.name)) }
                            ev.id to (standaloneList + billList)
                        }
                }

                HomeRecentEventsGrid(
                    events = uiState.recentEvents,
                    mediaByEvent = recentEventMediaMap,
                    isAmountMasked = uiState.isAmountMasked,
                    onEventClick = { id -> onEventClick(id, 1) },
                    onCreateEventClick = onOpenNewEventDialog,
                )

                Spacer(Modifier.height(20.dp))

                // 相册（置于最近事件下方，实时展示最近添加的本地图片/视频，独立事件生活照置前）
                HomeRecentAlbumSection(
                    transactions = uiState.allTransactions,
                    events = uiState.allEvents,
                    defaultEventName = uiState.defaultEventName,
                    standaloneEventPhotos = standaloneEventPhotos,
                    allTransactionAttachments = allTransactionAttachments,
                    onOpenAllPhotos = { onEventClick("ev_default", 0) },
                    onTransactionClick = onTransactionClick,
                    onDeleteStandalonePhoto = onDeleteStandalonePhoto,
                )
                }
            }
        }

        if (showBottomBar) {
            CentloreBottomBar(
                currentTab = MainTab.HOME,
                onSelectTab = onSelectTab,
                onAddClick = onAddTransactionClick,
                onAddLongPress = onOpenQuickMenu,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        }

        AnimatedVisibility(
            visible = showQuickMenu,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            QuickRecordFabMenuOverlay(
                templates = uiState.quickTemplates,
                onSelectTemplate = onSelectQuickTemplate,
                onOpenFullRecord = {
                    onDismissQuickMenu()
                    onAddTransactionClick()
                },
                onDismiss = onDismissQuickMenu,
            )
        }
    }
}

@Composable
private fun HomeEventScopeContent(
    event: LifeEvent,
    standaloneEventPhotos: Map<String, List<StandaloneEventPhoto>>,
    allTransactionAttachments: List<TransactionAttachmentRecord>,
    isAmountMasked: Boolean,
    onToggleMask: () -> Unit,
    stubBg: Color,
    pillBg: Color,
    @Suppress("UNUSED_PARAMETER") onExitEventScope: () -> Unit,
    onOpenEventRecords: () -> Unit,
    onOpenEventPhotos: () -> Unit,
    onTransactionClick: (String) -> Unit = {},
    onDeleteStandalonePhoto: (String, String) -> Unit = { _, _ -> },
) {
    val cs = MaterialTheme.colorScheme
    val dailyAvgCents = event.spendCents / event.durationDays.coerceAtLeast(1)

    TicketNotchCard(
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = onOpenEventRecords,
        ),
        cornerRadius = 30.dp,
        notchRadius = 12.dp,
        upperContent = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onToggleMask,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.home_event_net_spend),
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                        ),
                    )
                    EyeVisibilityIcon(
                        masked = isAmountMasked,
                        tint = cs.onPrimaryContainer.copy(alpha = 0.65f),
                        size = 15.dp,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillBg)
                        .padding(horizontal = 11.dp, vertical = 4.dp),
                ) {
                    val progressPillText = when (event.scheduleStatus) {
                        EventScheduleStatus.UPCOMING -> stringResource(R.string.event_status_upcoming)
                        EventScheduleStatus.ENDED -> stringResource(R.string.event_status_ended)
                        EventScheduleStatus.ONGOING -> stringResource(
                            R.string.common_day_progress_format,
                            event.elapsedDays,
                            event.durationDays,
                        )
                    }
                    Text(
                        text = progressPillText,
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary,
                            fontFeatureSettings = TABULAR_NUMS,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (isAmountMasked) {
                    Text(
                        text = "¥ ****",
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black,
                            color = cs.onPrimaryContainer,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                } else {
                    SplitAmountText(
                        cents = event.spendCents,
                        currencySize = 20.sp,
                        wholeSize = 40.sp,
                        decimalSize = 20.sp,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            CentloreWavyProgress(
                targetProgress = event.dateProgress,
            )
        },
        lowerContent = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HomeStubPill(
                    label = stringResource(R.string.home_event_date_range),
                    valueText = event.dateRangeShort,
                    backgroundColor = stubBg,
                    modifier = Modifier.weight(1f),
                )
                HomeStubPill(
                    label = stringResource(R.string.home_event_daily_avg),
                    valueText = if (isAmountMasked) "¥ ****" else "¥ ${formatCentsGrouped(dailyAvgCents)}",
                    backgroundColor = stubBg,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    )

    Spacer(Modifier.height(18.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = stringResource(R.string.home_event_recent_records),
            style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
        )
        HomeSectionActionPill(
            label = stringResource(R.string.home_view_all_records),
            onClick = onOpenEventRecords,
        )
    }

    Spacer(Modifier.height(10.dp))

    val evTxs = event.eventTransactions.take(3)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        evTxs.forEachIndexed { idx, tx ->
            TransactionRowItem(
                transaction = tx,
                shape = contiguousGroupItemShape(idx, evTxs.size),
                showEventBadge = false,
                showDateWithTime = true,
                isAmountMasked = isAmountMasked,
                onClick = { onTransactionClick(tx.id) },
            )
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
            text = stringResource(R.string.home_event_featured_photos),
            style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
        )
        HomeSectionActionPill(
            label = stringResource(R.string.home_daily_photos_more),
            onClick = onOpenEventPhotos,
        )
    }

    Spacer(Modifier.height(10.dp))

    val context = LocalContext.current
    val standaloneForEvent = remember(standaloneEventPhotos, event.id) {
        standaloneEventPhotos[event.id].orEmpty().sortedByDescending { it.createdAtEpochMs }
    }
    val txById = remember(event.eventTransactions) { event.eventTransactions.associateBy { it.id } }
    val rawEventAttachments = remember(allTransactionAttachments, txById) {
        allTransactionAttachments.filter { it.transactionId in txById }
    }
    val existingEventMedia = remember(rawEventAttachments) {
        rawEventAttachments
            .sortedByDescending { it.createdAtEpochMs }
            .mapNotNull { att ->
                val f = File(context.filesDir, att.relativePath)
                if (f.exists()) att to f else null
            }
    }
    var homeMediaViewerIndex by remember { mutableStateOf<Int?>(null) }
    val homeMediaPairs = remember(standaloneForEvent, existingEventMedia, txById, event.name, event.glyph, event.id) {
        val standaloneItems = standaloneForEvent.map { sp ->
            MediaViewerItem(
                id = sp.id,
                file = sp.file,
                isVideo = sp.isVideo,
                title = event.name,
                dateLabel = formatPhotoDateTimeLabel(sp.createdAtEpochMs),
                amountLabel = "",
                glyph = event.glyph,
                tone = FlowerSemanticTone.PRIMARY_CONTAINER,
                standaloneEventId = event.id,
            ) to formatPhotoCompactTimestamp(sp.createdAtEpochMs)
        }
        val billItems = existingEventMedia.map { (att, file) ->
            val tx = txById[att.transactionId]
            val amt = tx?.let {
                val sign = when (it.kind) {
                    TransactionKind.INCOME -> "+"
                    TransactionKind.EXPENSE -> "-"
                    TransactionKind.TRANSFER -> ""
                }
                "${sign}¥${formatCentsGrouped(it.amountCents)}"
            }.orEmpty()
            MediaViewerItem(
                id = att.id,
                file = file,
                isVideo = att.caption == "VIDEO" || isVideoFilePath(file.name),
                title = tx?.note?.trim().orEmpty(),
                dateLabel = formatPhotoDateTimeLabel(att.createdAtEpochMs),
                amountLabel = amt,
                glyph = tx?.glyph,
                tone = tx?.tone ?: FlowerSemanticTone.PRIMARY_CONTAINER,
                stickerKind = tx?.stickerKind ?: "GLYPH",
                stickerValue = tx?.stickerValue.orEmpty(),
                transactionId = tx?.id,
                relativePath = att.relativePath,
            ) to formatPhotoCompactTimestamp(att.createdAtEpochMs)
        }
        (standaloneItems + billItems).take(8)
    }
    val homeMediaViewerItems = remember(homeMediaPairs) { homeMediaPairs.map { it.first } }

    if (homeMediaViewerItems.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(cs.surfaceContainerLow)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenEventPhotos,
                )
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.event_album_empty_hint),
                style = TextStyle(fontSize = 12.5.sp, color = cs.onSurfaceVariant),
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            homeMediaPairs.forEachIndexed { idx, (item, compactTs) ->
                val file = item.file ?: return@forEachIndexed
                Box(
                    modifier = Modifier
                        .size(width = 112.dp, height = 92.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { homeMediaViewerIndex = idx },
                        ),
                ) {
                    LocalMediaThumbnail(
                        file = file,
                        isVideo = item.isVideo,
                        timestampLabel = compactTs,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        homeMediaViewerIndex?.let { startIdx ->
            CentloreMediaViewerDialog(
                items = homeMediaViewerItems,
                initialIndex = startIdx,
                onDismiss = { homeMediaViewerIndex = null },
                onDeleteStandalonePhoto = { evId, photoId ->
                    onDeleteStandalonePhoto(evId, photoId)
                },
                onNavigateToTransaction = onTransactionClick,
            )
        }
    }
}

@Composable
private fun HomeStubPill(
    label: String,
    valueText: String,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 11.sp,
                color = cs.onPrimaryContainer.copy(alpha = 0.68f),
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = valueText,
                maxLines = 1,
                style = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onPrimaryContainer,
                    fontFeatureSettings = TABULAR_NUMS,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }
}

@Composable
private fun HomeSectionActionPill(
    label: String,
    onClick: () -> Unit,
) {
    ExpressiveActionChip(
        label = label,
        style = ExpressiveActionChipStyle.SECONDARY_NAV,
        trailingChevron = true,
        onClick = onClick,
    )
}

@Composable
private fun HomeRecentAlbumSection(
    transactions: List<com.centlore.app.core.model.Transaction>,
    events: List<LifeEvent>,
    defaultEventName: String,
    standaloneEventPhotos: Map<String, List<StandaloneEventPhoto>>,
    allTransactionAttachments: List<TransactionAttachmentRecord>,
    onOpenAllPhotos: () -> Unit,
    onTransactionClick: (String) -> Unit,
    onDeleteStandalonePhoto: (String, String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val txById = remember(transactions) { transactions.associateBy { it.id } }
    val eventById = remember(events) { events.associateBy { it.id } }
    val eventNameById = remember(events, defaultEventName) {
        events.associate { it.id to it.name } + ("ev_default" to defaultEventName)
    }

    val allStandalone = remember(standaloneEventPhotos) {
        standaloneEventPhotos.values.flatten().sortedByDescending { it.createdAtEpochMs }
    }

    val rawAttachments = remember(allTransactionAttachments, txById) {
        allTransactionAttachments.filter { it.transactionId in txById }
    }
    val recentBillMedia = remember(rawAttachments) {
        rawAttachments
            .sortedByDescending { it.createdAtEpochMs }
            .mapNotNull { att ->
                val f = File(context.filesDir, att.relativePath)
                if (f.exists()) att to f else null
            }
    }

    val viewerPairs = remember(allStandalone, recentBillMedia, txById, eventById, eventNameById, defaultEventName) {
        val standaloneItems = allStandalone.map { sp ->
            val ev = eventById[sp.eventId]
            MediaViewerItem(
                id = sp.id,
                file = sp.file,
                isVideo = sp.isVideo,
                title = eventNameById[sp.eventId] ?: defaultEventName,
                dateLabel = formatPhotoDateTimeLabel(sp.createdAtEpochMs),
                amountLabel = "",
                glyph = ev?.glyph ?: GlyphKind.DAILY_JOURNAL,
                tone = FlowerSemanticTone.PRIMARY_CONTAINER,
                standaloneEventId = sp.eventId,
            ) to formatPhotoCompactTimestamp(sp.createdAtEpochMs)
        }
        val billItems = recentBillMedia.map { (att, file) ->
            val tx = txById[att.transactionId]
            val amt = tx?.let {
                val sign = when (it.kind) {
                    TransactionKind.INCOME -> "+"
                    TransactionKind.EXPENSE -> "-"
                    TransactionKind.TRANSFER -> ""
                }
                "${sign}¥${formatCentsGrouped(it.amountCents)}"
            }.orEmpty()
            MediaViewerItem(
                id = att.id,
                file = file,
                isVideo = att.caption == "VIDEO" || isVideoFilePath(file.name),
                title = tx?.note?.trim().orEmpty(),
                dateLabel = formatPhotoDateTimeLabel(att.createdAtEpochMs),
                amountLabel = amt,
                glyph = tx?.glyph,
                tone = tx?.tone ?: FlowerSemanticTone.PRIMARY_CONTAINER,
                stickerKind = tx?.stickerKind ?: "GLYPH",
                stickerValue = tx?.stickerValue.orEmpty(),
                transactionId = tx?.id,
                relativePath = att.relativePath,
            ) to formatPhotoCompactTimestamp(att.createdAtEpochMs)
        }
        (standaloneItems + billItems).take(12)
    }
    val viewerItems = remember(viewerPairs) { viewerPairs.map { it.first } }
    var viewerIndex by remember { mutableStateOf<Int?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.home_daily_photos_title),
            style = TextStyle(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
        HomeSectionActionPill(
            label = stringResource(R.string.home_daily_photos_more),
            onClick = onOpenAllPhotos,
        )
    }

    Spacer(Modifier.height(10.dp))

    if (viewerItems.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(cs.surfaceContainerLow)
                .padding(horizontal = 18.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.home_album_empty_hint),
                style = TextStyle(
                    fontSize = 12.5.sp,
                    color = cs.onSurfaceVariant,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            viewerPairs.forEachIndexed { idx, (item, compactTs) ->
                val file = item.file ?: return@forEachIndexed
                Box(
                    modifier = Modifier
                        .size(width = 114.dp, height = 96.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { viewerIndex = idx },
                        ),
                ) {
                    LocalMediaThumbnail(
                        file = file,
                        isVideo = item.isVideo,
                        timestampLabel = compactTs,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        viewerIndex?.let { startIdx ->
            CentloreMediaViewerDialog(
                items = viewerItems,
                initialIndex = startIdx,
                onDismiss = { viewerIndex = null },
                onDeleteStandalonePhoto = { evId, photoId ->
                    onDeleteStandalonePhoto(evId, photoId)
                },
                onNavigateToTransaction = onTransactionClick,
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "Home Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "Home Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HomeScreenPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        HomeScreen(
            uiState = HomeUiState(
                defaultEventName = "日常开销",
                monthlyExpenseCents = 342_850L,
                monthlyIncomeCents = 500_000L,
                monthlyBalanceCents = 157_150L,
                monthDayElapsed = 18,
                monthDayTotal = 30,
                recentTransactions = listOf(
                    com.centlore.app.core.model.Transaction(
                        id = "tx_p1",
                        title = "瑞幸咖啡",
                        kind = TransactionKind.EXPENSE,
                        categoryName = "瑞幸",
                        parentCategoryName = "饮品",
                        statsGroup = "饮品",
                        glyph = GlyphKind.COFFEE,
                        tone = FlowerSemanticTone.DINING,
                        accountName = "微信支付",
                        amountCents = 1_650L,
                        timeOrDateLabel = "09:18",
                        dateGroupLabel = "今天",
                    ),
                    com.centlore.app.core.model.Transaction(
                        id = "tx_p2",
                        title = "地铁通勤",
                        kind = TransactionKind.EXPENSE,
                        categoryName = "地铁",
                        parentCategoryName = "交通",
                        statsGroup = "交通",
                        glyph = GlyphKind.TRANSIT,
                        tone = FlowerSemanticTone.TRANSIT,
                        accountName = "支付宝",
                        amountCents = 400L,
                        timeOrDateLabel = "08:42",
                        dateGroupLabel = "今天",
                    ),
                ),
                recentEvents = listOf(
                    HomeEventCardModel(
                        id = "ev_p1",
                        name = "周末南京行",
                        glyph = GlyphKind.SPARKLE_STAR,
                        tone = FlowerSemanticTone.PRIMARY_CONTAINER,
                        spendCents = 128_000L,
                        dateRangeShort = "12.20 — 12.22",
                        hasDateRange = true,
                    ),
                ),
            ),
            showQuickMenu = false,
            onToggleMask = {},
            onOpenScopeSheet = {},
            onExitEventScope = {},
            onSelectTab = {},
            onAddTransactionClick = {},
            onOpenQuickMenu = {},
            onDismissQuickMenu = {},
            onSelectQuickTemplate = {},
            onEventClick = { _, _ -> },
            onAvatarClick = {},
        )
    }
}
