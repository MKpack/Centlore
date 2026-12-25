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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class PadlockVisualState {
    NORMAL,
    CONFIRMED,
    ERROR,
}

/**
 * M3 Expressive 物理机械挂锁动效主角徽章：
 * - 右侧锁梁脚始终锚定插在锁身右孔内作为旋转轴心（绝不两头拔出）
 * - [unlockProgress] ∈ [0f, 1f]：
 *   - 0.00f：左侧短脚与右侧轴脚均插紧于锁身内（上锁态）
 *   - 0.00f → 0.50f：锁梁沿右侧轴心垂直向上拔起，直至左侧短脚脱离锁身顶部（右脚仍稳插在锁身内）
 *   - 0.50f → 1.00f：以右侧固定轴脚为垂直转轴，将锁梁 0° → 180° 向右旋转打开，直至 1.00f 完全翻开至右侧
 * - 错误时 [isSnapReset] = true 并归零，锁梁立即逆向回旋落回原位插紧
 * - 上锁流程（新设密码 / 修改密码新密码阶段）反向驱动 1.00f → 0.50f → 0.00f：从右侧旋回左侧正上方，再向下插紧上锁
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
        animationSpec = when {
            isSnapReset -> {
                // 错误时极速弹性落锁归位，干脆利落
                spring(dampingRatio = 0.78f, stiffness = 1450f)
            }
            visualState == PadlockVisualState.CONFIRMED -> {
                // 成功态以流畅明快的弹簧完全旋开/插紧，留足清晰视觉停顿
                spring(dampingRatio = 0.76f, stiffness = 420f)
            }
            else -> {
                spring(dampingRatio = 0.78f, stiffness = 360f)
            }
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
        // 旋转花盘底层（只旋转外框花盘，锁身保持端正）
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

        // 机械挂锁：固定右侧轴脚 + 左侧活动梁先拔出再绕右轴 0° -> 180° 旋转打开至右侧
        Canvas(modifier = Modifier.size(size * 0.62f)) {
            val w = this.size.width
            val h = this.size.height

            // 阶段 1（0.00 -> 0.50）：垂直向上拔起，左侧短脚完全离开锁身，右侧长轴脚始终锚定于锁身右孔内
            val liftPhase = (animProgress / 0.50f).coerceIn(0f, 1f)
            // 阶段 2（0.50 -> 1.00）：以右侧固定轴脚为转轴，将左侧梁体旋转 0° -> 180° 翻开至右侧
            val swingPhase = ((animProgress - 0.50f) / 0.50f).coerceIn(0f, 1f)

            val bodyW = w * 0.50f
            val bodyH = h * 0.39f
            // 翻开至右侧时锁身微微左移，保持整把打开后的挂锁仍在花盘视觉居中
            val bodyShiftX = -swingPhase * w * 0.14f
            val bodyLeft = (w - bodyW) * 0.5f + bodyShiftX
            val bodyTop = h * 0.51f
            val bodyCorner = w * 0.10f

            val shackleStroke = w * 0.082f
            val shackleRadius = bodyW * 0.29f
            val bodyCx = bodyLeft + bodyW * 0.5f

            // 右侧固定转轴 X（始终插在锁身右侧孔位）
            val pivotX = bodyCx + shackleRadius

            // 上移距离：足以让左短脚清晰脱离锁身顶部，而右长脚仍深插在锁身内
            val maxLiftY = h * 0.155f
            val currentLiftY = liftPhase * maxLiftY

            // 绕右轴 3D 透视旋转角 θ ∈ [0, π]
            val theta = swingPhase * PI.toFloat()
            val cosT = cos(theta)
            val sinT = sin(theta)

            // 自由端（原左脚）相对右轴的水平投影跨度：-2R (闭合左侧) → 0 (90°正对前方) → +2R (180°完全翻开至右侧)
            val rx = -shackleRadius * cosT
            val midX = pivotX + rx
            val freeX = pivotX + 2f * rx

            // 锁梁拱肩与拱顶高度（绕垂直轴旋转时高度保持恒定）
            val shoulderY = bodyTop - h * 0.04f - currentLiftY
            val archPeakY = shoulderY - shackleRadius

            // 右轴脚底部：始终深插于锁身内部（绝不脱离）
            val rightPivotBottomY = bodyTop + bodyH * 0.24f
            // 左侧自由短脚底部：闭合时插在锁身内，上移阶段拔出至锁身顶部上方，旋转至 90° 时微带 3D 透视弧度
            val freeLegBottomY = (bodyTop + bodyH * 0.14f) - currentLiftY * 1.18f + sinT * h * 0.018f

            // 标准双四分之一圆弧三次贝塞尔拟合系数 κ
            val kappa = 0.5522848f

            val shacklePath = Path().apply {
                // 从深插锁身内的右侧固定轴脚起笔 → 垂直向上 → 绕右轴旋转的半圆拱 → 自由端短脚
                moveTo(pivotX, rightPivotBottomY)
                lineTo(pivotX, shoulderY)
                cubicTo(
                    pivotX,
                    shoulderY - shackleRadius * kappa,
                    midX - rx * kappa,
                    archPeakY,
                    midX,
                    archPeakY,
                )
                cubicTo(
                    midX + rx * kappa,
                    archPeakY,
                    freeX,
                    shoulderY - shackleRadius * kappa,
                    freeX,
                    shoulderY,
                )
                lineTo(freeX, freeLegBottomY)
            }

            // 先绘锁梁再绘实心锁身，自然遮挡插入锁孔的轴脚与闭合时的左脚，呈现真实插接纵深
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

            // 锁芯钥匙孔（用底色反挖）
            val keyholeColor = containerColor
            val keyholeCx = bodyCx
            val keyholeCy = bodyTop + bodyH * 0.43f
            drawCircle(
                color = keyholeColor,
                radius = w * 0.048f,
                center = Offset(keyholeCx, keyholeCy),
            )
            drawLine(
                color = keyholeColor,
                start = Offset(keyholeCx, keyholeCy + w * 0.02f),
                end = Offset(keyholeCx, bodyTop + bodyH * 0.72f),
                strokeWidth = w * 0.052f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * 计算「解锁过程」中当前输入位数对应的挂锁进度（0f -> 0.78f；校验通过后再推进至 1.0f 完全旋开至右侧）
 * - 0.00f -> 0.50f：左侧短脚从插紧慢慢向上拔出（右侧轴脚始终插在锁身内）
 * - 0.50f -> 0.78f：临近输完开始以右脚为轴向右旋转，正确后旋至 1.00f（180° 完全打开到右侧）
 */
internal fun computeUnlockingProgress(filledCount: Int, totalLength: Int): Float {
    if (totalLength <= 0 || filledCount <= 0) return 0f
    val ratio = (filledCount.toFloat() / totalLength.toFloat()).coerceIn(0f, 1f)
    return ratio * 0.78f
}

/**
 * 计算「上锁过程」（输入新密码 + 确认新密码）中当前进度（1.0f -> 0.0f）：
 * - 第一步输入新密码：以右脚为轴，从右侧打开态 1.0f 慢慢向左旋回左侧正上方 0.50f
 * - 第二步确认新密码：从 0.50f 慢慢向下插入锁孔至 0.10f，确认一致后落至 0.0f 完全插紧
 */
internal fun computeLockingProgress(
    isConfirmStage: Boolean,
    filledCount: Int,
    totalLength: Int,
): Float {
    if (totalLength <= 0) return 1f
    val ratio = (filledCount.toFloat() / totalLength.toFloat()).coerceIn(0f, 1f)
    return if (!isConfirmStage) {
        // 1.0f -> 0.50f（绕右轴从右侧 180° 旋回 0° 对准左孔）
        1f - ratio * 0.50f
    } else {
        // 0.50f -> 0.10f（向下插入锁孔，最终确认时落到 0.0f 完全插紧）
        0.50f - ratio * 0.40f
    }
}
