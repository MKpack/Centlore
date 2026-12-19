package com.centlore.app.feature.record.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS

// M3 Expressive 超椭圆数字键盘（严格复刻 09_add_record.html：7 8 9 ⌫ / 4 5 6 + / 1 2 3 [完成] / . 0 - [完成]）
@Composable
fun AmountKeypad(
    hasOperator: Boolean,
    onKeyToken: (String) -> Unit,
    onBackspace: () -> Unit,
    onDoneOrEquals: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap = 8.dp
    val rowHeight = 54.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(rowHeight),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            DigitKey("7", Modifier.weight(1f)) { onKeyToken("7") }
            DigitKey("8", Modifier.weight(1f)) { onKeyToken("8") }
            DigitKey("9", Modifier.weight(1f)) { onKeyToken("9") }
            BackspaceKey(Modifier.weight(1f), onClick = onBackspace)
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(rowHeight),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            DigitKey("4", Modifier.weight(1f)) { onKeyToken("4") }
            DigitKey("5", Modifier.weight(1f)) { onKeyToken("5") }
            DigitKey("6", Modifier.weight(1f)) { onKeyToken("6") }
            FnKey("+", Modifier.weight(1f)) { onKeyToken("+") }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(rowHeight * 2 + gap),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            Column(
                modifier = Modifier.weight(3f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(rowHeight),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    DigitKey("1", Modifier.weight(1f)) { onKeyToken("1") }
                    DigitKey("2", Modifier.weight(1f)) { onKeyToken("2") }
                    DigitKey("3", Modifier.weight(1f)) { onKeyToken("3") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(rowHeight),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    DigitKey(".", Modifier.weight(1f)) { onKeyToken(".") }
                    DigitKey("0", Modifier.weight(1f)) { onKeyToken("0") }
                    FnKey("-", Modifier.weight(1f)) { onKeyToken("-") }
                }
            }

            val cs = MaterialTheme.colorScheme
            val doneInteraction = remember { MutableInteractionSource() }
            val doneShape = RoundedCornerShape(22.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .centlorePressScale(doneInteraction)
                    .clip(doneShape)
                    .background(cs.primary)
                    .clickable(
                        interactionSource = doneInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onDoneOrEquals,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (hasOperator) "=" else stringResource(R.string.common_done),
                    style = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onPrimary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}

@Composable
private fun DigitKey(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .centlorePressScale(interaction)
            .clip(shape)
            .background(cs.surfaceContainerLow)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                fontFeatureSettings = TABULAR_NUMS,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

@Composable
private fun FnKey(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .centlorePressScale(interaction)
            .clip(shape)
            .background(cs.surfaceContainer)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurfaceVariant,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

@Composable
private fun BackspaceKey(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    val backspaceDesc = stringResource(R.string.common_backspace)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .centlorePressScale(interaction)
            .clip(shape)
            .background(cs.surfaceContainer)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = backspaceDesc },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val u = this.size.width / 24f
            val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val outline = Path().apply {
                moveTo(8.5f * u, 5f * u)
                lineTo(20f * u, 5f * u)
                lineTo(20f * u, 19f * u)
                lineTo(8.5f * u, 19f * u)
                lineTo(3.2f * u, 12f * u)
                close()
            }
            drawPath(outline, color = cs.onSurfaceVariant, style = stroke)
            drawLine(cs.onSurfaceVariant, Offset(11.8f * u, 9.5f * u), Offset(16.5f * u, 14.5f * u), stroke.width, StrokeCap.Round)
            drawLine(cs.onSurfaceVariant, Offset(16.5f * u, 9.5f * u), Offset(11.8f * u, 14.5f * u), stroke.width, StrokeCap.Round)
        }
    }
}
