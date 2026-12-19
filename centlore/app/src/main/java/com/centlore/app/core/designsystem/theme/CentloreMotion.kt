package com.centlore.app.core.designsystem.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

// Centlore v3.2 M3 Expressive 弹簧与过渡动画规范（对齐 README.md 第 3 节 MotionScheme.expressive()）：
object CentloreMotion {
    fun <T> spatialSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> bouncyStepSpring() = spring<T>(
        dampingRatio = 0.66f,
        stiffness = Spring.StiffnessMedium,
    )

    // 引导 3 步间切换：32dp 轻量水平位移 + 透明度交叉过渡
    fun AnimatedContentTransitionScope<Int>.onboardingStepTransform(density: Density): ContentTransform {
        val dx = with(density) { 32.dp.roundToPx() }
        val forward = targetState >= initialState
        val enter = slideInHorizontally(spatialSpring<IntOffset>()) { if (forward) dx else -dx } +
            fadeIn(tween(180))
        val exit = slideOutHorizontally(spatialSpring<IntOffset>()) { if (forward) -dx else dx } +
            fadeOut(tween(140))
        return enter togetherWith exit
    }

    // 欢迎页 → 引导步骤 1（配合 OrganicBlob -> Cookie8Sided 共享元素形变，文字与按钮 fastEffects 淡入淡出）
    fun welcomeExit(): ExitTransition = fadeOut(tween(220))
    fun welcomePopEnter(): EnterTransition =
        scaleIn(spatialSpring(), initialScale = 0.97f) + fadeIn(tween(220))
    fun fromWelcomeEnter(density: Density): EnterTransition {
        val dy = with(density) { 20.dp.roundToPx() }
        return fadeIn(tween(240)) + slideInVertically(spatialSpring()) { dy }
    }
    fun toWelcomePopExit(density: Density): ExitTransition {
        val dy = with(density) { 28.dp.roundToPx() }
        return slideOutVertically(spatialSpring()) { dy } +
            scaleOut(spatialSpring(), targetScale = 0.95f) +
            fadeOut(tween(180))
    }

    // 引导完成 → 05 首页
    fun homeReveal(): EnterTransition =
        scaleIn(spatialSpring(), initialScale = 0.95f) + fadeIn(tween(220))

    fun onboardingCompleteExit(): ExitTransition = fadeOut(tween(180))

    // 底部悬浮栏 Tab 切换（支持左滑/右滑方向感平滑切换）
    fun tabEnter(forward: Boolean = true): EnterTransition =
        slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { if (forward) (it * 14) / 100 else -(it * 14) / 100 } +
            fadeIn(tween(180))

    fun tabExit(forward: Boolean = true): ExitTransition =
        slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { if (forward) -(it * 14) / 100 else (it * 14) / 100 } +
            fadeOut(tween(160))

    // 二级页面推入 / 返回：对称实体水平视差滑动 + 轻微层次明暗，无回弹无白屏
    fun pushEnter(): EnterTransition =
        slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it }

    fun pushExit(): ExitTransition =
        slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { -(it * 24) / 100 } +
            fadeOut(tween(280, easing = FastOutSlowInEasing), targetAlpha = 0.88f)

    fun pushPopEnter(): EnterTransition =
        slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -(it * 24) / 100 } +
            fadeIn(tween(260, easing = FastOutSlowInEasing), initialAlpha = 0.88f)

    fun pushPopExit(): ExitTransition =
        slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { it }

    // 09 记一笔全屏抽屉面板（M3 Expressive 层叠景深卡片动效）：
    // - 打开：记账面板按 EmphasizedDecelerate (0.05, 0.7, 0.1, 1.0) 从底部轻盈浮起并微张 (0.96 -> 1.0)，
    //         底层主页同步微缩退后至 0.94x 形成立体层叠景深（保持高不透明度 over 深色底托，绝不白屏）
    // - 关闭：记账面板按 EmphasizedAccelerate (0.3, 0.0, 0.8, 0.15) 顺滑收落，底层主页回弹复位至 1.0x
    private val EmphasizedDecelerate = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    private val EmphasizedAccelerate = androidx.compose.animation.core.CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    fun recordSheetEnter(): EnterTransition =
        slideInVertically(tween(380, easing = EmphasizedDecelerate)) { (it * 92) / 100 } +
            scaleIn(
                animationSpec = tween(380, easing = EmphasizedDecelerate),
                initialScale = 0.965f,
            ) +
            fadeIn(tween(150))

    fun recordSheetExit(): ExitTransition =
        slideOutVertically(tween(260, easing = EmphasizedAccelerate)) { it } +
            scaleOut(
                animationSpec = tween(260, easing = EmphasizedAccelerate),
                targetScale = 0.975f,
            ) +
            fadeOut(tween(180, delayMillis = 80))

    fun recordSheetUnderlyingExit(): ExitTransition =
        scaleOut(
            animationSpec = tween(380, easing = EmphasizedDecelerate),
            targetScale = 0.94f,
        ) + fadeOut(
            animationSpec = tween(380, easing = EmphasizedDecelerate),
            targetAlpha = 0.84f,
        )

    fun recordSheetUnderlyingPopEnter(): EnterTransition =
        scaleIn(
            animationSpec = tween(320, easing = EmphasizedDecelerate),
            initialScale = 0.94f,
        ) + fadeIn(
            animationSpec = tween(320, easing = EmphasizedDecelerate),
            initialAlpha = 0.84f,
        )
}

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

fun Modifier.centlorePressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "m3e_press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

// 1. 01_欢迎页巨型有机舞台 → 02_个人资料 132dp 花盘头像共享位移容器
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.centloreSharedHeroStage(): Modifier {
    val sharedScope = LocalSharedTransitionScope.current
    val visibilityScope = LocalNavAnimatedVisibilityScope.current
    if (sharedScope == null || visibilityScope == null) return this
    return with(sharedScope) {
        this@centloreSharedHeroStage.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "welcome_to_profile_hero"),
            animatedVisibilityScope = visibilityScope,
            boundsTransform = { _, _ -> CentloreMotion.spatialSpring() },
        )
    }
}

// 2. 右下角 60dp 超椭圆 + FAB → 09_记一笔全屏面板 Container Transform 展开
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.centloreSharedRecordFab(): Modifier {
    val sharedScope = LocalSharedTransitionScope.current
    val visibilityScope = LocalNavAnimatedVisibilityScope.current
    if (sharedScope == null || visibilityScope == null) return this
    return with(sharedScope) {
        this@centloreSharedRecordFab.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "record_fab_container_transform"),
            animatedVisibilityScope = visibilityScope,
            boundsTransform = { _, _ -> CentloreMotion.spatialSpring() },
            clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(20.dp)),
        )
    }
}

// 3. 事件花盘卡片 → 08_事件详情花盘徽章平滑共享元素过渡
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.centloreSharedEventBadge(eventId: String): Modifier {
    val sharedScope = LocalSharedTransitionScope.current
    val visibilityScope = LocalNavAnimatedVisibilityScope.current
    if (sharedScope == null || visibilityScope == null) return this
    return with(sharedScope) {
        this@centloreSharedEventBadge.sharedElement(
            sharedContentState = rememberSharedContentState(key = "event_flower_$eventId"),
            animatedVisibilityScope = visibilityScope,
            boundsTransform = { _, _ -> CentloreMotion.spatialSpring() },
        )
    }
}
