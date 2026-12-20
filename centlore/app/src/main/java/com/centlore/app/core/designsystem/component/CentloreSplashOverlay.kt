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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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

// 极简统一品牌徽标（与桌面 App 图标 1:1 呼应：哑光纸白底 + 墨青手账体 + 书签切口 + 暖沙圆点）
@Composable
fun CentloreBrandEmblem(
    size: Dp = 84.dp,
    cornerRadius: Dp = 24.dp,
    accentProgress: Float = 1f,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFFF3F1EC)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = this.size.width / 108f
            val p = accentProgress.coerceIn(0f, 1f)

            // 居中极简哑光墨青手账体
            drawRoundRect(
                color = Color(0xFF243532),
                topLeft = Offset(24f * u, 24f * u),
                size = Size(60f * u, 60f * u),
                cornerRadius = CornerRadius(14f * u, 14f * u),
            )

            // 右上角极简书签切口
            val ribbonH = 22f * p
            val ribbon = Path().apply {
                moveTo(61f * u, 24f * u)
                lineTo(71f * u, 24f * u)
                lineTo(71f * u, (24f + ribbonH) * u)
                lineTo(66f * u, (24f + ribbonH - 4.2f * p) * u)
                lineTo(61f * u, (24f + ribbonH) * u)
                close()
            }
            drawPath(path = ribbon, color = Color(0xFFF3F1EC))

            // 左下角低饱和暖沙圆点
            drawCircle(
                color = Color(0xFFC6B497),
                radius = 6.5f * u * (0.4f + 0.6f * p),
                center = Offset(42.5f * u, 65.5f * u),
                alpha = p,
            )
        }
    }
}

// 冷启动平滑开屏动画页（纯净无底标语）：在本地 SQLCipher 与 DataStore 首帧就绪期间呈现丝滑入场过渡
@Composable
fun CentloreSplashOverlay(
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val cardScale = remember { Animatable(0.88f) }
    val cardAlpha = remember { Animatable(0f) }
    val accentProgress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(12f) }

    LaunchedEffect(Unit) {
        launch {
            cardAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
        }
        launch {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        launch {
            delay(70)
            accentProgress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
        launch {
            delay(110)
            launch { textAlpha.animateTo(1f, tween(300, easing = FastOutSlowInEasing)) }
            launch { textOffsetY.animateTo(0f, tween(320, easing = FastOutSlowInEasing)) }
        }
    }

    CentloreCanvas(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CentloreBrandEmblem(
                    size = 86.dp,
                    cornerRadius = 24.dp,
                    accentProgress = accentProgress.value,
                    modifier = Modifier.graphicsLayer {
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                        alpha = cardAlpha.value
                    },
                )

                Spacer(Modifier.height(18.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    modifier = Modifier.graphicsLayer {
                        alpha = textAlpha.value
                        translationY = textOffsetY.value
                    },
                    style = TextStyle(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}
