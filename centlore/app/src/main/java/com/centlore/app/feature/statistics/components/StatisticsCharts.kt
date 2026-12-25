package com.centlore.app.feature.statistics.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.core.designsystem.component.centloreCookie8Shape
import com.centlore.app.core.designsystem.theme.LocalCentloreSemanticPalettes
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.designsystem.util.formatWholeGrouped
import com.centlore.app.feature.statistics.CategoryRankSliceUi
import com.centlore.app.feature.statistics.MonthlyBarPoint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * 8 色和谐 M3E 图表色盘（深浅双模式自适应），用于构成进度条、扇形图与细分排行色标。
 */
@Composable
fun resolveStatsSlotColor(slot: Int): Color {
    val palettes = LocalCentloreSemanticPalettes.current
    val cs = MaterialTheme.colorScheme
    val isDark = palettes.isDark
    return when (slot.mod(8)) {
        0 -> cs.primary
        1 -> palettes.chartCoral
        2 -> palettes.chartAmber
        3 -> palettes.chartBlue
        4 -> if (isDark) Color(0xFFCBB6FF) else Color(0xFF7B4CE2) // Violet
        5 -> if (isDark) Color(0xFF8CE0B0) else Color(0xFF2B8A5B) // Emerald
        6 -> if (isDark) Color(0xFFFFA8C8) else Color(0xFFD1467B) // Rose
        else -> if (isDark) Color(0xFF82DCE3) else Color(0xFF148996) // Cyan-Teal
    }
}

/**
 * 最大余数法（Hamilton Method）精确百分比分配：
 * 确保非空正数集合的整数百分比严格加总为 100%，不会出现 99% 或 101%。
 */
fun computeExactPercentages(amounts: List<Long>): List<Int> {
    if (amounts.isEmpty()) return emptyList()
    val total = amounts.sum()
    if (total <= 0L) return List(amounts.size) { 0 }
    val rawShares = amounts.map { (it.toDouble() * 100.0) / total.toDouble() }
    val floors = rawShares.map { it.toInt() }.toMutableList()
    var remainder = 100 - floors.sum()
    val sortedIndices = rawShares.indices.sortedByDescending { rawShares[it] - floors[it] }
    var cursor = 0
    while (remainder > 0 && sortedIndices.isNotEmpty()) {
        floors[sortedIndices[cursor % sortedIndices.size]] += 1
        remainder--
        cursor++
    }
    return floors
}

/**
 * 100% 多色分段构成进度条（无外框，圆润胶囊形，支持春弹展开动画）。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StackedSpectrumBar(
    segments: List<Pair<Color, Float>>,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
) {
    val cs = MaterialTheme.colorScheme
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(segments) { appeared = true }
    val reveal by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "stacked_spectrum_reveal",
    )

    val validSegments = remember(segments) { segments.filter { it.second > 0f } }
    val trackColor = cs.surfaceContainerHigh

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor),
    ) {
        if (validSegments.isEmpty()) return@Canvas
        val totalWeight = validSegments.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(0.0001f)
        val gapPx = if (validSegments.size > 1) 2.5.dp.toPx() else 0f
        val totalGap = gapPx * (validSegments.size - 1)
        val usableWidth = (size.width - totalGap).coerceAtLeast(1f) * reveal
        val minSegPx = 4.dp.toPx()

        var cursorX = 0f
        validSegments.forEachIndexed { idx, (color, weight) ->
            val segW = ((weight / totalWeight) * usableWidth).coerceAtLeast(if (reveal > 0.1f) minSegPx else 0f)
            val clampedW = segW.coerceAtMost((size.width - cursorX).coerceAtLeast(0f))
            if (clampedW > 0f) {
                val r = if (idx == 0 || idx == validSegments.lastIndex) size.height / 2f else 3.dp.toPx()
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cursorX, 0f),
                    size = Size(clampedW, size.height),
                    cornerRadius = CornerRadius(r, r),
                )
            }
            cursorX += clampedW + gapPx
        }
    }
}

data class PieSectorUi(
    val name: String,
    val amountCents: Long,
    val percent: Int,
    val colorSlot: Int,
)

/**
 * M3E 交互式扇形图（Pie / Sector Chart）+ 精确 100% 图例：
 * - 完整实心扇区配表面色径向缝隙 + 柔和中心圆点，点按任意扇区或图例高亮弹出该项占比与金额
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSectorPieChart(
    sectors: List<PieSectorUi>,
    totalCents: Long,
    modifier: Modifier = Modifier,
    selectedIndex: Int? = null,
    onSelectSector: (Int?) -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(sectors) { appeared = true }
    val sweepFraction by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "pie_sector_sweep",
    )

    val resolvedColors = sectors.map { resolveStatsSlotColor(it.colorSlot) }
    val separatorColor = cs.surfaceContainerLow
    val totalAmount = remember(sectors) { sectors.sumOf { it.amountCents }.coerceAtLeast(1L) }

    // 预计算每个扇区的起止角度，支持点击扇区精准命中
    val angleRanges = remember(sectors, totalAmount) {
        var cur = -90f
        sectors.map { sector ->
            val sweep = (sector.amountCents.toFloat() / totalAmount.toFloat()) * 360f
            val range = cur to (cur + sweep)
            cur += sweep
            range
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(156.dp)
                .pointerInput(angleRanges, selectedIndex) {
                    detectTapGestures { offset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        val dist = hypot(dx, dy)
                        val outerR = size.width / 2f
                        if (dist <= outerR && dist >= outerR * 0.22f) {
                            var deg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                            if (deg < -90f) deg += 360f
                            val hitIdx = angleRanges.indexOfFirst { (s, e) -> deg >= s && deg <= e }
                            if (hitIdx >= 0) {
                                onSelectSector(if (selectedIndex == hitIdx) null else hitIdx)
                            }
                        } else {
                            onSelectSector(null)
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseInset = 10.dp.toPx()
                val explodeShift = 5.dp.toPx()
                val arcSize = Size(size.width - baseInset * 2f, size.height - baseInset * 2f)
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = arcSize.width / 2f

                var cursorAngle = -90f
                sectors.forEachIndexed { idx, sector ->
                    val rawSweep = (sector.amountCents.toFloat() / totalAmount.toFloat()) * 360f
                    val drawSweep = (rawSweep * sweepFraction).coerceAtLeast(1.5f)
                    val midRad = ((cursorAngle + rawSweep / 2f) * PI / 180.0)
                    val isSelected = selectedIndex == idx
                    val shiftX = if (isSelected) (cos(midRad) * explodeShift).toFloat() else 0f
                    val shiftY = if (isSelected) (sin(midRad) * explodeShift).toFloat() else 0f
                    val sectorAlpha = if (selectedIndex != null && !isSelected) 0.45f else 1f

                    drawArc(
                        color = resolvedColors[idx].copy(alpha = sectorAlpha),
                        startAngle = cursorAngle,
                        sweepAngle = drawSweep,
                        useCenter = true,
                        topLeft = Offset(baseInset + shiftX, baseInset + shiftY),
                        size = arcSize,
                    )
                    cursorAngle += rawSweep
                }

                // 扇区之间绘制细洁表面色分隔线
                if (sectors.size > 1 && sweepFraction > 0.9f) {
                    val sepStroke = 2.dp.toPx()
                    angleRanges.forEach { (startDeg, _) ->
                        val rad = startDeg * PI / 180.0
                        drawLine(
                            color = separatorColor,
                            start = center,
                            end = Offset(
                                center.x + (cos(rad) * (radius + 6.dp.toPx())).toFloat(),
                                center.y + (sin(rad) * (radius + 6.dp.toPx())).toFloat(),
                            ),
                            strokeWidth = sepStroke,
                        )
                    }
                }

                // 中心微型高雅圆点，保持扇形图特征同时更显精致
                drawCircle(
                    color = separatorColor,
                    radius = 22.dp.toPx(),
                    center = center,
                )
            }

            val focused = selectedIndex?.let { sectors.getOrNull(it) }
            Text(
                text = if (focused != null) "${focused.percent}%" else "100%",
                style = TextStyle(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    color = if (focused != null) resolveStatsSlotColor(focused.colorSlot) else cs.onSurface,
                    fontFeatureSettings = TABULAR_NUMS,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            sectors.take(6).forEachIndexed { idx, sector ->
                val isSelected = selectedIndex == idx
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) cs.surface else Color.Transparent)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = { onSelectSector(if (isSelected) null else idx) },
                        )
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(resolvedColors[idx]),
                        )
                        Text(
                            text = sector.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                    Text(
                        text = "${sector.percent}%",
                        style = TextStyle(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) resolvedColors[idx] else cs.onSurfaceVariant,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }
            if (selectedIndex != null) {
                sectors.getOrNull(selectedIndex)?.let { sel ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.primaryContainer.copy(alpha = 0.65f))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "${sel.name} · ¥ ${formatCentsGrouped(sel.amountCents)}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimaryContainer,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
            } else if (sectors.size > 6) {
                val restPct = sectors.drop(6).sumOf { it.percent }
                Text(
                    text = "+${sectors.size - 6} · $restPct%",
                    modifier = Modifier.padding(start = 6.dp),
                    style = TextStyle(
                        fontSize = 11.sp,
                        color = cs.onSurfaceVariant,
                        fontFeatureSettings = TABULAR_NUMS,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}

/**
 * M3E 月度趋势平滑折线图（Monthly Line Chart）：
 * - 平滑三次贝塞尔曲线 + 柔和垂直面积渐变 + 虚线参考刻度 + 可点击节点（悬浮高亮该月金额）
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveMonthlyLineChart(
    points: List<MonthlyBarPoint>,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onSelectPoint: ((MonthlyBarPoint) -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(points) { appeared = true }
    val drawProgress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "line_chart_progress",
    )

    val activeIdx = remember(points) {
        val explicit = points.indexOfFirst { it.isActive }
        if (explicit >= 0) explicit else points.lastIndex.coerceAtLeast(0)
    }
    val activePoint = points.getOrNull(activeIdx)
    val gridColor = cs.outlineVariant.copy(alpha = 0.48f)
    val nodeSurface = cs.surface

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (activePoint != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "${activePoint.label} · ¥ ${formatCentsGrouped(activePoint.amountCents)}",
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
                val maxCents = points.maxOfOrNull { it.amountCents } ?: 0L
                if (maxCents > 0L) {
                    Text(
                        text = "Max ¥ ${formatWholeGrouped(maxCents / 100)}",
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = cs.onSurfaceVariant,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (points.isEmpty()) return@Canvas
                val maxCents = points.maxOfOrNull { it.amountCents }?.coerceAtLeast(1L) ?: 1L
                val topPad = 12.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val stepX = size.width / points.size.toFloat()

                // 三条极轻水平虚线网格
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                listOf(0f, 0.5f, 1f).forEach { ratio ->
                    val y = topPad + chartH * ratio
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash,
                    )
                }

                val coords = points.mapIndexed { idx, pt ->
                    val x = stepX * idx + stepX / 2f
                    val norm = if (pt.amountCents > 0L) {
                        (pt.amountCents.toFloat() / maxCents.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val y = topPad + chartH * (1f - norm * drawProgress)
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.lastIndex) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, topPad + chartH)
                        lineTo(coords.first().x, topPad + chartH)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.24f),
                                accentColor.copy(alpha = 0.02f),
                            ),
                            startY = topPad,
                            endY = topPad + chartH,
                        ),
                    )

                    drawPath(
                        path = linePath,
                        color = accentColor,
                        style = Stroke(
                            width = 2.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }

                // 数据节点圆点
                coords.forEachIndexed { idx, pt ->
                    val pointModel = points[idx]
                    val isActive = idx == activeIdx
                    val nodeAlpha = if (pointModel.isSelectable || isActive) 1f else 0.38f
                    if (isActive) {
                        drawCircle(
                            color = accentColor.copy(alpha = 0.22f),
                            radius = 9.5.dp.toPx(),
                            center = pt,
                        )
                        drawCircle(
                            color = nodeSurface,
                            radius = 5.5.dp.toPx(),
                            center = pt,
                        )
                        drawCircle(
                            color = accentColor,
                            radius = 3.8.dp.toPx(),
                            center = pt,
                        )
                    } else {
                        drawCircle(
                            color = nodeSurface,
                            radius = 4.2.dp.toPx(),
                            center = pt,
                        )
                        drawCircle(
                            color = accentColor.copy(alpha = nodeAlpha),
                            radius = 2.6.dp.toPx(),
                            center = pt,
                        )
                    }
                }
            }

            // 透明列点击热区：点选任意月份节点即可高亮/切换
            Row(modifier = Modifier.fillMaxSize()) {
                points.forEach { pt ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(
                                if (pt.isSelectable && onSelectPoint != null) {
                                    Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { onSelectPoint(pt) },
                                    )
                                } else {
                                    Modifier
                                },
                            ),
                    )
                }
            }
        }

        // 底部月份标签 + 当前月指示点
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEach { pt ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .alpha(if (pt.isSelectable || pt.isActive) 1f else 0.42f)
                        .then(
                            if (pt.isSelectable && onSelectPoint != null) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelectPoint(pt) },
                                )
                            } else {
                                Modifier
                            },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = pt.label,
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = if (pt.isActive || pt.isCurrentPeriod) FontWeight.Bold else FontWeight.Medium,
                            color = if (pt.isActive || pt.isCurrentPeriod) accentColor else cs.onSurfaceVariant,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (pt.isCurrentPeriod) accentColor else Color.Transparent),
                    )
                }
            }
        }
    }
}

// M3 Expressive 分段圆角环形图 + 内嵌 Cookie8Sided 柔和花盘中心舞台（保留供其他场景复用）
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
