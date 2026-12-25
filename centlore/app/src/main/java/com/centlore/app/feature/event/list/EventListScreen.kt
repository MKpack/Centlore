package com.centlore.app.feature.event.list

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CentloreBottomBar
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.MainTab
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.theme.centloreSharedEventBadge
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped

@Composable
fun EventListRoute(
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onEventClick: (String) -> Unit,
    onAvatarClick: () -> Unit,
    viewModel: EventListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    EventListScreen(
        uiState = uiState,
        onSelectTab = onSelectTab,
        onAddTransactionClick = onAddTransactionClick,
        onEventClick = onEventClick,
        onAvatarClick = onAvatarClick,
        onOpenCreateDialog = viewModel::openCreateDialog,
        onDismissCreateDialog = viewModel::dismissCreateDialog,
        onDraftChanged = viewModel::onDraftChanged,
        onConfirmCreate = { viewModel.confirmCreate(onEventClick) },
    )
}

@Composable
fun EventListScreen(
    uiState: EventListUiState,
    onSelectTab: (MainTab) -> Unit,
    onAddTransactionClick: () -> Unit,
    onEventClick: (String) -> Unit,
    onAvatarClick: () -> Unit,
    onOpenCreateDialog: () -> Unit,
    onDismissCreateDialog: () -> Unit,
    onDraftChanged: (String) -> Unit,
    onConfirmCreate: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    CentloreCanvas {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 14.dp, start = 2.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.event_list_title),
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
                                .background(cs.primaryContainer)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onOpenCreateDialog,
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            PlusGlyphIcon(tint = cs.primary, size = 12.dp, strokeWidthDp = 2.6.dp)
                            Text(
                                text = stringResource(R.string.memories_new_event),
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onPrimaryContainer,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }

                    CentloreUserAvatar(
                        avatarUri = uiState.avatarUri,
                        size = 40.dp,
                        frameKind = AvatarFrameKind.CIRCLE_TOP_BAR,
                        onClick = onAvatarClick,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    uiState.items.forEachIndexed { idx, ev ->
                        val shape = contiguousGroupItemShape(idx, uiState.items.size)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(cs.surfaceContainerLow)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onEventClick(ev.id) },
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FlowerDiscIcon(
                                    glyph = ev.glyph,
                                    tone = ev.tone,
                                    size = 46.dp,
                                    iconSize = 20.dp,
                                    onClick = { onEventClick(ev.id) },
                                    modifier = Modifier.centloreSharedEventBadge(ev.id),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = ev.name,
                                            style = TextStyle(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onSurface,
                                            ),
                                        )
                                        if (ev.isDefault) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(cs.primaryContainer)
                                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.event_badge_permanent),
                                                    style = TextStyle(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = cs.primary,
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = stringResource(R.string.event_list_subtitle_count_format, ev.subtitle, ev.txCount),
                                        style = TextStyle(
                                            fontSize = 11.5.sp,
                                            color = cs.onSurfaceVariant,
                                        ),
                                    )
                                }
                            }
                            Text(
                                text = "¥ ${formatCentsGrouped(ev.spendCents)}",
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    fontFeatureSettings = TABULAR_NUMS,
                                ),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(110.dp))
            }

            CentloreBottomBar(
                currentTab = MainTab.MEMORIES,
                onSelectTab = onSelectTab,
                onAddClick = onAddTransactionClick,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    if (uiState.isCreateDialogOpen) {
        AlertDialog(
            onDismissRequest = onDismissCreateDialog,
            modifier = Modifier.centloreClearFocusOnTap(),
            containerColor = cs.surface,
            title = { Text(stringResource(R.string.memories_new_event_dialog_title), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = uiState.draftEventName,
                    onValueChange = onDraftChanged,
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.event_list_new_placeholder)) },
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmCreate) {
                    Text(stringResource(R.string.common_create), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissCreateDialog) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "EventList Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "EventList Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun EventListScreenPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        EventListScreen(
            uiState = EventListUiState(
                items = listOf(
                    EventListRowUi(
                        id = "ev_default",
                        name = "日常开销",
                        isDefault = true,
                        subtitle = "默认常驻事件",
                        glyph = com.centlore.app.core.model.GlyphKind.DAILY_JOURNAL,
                        tone = com.centlore.app.core.model.FlowerSemanticTone.PRIMARY_CONTAINER,
                        spendCents = 248_600L,
                        txCount = 15,
                    ),
                    EventListRowUi(
                        id = "ev_p1",
                        name = "周末南京行",
                        isDefault = false,
                        subtitle = "12.20 — 12.22",
                        glyph = com.centlore.app.core.model.GlyphKind.SPARKLE_STAR,
                        tone = com.centlore.app.core.model.FlowerSemanticTone.TRANSIT,
                        spendCents = 128_000L,
                        txCount = 6,
                    ),
                ),
            ),
            onSelectTab = {},
            onAddTransactionClick = {},
            onEventClick = {},
            onAvatarClick = {},
            onOpenCreateDialog = {},
            onDismissCreateDialog = {},
            onDraftChanged = {},
            onConfirmCreate = {},
        )
    }
}
