package com.centlore.app.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.LocalMediaThumbnail
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.component.centloreCookie8Shape
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.feature.home.HomeEventCardModel
import java.io.File

// M3 Expressive 首页「最近事件」左文右图卡片列表：
// - 左侧：花盘事件图标 + 事件名称 + 日期/长期微胶囊 + 消费金额
// - 右侧：按照片数量（1/2/3 张）等比填满区域；无照片时优雅呈现「暂无照片」占位框
@Composable
fun HomeRecentEventsGrid(
    events: List<HomeEventCardModel>,
    mediaByEvent: Map<String, List<Pair<File, Boolean>>> = emptyMap(),
    onEventClick: (String) -> Unit,
    onCreateEventClick: (() -> Unit)? = null,
    isAmountMasked: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme

    if (events.isEmpty()) {
        val interaction = remember { MutableInteractionSource() }
        val shape = RoundedCornerShape(24.dp)
        Row(
            modifier = modifier
                .fillMaxWidth()
                .centlorePressScale(interaction, pressedScale = 0.985f)
                .clip(shape)
                .background(cs.surfaceContainerLow)
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.42f), shape)
                .then(
                    if (onCreateEventClick != null) {
                        Modifier.clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = onCreateEventClick,
                        )
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(centloreCookie8Shape())
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                PlusGlyphIcon(tint = cs.primary, size = 18.dp, strokeWidthDp = 2.4.dp)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_recent_events_empty_title),
                    style = TextStyle(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = stringResource(R.string.home_recent_events_empty_sub),
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
            if (onCreateEventClick != null) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(cs.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "›",
                        style = TextStyle(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }
        }
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        events.take(3).forEach { ev ->
            RecentEventSplitMediaCard(
                event = ev,
                media = mediaByEvent[ev.id].orEmpty(),
                isAmountMasked = isAmountMasked,
                onClick = { onEventClick(ev.id) },
            )
        }
    }
}

@Composable
private fun RecentEventSplitMediaCard(
    event: HomeEventCardModel,
    media: List<Pair<File, Boolean>>,
    isAmountMasked: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val cardShape = RoundedCornerShape(24.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(108.dp)
            .centlorePressScale(interaction, pressedScale = 0.985f)
            .clip(cardShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        cs.surfaceContainerLow,
                        cs.primaryContainer.copy(alpha = 0.18f),
                    ),
                ),
            )
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.34f), cardShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 左侧紧凑信息栏（固定窄宽 108dp，约占整体 1/3，把主要展示空间让给右侧照片）
        Column(
            modifier = Modifier
                .width(108.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CategoryStickerBadge(
                    glyph = event.glyph,
                    tone = event.tone,
                    stickerKind = event.iconKind,
                    stickerValue = event.iconValue,
                    size = 34.dp,
                    iconSize = 15.dp,
                    onClick = onClick,
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surface.copy(alpha = 0.85f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = event.dateRangeShort,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurfaceVariant,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = event.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = if (isAmountMasked) "¥ ****" else "¥ ${formatCentsGrouped(event.spendCents)}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.primary,
                        fontFeatureSettings = TABULAR_NUMS,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }

        // 右侧主照片展示区（占据 ~2/3 宽度，按照片张数等比例铺满）
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            EventCardRightPhotoMosaic(media = media)
        }
    }
}

@Composable
private fun EventCardRightPhotoMosaic(
    media: List<Pair<File, Boolean>>,
) {
    val cs = MaterialTheme.colorScheme
    val outerShape = RoundedCornerShape(16.dp)

    if (media.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(outerShape)
                .background(cs.surface.copy(alpha = 0.72f))
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.35f), outerShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.home_recent_event_no_photos),
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = cs.onSurfaceVariant.copy(alpha = 0.78f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
        return
    }

    val shownCount = media.size.coerceAtMost(3)
    val remaining = (media.size - shownCount).coerceAtLeast(0)
    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(outerShape),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        media.take(shownCount).forEachIndexed { idx, (file, isVideo) ->
            val isLastWithMore = idx == shownCount - 1 && remaining > 0
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(if (shownCount == 1) 16.dp else 11.dp)),
            ) {
                LocalMediaThumbnail(
                    file = file,
                    isVideo = isVideo,
                    modifier = Modifier.fillMaxSize(),
                )
                if (isLastWithMore) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.42f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+$remaining",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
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
