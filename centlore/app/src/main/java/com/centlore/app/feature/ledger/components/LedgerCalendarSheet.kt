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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import java.time.YearMonth
import java.util.Locale

private enum class CalendarHeatMode { EXPENSE, INCOME }

// M3 Expressive 热力深浅日期选择器：
// - 用 5 阶深浅色度直观反映每天的消费（暖陶红）或收入（青瓷主题色）多少
// - 支持切换「支出深浅 / 收入深浅」、按月翻页、单日筛选与一键回到整月视图
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerDatePickerBottomSheet(
    year: Int,
    month: Int,
    selectedDay: Int?,
    dailyExpenseCents: Map<Int, Long>,
    dailyIncomeCents: Map<Int, Long>,
    onChangeMonth: (year: Int, month: Int) -> Unit,
    onSelectDay: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var heatMode by remember { mutableStateOf(CalendarHeatMode.EXPENSE) }

    val activeAmounts = if (heatMode == CalendarHeatMode.EXPENSE) dailyExpenseCents else dailyIncomeCents
    val maxDayCents = (activeAmounts.values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val heatBaseColor = if (heatMode == CalendarHeatMode.EXPENSE) {
        Color(0xFFD65A3A)
    } else {
        cs.primary
    }

    val ym = remember(year, month) { YearMonth.of(year, month.coerceIn(1, 12)) }
    val firstDayOffset = (ym.atDay(1).dayOfWeek.value - 1).coerceIn(0, 6) // 周一=0 .. 周日=6
    val totalDays = ym.lengthOfMonth()
    val totalCells = ((firstDayOffset + totalDays + 6) / 7) * 7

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            // 标题 + 支出/收入热力切换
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

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLow)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    listOf(
                        CalendarHeatMode.EXPENSE to R.string.ledger_calendar_mode_expense,
                        CalendarHeatMode.INCOME to R.string.ledger_calendar_mode_income,
                    ).forEach { (mode, labelRes) ->
                        val active = heatMode == mode
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) cs.surface else Color.Transparent)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { heatMode = mode },
                                )
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) cs.onSurface else cs.onSurfaceVariant,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 月份翻页行 + 查看整月按钮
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
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    val prev = ym.minusMonths(1)
                                    onChangeMonth(prev.year, prev.monthValue)
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        ChevronLeftIcon(tint = cs.onSurface, size = 16.dp)
                    }

                    Text(
                        text = stringResource(R.string.ledger_calendar_year_month_format, year, month),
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
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    val next = ym.plusMonths(1)
                                    onChangeMonth(next.year, next.monthValue)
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

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selectedDay == null) cs.primaryContainer else cs.surfaceContainerLow)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                onSelectDay(null)
                                onDismiss()
                            },
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.ledger_calendar_view_full_month),
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedDay == null) cs.primary else cs.onSurfaceVariant,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 星期栏
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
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

            Spacer(Modifier.height(8.dp))

            // 日历热力网格（深浅代表当天支出/收入多少）
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                (0 until totalCells).chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        week.forEach { cellIdx ->
                            val dayNum = cellIdx - firstDayOffset + 1
                            if (dayNum !in 1..totalDays) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.95f),
                                )
                            } else {
                                val amountCents = activeAmounts[dayNum] ?: 0L
                                val ratio = if (amountCents > 0L) {
                                    (amountCents.toFloat() / maxDayCents.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                val heatLevel = when {
                                    amountCents <= 0L -> 0
                                    ratio <= 0.25f -> 1
                                    ratio <= 0.50f -> 2
                                    ratio <= 0.78f -> 3
                                    else -> 4
                                }
                                val bgColor = when (heatLevel) {
                                    0 -> cs.surfaceContainerLow.copy(alpha = 0.55f)
                                    1 -> heatBaseColor.copy(alpha = 0.16f)
                                    2 -> heatBaseColor.copy(alpha = 0.34f)
                                    3 -> heatBaseColor.copy(alpha = 0.58f)
                                    else -> heatBaseColor.copy(alpha = 0.88f)
                                }
                                val textColor = if (heatLevel >= 3) Color.White else cs.onSurface
                                val subColor = if (heatLevel >= 3) Color.White.copy(alpha = 0.86f) else cs.onSurfaceVariant
                                val isSelected = selectedDay == dayNum
                                val cellShape = RoundedCornerShape(13.dp)

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.95f)
                                        .clip(cellShape)
                                        .background(bgColor)
                                        .border(
                                            width = if (isSelected) 2.dp else 0.dp,
                                            color = if (isSelected) cs.onSurface else Color.Transparent,
                                            shape = cellShape,
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button,
                                            onClick = {
                                                onSelectDay(if (isSelected) null else dayNum)
                                                onDismiss()
                                            },
                                        )
                                        .padding(vertical = 4.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = TextStyle(
                                            fontSize = 13.sp,
                                            fontWeight = if (heatLevel > 0 || isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = textColor,
                                            fontFeatureSettings = TABULAR_NUMS,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                    if (amountCents > 0L) {
                                        Spacer(Modifier.height(2.dp))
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
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 5 阶深浅图例
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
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
