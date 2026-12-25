package com.centlore.app.feature.security

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centlore.app.core.designsystem.component.centloreCookie8Shape
import com.centlore.app.core.designsystem.theme.centlorePressScale

enum class PadlockVisualState {
    NORMAL,
    CONFIRMED,
    ERROR,
}

/**
 * M3 Expressive 物理机械挂锁动效主角徽章：
 * - 外层为单一主角 Cookie8Sided 花盘（遵循 M3E 单屏单一异形主角规范）
 * - [unlockProgress] ∈ [0f, 1f]：
 *   - 0.00f：锁钩完全插紧于锁身内（上锁态）
 *   - 0.00f → 0.56f：锁钩沿垂直轨道慢慢向上拔出
 *   - 0.56f → 1.00f：拔出后的锁钩平滑向右滑动，直至 1.00f 完全打开停在锁身右侧
 * - 错误时设置 [isSnapReset] = true 并把 [unlockProgress] 归零，锁钩以高刚度弹簧立即回弹插回原位
 * - 上锁流程（新设密码 / 修改密码新密码阶段）反向驱动 1.00f → 0.56f → 0.00f，呈现完整合锁插紧动效
 */
@Composable
fun ExpressiveAnimatedPadlockBadge(
    unlockProgress: Float,
    visualState: PadlockVisualState = PadlockVisualState.NORMAL,
    isSnapReset: Boolean = false,
    shakeOffsetX: Float = 0f,
    size: Dp = 104.dp,
    onClick: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val clampedTarget = unlockProgress.coerceIn(0f, 1f)

    val animProgress by animateFloatAsState(
        targetValue = clampedTarget,
        animationSpec = if (isSnapReset) {
            spring(dampingRatio = 0.62f, stiffness = 620f)
        } else {
            spring(dampingRatio = 0.74f, stiffness = 240f)
        },
        label = "padlock_unlock_progress",
    )

    val badgeScale by animateFloatAsState(
        targetValue = when (visualState) {
            PadlockVisualState.CONFIRMED -> 1.07f
            PadlockVisualState.ERROR -> 0.96f
            PadlockVisualState.NORMAL -> 1f
        },
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "padlock_badge_scale",
    )

    val badgeRotation by animateFloatAsState(
        targetValue = animProgress * 22.5f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
        label = "padlock_badge_rotation",
    )

    val containerColor by animateColorAsState(
        targetValue = when (visualState) {
            PadlockVisualState.CONFIRMED -> cs.primary
            PadlockVisualState.ERROR -> cs.errorContainer
            PadlockVisualState.NORMAL -> cs.primaryContainer
        },
        animationSpec = tween(220),
        label = "padlock_container_color",
    )

    val lockTint by animateColorAsState(
        targetValue = when (visualState) {
            PadlockVisualState.CONFIRMED -> cs.onPrimary
            PadlockVisualState.ERROR -> cs.error
            PadlockVisualState.NORMAL -> cs.primary
        },
        animationSpec = tween(220),
        label = "padlock_tint_color",
    )

    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                translationX = shakeOffsetX
                scaleX = badgeScale
                scaleY = badgeScale
            }
            .then(
                if (onClick != null) {
                    Modifier.centlorePressScale(interaction)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // 旋转花盘底层（只旋转外框花盘，锁身保持端正清晰）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = badgeRotation }
                .clip(centloreCookie8Shape())
                .background(containerColor)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    },
                ),
        )

        // 机械挂锁主体与二段式（先上移 → 再右滑）锁钩
        Canvas(modifier = Modifier.size(size * 0.58f)) {
            val w = this.size.width
            val h = this.size.height

            // 阶段 1（0.00 -> 0.56）：垂直慢慢上移拔出；阶段 2（0.56 -> 1.00）：水平向右滑开直至完全停在右侧
            val liftPhase = (animProgress / 0.56f).coerceIn(0f, 1f)
            val slidePhase = ((animProgress - 0.56f) / 0.44f).coerceIn(0f, 1f)

            // 锁身在锁钩右滑时轻微左移以保持整体视觉重心居中
            val bodyShiftX = -slidePhase * w * 0.13f

            val bodyW = w * 0.56f
            val bodyH = h * 0.42f
            val bodyLeft = (w - bodyW) * 0.5f + bodyShiftX
            val bodyTop = h * 0.48f
            val bodyCorner = w * 0.11f

            // U 形锁钩参数
            val shackleStroke = w * 0.088f
            val shackleRadius = bodyW * 0.30f
            val shackleCenterXBase = bodyLeft + bodyW * 0.5f

            // 上移距离与右滑距离（完全打开时左腿已清晰滑至锁身右侧外部）
            val maxLiftY = h * 0.18f
            val maxSlideX = bodyW * 0.68f
            val currentLiftY = liftPhase * maxLiftY
            val currentSlideX = slidePhase * maxSlideX

            val shackleCx = shackleCenterXBase + currentSlideX
            val archTopY = bodyTop - shackleRadius * 1.48f - currentLiftY
            val leftLegBottomY = bodyTop + bodyH * 0.08f - currentLiftY
            // 右腿比左腿略长，上移阶段仍紧贴槽口导向，进入右滑后干净脱离到右侧
            val rightLegBottomY = bodyTop + bodyH * 0.14f - currentLiftY * 0.82f - slidePhase * h * 0.04f

            val shacklePath = Path().apply {
                // 左腿自下而上 → 半圆拱顶 → 右腿向下
                moveTo(shackleCx - shackleRadius, leftLegBottomY)
                lineTo(shackleCx - shackleRadius, archTopY + shackleRadius)
                cubicTo(
                    shackleCx - shackleRadius,
                    archTopY,
                    shackleCx + shackleRadius,
                    archTopY,
                    shackleCx + shackleRadius,
                    archTopY + shackleRadius,
                )
                lineTo(shackleCx + shackleRadius, rightLegBottomY)
            }

            // 先绘制锁钩，再绘制实心锁身，让插紧状态呈现出真实机械咬合层次
            drawPath(
                path = shacklePath,
                color = lockTint,
                style = Stroke(
                    width = shackleStroke,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            // 锁身圆角实心主体
            drawRoundRect(
                color = lockTint,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(bodyCorner, bodyCorner),
            )

            // 锁芯钥匙孔（用底色反挖，增强精致金属/M3E 质感）
            val keyholeColor = containerColor
            val keyholeCx = bodyLeft + bodyW * 0.5f
            val keyholeCy = bodyTop + bodyH * 0.43f
            drawCircle(
                color = keyholeColor,
                radius = w * 0.052f,
                center = Offset(keyholeCx, keyholeCy),
            )
            drawLine(
                color = keyholeColor,
                start = Offset(keyholeCx, keyholeCy + w * 0.02f),
                end = Offset(keyholeCx, bodyTop + bodyH * 0.72f),
                strokeWidth = w * 0.056f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * 计算「解锁过程」中当前输入位数对应的锁钩进度（0f -> 0.80f；校验通过后再推进至 1.0f 完全打开到右侧）
 */
internal fun computeUnlockingProgress(filledCount: Int, totalLength: Int): Float {
    if (totalLength <= 0 || filledCount <= 0) return 0f
    val ratio = (filledCount.toFloat() / totalLength.toFloat()).coerceIn(0f, 1f)
    // 前 ~70% 位数完成上移（0 -> 0.56），临近输完开始向右滑动（0.56 -> 0.80）
    return ratio * 0.80f
}

/**
 * 计算「上锁过程」（输入新密码 + 确认新密码）中当前进度（1.0f -> 0.0f）：
 * - 第一步输入新密码：锁钩从最右侧 1.0f 慢慢向左滑回锁身正上方 0.56f
 * - 第二步确认新密码：锁钩从 0.56f 慢慢向下插入至 0.14f，确认无误后推进至 0.0f 完全插紧
 */
internal fun computeLockingProgress(
    isConfirmStage: Boolean,
    filledCount: Int,
    totalLength: Int,
): Float {
    if (totalLength <= 0) return 1f
    val ratio = (filledCount.toFloat() / totalLength.toFloat()).coerceIn(0f, 1f)
    return if (!isConfirmStage) {
        // 1.0f -> 0.56f（从右侧逐步向左滑回正上方）
        1f - ratio * 0.44f
    } else {
        // 0.56f -> 0.12f（向下插入锁孔，最终确认时落到 0.0f 完全插紧）
        0.56f - ratio * 0.44f
    }
}
