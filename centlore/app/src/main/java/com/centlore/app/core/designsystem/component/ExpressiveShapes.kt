package com.centlore.app.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import androidx.compose.material3.toShape

// 1. 01_欢迎页中心巨型有机流体舞台（复刻 01_welcome.html viewBox="0 0 316 254" 曲线）
val WelcomeOrganicStageShape = GenericShape { size, _ ->
    val sx = size.width / 316f
    val sy = size.height / 254f
    moveTo(164f * sx, 14f * sy)
    cubicTo(258f * sx, 4f * sy, 310f * sx, 60f * sy, 297f * sx, 128f * sy)
    cubicTo(284f * sx, 198f * sy, 227f * sx, 246f * sy, 139f * sx, 239f * sy)
    cubicTo(50f * sx, 231f * sy, 6f * sx, 178f * sy, 19f * sx, 107f * sy)
    cubicTo(32f * sx, 40f * sy, 82f * sx, 24f * sy, 164f * sx, 14f * sy)
    close()
}

// 右上角微色相有机呼应斑块（01_welcome.html echo-blob）
val WelcomeEchoBlobShape = GenericShape { size, _ ->
    val sx = size.width / 210f
    val sy = size.height / 190f
    moveTo(108f * sx, 14f * sy)
    cubicTo(168f * sx, 6f * sy, 206f * sx, 48f * sy, 198f * sx, 100f * sy)
    cubicTo(190f * sx, 152f * sy, 146f * sx, 186f * sy, 88f * sx, 178f * sy)
    cubicTo(32f * sx, 170f * sy, 4f * sx, 128f * sy, 14f * sx, 76f * sy)
    cubicTo(24f * sx, 28f * sy, 56f * sx, 20f * sy, 108f * sx, 14f * sy)
    close()
}

// 03_初始余额总资产背后的柔和有机光晕舞台（03_balance.html viewBox="0 0 224 102"）
val TotalAssetsHaloBlobShape = GenericShape { size, _ ->
    val sx = size.width / 224f
    val sy = size.height / 102f
    moveTo(116f * sx, 4f * sy)
    cubicTo(180f * sx, 0f, 222f * sx, 22f * sy, 218f * sx, 52f * sy)
    cubicTo(214f * sx, 82f * sy, 174f * sx, 100f * sy, 108f * sx, 98f * sy)
    cubicTo(42f * sx, 96f * sy, 4f * sx, 78f * sy, 8f * sx, 48f * sy)
    cubicTo(12f * sx, 18f * sy, 56f * sx, 8f * sy, 116f * sx, 4f * sy)
    close()
}

// 统一八瓣花盘多边形（精确复刻 v3.2 HTML #cookie8 八瓣柔圆曲率，可直接调用 .toShape() 与 Morph）
val CentloreCookie8Polygon: RoundedPolygon = RoundedPolygon.star(
    numVerticesPerRadius = 8,
    radius = 1f,
    innerRadius = 0.80f,
    rounding = CornerRounding(radius = 0.32f, smoothing = 0.45f),
    innerRounding = CornerRounding(radius = 0.32f, smoothing = 0.45f),
).normalized()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun centloreCookie8Shape(): Shape = CentloreCookie8Polygon.toShape()

// 用于 01_欢迎页 → 02_个人资料平滑形变的归一化 OrganicBlobPolygon <-> CentloreCookie8Polygon Morph
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun rememberBlobToCookieMorph(): Morph {
    val organicPolygon = RoundedPolygon(
        vertices = floatArrayOf(
            0.52f, 0.05f,
            0.96f, 0.30f,
            0.90f, 0.80f,
            0.44f, 0.96f,
            0.06f, 0.72f,
            0.08f, 0.24f,
        ),
        rounding = CornerRounding(radius = 0.38f, smoothing = 0.75f),
    ).normalized()
    return Morph(start = organicPolygon, end = CentloreCookie8Polygon)
}

fun morphProgressShape(morph: Morph, progress: Float): Shape = GenericShape { size, _ ->
    val path = morph.toPath(progress = progress.coerceIn(0f, 1f)).asComposePath()
    val matrix = Matrix().apply {
        scale(size.width, size.height)
    }
    path.transform(matrix)
    addPath(path)
}

// 2. 物理票根内凹缺口裁剪形状（精确对齐撕票虚线 Y 坐标）
class TicketNotchShape(
    private val cornerRadius: Dp = 30.dp,
    private val notchRadius: Dp = 12.dp,
    private val notchCenterYPx: Float? = null,
    private val fallbackNotchFraction: Float = 0.62f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = Outline.Generic(
        Path().apply {
            val cr = with(density) { cornerRadius.toPx() }
            val nr = with(density) { notchRadius.toPx() }
            val ny = (notchCenterYPx?.takeIf { it > nr && it < size.height - nr })
                ?: (size.height * fallbackNotchFraction)

            val outer = Path().apply {
                addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(cr, cr)))
            }
            val leftNotch = Path().apply {
                addOval(Rect(center = Offset(0f, ny), radius = nr))
            }
            val rightNotch = Path().apply {
                addOval(Rect(center = Offset(size.width, ny), radius = nr))
            }
            op(outer, leftNotch, PathOperation.Difference)
            op(this, rightNotch, PathOperation.Difference)
        },
    )
}

// 动态打孔物理票根卡片（自动测量中间虚线分割位置并在左右两侧切出完美对称半圆缺口）
@Composable
fun TicketNotchCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 30.dp,
    notchRadius: Dp = 12.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    containerBrush: Brush? = null,
    perforationColor: Color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.18f),
    horizontalPadding: Dp = 20.dp,
    topPadding: Dp = 18.dp,
    bottomPadding: Dp = 16.dp,
    upperContent: @Composable ColumnScope.() -> Unit,
    lowerContent: @Composable ColumnScope.() -> Unit,
) {
    var notchYPx by remember { mutableFloatStateOf(0f) }
    val shape = remember(cornerRadius, notchRadius, notchYPx) {
        TicketNotchShape(
            cornerRadius = cornerRadius,
            notchRadius = notchRadius,
            notchCenterYPx = notchYPx.takeIf { it > 0f },
        )
    }

    val bgModifier = if (containerBrush != null) {
        Modifier.background(containerBrush)
    } else {
        Modifier.background(containerColor)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(bgModifier)
            .padding(horizontal = horizontalPadding),
    ) {
        androidx.compose.foundation.layout.Spacer(Modifier.height(topPadding))

        upperContent()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 12.dp)
                .onGloballyPositioned { coords ->
                    notchYPx = coords.positionInParent().y + coords.size.height / 2f
                },
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp),
            ) {
                drawLine(
                    color = perforationColor,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        intervals = floatArrayOf(5.dp.toPx(), 4.dp.toPx()),
                        phase = 0f,
                    ),
                )
            }
        }

        lowerContent()

        androidx.compose.foundation.layout.Spacer(Modifier.height(bottomPadding))
    }
}

// 3. M3 Expressive 连续分组列表圆角规范（外圆角 22dp / 内圆角 6dp + 3dp 间距）
fun contiguousGroupItemShape(
    index: Int,
    count: Int,
    outerRadius: Dp = 22.dp,
    innerRadius: Dp = 6.dp,
): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(outerRadius)
    index == 0 -> RoundedCornerShape(
        topStart = outerRadius,
        topEnd = outerRadius,
        bottomStart = innerRadius,
        bottomEnd = innerRadius,
    )
    index == count - 1 -> RoundedCornerShape(
        topStart = innerRadius,
        topEnd = innerRadius,
        bottomStart = outerRadius,
        bottomEnd = outerRadius,
    )
    else -> RoundedCornerShape(innerRadius)
}
