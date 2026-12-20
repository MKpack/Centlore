package com.centlore.app.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// 统一品牌徽标（与桌面 App 图标 1:1 呼应：松石青叠卡 + 暖瓷白票根 + 琥珀晨光币 + 极简手账横杠）
@Composable
fun CentloreBrandEmblem(
    size: Dp = 84.dp,
    cornerRadius: Dp = 24.dp,
    sunProgress: Float = 1f,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF194E48),
                        Color(0xFF113834),
                        Color(0xFF0A2220),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = this.size.width / 108f

            // 后层薄荷玉副卡
            drawRoundRect(
                color = Color(0xFF4DB5A2),
                topLeft = Offset(26f * u, 21f * u),
                size = Size(58f * u, 58f * u),
                cornerRadius = CornerRadius(12f * u, 12f * u),
            )

            // 前层暖瓷白物理票根主卡
            val ticketLeft = 22f * u
            val ticketTop = 26f * u
            val ticketRight = 82f * u
            val ticketBottom = 86f * u
            val r = 12f * u
            val notchY = 56f * u
            val notchR = 5f * u

            val ticketPath = Path().apply {
                moveTo(ticketLeft + r, ticketTop)
                lineTo(ticketRight - r, ticketTop)
                arcTo(Rect(ticketRight - 2 * r, ticketTop, ticketRight, ticketTop + 2 * r), -90f, 90f, false)
                lineTo(ticketRight, notchY - notchR)
                arcTo(Rect(ticketRight - notchR, notchY - notchR, ticketRight + notchR, notchY + notchR), -90f, -180f, false)
                lineTo(ticketRight, ticketBottom - r)
                arcTo(Rect(ticketRight - 2 * r, ticketBottom - 2 * r, ticketRight, ticketBottom), 0f, 90f, false)
                lineTo(ticketLeft + r, ticketBottom)
                arcTo(Rect(ticketLeft, ticketBottom - 2 * r, ticketLeft + 2 * r, ticketBottom), 90f, 90f, false)
                lineTo(ticketLeft, notchY + notchR)
                arcTo(Rect(ticketLeft - notchR, notchY - notchR, ticketLeft + notchR, notchY + notchR), 90f, -180f, false)
                lineTo(ticketLeft, ticketTop + r)
                arcTo(Rect(ticketLeft, ticketTop, ticketLeft + 2 * r, ticketTop + 2 * r), 180f, 90f, false)
                close()
            }
            drawPath(
                path = ticketPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFFDF8), Color(0xFFF3ECE0)),
                    start = Offset(ticketLeft, ticketTop),
                    end = Offset(ticketRight, ticketBottom),
                ),
            )

            // 琥珀晨光币（随 sunProgress 轻盈浮现升起）
            val p = sunProgress.coerceIn(0f, 1f)
            val sunRadius = (9.5f * u) * (0.55f + 0.45f * p)
            val sunCenterY = (43.5f + (1f - p) * 5f) * u
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFF7C257), Color(0xFFE59324)),
                    start = Offset(44f * u, sunCenterY - sunRadius),
                    end = Offset(60f * u, sunCenterY + sunRadius),
                ),
                radius = sunRadius,
                center = Offset(52f * u, sunCenterY),
                alpha = p,
            )
            drawCircle(
                color = Color(0xFFFFF8E8),
                radius = 2.2f * u * p,
                center = Offset(49f * u, sunCenterY - 2.6f * u),
                alpha = p * 0.9f,
            )

            // 虚线撕痕
            var x = 32f * u
            while (x < 71f * u) {
                drawLine(
                    color = Color(0xFFC8D6D2),
                    start = Offset(x, notchY),
                    end = Offset((x + 6f * u).coerceAtMost(72f * u), notchY),
                    strokeWidth = 2.1f * u,
                    cap = StrokeCap.Round,
                )
                x += 10.5f * u
            }

            // 两条手账记录横杠
            drawLine(
                color = Color(0xFF144943),
                start = Offset(34f * u, 67f * u),
                end = Offset((34f + 36f * p) * u, 67f * u),
                strokeWidth = 4.4f * u,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0xFF2E7D72),
                start = Offset(34f * u, 75.5f * u),
                end = Offset((34f + 22f * p) * u, 75.5f * u),
                strokeWidth = 4.0f * u,
                cap = StrokeCap.Round,
            )
        }
    }
}

// 冷启动平滑开屏动画页：在本地 SQLCipher 与 DataStore 首帧就绪期间呈现丝滑品牌过渡，消除冷启动白屏感
@Composable
fun CentloreSplashOverlay(
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val cardScale = remember { Animatable(0.84f) }
    val cardAlpha = remember { Animatable(0f) }
    val sunProgress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(14f) }

    LaunchedEffect(Unit) {
        launch {
            cardAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        }
        launch {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        launch {
            delay(80)
            sunProgress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            delay(130)
            launch { textAlpha.animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
            launch { textOffsetY.animateTo(0f, tween(340, easing = FastOutSlowInEasing)) }
        }
    }

    CentloreCanvas(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CentloreBrandEmblem(
                    size = 92.dp,
                    cornerRadius = 26.dp,
                    sunProgress = sunProgress.value,
                    modifier = Modifier.graphicsLayer {
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                        alpha = cardAlpha.value
                    },
                )

                Spacer(Modifier.height(20.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    modifier = Modifier.graphicsLayer {
                        alpha = textAlpha.value
                        translationY = textOffsetY.value
                    },
                    style = TextStyle(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.6).sp,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }

            Text(
                text = stringResource(R.string.splash_tagline),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 36.dp)
                    .graphicsLayer {
                        alpha = textAlpha.value * 0.72f
                    },
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.4.sp,
                    color = cs.onSurfaceVariant,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }
}
