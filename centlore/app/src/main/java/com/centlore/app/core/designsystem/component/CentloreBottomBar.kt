package com.centlore.app.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.theme.centloreSharedRecordFab

enum class MainTab(@StringRes val labelRes: Int) {
    HOME(R.string.nav_home),
    LEDGER(R.string.nav_ledger),
    STATS(R.string.nav_statistics),
    MEMORIES(R.string.nav_memories),
}

// M3 Expressive 脱离边缘悬浮胶囊导航栏（首页 | 账目 | 统计 | 回忆）+ 右侧 60dp 超椭圆 + FAB（轻点记一笔 / 长按呼出模板菜单 05d）
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun CentloreBottomBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onAddClick: () -> Unit,
    onAddLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to cs.surface.copy(alpha = 0f),
                        0.55f to cs.surface.copy(alpha = 0.95f),
                        1.0f to cs.surface,
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = 0.16f),
                    )
                    .clip(CircleShape)
                    .background(cs.surfaceContainer)
                    .border(1.dp, cs.outlineVariant, CircleShape)
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val itemWeight by animateFloatAsState(
                        targetValue = if (selected) 1.45f else 1f,
                        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                        label = "floating_tab_weight_${tab.name}",
                    )
                    FloatingTabPill(
                        tab = tab,
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.weight(itemWeight),
                    )
                }
            }

            val fabInteraction = remember { MutableInteractionSource() }
            val fabShape = RoundedCornerShape(20.dp)
            val addRecordDesc = stringResource(R.string.nav_add_record)
            Box(
                modifier = Modifier
                    .centloreSharedRecordFab()
                    .size(60.dp)
                    .centlorePressScale(fabInteraction)
                    .shadow(
                        elevation = 10.dp,
                        shape = fabShape,
                        ambientColor = cs.primary.copy(alpha = 0.4f),
                        spotColor = cs.primary.copy(alpha = 0.45f),
                    )
                    .clip(fabShape)
                    .background(cs.primary)
                    .combinedClickable(
                        interactionSource = fabInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onAddClick,
                        onLongClick = {
                            if (onAddLongPress != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onAddLongPress()
                            }
                        },
                    )
                    .semantics { contentDescription = addRecordDesc },
                contentAlignment = Alignment.Center,
            ) {
                PlusGlyphIcon(
                    tint = cs.onPrimary,
                    size = 24.dp,
                    strokeWidthDp = 2.6.dp,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FloatingTabPill(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val tint = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant
    val bgColor = if (selected) cs.primaryContainer else Color.Transparent

    Row(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        FloatingTabIcon(tab = tab, selected = selected, tint = tint)
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                expandHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                shrinkHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(tab.labelRes),
                    maxLines = 1,
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tint,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}

@Composable
private fun FloatingTabIcon(
    tab: MainTab,
    selected: Boolean,
    tint: Color,
) {
    when (tab) {
        MainTab.MEMORIES -> GalleryPhotoIcon(
            tint = tint,
            size = 18.dp,
            strokeWidthDp = if (selected) 2.2.dp else 1.9.dp,
        )
        else -> Canvas(Modifier.size(18.dp)) {
            val u = size.width / 24f
            val sw = (if (selected) 2.4.dp else 2.0.dp).toPx()
            val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            when (tab) {
                MainTab.HOME -> {
                    val house = Path().apply {
                        moveTo(12f * u, 3.2f * u)
                        lineTo(4f * u, 9.8f * u)
                        lineTo(4f * u, 20f * u)
                        lineTo(9.5f * u, 20f * u)
                        lineTo(9.5f * u, 14.2f * u)
                        lineTo(14.5f * u, 14.2f * u)
                        lineTo(14.5f * u, 20f * u)
                        lineTo(20f * u, 20f * u)
                        lineTo(20f * u, 9.8f * u)
                        close()
                    }
                    if (selected) {
                        drawPath(house, color = tint)
                    } else {
                        drawPath(house, color = tint, style = stroke)
                    }
                }

                MainTab.LEDGER -> {
                    drawLine(tint, Offset(4f * u, 6f * u), Offset(20f * u, 6f * u), sw, StrokeCap.Round)
                    drawLine(tint, Offset(4f * u, 12f * u), Offset(20f * u, 12f * u), sw, StrokeCap.Round)
                    drawLine(tint, Offset(4f * u, 18f * u), Offset(14f * u, 18f * u), sw, StrokeCap.Round)
                }

                MainTab.STATS -> {
                    drawLine(tint, Offset(6f * u, 20f * u), Offset(6f * u, 14f * u), sw, StrokeCap.Round)
                    drawLine(tint, Offset(12f * u, 20f * u), Offset(12f * u, 4.5f * u), sw, StrokeCap.Round)
                    drawLine(tint, Offset(18f * u, 20f * u), Offset(18f * u, 10f * u), sw, StrokeCap.Round)
                }

                MainTab.MEMORIES -> Unit
            }
        }
    }
}
