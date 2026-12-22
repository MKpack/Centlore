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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.centlore.app.R
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.designsystem.component.CalendarMiniIcon
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.model.BuiltInEventIconPresets
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LifeEvent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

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
// - 支持选择「长期事件（默认）」或「设定日期区间」（选定日期区间后将在账目日历与列表预占用）
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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

    var useDateRange by remember(editingEvent) {
        mutableStateOf(!isDefaultEvent && editingEvent?.hasDateRange == true)
    }
    var startDate by remember(editingEvent) {
        mutableStateOf(editingEvent?.startLocalDate ?: LocalDate.now())
    }
    var endDate by remember(editingEvent) {
        mutableStateOf(editingEvent?.endLocalDate ?: LocalDate.now().plusDays(2))
    }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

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

            // 起止日期选择（默认长期事件，非默认事件可自由开关与调整日期区间）
            if (!isDefaultEvent) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.event_dialog_date_section),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurfaceVariant,
                            ),
                        )
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceContainerLow)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            DateModePill(
                                label = stringResource(R.string.event_dialog_date_long_term),
                                selected = !useDateRange,
                                onClick = { useDateRange = false },
                            )
                            DateModePill(
                                label = stringResource(R.string.event_dialog_date_range),
                                selected = useDateRange,
                                onClick = { useDateRange = true },
                            )
                        }
                    }

                    if (useDateRange) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DatePickerFieldChip(
                                label = stringResource(R.string.event_dialog_start_date),
                                date = startDate,
                                onClick = { pickingStartDate = true },
                                modifier = Modifier.weight(1f),
                            )
                            DatePickerFieldChip(
                                label = stringResource(R.string.event_dialog_end_date),
                                date = endDate,
                                onClick = { pickingEndDate = true },
                                modifier = Modifier.weight(1f),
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
                        val (sIso, eIso) = if (!isDefaultEvent && useDateRange) {
                            val (s, e) = if (endDate.isBefore(startDate)) endDate to startDate else startDate to endDate
                            s.toString() to e.toString()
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

    if (pickingStartDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickingStartDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            startDate = picked
                            if (endDate.isBefore(picked)) endDate = picked
                        }
                        pickingStartDate = false
                    },
                ) { Text(stringResource(R.string.common_confirm), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pickingStartDate = false }) { Text(stringResource(R.string.common_cancel)) }
            },
        ) {
            DatePicker(state = state)
        }
    }

    if (pickingEndDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = endDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickingEndDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            endDate = picked
                            if (picked.isBefore(startDate)) startDate = picked
                        }
                        pickingEndDate = false
                    },
                ) { Text(stringResource(R.string.common_confirm), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pickingEndDate = false }) { Text(stringResource(R.string.common_cancel)) }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun DateModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) cs.primaryContainer else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) cs.primary else cs.onSurfaceVariant,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

@Composable
private fun DatePickerFieldChip(
    label: String,
    date: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cs.surfaceContainerLow)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 10.5.sp,
                color = cs.onSurfaceVariant,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            CalendarMiniIcon(tint = cs.primary, size = 12.dp)
            Text(
                text = "${date.year}.${date.monthValue}.${date.dayOfMonth}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    fontFeatureSettings = TABULAR_NUMS,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }
}
