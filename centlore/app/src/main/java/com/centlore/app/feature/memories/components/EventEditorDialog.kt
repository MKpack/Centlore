package com.centlore.app.feature.memories.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.centlore.app.R
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.designsystem.component.CalendarMiniIcon
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.model.BuiltInEventIconPresets
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LifeEvent
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class EventDraftResult(
    val name: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val iconKind: String,
    val iconValue: String,
    val startDateIso: String?,
    val endDateIso: String?,
)

// 简洁的「新建事件 / 编辑事件」弹窗：
// - 标题直白（新建事件 / 编辑事件），无冗余副标题、无例子占位、无灵感推荐
// - 内置 12 枚精选事件图标 + 用户在设置中自定义添加的图标
// - 单个「事件日期」入口：默认长期事件；点开精致范围日历后，第一下点击选开始时间、第二下点击选结束时间
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventEditorDialog(
    editingEvent: LifeEvent? = null,
    onDismiss: () -> Unit,
    onConfirm: (EventDraftResult) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val customIcons by LedgerRepository.customEventIcons.collectAsState()
    val isDefaultEvent = editingEvent?.isDefault == true

    var name by remember(editingEvent) { mutableStateOf(editingEvent?.name.orEmpty()) }
    var selectedGlyph by remember(editingEvent) {
        mutableStateOf(editingEvent?.glyph ?: GlyphKind.SPARKLE_STAR)
    }
    var selectedTone by remember(editingEvent) {
        mutableStateOf(editingEvent?.tone ?: FlowerSemanticTone.PRIMARY_CONTAINER)
    }
    var selectedIconKind by remember(editingEvent) {
        mutableStateOf(editingEvent?.iconKind ?: "GLYPH")
    }
    var selectedIconValue by remember(editingEvent) {
        mutableStateOf(editingEvent?.iconValue.orEmpty())
    }

    var startDate by remember(editingEvent) {
        mutableStateOf(if (isDefaultEvent) null else editingEvent?.startLocalDate)
    }
    var endDate by remember(editingEvent) {
        mutableStateOf(if (isDefaultEvent) null else editingEvent?.endLocalDate)
    }
    var showRangePicker by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(cs.surface)
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(30.dp))
                .centloreClearFocusOnTap()
                .heightIn(max = 660.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 顶部居中预览图标 + 简洁标题（无小字说明）
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CategoryStickerBadge(
                    glyph = selectedGlyph,
                    tone = selectedTone,
                    stickerKind = selectedIconKind,
                    stickerValue = selectedIconValue,
                    size = 56.dp,
                    iconSize = 25.dp,
                )
                Text(
                    text = stringResource(
                        if (editingEvent == null) R.string.event_dialog_create_title else R.string.event_dialog_edit_title,
                    ),
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }

            // 事件名称输入（无示例占位）
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                LabeledExpressiveInputField(
                    label = stringResource(R.string.memories_new_event_input_label),
                    value = name,
                    onValueChange = { name = it.take(16) },
                    placeholder = stringResource(R.string.event_dialog_name_placeholder),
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

            // 图标选择（内置 12 款 + 设置中用户自定义图标）
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.event_dialog_icon_section),
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurfaceVariant,
                    ),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BuiltInEventIconPresets.forEach { preset ->
                        val active = selectedIconKind == "GLYPH" && selectedGlyph == preset.glyph
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(if (active) cs.primary.copy(alpha = 0.14f) else Color.Transparent)
                                .border(
                                    width = if (active) 2.dp else 0.dp,
                                    color = if (active) cs.primary else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = {
                                        selectedIconKind = "GLYPH"
                                        selectedIconValue = ""
                                        selectedGlyph = preset.glyph
                                        selectedTone = preset.tone
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            CategoryStickerBadge(
                                glyph = preset.glyph,
                                tone = preset.tone,
                                size = 38.dp,
                                iconSize = 17.dp,
                            )
                        }
                    }

                    customIcons.forEach { custom ->
                        val active = selectedIconKind == custom.iconKind && selectedIconValue == custom.iconValue
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(if (active) cs.primary.copy(alpha = 0.14f) else Color.Transparent)
                                .border(
                                    width = if (active) 2.dp else 0.dp,
                                    color = if (active) cs.primary else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = {
                                        selectedIconKind = custom.iconKind
                                        selectedIconValue = custom.iconValue
                                        selectedTone = custom.tone
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            CategoryStickerBadge(
                                glyph = GlyphKind.SPARKLE_STAR,
                                tone = custom.tone,
                                stickerKind = custom.iconKind,
                                stickerValue = custom.iconValue,
                                size = 38.dp,
                                iconSize = 17.dp,
                            )
                        }
                    }
                }
            }

            // 单一事件日期选项：默认长期事件；点开后一次点击选开始、二次点击选结束
            if (!isDefaultEvent) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.event_dialog_date_section),
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurfaceVariant,
                        ),
                    )
                    val sDate = startDate
                    val eDate = endDate
                    val hasRange = sDate != null && eDate != null
                    val totalDays = if (hasRange) {
                        (ChronoUnit.DAYS.between(sDate, eDate).toInt() + 1).coerceAtLeast(1)
                    } else {
                        0
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (hasRange) cs.primaryContainer.copy(alpha = 0.55f) else cs.surfaceContainerLow)
                            .border(
                                width = 1.dp,
                                color = if (hasRange) cs.primary.copy(alpha = 0.35f) else cs.outlineVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(18.dp),
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { showRangePicker = true },
                            )
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (hasRange) cs.primary else cs.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                CalendarMiniIcon(
                                    tint = if (hasRange) cs.onPrimary else cs.primary,
                                    size = 15.dp,
                                )
                            }
                            if (hasRange) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${formatCompactYmd(sDate)} — ${formatCompactYmd(eDate)}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = cs.onPrimaryContainer,
                                            fontFeatureSettings = TABULAR_NUMS,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                    Text(
                                        text = stringResource(R.string.event_date_picker_days_count_format, totalDays),
                                        style = TextStyle(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.primary,
                                            fontFeatureSettings = TABULAR_NUMS,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.event_dialog_date_long_term),
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }

                        if (hasRange) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(cs.surface.copy(alpha = 0.78f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = {
                                            startDate = null
                                            endDate = null
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "×",
                                    style = TextStyle(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurfaceVariant,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.event_date_picker_open_hint),
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.primary,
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
                    text = stringResource(
                        if (editingEvent == null) R.string.event_dialog_create_btn else R.string.common_save_changes,
                    ),
                    enabled = name.isNotBlank(),
                    heightDp = 48,
                    modifier = Modifier.weight(1.35f),
                    onClick = {
                        val s = startDate
                        val e = endDate
                        val (sIso, eIso) = if (!isDefaultEvent && s != null && e != null) {
                            val (orderedStart, orderedEnd) = if (e.isBefore(s)) e to s else s to e
                            orderedStart.toString() to orderedEnd.toString()
                        } else {
                            null to null
                        }
                        onConfirm(
                            EventDraftResult(
                                name = name.trim(),
                                glyph = selectedGlyph,
                                tone = selectedTone,
                                iconKind = selectedIconKind,
                                iconValue = selectedIconValue,
                                startDateIso = sIso,
                                endDateIso = eIso,
                            ),
                        )
                    },
                )
            }
        }
    }

    if (showRangePicker) {
        CentloreDateRangePickerDialog(
            initialStart = startDate,
            initialEnd = endDate,
            onClearToLongTerm = {
                startDate = null
                endDate = null
                showRangePicker = false
            },
            onConfirmRange = { pickedStart, pickedEnd ->
                startDate = pickedStart
                endDate = pickedEnd
                showRangePicker = false
            },
            onDismiss = { showRangePicker = false },
        )
    }
}

// 定制 M3 Expressive 事件日期区间日历：
// - 第一下点击选开始日期，第二下点击选结束日期（若早于开始日期自动互换；再次点击重新开启新区间）
// - 支持左右滑动切月与连贯柔色区间带，固定 6 行等高网格
@Composable
private fun CentloreDateRangePickerDialog(
    initialStart: LocalDate?,
    initialEnd: LocalDate?,
    onClearToLongTerm: () -> Unit,
    onConfirmRange: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val coroutineScope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    val todayYm = remember { YearMonth.now() }

    val minYm = remember(todayYm) { todayYm.minusMonths(24) }
    val maxYm = remember(todayYm) { todayYm.plusMonths(36) }
    val pageCount = remember(minYm, maxYm) {
        ChronoUnit.MONTHS.between(minYm, maxYm).toInt() + 1
    }
    val anchorYm = remember(initialStart, todayYm) {
        initialStart?.let { YearMonth.of(it.year, it.monthValue) } ?: todayYm
    }
    val initialPage = remember(minYm, anchorYm, pageCount) {
        ChronoUnit.MONTHS.between(minYm, anchorYm).toInt().coerceIn(0, pageCount - 1)
    }
    val todayPage = remember(minYm, todayYm, pageCount) {
        ChronoUnit.MONTHS.between(minYm, todayYm).toInt().coerceIn(0, pageCount - 1)
    }

    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pageCount })
    val displayedYm = minYm.plusMonths(pagerState.currentPage.toLong())
    val canGoPrev = pagerState.currentPage > 0
    val canGoNext = pagerState.currentPage < pageCount - 1

    var tempStart by remember { mutableStateOf(initialStart) }
    var tempEnd by remember { mutableStateOf(initialEnd) }

    val weekdayRes = listOf(
        R.string.ledger_calendar_weekday_mon,
        R.string.ledger_calendar_weekday_tue,
        R.string.ledger_calendar_weekday_wed,
        R.string.ledger_calendar_weekday_thu,
        R.string.ledger_calendar_weekday_fri,
        R.string.ledger_calendar_weekday_sat,
        R.string.ledger_calendar_weekday_sun,
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(cs.surface)
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(30.dp))
                .padding(horizontal = 18.dp, vertical = 18.dp),
        ) {
            // 顶部标题与步骤状态徽章
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.event_date_picker_title),
                    style = TextStyle(
                        fontSize = 18.5.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                val stepHint = when {
                    tempStart == null -> stringResource(R.string.event_date_picker_step_start)
                    tempEnd == null -> stringResource(R.string.event_date_picker_step_end)
                    else -> {
                        val days = (ChronoUnit.DAYS.between(tempStart, tempEnd).toInt() + 1).coerceAtLeast(1)
                        stringResource(R.string.event_date_picker_days_count_format, days)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (tempStart != null && tempEnd != null) cs.primaryContainer else cs.surfaceContainerLow)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stepHint,
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (tempStart != null && tempEnd != null) cs.primary else cs.onSurfaceVariant,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 实时起止日期双胶囊指示器
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RangeSummaryCapsule(
                    label = stringResource(R.string.event_dialog_start_date),
                    date = tempStart,
                    isActiveStep = tempStart == null || tempEnd != null,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "→",
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurfaceVariant.copy(alpha = 0.65f),
                    ),
                )
                RangeSummaryCapsule(
                    label = stringResource(R.string.event_dialog_end_date),
                    date = tempEnd,
                    isActiveStep = tempStart != null && tempEnd == null,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(14.dp))

            // 月份翻页栏 + 回到今天
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerLow)
                            .alpha(if (canGoPrev) 1f else 0.35f)
                            .then(
                                if (canGoPrev) {
                                    Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                            }
                                        },
                                    )
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        ChevronLeftIcon(tint = cs.onSurface, size = 15.dp)
                    }

                    Text(
                        text = stringResource(
                            R.string.ledger_calendar_year_month_format,
                            displayedYm.year,
                            displayedYm.monthValue,
                        ),
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.onSurface,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerLow)
                            .alpha(if (canGoNext) 1f else 0.35f)
                            .then(
                                if (canGoNext) {
                                    Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                            }
                                        },
                                    )
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "›",
                            style = TextStyle(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }

                if (displayedYm != todayYm) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surfaceContainerLow)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(todayPage)
                                    }
                                },
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.event_date_picker_jump_today),
                            style = TextStyle(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 星期栏
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayRes.forEach { resId ->
                    Text(
                        text = stringResource(resId),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurfaceVariant,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // 左右滑动切月的等高 6 行范围日历（带连贯柔色区间带）
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
                pageSpacing = 12.dp,
            ) { page ->
                val pageYm = minYm.plusMonths(page.toLong())
                val firstDayOffset = (pageYm.atDay(1).dayOfWeek.value - 1).coerceIn(0, 6)
                val totalDays = pageYm.lengthOfMonth()

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (row in 0 until 6) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val cellIdx = row * 7 + col
                                val dayNum = cellIdx - firstDayOffset + 1
                                if (dayNum !in 1..totalDays) {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp),
                                    )
                                } else {
                                    val cellDate = pageYm.atDay(dayNum)
                                    val isToday = cellDate == today
                                    val isStart = tempStart != null && cellDate == tempStart
                                    val isEnd = tempEnd != null && cellDate == tempEnd
                                    val isSingleDayRange = isStart && isEnd
                                    val hasMultiDayRange = tempStart != null && tempEnd != null && tempStart != tempEnd
                                    val isInBetween = hasMultiDayRange &&
                                        cellDate.isAfter(tempStart) &&
                                        cellDate.isBefore(tempEnd)

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                role = Role.Button,
                                                onClick = {
                                                    val curStart = tempStart
                                                    val curEnd = tempEnd
                                                    if (curStart == null || curEnd != null) {
                                                        // 第一下点击（或重选）：设为开始日期
                                                        tempStart = cellDate
                                                        tempEnd = null
                                                    } else {
                                                        // 第二下点击：设为结束日期（早于开始日期自动互换）
                                                        if (cellDate.isBefore(curStart)) {
                                                            tempStart = cellDate
                                                            tempEnd = curStart
                                                        } else {
                                                            tempEnd = cellDate
                                                        }
                                                    }
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        // 连贯区间底带（开始日右半带 + 中间整带 + 结束日左半带）
                                        if (hasMultiDayRange && (isStart || isEnd || isInBetween)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(34.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .background(
                                                            if (isEnd || isInBetween) {
                                                                cs.primaryContainer.copy(alpha = 0.82f)
                                                            } else {
                                                                Color.Transparent
                                                            },
                                                        ),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .background(
                                                            if (isStart || isInBetween) {
                                                                cs.primaryContainer.copy(alpha = 0.82f)
                                                            } else {
                                                                Color.Transparent
                                                            },
                                                        ),
                                                )
                                            }
                                        }

                                        // 端点实心圆形胶囊 / 今日描边环
                                        val isEndpoint = isStart || isEnd
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isEndpoint -> cs.primary
                                                        else -> Color.Transparent
                                                    },
                                                )
                                                .then(
                                                    if (isToday && !isEndpoint) {
                                                        Modifier.border(1.5.dp, cs.primary, CircleShape)
                                                    } else {
                                                        Modifier
                                                    },
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = TextStyle(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = when {
                                                        isEndpoint || isToday -> FontWeight.Black
                                                        isInBetween || isSingleDayRange -> FontWeight.Bold
                                                        else -> FontWeight.Medium
                                                    },
                                                    color = when {
                                                        isEndpoint -> cs.onPrimary
                                                        isInBetween -> cs.onPrimaryContainer
                                                        isToday -> cs.primary
                                                        else -> cs.onSurface
                                                    },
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
            }

            Spacer(Modifier.height(14.dp))

            // 底部按钮：设为长期 / 确定区间
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .height(46.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLow)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onClearToLongTerm,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.event_date_picker_set_long_term),
                        style = TextStyle(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant,
                        ),
                    )
                }
                ExpressivePrimaryPillButton(
                    text = stringResource(R.string.common_confirm),
                    enabled = tempStart != null,
                    heightDp = 46,
                    modifier = Modifier.weight(1.25f),
                    onClick = {
                        val s = tempStart ?: return@ExpressivePrimaryPillButton
                        val e = tempEnd ?: s
                        val (orderedS, orderedE) = if (e.isBefore(s)) e to s else s to e
                        onConfirmRange(orderedS, orderedE)
                    },
                )
            }
        }
    }
}

@Composable
private fun RangeSummaryCapsule(
    label: String,
    date: LocalDate?,
    isActiveStep: Boolean,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isActiveStep) cs.primaryContainer.copy(alpha = 0.45f) else cs.surfaceContainerLow)
            .border(
                width = if (isActiveStep) 1.5.dp else 1.dp,
                color = if (isActiveStep) cs.primary else cs.outlineVariant.copy(alpha = 0.35f),
                shape = RoundedCornerShape(16.dp),
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isActiveStep) cs.primary else cs.onSurfaceVariant,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
        Text(
            text = date?.let(::formatCompactYmd) ?: stringResource(R.string.event_date_picker_unpicked),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                fontSize = 13.5.sp,
                fontWeight = if (date != null) FontWeight.ExtraBold else FontWeight.Medium,
                color = if (date != null) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.65f),
                fontFeatureSettings = TABULAR_NUMS,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

private fun formatCompactYmd(date: LocalDate): String =
    "${date.year}.${date.monthValue}.${date.dayOfMonth}"
