package com.centlore.app.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.component.centloreCookie8Shape
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.feature.home.HomeEventCardModel

// M3 Expressive 首页「最近事件」视觉卡片区：
// - 0 个事件：精致引导卡（花盘 + 号徽章），轻点即可新建专属事件
// - 1 个事件：宽幅横向精致展示卡（柔光渐变底 + 花盘图标 + 日期胶囊 + 右侧大额消费 + 箭头圆钮）
// - 2 个事件：双列对称舒展卡；3 个及以上：顺滑横向卡片流（固定 158dp 宽度，拒绝窄列挤压）
@Composable
fun HomeRecentEventsGrid(
    events: List<HomeEventCardModel>,
    onEventClick: (String) -> Unit,
    onCreateEventClick: (() -> Unit)? = null,
    isAmountMasked: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme

    when {
        events.isEmpty() -> {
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
        }

        events.size == 1 -> {
            SingleRecentEventShowcaseCard(
                event = events.first(),
                isAmountMasked = isAmountMasked,
                onClick = { onEventClick(events.first().id) },
                modifier = modifier,
            )
        }

        events.size == 2 -> {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                events.forEach { ev ->
                    RecentEventExpressiveCard(
                        event = ev,
                        isAmountMasked = isAmountMasked,
                        onClick = { onEventClick(ev.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        else -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                events.forEach { ev ->
                    RecentEventExpressiveCard(
                        event = ev,
                        isAmountMasked = isAmountMasked,
                        onClick = { onEventClick(ev.id) },
                        modifier = Modifier.width(158.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SingleRecentEventShowcaseCard(
    event: HomeEventCardModel,
    isAmountMasked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(26.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .centlorePressScale(interaction, pressedScale = 0.985f)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        cs.surfaceContainerLow,
                        cs.primaryContainer.copy(alpha = 0.36f),
                    ),
                ),
            )
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.35f), shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            CategoryStickerBadge(
                glyph = event.glyph,
                tone = event.tone,
                stickerKind = event.iconKind,
                stickerValue = event.iconValue,
                size = 50.dp,
                iconSize = 21.dp,
                onClick = onClick,
            )
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = event.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surface.copy(alpha = 0.85f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = event.dateRangeShort,
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurfaceVariant,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (isAmountMasked) "¥ ****" else "¥ ${formatCentsGrouped(event.spendCents)}",
                style = TextStyle(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    color = cs.onSurface,
                    fontFeatureSettings = TABULAR_NUMS,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(cs.surface.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "›",
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}

@Composable
private fun RecentEventExpressiveCard(
    event: HomeEventCardModel,
    isAmountMasked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .centlorePressScale(interaction, pressedScale = 0.975f)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        cs.surfaceContainerLow,
                        cs.primaryContainer.copy(alpha = 0.24f),
                    ),
                ),
            )
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.34f), shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 13.dp, vertical = 13.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CategoryStickerBadge(
                glyph = event.glyph,
                tone = event.tone,
                stickerKind = event.iconKind,
                stickerValue = event.iconValue,
                size = 46.dp,
                iconSize = 19.dp,
                onClick = onClick,
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(cs.surface.copy(alpha = 0.85f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = event.dateRangeShort,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurfaceVariant,
                        fontFeatureSettings = TABULAR_NUMS,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = event.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (isAmountMasked) "¥ ****" else "¥ ${formatCentsGrouped(event.spendCents)}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = cs.primary,
                    fontFeatureSettings = TABULAR_NUMS,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Text(
                text = "›",
                style = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurfaceVariant.copy(alpha = 0.7f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }
}
