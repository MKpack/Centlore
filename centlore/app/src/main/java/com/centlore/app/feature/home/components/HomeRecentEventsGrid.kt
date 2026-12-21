package com.centlore.app.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.theme.centloreSharedEventBadge
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsCompact
import com.centlore.app.feature.home.HomeEventCardModel

// 外规内异：规整 24dp 圆角卡片外框 + 内部统一 48dp 语义粉彩 FlowerDiscIcon（对齐 05_home.html & 05b_home_dark.html）
@Composable
fun HomeRecentEventsGrid(
    events: List<HomeEventCardModel>,
    onEventClick: (String) -> Unit,
    isAmountMasked: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        events.take(3).forEach { ev ->
            val shape = RoundedCornerShape(24.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(cs.surfaceContainerLow)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { onEventClick(ev.id) },
                    )
                    .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 13.dp),
            ) {
                FlowerDiscIcon(
                    glyph = ev.glyph,
                    tone = ev.tone,
                    size = 48.dp,
                    iconSize = 20.dp,
                    onClick = { onEventClick(ev.id) },
                    modifier = Modifier.centloreSharedEventBadge(ev.id),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = ev.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isAmountMasked) "¥ ****" else "¥ ${formatCentsCompact(ev.spendCents)}",
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = cs.onSurfaceVariant,
                        fontFeatureSettings = TABULAR_NUMS,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}
