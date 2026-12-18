package com.centlore.app.feature.statistics.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.core.designsystem.component.centloreCookie8Shape
import com.centlore.app.core.designsystem.theme.LocalCentloreSemanticPalettes
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatWholeGrouped
import com.centlore.app.feature.statistics.CategoryRankSliceUi

@Composable
fun resolveStatsSlotColor(slot: Int): Color {
    val palettes = LocalCentloreSemanticPalettes.current
    val cs = MaterialTheme.colorScheme
    return when (slot) {
        0 -> palettes.chartCoral
        1 -> palettes.chartAmber
        2 -> palettes.chartBlue
        else -> cs.primary
    }
}

// M3 Expressive 分段圆角环形图 + 内嵌 Cookie8Sided 柔和花盘中心舞台（严格复刻 07_stats.html）
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveDonutStage(
    centerLabel: String,
    totalCents: Long,
    slices: List<CategoryRankSliceUi>,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val sweepFraction by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "donut_sweep",
    )

    val resolvedColors = slices.map { resolveStatsSlotColor(it.colorSlot) }
    val trackColor = cs.surfaceContainerHigh

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier.size(154.dp),
            contentAlignment = Alignment.Center,
        ) {
            // 中心柔和八瓣花盘内台
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(centloreCookie8Shape())
                    .background(cs.primaryContainer.copy(alpha = 0.55f)),
            )

            Canvas(Modifier.size(154.dp)) {
                val strokePx = 15.dp.toPx()
                val inset = strokePx / 2f + 6.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx),
                )

                val totalAmount = slices.sumOf { it.amountCents }.coerceAtLeast(1L)
                val gapDeg = if (slices.size > 1) 11f else 0f
                var cursorAngle = -90f
                slices.forEachIndexed { idx, slice ->
                    val rawSweep = (slice.amountCents.toFloat() / totalAmount.toFloat()) * 360f
                    val adjustedSweep = (rawSweep - gapDeg).coerceAtLeast(4f) * sweepFraction
                    drawArc(
                        color = resolvedColors[idx],
                        startAngle = cursorAngle + gapDeg / 2f,
                        sweepAngle = adjustedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                    cursorAngle += rawSweep
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerLabel,
                    style = TextStyle(
                        fontSize = 11.sp,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "¥ ${formatWholeGrouped(totalCents / 100)}",
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.7).sp,
                        color = cs.onSurface,
                        fontFeatureSettings = TABULAR_NUMS,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            slices.forEachIndexed { idx, slice ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(resolvedColors[idx]),
                        )
                        Text(
                            text = slice.name,
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                    Text(
                        text = "${slice.percent}%",
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }
        }
    }
}
