package com.centlore.app.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centlore.app.core.model.GlyphKind

@Composable
fun ChevronLeftIcon(
    tint: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 20.dp,
    strokeWidthDp: Dp = 2.2.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = strokeWidthDp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(15f * u, 18f * u)
            lineTo(9f * u, 12f * u)
            lineTo(15f * u, 6f * u)
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
fun ChevronDownSmallIcon(
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    size: Dp = 18.dp,
    strokeWidthDp: Dp = 2.3.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = strokeWidthDp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(6f * u, 9f * u)
            lineTo(12f * u, 15f * u)
            lineTo(18f * u, 9f * u)
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
fun CloseCrossIcon(
    tint: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 18.dp,
    strokeWidthDp: Dp = 2.4.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val sw = strokeWidthDp.toPx()
        drawLine(tint, Offset(18f * u, 6f * u), Offset(6f * u, 18f * u), sw, StrokeCap.Round)
        drawLine(tint, Offset(6f * u, 6f * u), Offset(18f * u, 18f * u), sw, StrokeCap.Round)
    }
}

@Composable
fun CalendarMiniIcon(
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 13.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val sw = 2.2.dp.toPx()
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(3f * u, 5f * u),
            size = Size(18f * u, 16f * u),
            cornerRadius = CornerRadius(3f * u, 3f * u),
            style = stroke,
        )
        drawLine(tint, Offset(8f * u, 3f * u), Offset(8f * u, 7f * u), sw, StrokeCap.Round)
        drawLine(tint, Offset(16f * u, 3f * u), Offset(16f * u, 7f * u), sw, StrokeCap.Round)
        drawLine(tint, Offset(3f * u, 10f * u), Offset(21f * u, 10f * u), sw, StrokeCap.Round)
    }
}

@Composable
fun PlusGlyphIcon(
    tint: Color,
    size: Dp = 20.dp,
    strokeWidthDp: Dp = 2.6.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val sw = strokeWidthDp.toPx()
        drawLine(tint, Offset(12f * u, 5f * u), Offset(12f * u, 19f * u), sw, StrokeCap.Round)
        drawLine(tint, Offset(5f * u, 12f * u), Offset(19f * u, 12f * u), sw, StrokeCap.Round)
    }
}

@Composable
fun ArrowRightIcon(
    tint: Color,
    size: Dp = 16.dp,
    strokeWidthDp: Dp = 2.4.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = strokeWidthDp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(5f * u, 12f * u); lineTo(19f * u, 12f * u)
            moveTo(13f * u, 6f * u); lineTo(19f * u, 12f * u); lineTo(13f * u, 18f * u)
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
fun SettingsGearIcon(
    tint: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 18.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val sw = 2.0.dp.toPx()
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(tint, radius = 3.2f * u, center = Offset(12f * u, 12f * u), style = stroke)
        drawCircle(tint, radius = 7.4f * u, center = Offset(12f * u, 12f * u), style = Stroke(width = sw * 0.85f))
        val angles = listOf(0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f)
        angles.forEach { deg ->
            val rad = Math.toRadians(deg.toDouble())
            val sx = 12f * u + kotlin.math.cos(rad).toFloat() * 7.4f * u
            val sy = 12f * u + kotlin.math.sin(rad).toFloat() * 7.4f * u
            val ex = 12f * u + kotlin.math.cos(rad).toFloat() * 9.8f * u
            val ey = 12f * u + kotlin.math.sin(rad).toFloat() * 9.8f * u
            drawLine(tint, Offset(sx, sy), Offset(ex, ey), sw, StrokeCap.Round)
        }
    }
}

@Composable
fun CentloreGlyph(
    glyph: GlyphKind,
    tint: Color,
    size: Dp = 18.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val sw = 2.1.dp.toPx()
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (glyph) {
            GlyphKind.COFFEE -> {
                val cup = Path().apply {
                    moveTo(3.5f * u, 8f * u)
                    lineTo(16.5f * u, 8f * u)
                    lineTo(16.5f * u, 16f * u)
                    arcTo(Rect(9.5f * u, 12.5f * u, 16.5f * u, 19.5f * u), 0f, 90f, false)
                    lineTo(7f * u, 19.5f * u)
                    arcTo(Rect(3.5f * u, 12.5f * u, 10.5f * u, 19.5f * u), 90f, 90f, false)
                    close()
                }
                drawPath(cup, color = tint, style = stroke)
                val handle = Path().apply {
                    moveTo(16.5f * u, 9f * u)
                    lineTo(18f * u, 9f * u)
                    arcTo(Rect(15f * u, 9f * u, 21f * u, 15f * u), -90f, 180f, false)
                    lineTo(16.5f * u, 15f * u)
                }
                drawPath(handle, color = tint, style = stroke)
                drawLine(tint, Offset(7.5f * u, 3.2f * u), Offset(7.5f * u, 5.2f * u), sw, StrokeCap.Round)
                drawLine(tint, Offset(11.5f * u, 3.2f * u), Offset(11.5f * u, 5.2f * u), sw, StrokeCap.Round)
            }

            GlyphKind.TRANSIT -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(4f * u, 3f * u),
                    size = Size(16f * u, 14f * u),
                    cornerRadius = CornerRadius(3f * u, 3f * u),
                    style = stroke,
                )
                drawLine(tint, Offset(4f * u, 11f * u), Offset(20f * u, 11f * u), sw)
                drawLine(tint, Offset(8f * u, 17f * u), Offset(6f * u, 21f * u), sw, StrokeCap.Round)
                drawLine(tint, Offset(16f * u, 17f * u), Offset(18f * u, 21f * u), sw, StrokeCap.Round)
            }

            GlyphKind.SALAD_BASKET -> {
                drawLine(tint, Offset(3f * u, 11f * u), Offset(21f * u, 11f * u), sw, StrokeCap.Round)
                val bowl = Path().apply {
                    moveTo(5f * u, 11f * u)
                    lineTo(6.6f * u, 19f * u)
                    lineTo(17.4f * u, 19f * u)
                    lineTo(19f * u, 11f * u)
                }
                drawPath(bowl, color = tint, style = stroke)
                val handle = Path().apply {
                    moveTo(9f * u, 11f * u)
                    lineTo(9f * u, 7.5f * u)
                    arcTo(Rect(9f * u, 4.5f * u, 15f * u, 10.5f * u), 180f, 180f, false)
                    lineTo(15f * u, 11f * u)
                }
                drawPath(handle, color = tint, style = stroke)
            }

            GlyphKind.SHOPPING_BAG -> {
                val bag = Path().apply {
                    moveTo(6f * u, 3f * u)
                    lineTo(3.5f * u, 6.8f * u)
                    lineTo(3.5f * u, 19.5f * u)
                    lineTo(20.5f * u, 19.5f * u)
                    lineTo(20.5f * u, 6.8f * u)
                    lineTo(18f * u, 3f * u)
                    close()
                }
                drawPath(bag, color = tint, style = stroke)
                drawLine(tint, Offset(3.5f * u, 7f * u), Offset(20.5f * u, 7f * u), sw)
            }

            GlyphKind.DOLLAR_INCOME -> {
                drawLine(tint, Offset(12f * u, 2.5f * u), Offset(12f * u, 21.5f * u), sw, StrokeCap.Round)
                val sCurve = Path().apply {
                    moveTo(16.5f * u, 6f * u)
                    lineTo(9.8f * u, 6f * u)
                    arcTo(Rect(6.5f * u, 6f * u, 13f * u, 12f * u), -90f, -180f, false)
                    lineTo(14.2f * u, 12f * u)
                    arcTo(Rect(11f * u, 12f * u, 17.5f * u, 18f * u), -90f, 180f, false)
                    lineTo(7f * u, 18f * u)
                }
                drawPath(sCurve, color = tint, style = stroke)
            }

            GlyphKind.FITNESS_DUMBBELL -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(7.2f * u, 6.8f * u),
                    size = Size(9.6f * u, 10.4f * u),
                    cornerRadius = CornerRadius(1.5f * u, 1.5f * u),
                    style = stroke,
                )
                drawLine(tint, Offset(4f * u, 9.5f * u), Offset(4f * u, 14.5f * u), sw, StrokeCap.Round)
                drawLine(tint, Offset(20f * u, 9.5f * u), Offset(20f * u, 14.5f * u), sw, StrokeCap.Round)
            }

            GlyphKind.PLANE -> {
                val plane = Path().apply {
                    moveTo(21f * u, 16f * u)
                    lineTo(21f * u, 14f * u)
                    lineTo(13.5f * u, 9f * u)
                    lineTo(13.5f * u, 4f * u)
                    arcTo(Rect(10.5f * u, 2.5f * u, 13.5f * u, 5.5f * u), 0f, -180f, false)
                    lineTo(10.5f * u, 9f * u)
                    lineTo(3f * u, 14f * u)
                    lineTo(3f * u, 16f * u)
                    lineTo(10.5f * u, 13.5f * u)
                    lineTo(10.5f * u, 18.8f * u)
                    lineTo(8.5f * u, 20.3f * u)
                    lineTo(8.5f * u, 21.6f * u)
                    lineTo(12f * u, 20.6f * u)
                    lineTo(15.5f * u, 21.6f * u)
                    lineTo(15.5f * u, 20.3f * u)
                    lineTo(13.5f * u, 18.8f * u)
                    lineTo(13.5f * u, 13.5f * u)
                    close()
                }
                drawPath(plane, color = tint, style = stroke)
            }

            GlyphKind.MONITOR_PC -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(3f * u, 4f * u),
                    size = Size(18f * u, 12f * u),
                    cornerRadius = CornerRadius(2f * u, 2f * u),
                    style = stroke,
                )
                drawLine(tint, Offset(12f * u, 16f * u), Offset(12f * u, 20f * u), sw, StrokeCap.Round)
                drawLine(tint, Offset(8f * u, 20f * u), Offset(16f * u, 20f * u), sw, StrokeCap.Round)
            }

            GlyphKind.HOUSE_HOME -> {
                val house = Path().apply {
                    moveTo(3.5f * u, 10.5f * u)
                    lineTo(12f * u, 3.5f * u)
                    lineTo(20.5f * u, 10.5f * u)
                    lineTo(20.5f * u, 20f * u)
                    lineTo(3.5f * u, 20f * u)
                    close()
                }
                drawPath(house, color = tint, style = stroke)
            }

            GlyphKind.CLOCK_LEISURE -> {
                drawCircle(tint, radius = 8.8f * u, center = Offset(12f * u, 12f * u), style = stroke)
                val hands = Path().apply {
                    moveTo(12f * u, 7.2f * u)
                    lineTo(12f * u, 12f * u)
                    lineTo(15f * u, 14.5f * u)
                }
                drawPath(hands, color = tint, style = stroke)
            }

            GlyphKind.PLAY_CIRCLE -> {
                drawCircle(tint, radius = 8.8f * u, center = Offset(12f * u, 12f * u), style = stroke)
                val tri = Path().apply {
                    moveTo(10.2f * u, 9f * u)
                    lineTo(15.2f * u, 12f * u)
                    lineTo(10.2f * u, 15f * u)
                    close()
                }
                drawPath(tri, color = tint, style = stroke)
            }

            GlyphKind.HEART_MEDICAL -> {
                val heart = Path().apply {
                    moveTo(12f * u, 20.2f * u)
                    cubicTo(6f * u, 15.2f * u, 2.5f * u, 12f * u, 2.5f * u, 8.2f * u)
                    cubicTo(2.5f * u, 5f * u, 5f * u, 3.2f * u, 7.6f * u, 3.2f * u)
                    cubicTo(9.6f * u, 3.2f * u, 11.1f * u, 4.3f * u, 12f * u, 5.8f * u)
                    cubicTo(12.9f * u, 4.3f * u, 14.4f * u, 3.2f * u, 16.4f * u, 3.2f * u)
                    cubicTo(19f * u, 3.2f * u, 21.5f * u, 5f * u, 21.5f * u, 8.2f * u)
                    cubicTo(21.5f * u, 12f * u, 18f * u, 15.2f * u, 12f * u, 20.2f * u)
                    close()
                }
                drawPath(heart, color = tint, style = stroke)
            }

            GlyphKind.GIFT_SOCIAL -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(2.5f * u, 7f * u),
                    size = Size(19f * u, 4.8f * u),
                    cornerRadius = CornerRadius(1.2f * u, 1.2f * u),
                    style = stroke,
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(4.2f * u, 11.8f * u),
                    size = Size(15.6f * u, 8.8f * u),
                    cornerRadius = CornerRadius(1.2f * u, 1.2f * u),
                    style = stroke,
                )
                drawLine(tint, Offset(12f * u, 7f * u), Offset(12f * u, 20.6f * u), sw)
            }

            GlyphKind.MORE_DOTS -> {
                val r = 1.6f * u
                drawCircle(tint, r, Offset(6f * u, 12f * u))
                drawCircle(tint, r, Offset(12f * u, 12f * u))
                drawCircle(tint, r, Offset(18f * u, 12f * u))
            }

            GlyphKind.WECHAT_BUBBLE -> {
                val bubble = Path().apply {
                    addOval(Rect(3.5f * u, 4f * u, 20.5f * u, 19f * u))
                }
                drawPath(bubble, color = tint, style = stroke)
                val tail = Path().apply {
                    moveTo(6.2f * u, 17f * u)
                    lineTo(4f * u, 20.5f * u)
                    lineTo(8.5f * u, 18.6f * u)
                }
                drawPath(tail, color = tint, style = stroke)
            }

            GlyphKind.ALIPAY_CARD -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(2.5f * u, 5f * u),
                    size = Size(19f * u, 14f * u),
                    cornerRadius = CornerRadius(3f * u, 3f * u),
                    style = stroke,
                )
                drawLine(tint, Offset(2.5f * u, 10f * u), Offset(21.5f * u, 10f * u), sw)
            }

            GlyphKind.BANK_HALL -> {
                val roof = Path().apply {
                    moveTo(4f * u, 8.5f * u)
                    lineTo(12f * u, 3.5f * u)
                    lineTo(20f * u, 8.5f * u)
                }
                drawPath(roof, color = tint, style = stroke)
                drawLine(tint, Offset(3.5f * u, 10f * u), Offset(20.5f * u, 10f * u), sw, StrokeCap.Round)
                drawLine(tint, Offset(5.5f * u, 10f * u), Offset(5.5f * u, 19.5f * u), sw)
                drawLine(tint, Offset(18.5f * u, 10f * u), Offset(18.5f * u, 19.5f * u), sw)
                drawLine(tint, Offset(3.5f * u, 20f * u), Offset(20.5f * u, 20f * u), sw, StrokeCap.Round)
            }

            GlyphKind.BANK_CMB -> {
                // 招商银行：经典葵花星环标
                drawCircle(tint, radius = 8.4f * u, center = Offset(12f * u, 12f * u), style = stroke)
                drawCircle(tint, radius = 2.6f * u, center = Offset(12f * u, 12f * u), style = stroke)
                for (i in 0 until 8) {
                    val rad = Math.toRadians(i * 45.0)
                    val sx = (12.0 + 4.2 * kotlin.math.cos(rad)).toFloat() * u
                    val sy = (12.0 + 4.2 * kotlin.math.sin(rad)).toFloat() * u
                    val ex = (12.0 + 6.4 * kotlin.math.cos(rad)).toFloat() * u
                    val ey = (12.0 + 6.4 * kotlin.math.sin(rad)).toFloat() * u
                    drawLine(tint, Offset(sx, sy), Offset(ex, ey), sw * 0.88f, StrokeCap.Round)
                }
            }

            GlyphKind.BANK_ICBC -> {
                // 中国工商银行：外圆钱币环 + 中心「工」字标
                drawCircle(tint, radius = 8.6f * u, center = Offset(12f * u, 12f * u), style = stroke)
                drawLine(tint, Offset(8f * u, 8.5f * u), Offset(16f * u, 8.5f * u), sw, StrokeCap.Round)
                drawLine(tint, Offset(12f * u, 8.5f * u), Offset(12f * u, 15.5f * u), sw, StrokeCap.Round)
                drawLine(tint, Offset(8f * u, 15.5f * u), Offset(16f * u, 15.5f * u), sw, StrokeCap.Round)
            }

            GlyphKind.BANK_CCB -> {
                // 中国建设银行：外圆古钱 + 中心方孔 + 对称缺口
                drawCircle(tint, radius = 8.4f * u, center = Offset(12f * u, 12f * u), style = stroke)
                drawRect(
                    color = tint,
                    topLeft = Offset(9.2f * u, 9.2f * u),
                    size = Size(5.6f * u, 5.6f * u),
                    style = stroke,
                )
                drawLine(tint, Offset(14.8f * u, 9.2f * u), Offset(18.2f * u, 5.8f * u), sw * 0.9f, StrokeCap.Round)
            }

            GlyphKind.BANK_ABC -> {
                // 中国农业银行：麦穗圆环 + 方孔核心
                drawCircle(tint, radius = 8.5f * u, center = Offset(12f * u, 12f * u), style = stroke)
                val leaf = Path().apply {
                    moveTo(12f * u, 6.2f * u)
                    cubicTo(15.8f * u, 8.8f * u, 15.8f * u, 15.2f * u, 12f * u, 17.8f * u)
                    cubicTo(8.2f * u, 15.2f * u, 8.2f * u, 8.8f * u, 12f * u, 6.2f * u)
                    close()
                }
                drawPath(leaf, color = tint, style = stroke)
                drawLine(tint, Offset(12f * u, 6.8f * u), Offset(12f * u, 17.2f * u), sw * 0.85f, StrokeCap.Round)
            }

            GlyphKind.BANK_BOC -> {
                // 中国银行：古钱外环 + 中心「中」字方框与贯通竖线
                drawCircle(tint, radius = 8.6f * u, center = Offset(12f * u, 12f * u), style = stroke)
                drawRect(
                    color = tint,
                    topLeft = Offset(8.5f * u, 9f * u),
                    size = Size(7f * u, 6f * u),
                    style = stroke,
                )
                drawLine(tint, Offset(12f * u, 4.2f * u), Offset(12f * u, 19.8f * u), sw, StrokeCap.Round)
            }

            GlyphKind.BANK_BOCOM -> {
                // 交通银行：对称双弧交汇标
                val topArc = Path().apply {
                    moveTo(4.5f * u, 13.5f * u)
                    cubicTo(7.5f * u, 6f * u, 16.5f * u, 6f * u, 19.5f * u, 13.5f * u)
                }
                val bottomArc = Path().apply {
                    moveTo(4.5f * u, 10.5f * u)
                    cubicTo(7.5f * u, 18f * u, 16.5f * u, 18f * u, 19.5f * u, 10.5f * u)
                }
                drawPath(topArc, color = tint, style = stroke)
                drawPath(bottomArc, color = tint, style = stroke)
                drawCircle(tint, radius = 1.8f * u, center = Offset(12f * u, 12f * u))
            }

            GlyphKind.BANK_PSBC -> {
                // 邮储银行：鸿雁双翼折线标
                val wing = Path().apply {
                    moveTo(4f * u, 11f * u)
                    lineTo(12f * u, 5.5f * u)
                    lineTo(20f * u, 11f * u)
                }
                val innerWing = Path().apply {
                    moveTo(6.5f * u, 16f * u)
                    lineTo(12f * u, 11.5f * u)
                    lineTo(17.5f * u, 16f * u)
                }
                drawPath(wing, color = tint, style = stroke)
                drawPath(innerWing, color = tint, style = stroke)
                drawLine(tint, Offset(5.5f * u, 18.8f * u), Offset(18.5f * u, 18.8f * u), sw * 0.9f, StrokeCap.Round)
            }

            GlyphKind.BANK_PINGAN -> {
                // 平安银行：圆角菱盾 + 中心「A」型折线
                val shield = Path().apply {
                    moveTo(12f * u, 3.8f * u)
                    lineTo(19.5f * u, 8.2f * u)
                    lineTo(19.5f * u, 15.8f * u)
                    lineTo(12f * u, 20.2f * u)
                    lineTo(4.5f * u, 15.8f * u)
                    lineTo(4.5f * u, 8.2f * u)
                    close()
                }
                drawPath(shield, color = tint, style = stroke)
                val peak = Path().apply {
                    moveTo(8.8f * u, 15.2f * u)
                    lineTo(12f * u, 8.5f * u)
                    lineTo(15.2f * u, 15.2f * u)
                }
                drawPath(peak, color = tint, style = stroke)
            }

            GlyphKind.CASH_WALLET -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(2.5f * u, 6f * u),
                    size = Size(19f * u, 12f * u),
                    cornerRadius = CornerRadius(2.2f * u, 2.2f * u),
                    style = stroke,
                )
                drawCircle(tint, radius = 2.5f * u, center = Offset(12f * u, 12f * u), style = stroke)
            }

            GlyphKind.SPARKLE_STAR -> {
                val star = Path().apply {
                    moveTo(12f * u, 3f * u)
                    lineTo(14.3f * u, 9.7f * u)
                    lineTo(21f * u, 12f * u)
                    lineTo(14.3f * u, 14.3f * u)
                    lineTo(12f * u, 21f * u)
                    lineTo(9.7f * u, 14.3f * u)
                    lineTo(3f * u, 12f * u)
                    lineTo(9.7f * u, 9.7f * u)
                    close()
                }
                drawPath(star, color = tint, style = stroke)
            }
        }
    }
}

@Composable
fun EyeVisibilityIcon(
    masked: Boolean,
    tint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    size: Dp = 16.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val sw = 2.0.dp.toPx()
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val eye = Path().apply {
            moveTo(2f * u, 12f * u)
            cubicTo(5.2f * u, 6.5f * u, 8.6f * u, 5f * u, 12f * u, 5f * u)
            cubicTo(15.4f * u, 5f * u, 18.8f * u, 6.5f * u, 22f * u, 12f * u)
            cubicTo(18.8f * u, 17.5f * u, 15.4f * u, 19f * u, 12f * u, 19f * u)
            cubicTo(8.6f * u, 19f * u, 5.2f * u, 17.5f * u, 2f * u, 12f * u)
            close()
        }
        drawPath(eye, color = tint, style = stroke)
        drawCircle(tint, radius = 2.8f * u, center = Offset(12f * u, 12f * u), style = stroke)
        if (masked) {
            drawLine(tint, Offset(4f * u, 20f * u), Offset(20f * u, 4f * u), sw, StrokeCap.Round)
        }
    }
}

@Composable
fun GalleryPhotoIcon(
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    size: Dp = 18.dp,
    strokeWidthDp: Dp = 2.0.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = strokeWidthDp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(3f * u, 4f * u),
            size = Size(18f * u, 16f * u),
            cornerRadius = CornerRadius(3f * u, 3f * u),
            style = stroke,
        )
        drawCircle(tint, radius = 1.6f * u, center = Offset(8.5f * u, 9.2f * u))
        val mountain = Path().apply {
            moveTo(4.2f * u, 17.5f * u)
            lineTo(9.2f * u, 12.8f * u)
            lineTo(13f * u, 16.2f * u)
            lineTo(16.2f * u, 13.2f * u)
            lineTo(20.2f * u, 17.5f * u)
        }
        drawPath(mountain, color = tint, style = stroke)
    }
}

@Composable
fun SearchGlassIcon(
    tint: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 18.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val sw = 2.1.dp.toPx()
        drawCircle(tint, radius = 6.8f * u, center = Offset(10.8f * u, 10.8f * u), style = Stroke(sw))
        drawLine(tint, Offset(15.8f * u, 15.8f * u), Offset(20.5f * u, 20.5f * u), sw, StrokeCap.Round)
    }
}

@Composable
fun BatchCheckBoxIcon(
    tint: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 18.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(4f * u, 4f * u),
            size = Size(16f * u, 16f * u),
            cornerRadius = CornerRadius(3.5f * u, 3.5f * u),
            style = stroke,
        )
        val check = Path().apply {
            moveTo(8.5f * u, 12.2f * u)
            lineTo(11f * u, 14.8f * u)
            lineTo(16.2f * u, 9.2f * u)
        }
        drawPath(check, color = tint, style = stroke)
    }
}

@Composable
fun LockShieldIcon(
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 20.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(5f * u, 11f * u),
            size = Size(14f * u, 10f * u),
            cornerRadius = CornerRadius(3f * u, 3f * u),
            style = stroke,
        )
        val shackle = Path().apply {
            moveTo(8f * u, 11f * u)
            lineTo(8f * u, 7.8f * u)
            arcTo(Rect(8f * u, 3.8f * u, 16f * u, 11.8f * u), 180f, 180f, false)
            lineTo(16f * u, 11f * u)
        }
        drawPath(shackle, color = tint, style = stroke)
    }
}

@Composable
fun DownloadExportIcon(
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 20.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val arrow = Path().apply {
            moveTo(12f * u, 4f * u)
            lineTo(12f * u, 15.5f * u)
            moveTo(7.5f * u, 11.5f * u)
            lineTo(12f * u, 16f * u)
            lineTo(16.5f * u, 11.5f * u)
        }
        drawPath(arrow, color = tint, style = stroke)
        val tray = Path().apply {
            moveTo(4f * u, 16.5f * u)
            lineTo(4f * u, 19f * u)
            lineTo(20f * u, 19f * u)
            lineTo(20f * u, 16.5f * u)
        }
        drawPath(tray, color = tint, style = stroke)
    }
}

@Composable
fun PaletteBrushIcon(
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 20.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(tint, radius = 8.6f * u, center = Offset(12f * u, 12f * u), style = stroke)
        drawCircle(tint, radius = 1.4f * u, center = Offset(8.5f * u, 10f * u))
        drawCircle(tint, radius = 1.4f * u, center = Offset(12f * u, 7.8f * u))
        drawCircle(tint, radius = 1.4f * u, center = Offset(15.5f * u, 10f * u))
        drawCircle(tint, radius = 1.8f * u, center = Offset(14.8f * u, 15.2f * u), style = stroke)
    }
}

@Composable
fun TrashCanIcon(
    tint: Color,
    size: Dp = 24.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(4f * u, 6.5f * u), Offset(20f * u, 6.5f * u), stroke.width, StrokeCap.Round)
        val lid = Path().apply {
            moveTo(9f * u, 6.5f * u)
            lineTo(9.8f * u, 4f * u)
            lineTo(14.2f * u, 4f * u)
            lineTo(15f * u, 6.5f * u)
        }
        drawPath(lid, color = tint, style = stroke)
        val body = Path().apply {
            moveTo(6.5f * u, 6.5f * u)
            lineTo(7.5f * u, 20f * u)
            lineTo(16.5f * u, 20f * u)
            lineTo(17.5f * u, 6.5f * u)
        }
        drawPath(body, color = tint, style = stroke)
        drawLine(tint, Offset(10f * u, 10.5f * u), Offset(10f * u, 16.5f * u), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(14f * u, 10.5f * u), Offset(14f * u, 16.5f * u), stroke.width, StrokeCap.Round)
    }
}

@Composable
fun PencilEditIcon(
    tint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    size: Dp = 16.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val pen = Path().apply {
            moveTo(15.5f * u, 4.5f * u)
            lineTo(19.5f * u, 8.5f * u)
            lineTo(8.5f * u, 19.5f * u)
            lineTo(4.5f * u, 19.5f * u)
            lineTo(4.5f * u, 15.5f * u)
            close()
        }
        drawPath(pen, color = tint, style = stroke)
    }
}

@Composable
fun CheckSmallIcon(
    tint: Color,
    size: Dp = 13.dp,
) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(5f * u, 12.5f * u)
            lineTo(10f * u, 17.5f * u)
            lineTo(19f * u, 7f * u)
        }
        drawPath(path, color = tint, style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
