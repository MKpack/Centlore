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
import androidx.compose.ui.text.style.TextAlign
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
import com.centlore.app.core.model.EventScheduleStatus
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
    val leftShape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 4.dp, bottomEnd = 4.dp)
    val rightShape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 22.dp, bottomEnd = 22.dp)

    // M3E 连接分体双栏卡：外圆角 22dp、内侧贴缝 4dp、中间 4dp 竖向缝隙
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(118.dp)
            .centlorePressScale(interaction, pressedScale = 0.985f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // 左侧独立纵轴信息块（窄栏水平居中，每行仅 1 个信息位）
        Column(
            modifier = Modifier
                .width(92.dp)
                .fillMaxHeight()
                .clip(leftShape)
                .background(cs.primaryContainer.copy(alpha = 0.62f))
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CategoryStickerBadge(
                glyph = event.glyph,
                tone = event.tone,
                stickerKind = event.iconKind,
                stickerValue = event.iconValue,
                size = 32.dp,
                iconSize = 14.dp,
                onClick = onClick,
            )

            Text(
                text = event.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onPrimaryContainer,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            val subLabel = when (event.scheduleStatus) {
                EventScheduleStatus.UPCOMING -> stringResource(R.string.event_status_upcoming)
                EventScheduleStatus.ENDED -> stringResource(R.string.event_status_ended)
                EventScheduleStatus.ONGOING -> event.dateRangeShort
            }
            Text(
                text = subLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                    fontFeatureSettings = TABULAR_NUMS,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Text(
                text = if (isAmountMasked) "¥ ****" else "¥ ${formatCentsGrouped(event.spendCents)}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = cs.primary,
                    fontFeatureSettings = TABULAR_NUMS,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }

        // 右侧独立主照片展示块（占据主体宽度，与左侧同轮廓衔接）
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(rightShape)
                .background(cs.primaryContainer.copy(alpha = 0.36f)),
        ) {
            EventCardRightPhotoMosaic(media = media, outerShape = rightShape)
        }
    }
}

@Composable
private fun EventCardRightPhotoMosaic(
    media: List<Pair<File, Boolean>>,
    outerShape: RoundedCornerShape,
) {
    val cs = MaterialTheme.colorScheme

    if (media.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(outerShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.home_recent_event_no_photos),
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = cs.onPrimaryContainer.copy(alpha = 0.65f),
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
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        media.take(shownCount).forEachIndexed { idx, (file, isVideo) ->
            val isLastWithMore = idx == shownCount - 1 && remaining > 0
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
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
