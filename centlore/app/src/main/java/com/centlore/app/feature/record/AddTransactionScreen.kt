package com.centlore.app.feature.record

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronDownSmallIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.CloseCrossIcon
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.GalleryPhotoIcon
import com.centlore.app.core.designsystem.component.dialog.SelectEventBottomSheet
import com.centlore.app.core.designsystem.theme.CentloreTheme
import com.centlore.app.core.designsystem.theme.centloreSharedRecordFab
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.feature.record.components.AmountKeypad

// 09_记一笔（严格复刻 09_add_record.html）：
// - 支持从右下角 60dp + 超椭圆按钮 Container Transform 弹簧展开
// - 顶栏：40dp 关闭按钮 + 支出/收入胶囊切换 + 右侧「我的日常 v」事件归属胶囊
// - 26dp 圆角金额舞台（¥ 38.00| + 今天 12:30）
// - 2x4 八瓣花盘分类网格（选中态实心 primary + 1.06x 缩放 + 24° 弹簧轻转）
// - 备注输入条 + 支付账户胶囊 + 4x4 超椭圆算式数字键盘
@Composable
fun AddTransactionRoute(
    preselectedEventId: String?,
    onClose: () -> Unit,
    viewModel: AddTransactionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(preselectedEventId) {
        viewModel.bindPreselectedEvent(preselectedEventId)
    }
    AddTransactionScreen(
        uiState = uiState,
        noteValue = viewModel.noteInput,
        onClose = onClose,
        onSelectKind = viewModel::onSelectKind,
        onSelectCategory = viewModel::onSelectCategory,
        onNoteChanged = viewModel::onNoteChanged,
        onSelectAccount = viewModel::onSelectAccount,
        onSelectEvent = viewModel::onSelectEvent,
        onApplyQuickTemplate = viewModel::onApplyQuickTemplate,
        onKeyToken = viewModel::onKeyToken,
        onBackspace = viewModel::onBackspace,
        onDoneOrEquals = { viewModel.onDoneOrEquals(onClose) },
    )
}

@Composable
fun AddTransactionScreen(
    uiState: AddTransactionUiState,
    noteValue: String = uiState.note,
    onClose: () -> Unit,
    onSelectKind: (TransactionKind) -> Unit,
    onSelectCategory: (Int) -> Unit,
    onNoteChanged: (String) -> Unit,
    onSelectAccount: (String) -> Unit,
    onSelectEvent: (String) -> Unit,
    onApplyQuickTemplate: (amountText: String, categoryIndex: Int, remark: String) -> Unit = { _, _, _ -> },
    onKeyToken: (String) -> Unit,
    onBackspace: () -> Unit,
    onDoneOrEquals: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var eventMenuExpanded by remember { mutableStateOf(false) }
    var accountMenuExpanded by remember { mutableStateOf(false) }

    CentloreCanvas(modifier = Modifier.centloreSharedRecordFab()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 顶栏
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CircleIconButton(onClick = onClose, contentDescription = stringResource(R.string.common_close)) {
                        CloseCrossIcon(tint = cs.onSurface, size = 18.dp)
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surfaceContainerLow)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        TransactionKind.entries.forEach { k ->
                            val active = k == uiState.kind
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) cs.primary else Color.Transparent)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Tab,
                                        onClick = { onSelectKind(k) },
                                    )
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = stringResource(k.labelRes),
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) cs.onPrimary else cs.onSurfaceVariant,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.primaryContainer)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { eventMenuExpanded = true },
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = uiState.selectedEventName,
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimaryContainer,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        ChevronDownSmallIcon(tint = cs.onPrimaryContainer, size = 14.dp)
                    }
                }

                // 26dp 圆角金额展示舞台
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(cs.primaryContainer)
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "¥",
                            modifier = Modifier.padding(end = 5.dp, bottom = 5.dp),
                            style = TextStyle(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Text(
                            text = uiState.expression,
                            style = TextStyle(
                                fontSize = 46.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-1.8).sp,
                                color = cs.onPrimaryContainer,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .padding(bottom = 5.dp)
                                .size(width = 3.dp, height = 34.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(cs.primary),
                        )
                    }

                    Text(
                        text = uiState.dateLabel,
                        modifier = Modifier.padding(bottom = 4.dp),
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }

                Spacer(Modifier.height(12.dp))

                // 高频快捷模板胶囊（带描边 + 点击自动填入金额/分类/备注）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val quickPills = listOf(
                        listOf(stringResource(R.string.record_quick_subway_label), "4.00", "1", stringResource(R.string.record_quick_subway_note)),
                        listOf(stringResource(R.string.record_quick_coffee_label), "15.00", "0", stringResource(R.string.record_quick_coffee_note)),
                        listOf(stringResource(R.string.record_quick_lunch_label), "18.00", "0", stringResource(R.string.record_quick_lunch_note)),
                    )
                    quickPills.forEach { entry ->
                        val pillText = entry[0]
                        val amountText = entry[1]
                        val catIdx = entry[2].toInt()
                        val remark = entry[3]
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceContainerLow)
                                .border(1.dp, cs.outlineVariant, CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onApplyQuickTemplate(amountText, catIdx, remark) },
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = pillText,
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurface,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // 2 x 4 花盘分类网格
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    uiState.categories.chunked(4).forEachIndexed { rowIdx, rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            rowItems.forEachIndexed { colIdx, cat ->
                                val idx = rowIdx * 4 + colIdx
                                val selected = idx == uiState.selectedCategoryIndex
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    FlowerDiscIcon(
                                        glyph = cat.glyph,
                                        tone = cat.tone,
                                        size = 52.dp,
                                        iconSize = 22.dp,
                                        selected = selected,
                                        onClick = {
                                            focusManager.clearFocus()
                                            onSelectCategory(idx)
                                        },
                                    )
                                    Text(
                                        text = cat.name,
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) cs.primary else cs.onSurfaceVariant,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 底部备注与账户条 + 超椭圆数字键盘
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cs.surfaceContainerLow)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EditPenIcon(tint = cs.onSurfaceVariant)
                        BasicTextField(
                            value = noteValue,
                            onValueChange = onNoteChanged,
                            singleLine = true,
                            cursorBrush = SolidColor(cs.primary),
                            textStyle = TextStyle(
                                fontSize = 13.5.sp,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (noteValue.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.record_note_placeholder),
                                            maxLines = 1,
                                            style = TextStyle(
                                                fontSize = 13.5.sp,
                                                color = cs.onSurfaceVariant,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                    }

                    // 影像附件入口（表 6 transaction_attachments）
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cs.surfaceContainerLow)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { /* 照片附件选择器 */ },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        GalleryPhotoIcon(tint = cs.onSurfaceVariant, size = 18.dp)
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .height(46.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(cs.surfaceContainer)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { accountMenuExpanded = true },
                                )
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = uiState.selectedAccount,
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }

                        DropdownMenu(
                            expanded = accountMenuExpanded,
                            onDismissRequest = { accountMenuExpanded = false },
                        ) {
                            uiState.accountOptions.forEach { acc ->
                                DropdownMenuItem(
                                    text = { Text(acc) },
                                    onClick = {
                                        onSelectAccount(acc)
                                        accountMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                AmountKeypad(
                    hasOperator = uiState.hasPendingOperator,
                    onKeyToken = {
                        focusManager.clearFocus()
                        onKeyToken(it)
                    },
                    onBackspace = {
                        focusManager.clearFocus()
                        onBackspace()
                    },
                    onDoneOrEquals = {
                        focusManager.clearFocus()
                        onDoneOrEquals()
                    },
                )
            }
        }
    }

    if (eventMenuExpanded) {
        val snap = com.centlore.app.core.data.LedgerRepository.snapshot.collectAsState().value
        SelectEventBottomSheet(
            title = stringResource(R.string.select_event_default_title),
            events = snap.resolvedEvents,
            selectedEventId = uiState.selectedEventId,
            includeAllOption = false,
            onSelectEvent = { evId ->
                if (evId != null) onSelectEvent(evId)
                eventMenuExpanded = false
            },
            onCreateEvent = { name ->
                val newId = com.centlore.app.core.data.LedgerRepository.createEvent(name)
                onSelectEvent(newId)
                eventMenuExpanded = false
            },
            onDismiss = { eventMenuExpanded = false },
        )
    }
}

@Composable
private fun EditPenIcon(tint: Color) {
    Canvas(Modifier.size(16.dp)) {
        val u = size.width / 24f
        val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(12f * u, 20f * u), Offset(21f * u, 20f * u), stroke.width, StrokeCap.Round)
        val pen = Path().apply {
            moveTo(16.5f * u, 3.5f * u)
            lineTo(20.5f * u, 7.5f * u)
            lineTo(7f * u, 21f * u)
            lineTo(3f * u, 21f * u)
            lineTo(3f * u, 17f * u)
            close()
        }
        drawPath(pen, color = tint, style = stroke)
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun AddTransactionScreenPreview() {
    CentloreTheme {
        AddTransactionScreen(
            uiState = AddTransactionUiState(),
            onClose = {},
            onSelectKind = {},
            onSelectCategory = {},
            onNoteChanged = {},
            onSelectAccount = {},
            onSelectEvent = {},
            onKeyToken = {},
            onBackspace = {},
            onDoneOrEquals = {},
        )
    }
}
