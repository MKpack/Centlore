package com.centlore.app.feature.ledger

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CalendarMiniIcon
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CentloreBottomBar
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.ChevronDownSmallIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ConnectedExpressiveFilterGroup
import com.centlore.app.core.designsystem.component.MainTab
import com.centlore.app.core.designsystem.component.SearchGlassIcon
import com.centlore.app.core.designsystem.component.TransactionRowItem
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.Transaction
import com.centlore.app.feature.ledger.components.LedgerDatePickerBottomSheet
import kotlin.math.abs

// 06_账目（对齐 2026-12-12 定稿 06_账目.png）：
// - 顶栏：左侧「账目」+ 月份切换徽章；右侧 搜索按钮 + 批量归集按钮 + 40dp 头像
// - 4 项挤压筛选：全部 | 支出 | 收入 | 转账
// - 点击流水可呼出 D01 删除确认弹窗（删除同步回退账户余额）
@Composable
fun LedgerRoute(
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onAddTransactionForEvent: (String) -> Unit = { onAddTransactionClick() },
    onEventClick: (String) -> Unit,
    onTransactionClick: (String) -> Unit = {},
    onAvatarClick: () -> Unit,
    showBottomBar: Boolean = true,
    showTopAvatar: Boolean = true,
    viewModel: LedgerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var showCalendarSheet by remember { mutableStateOf(false) }

    LedgerScreen(
        uiState = uiState,
        searchQueryValue = viewModel.searchQueryInput,
        onOpenDatePicker = { showCalendarSheet = true },
        onSelectFilter = viewModel::onSelectFilter,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onTransactionClick = { tx -> onTransactionClick(tx.id) },
        onEventClick = onEventClick,
        onAddTransactionForEvent = onAddTransactionForEvent,
        onSelectTab = onSelectTab,
        onAddTransactionClick = onAddTransactionClick,
        onAvatarClick = onAvatarClick,
        showBottomBar = showBottomBar,
        showTopAvatar = showTopAvatar,
    )

    if (showCalendarSheet) {
        LedgerDatePickerBottomSheet(
            year = uiState.activeYear,
            month = uiState.activeMonth,
            selectedDay = uiState.selectedDay,
            minYearMonth = uiState.minYearMonth,
            maxSelectableYearMonth = uiState.maxSelectableYearMonth,
            dailyActivityByMonth = uiState.dailyActivityByMonth,
            occupiedEventsByDate = uiState.occupiedEventsByDate,
            onSelectDate = viewModel::onSelectYearMonthAndDay,
            onDismiss = { showCalendarSheet = false },
        )
    }
}

@Composable
fun LedgerScreen(
    uiState: LedgerUiState,
    searchQueryValue: String = uiState.searchQuery,
    onOpenDatePicker: () -> Unit,
    onSelectFilter: (Int) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onTransactionClick: (Transaction) -> Unit,
    onEventClick: (String) -> Unit = {},
    onAddTransactionForEvent: (String) -> Unit = {},
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onAvatarClick: () -> Unit,
    showBottomBar: Boolean = true,
    showTopAvatar: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var searchOpen by remember { mutableStateOf(false) }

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
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.ledger_title),
                            style = TextStyle(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.8).sp,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        val dateBadgeLabel = if (uiState.selectedDay != null) {
                            stringResource(R.string.ledger_calendar_day_selected_format, uiState.activeMonth, uiState.selectedDay)
                        } else {
                            stringResource(R.string.common_month_format, uiState.activeMonth)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (uiState.selectedDay != null) cs.primaryContainer else cs.surfaceContainerLow)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        focusManager.clearFocus()
                                        onOpenDatePicker()
                                    },
                                )
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            CalendarMiniIcon(tint = cs.primary, size = 12.dp)
                            Text(
                                text = dateBadgeLabel,
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (uiState.selectedDay != null) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            ChevronDownSmallIcon(
                                tint = if (uiState.selectedDay != null) cs.primary else cs.onSurfaceVariant,
                                size = 12.dp,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val searchActive = searchOpen || searchQueryValue.isNotBlank()
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (searchActive) cs.primaryContainer else cs.surfaceContainerLow)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = {
                                        if (searchOpen) {
                                            focusManager.clearFocus()
                                            onSearchQueryChanged("")
                                            searchOpen = false
                                        } else {
                                            searchOpen = true
                                        }
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            SearchGlassIcon(
                                tint = if (searchActive) cs.primary else cs.onSurface,
                                size = 18.dp,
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
                            Spacer(Modifier.width(40.dp))
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 110.dp),
                ) {
                    item(key = "top_header") {
                        AnimatedVisibility(
                            visible = searchOpen,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            val matchedCount = remember(uiState.dayGroups) {
                                uiState.dayGroups.sumOf { it.items.size }
                            }
                            LedgerExpressiveSearchBar(
                                query = searchQueryValue,
                                matchedCount = matchedCount,
                                onQueryChange = onSearchQueryChanged,
                                onClear = { onSearchQueryChanged("") },
                                onClose = {
                                    focusManager.clearFocus()
                                    onSearchQueryChanged("")
                                    searchOpen = false
                                },
                                onDone = { focusManager.clearFocus() },
                                modifier = Modifier.padding(bottom = 12.dp),
                            )
                        }

                        ConnectedExpressiveFilterGroup(
                            options = LedgerFilter.entries.map { stringResource(it.labelRes) },
                            selectedIndex = uiState.selectedFilter.ordinal,
                            onSelect = {
                                focusManager.clearFocus()
                                onSelectFilter(it)
                            },
                        )

                        Spacer(Modifier.height(14.dp))

                        val isDayScoped = uiState.selectedDay != null
                        val expenseLabel = stringResource(
                            if (isDayScoped) R.string.ledger_summary_day_expense else R.string.ledger_summary_expense,
                        )
                        val incomeLabel = stringResource(
                            if (isDayScoped) R.string.ledger_summary_day_income else R.string.ledger_summary_income,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(cs.surfaceContainerLow)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            SummaryStripCell(expenseLabel, "¥ ${formatCentsGrouped(uiState.monthlyExpenseCents)}", cs.onSurface)
                            Box(Modifier.width(1.dp).height(24.dp).background(cs.outlineVariant))
                            SummaryStripCell(incomeLabel, "¥ ${formatCentsGrouped(uiState.monthlyIncomeCents)}", cs.primary)
                            Box(Modifier.width(1.dp).height(24.dp).background(cs.outlineVariant))
                            SummaryStripCell(stringResource(R.string.ledger_summary_count_label), stringResource(R.string.common_tx_count_format, uiState.monthlyTxCount), cs.onSurface)
                        }

                        Spacer(Modifier.height(18.dp))
                    }

                // 仅当存在日期区间事件覆盖所选月份/日期时，展示日程预占用卡片（长期事件无此占用）
                if (uiState.activeOccupiedEvents.isNotEmpty()) {
                    item(key = "occupied_events_banner") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            uiState.activeOccupiedEvents.forEach { ev ->
                                EventPreOccupyCard(
                                    event = ev,
                                    onOpenEvent = { onEventClick(ev.id) },
                                    onQuickRecord = { onAddTransactionForEvent(ev.id) },
                                )
                            }
                        }
                    }
                }

                if (uiState.dayGroups.isEmpty() && uiState.activeOccupiedEvents.isEmpty()) {
                    item(key = "empty_date") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(cs.surfaceContainerLow)
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(
                                    if (searchQueryValue.isNotBlank()) R.string.ledger_search_empty_hint
                                    else R.string.ledger_empty_date_hint,
                                ),
                                style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant),
                            )
                        }
                    }
                }

                uiState.dayGroups.forEach { group ->
                    item(key = "head_${group.dateLabel}") {
                        val sign = when {
                            group.dailySignedNetCents > 0L -> "+ ¥ "
                            group.dailySignedNetCents < 0L -> "- ¥ "
                            else -> "¥ "
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Text(
                                text = group.dateLabel,
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = "$sign${formatCentsGrouped(abs(group.dailySignedNetCents))}",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = cs.onSurfaceVariant,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }

                    itemsIndexed(
                        items = group.items,
                        key = { _, tx -> tx.id },
                    ) { idx, tx ->
                        val isLast = idx == group.items.lastIndex
                        Column {
                            TransactionRowItem(
                                transaction = tx,
                                shape = contiguousGroupItemShape(idx, group.items.size),
                                showDateWithTime = true,
                                onClick = { onTransactionClick(tx) },
                            )
                            Spacer(Modifier.height(if (isLast) 16.dp else 3.dp))
                        }
                    }
                }
                }
            }

            if (showBottomBar) {
                CentloreBottomBar(
                    currentTab = MainTab.LEDGER,
                    onSelectTab = onSelectTab,
                    onAddClick = onAddTransactionClick,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}

@Composable
private fun EventPreOccupyCard(
    event: LifeEvent,
    onOpenEvent: () -> Unit,
    onQuickRecord: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cs.tertiaryContainer.copy(alpha = 0.52f))
            .border(1.dp, cs.tertiary.copy(alpha = 0.28f), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOpenEvent,
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CategoryStickerBadge(
                glyph = event.glyph,
                tone = event.tone,
                stickerKind = event.iconKind,
                stickerValue = event.iconValue,
                size = 38.dp,
                iconSize = 17.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = event.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.onTertiaryContainer,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.tertiary.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.ledger_event_preoccupy_tag),
                            style = TextStyle(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.tertiary,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
                Text(
                    text = event.dateLocationSubtitle,
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = cs.onTertiaryContainer.copy(alpha = 0.72f),
                        fontFeatureSettings = TABULAR_NUMS,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(cs.tertiary)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onQuickRecord,
                )
                .padding(horizontal = 11.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.ledger_event_preoccupy_record_btn),
                style = TextStyle(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onTertiary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }
}

@Composable
private fun LedgerExpressiveSearchBar(
    query: String,
    matchedCount: Int,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused || query.isNotEmpty()) cs.primary else cs.outlineVariant.copy(alpha = 0.65f),
        label = "ledger_search_border",
    )
    val containerBg by animateColorAsState(
        targetValue = if (focused) cs.surface else cs.surfaceContainerLow,
        label = "ledger_search_bg",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(CircleShape)
                    .background(containerBg)
                    .border(if (focused || query.isNotEmpty()) 1.5.dp else 1.dp, borderColor, CircleShape)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SearchGlassIcon(
                    tint = if (focused || query.isNotEmpty()) cs.primary else cs.onSurfaceVariant,
                    size = 16.dp,
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.ledger_search_bar_hint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = 13.5.sp,
                                color = cs.onSurfaceVariant.copy(alpha = 0.68f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        cursorBrush = SolidColor(cs.primary),
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onDone() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused },
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onClear,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "×",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurfaceVariant,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .height(46.dp)
                    .clip(CircleShape)
                    .background(cs.surfaceContainerLow)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onClose,
                    )
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.common_cancel),
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }

        if (query.isNotBlank()) {
            Box(
                modifier = Modifier
                    .padding(start = 4.dp)
                    .clip(CircleShape)
                    .background(cs.primaryContainer.copy(alpha = 0.7f))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            ) {
                Text(
                    text = stringResource(R.string.ledger_search_result_count_format, matchedCount),
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary,
                        fontFeatureSettings = TABULAR_NUMS,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}

@Composable
private fun SummaryStripCell(
    label: String,
    value: String,
    valueColor: Color,
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 11.sp,
                color = cs.onSurfaceVariant,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
        Text(
            text = value,
            style = TextStyle(
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                fontFeatureSettings = TABULAR_NUMS,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "Ledger Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "Ledger Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun LedgerScreenPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        LedgerScreen(
            uiState = LedgerUiState(
                monthlyExpenseCents = 186_400L,
                monthlyIncomeCents = 500_000L,
                monthlyTxCount = 12,
                dayGroups = listOf(
                    LedgerDayGroupUi(
                        dateLabel = "今天",
                        dailySignedNetCents = -5_450L,
                        items = listOf(
                            Transaction(
                                id = "tx_l1",
                                title = "肯德基",
                                kind = com.centlore.app.core.model.TransactionKind.EXPENSE,
                                categoryName = "肯德基",
                                parentCategoryName = "餐饮",
                                statsGroup = "餐饮",
                                glyph = com.centlore.app.core.model.GlyphKind.DINING_BOWL,
                                tone = com.centlore.app.core.model.FlowerSemanticTone.DINING,
                                accountName = "微信支付",
                                amountCents = 3_800L,
                                timeOrDateLabel = "12:30",
                                dateGroupLabel = "今天",
                            ),
                            Transaction(
                                id = "tx_l2",
                                title = "瑞幸咖啡",
                                kind = com.centlore.app.core.model.TransactionKind.EXPENSE,
                                categoryName = "瑞幸",
                                parentCategoryName = "饮品",
                                statsGroup = "饮品",
                                glyph = com.centlore.app.core.model.GlyphKind.COFFEE,
                                tone = com.centlore.app.core.model.FlowerSemanticTone.DINING,
                                accountName = "支付宝",
                                amountCents = 1_650L,
                                timeOrDateLabel = "09:15",
                                dateGroupLabel = "今天",
                            ),
                        ),
                    ),
                ),
            ),
            onOpenDatePicker = {},
            onSelectFilter = {},
            onSearchQueryChanged = {},
            onTransactionClick = {},
            onSelectTab = {},
            onAddTransactionClick = {},
            onAvatarClick = {},
        )
    }
}
