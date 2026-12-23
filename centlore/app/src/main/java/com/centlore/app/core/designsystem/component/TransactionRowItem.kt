package com.centlore.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.model.formatTransactionDateTimeLabel
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind

// M3 Expressive 连续分组账目行（外圆角 22dp / 内圆角 6dp + 42dp 语义粉彩 FlowerDiscIcon）
@Composable
fun TransactionRowItem(
    transaction: Transaction,
    shape: Shape,
    showEventBadge: Boolean = true,
    showDateWithTime: Boolean = false,
    isAmountMasked: Boolean = false,
    onClick: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cs.surfaceContainerLow)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryStickerBadge(
                glyph = transaction.glyph,
                tone = transaction.tone,
                stickerKind = transaction.stickerKind,
                stickerValue = transaction.stickerValue,
                size = 42.dp,
                iconSize = 18.dp,
                onClick = onClick,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                // 上行展示具体细分项名称（若未选细项则展示一级大类名），备注仅点击进入详情页可见
                val primaryLabel = transaction.categoryName.ifBlank { transaction.title }
                Text(
                    text = primaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val showBadge = showEventBadge && transaction.eventBadgeLabel != null
                    val parentGroupLabel = transaction.parentCategoryName
                        .takeIf { it.isNotBlank() && it != primaryLabel }
                    val timeDisplay = if (showDateWithTime) {
                        formatTransactionDateTimeLabel(transaction.timestampEpochMs, transaction.timeOrDateLabel)
                    } else {
                        transaction.timeOrDateLabel
                    }
                    val subText = when {
                        parentGroupLabel != null && (!showBadge || showDateWithTime) -> "$parentGroupLabel · $timeDisplay"
                        parentGroupLabel != null && showBadge -> parentGroupLabel
                        else -> timeDisplay
                    }
                    Text(
                        text = subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            color = cs.onSurfaceVariant,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    if (transaction.items.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.secondaryContainer.copy(alpha = 0.72f))
                                .padding(horizontal = 6.dp, vertical = 1.5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.tx_row_items_badge_format, transaction.items.size),
                                style = TextStyle(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSecondaryContainer,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                    if (showBadge) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.primaryContainer)
                                .padding(horizontal = 7.dp, vertical = 1.5.dp),
                        ) {
                            Text(
                                text = transaction.eventBadgeLabel,
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.primary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                }
            }
        }

        val isIncome = transaction.kind == TransactionKind.INCOME
        val prefix = when (transaction.kind) {
            TransactionKind.INCOME -> "+ ¥ "
            TransactionKind.EXPENSE -> "- ¥ "
            TransactionKind.TRANSFER -> "¥ "
        }
        Text(
            text = if (isAmountMasked) "¥ ****" else "$prefix${formatCentsGrouped(transaction.amountCents)}",
            style = TextStyle(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (!isAmountMasked && isIncome) cs.primary else cs.onSurface,
                fontFeatureSettings = TABULAR_NUMS,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}
