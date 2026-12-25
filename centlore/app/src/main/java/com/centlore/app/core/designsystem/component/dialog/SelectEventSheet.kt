package com.centlore.app.core.designsystem.component.dialog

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CheckSmallIcon
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatWholeGrouped
import com.centlore.app.core.model.EventScheduleStatus
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LifeEvent

// D03_选择事件底部面板（支持「05_首页视角切换」与「09_记一笔归属事件选择」+ 新建事件）
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectEventBottomSheet(
    title: String? = null,
    events: List<LifeEvent>,
    selectedEventId: String?,
    includeAllOption: Boolean = false,
    allowCreate: Boolean = true,
    onSelectEvent: (String?) -> Unit,
    onCreateEvent: ((String) -> Unit)? = null,
    onRequestCreateDialog: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val resolvedTitle = title ?: stringResource(R.string.select_event_default_title)
    var creatingNew by remember { mutableStateOf(false) }
    var newEventName by remember { mutableStateOf("") }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .centloreClearFocusOnTap()
                .navigationBarsPadding()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = resolvedTitle,
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = stringResource(R.string.select_event_count_format, events.size),
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }

            Spacer(Modifier.height(2.dp))

            if (includeAllOption) {
                val allSelected = selectedEventId == null
                EventSheetRow(
                    glyph = GlyphKind.DAILY_JOURNAL,
                    tone = FlowerSemanticTone.PRIMARY_CONTAINER,
                    title = stringResource(R.string.select_event_all_title),
                    subtitle = stringResource(R.string.select_event_all_subtitle),
                    selected = allSelected,
                    onClick = { onSelectEvent(null) },
                )
            }

            events.forEach { ev ->
                val isSelected = selectedEventId == ev.id
                val formattedWhole = formatWholeGrouped(ev.spendCents / 100L)
                val sub = when {
                    ev.isDefault -> stringResource(R.string.select_event_default_sub_format, formattedWhole)
                    ev.scheduleStatus == EventScheduleStatus.UPCOMING ->
                        stringResource(R.string.select_event_upcoming_sub_format, formattedWhole)
                    ev.scheduleStatus == EventScheduleStatus.ENDED ->
                        stringResource(R.string.select_event_ended_sub_format, formattedWhole)
                    ev.photoCount > 0 -> stringResource(R.string.select_event_photos_sub_format, formattedWhole, ev.photoCount)
                    else -> stringResource(R.string.select_event_ongoing_sub_format, formattedWhole)
                }
                EventSheetRow(
                    glyph = ev.glyph,
                    tone = ev.tone,
                    iconKind = ev.iconKind,
                    iconValue = ev.iconValue,
                    title = ev.name,
                    subtitle = sub,
                    selected = isSelected,
                    onClick = { onSelectEvent(ev.id) },
                )
            }

            if (allowCreate && (onCreateEvent != null || onRequestCreateDialog != null)) {
                if (creatingNew && onCreateEvent != null && onRequestCreateDialog == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = newEventName,
                            onValueChange = { newEventName = it.take(16) },
                            placeholder = { Text(stringResource(R.string.select_event_new_placeholder)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            enabled = newEventName.isNotBlank(),
                            onClick = {
                                onCreateEvent(newEventName.trim())
                                newEventName = ""
                                creatingNew = false
                            },
                        ) {
                            Text(stringResource(R.string.common_create), fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    val dashColor = cs.outlineVariant
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .drawBehind {
                                drawRoundRect(
                                    color = dashColor,
                                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                                    style = Stroke(
                                        width = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                                    ),
                                )
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    if (onRequestCreateDialog != null) {
                                        onRequestCreateDialog()
                                    } else {
                                        creatingNew = true
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        PlusGlyphIcon(tint = cs.primary, size = 16.dp, strokeWidthDp = 2.4.dp)
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.memories_new_event),
                            style = TextStyle(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventSheetRow(
    glyph: GlyphKind,
    tone: FlowerSemanticTone,
    iconKind: String = "GLYPH",
    iconValue: String = "",
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) cs.primaryContainer else cs.surfaceContainerLow)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            CategoryStickerBadge(
                glyph = glyph,
                tone = tone,
                stickerKind = iconKind,
                stickerValue = iconValue,
                size = 42.dp,
                iconSize = 18.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = if (selected) cs.onPrimaryContainer.copy(alpha = 0.72f) else cs.onSurfaceVariant,
                        fontFeatureSettings = TABULAR_NUMS,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(cs.primary),
                contentAlignment = Alignment.Center,
            ) {
                CheckSmallIcon(tint = cs.onPrimary, size = 13.dp)
            }
        } else {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .border(1.8.dp, cs.outlineVariant, CircleShape),
            )
        }
    }
}
