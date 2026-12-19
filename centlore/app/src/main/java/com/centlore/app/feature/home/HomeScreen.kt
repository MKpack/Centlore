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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centlore.app.R
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CentloreBottomBar
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.CentloreWavyProgress
import com.centlore.app.core.designsystem.component.ChevronDownSmallIcon
import com.centlore.app.core.designsystem.component.EyeVisibilityIcon
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.LocalMediaThumbnail
import com.centlore.app.core.designsystem.component.MainTab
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
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.feature.home.components.HomeRecentEventsGrid
import com.centlore.app.feature.home.components.QuickTemplateSettingsSheet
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
    viewModel: HomeViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var showEventSelector by remember { mutableStateOf(false) }
    var showQuickMenu by remember { mutableStateOf(initialShowQuickMenu) }
    var showQuickTemplateSettings by remember { mutableStateOf(false) }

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
        onOpenQuickTemplateSettings = { showQuickTemplateSettings = true },
        onSelectQuickTemplate = { tpl ->
            viewModel.recordQuickTemplate(tpl)
            showQuickMenu = false
        },
        onEventClick = onEventClick,
        onTransactionClick = onTransactionClick,
        onAvatarClick = onAvatarClick,
    )

    if (showQuickTemplateSettings) {
        QuickTemplateSettingsSheet(
            templates = uiState.quickTemplates,
            categories = uiState.categories,
            accounts = uiState.accounts,
            onAddTemplate = { title, cents, catName, glyph, tone, accName ->
                viewModel.addQuickTemplate(title, cents, catName, glyph, tone, accName)
            },
            onDeleteTemplate = viewModel::deleteQuickTemplate,
            onDismiss = { showQuickTemplateSettings = false },
        )
    }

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
            onCreateEvent = { name ->
                viewModel.createEventAndSelect(name)
                showEventSelector = false
            },
            onDismiss = { showEventSelector = false },
        )
    }
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    showQuickMenu: Boolean,
    onToggleMask: () -> Unit,
    onOpenScopeSheet: () -> Unit,
    onExitEventScope: () -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onOpenQuickMenu: () -> Unit,
    onDismissQuickMenu: () -> Unit,
    onOpenQuickTemplateSettings: () -> Unit = {},
    onSelectQuickTemplate: (com.centlore.app.core.model.QuickTemplateItem) -> Unit,
    onEventClick: (String, Int) -> Unit,
    onTransactionClick: (String) -> Unit = {},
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
                    stubBg = stubBg,
                    pillBg = pillBg,
                    onExitEventScope = onExitEventScope,
                    onOpenEventRecords = { onEventClick(activeEvent.id, 1) },
                    onOpenEventPhotos = { onEventClick(activeEvent.id, 0) },
                    onTransactionClick = onTransactionClick,
                )
            } else {
                // 05_首页 / 05b_首页_深色（无预算纯票根总览 + 隐私小眼睛）
                TicketNotchCard(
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

                Spacer(Modifier.height(18.dp))

                // 快捷记账预制区（同步驱动主页一键入账与长按 + 快捷菜单）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = stringResource(R.string.home_quick_tpl_section_title),
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = stringResource(R.string.home_quick_tpl_manage_action),
                        maxLines = 1,
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onOpenQuickTemplateSettings,
                        ),
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (uiState.quickTemplates.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(cs.surfaceContainerLow)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onOpenQuickTemplateSettings,
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.home_quick_tpl_empty_hint),
                            style = TextStyle(fontSize = 12.5.sp, color = cs.onSurfaceVariant),
                        )
                        Text(
                            text = stringResource(R.string.home_quick_tpl_add_inline),
                            style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = cs.primary),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        uiState.quickTemplates.forEach { tpl ->
                            val amtText = if (tpl.amountCents % 100L == 0L) {
                                "¥${tpl.amountCents / 100L}"
                            } else {
                                "¥${formatCentsGrouped(tpl.amountCents)}"
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(cs.surfaceContainerLow)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { onSelectQuickTemplate(tpl) },
                                    )
                                    .padding(start = 8.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                FlowerDiscIcon(
                                    glyph = tpl.glyph,
                                    tone = tpl.tone,
                                    size = 28.dp,
                                    iconSize = 13.dp,
                                )
                                Text(
                                    text = tpl.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                Text(
                                    text = amtText,
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.primary,
                                        fontFeatureSettings = TABULAR_NUMS,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                // 最近记录（可点击任意一条查看账单详情页）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = stringResource(R.string.home_today_records),
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = stringResource(R.string.home_view_all_records),
                        maxLines = 1,
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = { onEventClick("ev_default", 1) },
                        ),
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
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
                                onClick = { onTransactionClick(tx.id) },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                // 日常生活照片记录横排栏
                if (uiState.dailyPhotoStories.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = stringResource(R.string.home_daily_photos_title),
                            style = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Text(
                            text = stringResource(R.string.home_daily_photos_more),
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { onEventClick("ev_default", 0) },
                            ),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.primary,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        uiState.dailyPhotoStories.forEach { story ->
                            val colors = story.gradientColors.map { Color(it) }
                            Box(
                                modifier = Modifier
                                    .width(148.dp)
                                    .height(112.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Brush.linearGradient(colors))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { onEventClick(story.eventId, 0) },
                                    )
                                    .padding(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.28f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = story.dateBig,
                                        style = TextStyle(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            fontFeatureSettings = TABULAR_NUMS,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                                Column(
                                    modifier = Modifier.align(Alignment.BottomStart),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = story.title,
                                        maxLines = 1,
                                        style = TextStyle(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                    Text(
                                        text = story.mediaBadge,
                                        maxLines = 1,
                                        style = TextStyle(
                                            fontSize = 10.5.sp,
                                            color = Color.White.copy(alpha = 0.82f),
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                }

                // 最近事件
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = stringResource(R.string.home_recent_events),
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = stringResource(R.string.home_ongoing_events_format, uiState.recentEvents.size),
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = cs.onSurfaceVariant,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }

                Spacer(Modifier.height(10.dp))

                HomeRecentEventsGrid(
                    events = uiState.recentEvents,
                    onEventClick = { id -> onEventClick(id, 1) },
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
    stubBg: Color,
    pillBg: Color,
    @Suppress("UNUSED_PARAMETER") onExitEventScope: () -> Unit,
    onOpenEventRecords: () -> Unit,
    onOpenEventPhotos: () -> Unit,
    onTransactionClick: (String) -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val dailyAvgCents = event.spendCents / event.durationDays.coerceAtLeast(1)

    TicketNotchCard(
        cornerRadius = 30.dp,
        notchRadius = 12.dp,
        upperContent = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.home_event_net_spend),
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                    ),
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillBg)
                        .padding(horizontal = 11.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.common_day_progress_format, event.elapsedDays, event.durationDays),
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
            SplitAmountText(
                cents = event.spendCents,
                currencySize = 20.sp,
                wholeSize = 40.sp,
                decimalSize = 20.sp,
            )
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
                    valueText = "¥ ${formatCentsGrouped(dailyAvgCents)}",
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
        Text(
            text = stringResource(R.string.home_view_all_records),
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onOpenEventRecords,
            ),
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.primary),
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
        Text(
            text = stringResource(R.string.home_daily_photos_more),
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onOpenEventPhotos,
            ),
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.primary),
        )
    }

    Spacer(Modifier.height(10.dp))

    val context = LocalContext.current
    val eventAttachmentsFlow = remember(event.eventTransactions) {
        val flows = event.eventTransactions.take(24).map { LedgerRepository.observeTransactionAttachments(it.id) }
        if (flows.isEmpty()) flowOf(emptyList()) else combine(flows) { arrays -> arrays.flatMap { it } }
    }
    val rawEventAttachments: List<TransactionAttachmentRecord> by eventAttachmentsFlow.collectAsState(initial = emptyList())
    val existingEventMedia = remember(rawEventAttachments) {
        rawEventAttachments.mapNotNull { att ->
            val f = File(context.filesDir, att.relativePath)
            if (f.exists()) att to f else null
        }.take(6)
    }

    if (existingEventMedia.isEmpty()) {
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
            existingEventMedia.forEach { (att, file) ->
                val isVideo = att.caption == "VIDEO" || isVideoFilePath(file.name)
                Box(
                    modifier = Modifier
                        .size(width = 112.dp, height = 92.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (att.transactionId.isNotBlank()) {
                                    onTransactionClick(att.transactionId)
                                } else {
                                    onOpenEventPhotos()
                                }
                            },
                        ),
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
