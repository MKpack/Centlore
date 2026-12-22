package com.centlore.app.feature.ledger.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.model.LifeEvent
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale

// M3 Expressive 统一色度日历选择器：
// - 支出与收入合并为单一主题色 5 阶深浅热力
// - 支持 HorizontalPager 左右滑动翻月，最早止于最旧记账月（无记录止于本月），未来月份可继续右滑预览但不可点击
// - 固定 6 行 × 7 列（42 格）等高网格 + 舒展间距，2 月与大月高度完全一致
// - 清晰标注「今」日；无记账记录日期与未来日期不可点击
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerDatePickerBottomSheet(
    year: Int,
    month: Int,
    selectedDay: Int?,
    minYearMonth: YearMonth,
    maxSelectableYearMonth: YearMonth,
    dailyActivityByMonth: Map<YearMonth, Map<Int, Long>>,
    occupiedEventsByDate: Map<LocalDate, List<LifeEvent>> = emptyMap(),
    onSelectDate: (year: Int, month: Int, day: Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }

    val safeMinYm = remember(minYearMonth, maxSelectableYearMonth) {
        if (minYearMonth.isAfter(maxSelectableYearMonth)) maxSelectableYearMonth else minYearMonth
    }
    // 允许向右滑入未来 24 个月预览，但不可点击选中
    val maxBrowseYm = remember(maxSelectableYearMonth) { maxSelectableYearMonth.plusMonths(24) }
    val pageCount = remember(safeMinYm, maxBrowseYm) {
        (ChronoUnit.MONTHS.between(safeMinYm, maxBrowseYm).toInt().coerceAtLeast(0)) + 1
    }
    val initialYm = remember(year, month) { YearMonth.of(year, month.coerceIn(1, 12)) }
    val initialPage = remember(safeMinYm, initialYm, pageCount) {
        ChronoUnit.MONTHS.between(safeMinYm, initialYm).toInt().coerceIn(0, (pageCount - 1).coerceAtLeast(0))
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pageCount })
    val displayedYm = safeMinYm.plusMonths(pagerState.currentPage.toLong())
    val isDisplayedFutureMonth = displayedYm.isAfter(maxSelectableYearMonth)
    val canGoPrev = pagerState.currentPage > 0
    val canGoNext = pagerState.currentPage < pageCount - 1
    val heatBaseColor = cs.primary

    val weekdayRes = listOf(
        R.string.ledger_calendar_weekday_mon,
        R.string.ledger_calendar_weekday_tue,
        R.string.ledger_calendar_weekday_wed,
        R.string.ledger_calendar_weekday_thu,
        R.string.ledger_calendar_weekday_fri,
        R.string.ledger_calendar_weekday_sat,
        R.string.ledger_calendar_weekday_sun,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier
            .statusBarsPadding()
            .padding(top = 36.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp),
        ) {
            // 标题 + 查看整月按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.ledger_calendar_title),
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )

                val isViewingActiveFullMonth = !isDisplayedFutureMonth &&
                    displayedYm.year == year &&
                    displayedYm.monthValue == month &&
                    selectedDay == null
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            when {
                                isDisplayedFutureMonth -> cs.surfaceContainerLow.copy(alpha = 0.55f)
                                isViewingActiveFullMonth -> cs.primaryContainer
                                else -> cs.surfaceContainerLow
                            },
                        )
                        .then(
                            if (!isDisplayedFutureMonth) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = {
                                        onSelectDate(displayedYm.year, displayedYm.monthValue, null)
                                        onDismiss()
                                    },
                                )
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (isDisplayedFutureMonth) {
                            stringResource(R.string.ledger_calendar_future_month_tag)
                        } else {
                            stringResource(R.string.ledger_calendar_view_full_month)
                        },
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isDisplayedFutureMonth -> cs.onSurfaceVariant.copy(alpha = 0.48f)
                                isViewingActiveFullMonth -> cs.primary
                                else -> cs.onSurfaceVariant
                            },
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 月份翻页行（同步驱动 HorizontalPager）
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
                            .size(34.dp)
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
                        ChevronLeftIcon(tint = cs.onSurface, size = 16.dp)
                    }

                    Text(
                        text = stringResource(
                            R.string.ledger_calendar_year_month_format,
                            displayedYm.year,
                            displayedYm.monthValue,
                        ),
                        style = TextStyle(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.onSurface,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )

                    Box(
                        modifier = Modifier
                            .size(34.dp)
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
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.ledger_calendar_swipe_hint),
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        color = cs.onSurfaceVariant.copy(alpha = 0.72f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }

            Spacer(Modifier.height(14.dp))

            // 星期栏
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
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

            Spacer(Modifier.height(10.dp))

            // 支持左右滑动翻月的等高 6 行日历网格（2 月与大月高度完全一致，内部间距宽敞）
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
                pageSpacing = 14.dp,
            ) { page ->
                val pageYm = safeMinYm.plusMonths(page.toLong())
                val isFutureMonth = pageYm.isAfter(maxSelectableYearMonth)
                val firstDayOffset = (pageYm.atDay(1).dayOfWeek.value - 1).coerceIn(0, 6)
                val totalDays = pageYm.lengthOfMonth()
                val monthAmounts = dailyActivityByMonth[pageYm].orEmpty()
                val maxDayCents = (monthAmounts.values.maxOrNull() ?: 0L).coerceAtLeast(1L)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // 严格固定 6 行 × 7 列（42 格），保证 28 天 2 月与 31 天月份高度完全相同
                    for (row in 0 until 6) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            for (col in 0 until 7) {
                                val cellIdx = row * 7 + col
                                val dayNum = cellIdx - firstDayOffset + 1
                                if (dayNum !in 1..totalDays) {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                    )
                                } else {
                                    val cellDate = pageYm.atDay(dayNum)
                                    val isToday = cellDate == today
                                    val isFutureDay = isFutureMonth || cellDate.isAfter(today)
                                    val occupiedEvents = occupiedEventsByDate[cellDate].orEmpty()
                                    val hasPreoccupy = occupiedEvents.isNotEmpty()
                                    val amountCents = if (isFutureDay) 0L else (monthAmounts[dayNum] ?: 0L)
                                    val hasRecord = amountCents > 0L
                                    val canClick = (hasRecord && !isFutureDay) || hasPreoccupy
                                    val isSelected = !isFutureMonth &&
                                        pageYm.year == year &&
                                        pageYm.monthValue == month &&
                                        selectedDay == dayNum

                                    val ratio = if (hasRecord) {
                                        (amountCents.toFloat() / maxDayCents.toFloat()).coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                    val heatLevel = when {
                                        !hasRecord -> 0
                                        ratio <= 0.25f -> 1
                                        ratio <= 0.50f -> 2
                                        ratio <= 0.78f -> 3
                                        else -> 4
                                    }
                                    val bgColor = when {
                                        heatLevel == 4 -> heatBaseColor.copy(alpha = 0.88f)
                                        heatLevel == 3 -> heatBaseColor.copy(alpha = 0.58f)
                                        heatLevel == 2 -> heatBaseColor.copy(alpha = 0.34f)
                                        heatLevel == 1 -> heatBaseColor.copy(alpha = 0.16f)
                                        hasPreoccupy -> cs.tertiaryContainer.copy(alpha = 0.72f)
                                        isFutureDay -> cs.surfaceContainerLow.copy(alpha = 0.28f)
                                        isToday -> cs.primaryContainer.copy(alpha = 0.45f)
                                        else -> cs.surfaceContainerLow.copy(alpha = 0.52f)
                                    }
                                    val textColor = when {
                                        heatLevel >= 3 -> Color.White
                                        isToday -> cs.primary
                                        hasPreoccupy -> cs.onTertiaryContainer
                                        !canClick -> cs.onSurfaceVariant.copy(alpha = 0.42f)
                                        else -> cs.onSurface
                                    }
                                    val subColor = when {
                                        heatLevel >= 3 -> Color.White.copy(alpha = 0.88f)
                                        isToday && !hasRecord -> cs.primary
                                        hasPreoccupy -> cs.tertiary
                                        else -> cs.onSurfaceVariant
                                    }
                                    val cellShape = RoundedCornerShape(14.dp)

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(cellShape)
                                            .background(bgColor)
                                            .border(
                                                width = when {
                                                    isSelected -> 2.dp
                                                    isToday -> 1.5.dp
                                                    else -> 0.dp
                                                },
                                                color = when {
                                                    isSelected -> cs.onSurface
                                                    isToday -> cs.primary
                                                    else -> Color.Transparent
                                                },
                                                shape = cellShape,
                                            )
                                            .then(
                                                if (canClick) {
                                                    Modifier.clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        role = Role.Button,
                                                        onClick = {
                                                            onSelectDate(
                                                                pageYm.year,
                                                                pageYm.monthValue,
                                                                if (isSelected) null else dayNum,
                                                            )
                                                            onDismiss()
                                                        },
                                                    )
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .padding(vertical = 4.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = TextStyle(
                                                fontSize = 13.5.sp,
                                                fontWeight = if (heatLevel > 0 || isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                color = textColor,
                                                fontFeatureSettings = TABULAR_NUMS,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        when {
                                            hasRecord -> {
                                                Text(
                                                    text = formatCompactHeatAmount(amountCents),
                                                    maxLines = 1,
                                                    style = TextStyle(
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = subColor,
                                                        fontFeatureSettings = TABULAR_NUMS,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                    ),
                                                )
                                            }
                                            isToday -> {
                                                Text(
                                                    text = stringResource(R.string.ledger_calendar_today_mark),
                                                    maxLines = 1,
                                                    style = TextStyle(
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = subColor,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                    ),
                                                )
                                            }
                                            hasPreoccupy -> {
                                                Box(
                                                    modifier = Modifier
                                                        .width(14.dp)
                                                        .height(3.dp)
                                                        .clip(CircleShape)
                                                        .background(cs.tertiary),
                                                )
                                            }
                                        }
                                        if (hasPreoccupy && (hasRecord || isToday)) {
                                            Spacer(Modifier.height(1.dp))
                                            Box(
                                                modifier = Modifier
                                                    .width(12.dp)
                                                    .height(2.5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (heatLevel >= 3) Color.White.copy(alpha = 0.9f) else cs.tertiary),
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

            // 统一单色 5 阶深浅图例 + 有日期区间事件时展示事件预占用图例
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (occupiedEventsByDate.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(cs.tertiary),
                        )
                        Text(
                            text = stringResource(R.string.ledger_calendar_legend_preoccupy),
                            style = TextStyle(fontSize = 11.sp, color = cs.onSurfaceVariant),
                        )
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.ledger_calendar_legend_low),
                        style = TextStyle(fontSize = 11.sp, color = cs.onSurfaceVariant),
                    )
                    Spacer(Modifier.size(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            cs.surfaceContainerLow.copy(alpha = 0.7f),
                            heatBaseColor.copy(alpha = 0.16f),
                            heatBaseColor.copy(alpha = 0.34f),
                            heatBaseColor.copy(alpha = 0.58f),
                            heatBaseColor.copy(alpha = 0.88f),
                        ).forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .size(13.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(swatch),
                            )
                        }
                    }
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.ledger_calendar_legend_high),
                        style = TextStyle(fontSize = 11.sp, color = cs.onSurfaceVariant),
                    )
                }
            }
        }
    }
}

private fun formatCompactHeatAmount(cents: Long): String {
    val yuan = cents / 100.0
    return when {
        yuan >= 10000 -> String.format(Locale.US, "%.1fw", yuan / 10000.0)
        yuan >= 1000 -> String.format(Locale.US, "%.1fk", yuan / 1000.0)
        yuan >= 100 -> String.format(Locale.US, "%.0f", yuan)
        cents % 100L == 0L -> (cents / 100L).toString()
        else -> String.format(Locale.US, "%.1f", yuan)
    }
}
