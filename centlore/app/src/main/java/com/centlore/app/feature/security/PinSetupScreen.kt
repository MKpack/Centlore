package com.centlore.app.feature.security

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.LockShieldIcon
import com.centlore.app.core.designsystem.component.centloreCookie8Shape
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.domain.model.PinVerificationResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class PinSetupMode {
    ENABLE,
    CHANGE,
    DISABLE,
}

private enum class PinSetupStage {
    VERIFY_OLD,
    ENTER_NEW,
    CONFIRM_NEW,
}

// M3 Expressive 独立全屏数字密码设置/修改/关闭页：
// - 单一主角 96dp Cookie8Sided 花盘徽章（随输入弹簧旋转，错误时弹簧抖动）
// - 支持 4 位 / 6 位一键切换 + 弹簧弹跳密码点 + 大圆角雕塑感 3×4 原生键盘
@Composable
fun PinSetupRoute(
    mode: PinSetupMode,
    onBack: () -> Unit,
    onCompleted: () -> Unit,
    viewModel: SecurityLockSettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var stage by remember(mode) {
        mutableStateOf(
            when (mode) {
                PinSetupMode.ENABLE -> PinSetupStage.ENTER_NEW
                PinSetupMode.CHANGE, PinSetupMode.DISABLE -> PinSetupStage.VERIFY_OLD
            },
        )
    }
    var desiredLength by remember { mutableIntStateOf(6) }
    var verifiedOldPin by remember { mutableStateOf("") }
    var firstNewPin by remember { mutableStateOf("") }
    var currentInput by remember { mutableStateOf("") }
    var isAdvancing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var lockOverrideProgress by remember(mode) { mutableStateOf<Float?>(null) }
    var padlockVisualState by remember(mode) { mutableStateOf(PadlockVisualState.NORMAL) }
    var isSnapReset by remember(mode) { mutableStateOf(false) }

    val shakeOffset = remember { Animatable(0f) }

    val activePinLength = when (stage) {
        PinSetupStage.VERIFY_OLD -> settings.pinLength.coerceIn(4, 6)
        PinSetupStage.ENTER_NEW, PinSetupStage.CONFIRM_NEW -> desiredLength
    }

    // 密码设置/修改/关闭物理挂锁进度：
    // - VERIFY_OLD（输入原密码 / 关闭验证）：解锁动效（0f 插紧 → 上移 → 1f 完全滑至右侧打开）
    // - ENTER_NEW + CONFIRM_NEW（设置新密码）：上锁动效（1f 右侧打开 → 左滑回正上方 → 0f 插入锁紧）
    val computedLockProgress = when (stage) {
        PinSetupStage.VERIFY_OLD -> computeUnlockingProgress(currentInput.length, activePinLength)
        PinSetupStage.ENTER_NEW -> computeLockingProgress(
            isConfirmStage = false,
            filledCount = currentInput.length,
            totalLength = activePinLength,
        )
        PinSetupStage.CONFIRM_NEW -> computeLockingProgress(
            isConfirmStage = true,
            filledCount = currentInput.length,
            totalLength = activePinLength,
        )
    }
    val effectiveLockProgress = lockOverrideProgress ?: computedLockProgress

    fun triggerErrorShake(message: String, resetToOpen: Boolean = false) {
        errorMsg = message
        currentInput = ""
        isSnapReset = true
        lockOverrideProgress = if (resetToOpen) 1f else 0f
        padlockVisualState = PadlockVisualState.ERROR
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            shakeOffset.snapTo(0f)
            listOf(-14f, 14f, -8f, 8f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(28))
            }
            delay(70)
            padlockVisualState = PadlockVisualState.NORMAL
            lockOverrideProgress = null
            isSnapReset = false
        }
    }

    val stepPillText = when (mode) {
        PinSetupMode.ENABLE -> if (stage == PinSetupStage.ENTER_NEW) "1 / 2" else "2 / 2"
        PinSetupMode.CHANGE -> when (stage) {
            PinSetupStage.VERIFY_OLD -> "1 / 3"
            PinSetupStage.ENTER_NEW -> "2 / 3"
            PinSetupStage.CONFIRM_NEW -> "3 / 3"
        }
        PinSetupMode.DISABLE -> null
    }

    val stageTitle = when (stage) {
        PinSetupStage.VERIFY_OLD -> stringResource(
            if (mode == PinSetupMode.DISABLE) R.string.security_pin_stage_disable else R.string.security_pin_stage_verify_old,
        )
        PinSetupStage.ENTER_NEW -> stringResource(
            if (mode == PinSetupMode.CHANGE) R.string.security_pin_stage_enter_new_change else R.string.security_pin_stage_enter_new,
        )
        PinSetupStage.CONFIRM_NEW -> stringResource(R.string.security_pin_stage_confirm_new)
    }

    val stageSubtitle = when (stage) {
        PinSetupStage.VERIFY_OLD -> stringResource(R.string.security_pin_sub_verify_old)
        PinSetupStage.ENTER_NEW -> stringResource(R.string.security_pin_sub_length_format, desiredLength)
        PinSetupStage.CONFIRM_NEW -> stringResource(R.string.security_pin_sub_confirm_new)
    }

    fun handlePinComplete(completed: String) {
        isAdvancing = true
        isSnapReset = false
        scope.launch {
            when (stage) {
                PinSetupStage.VERIFY_OLD -> {
                    if (mode == PinSetupMode.DISABLE) {
                        when (val res = viewModel.disablePin(completed)) {
                            PinVerificationResult.Success -> {
                                // 验证成功：锁钩完全旋开至右侧并清晰定格缓冲后再返回
                                lockOverrideProgress = 1f
                                padlockVisualState = PadlockVisualState.CONFIRMED
                                delay(480)
                                onCompleted()
                            }
                            is PinVerificationResult.InvalidPin -> {
                                isAdvancing = false
                                triggerErrorShake(
                                    context.getString(R.string.security_pin_wrong_format, res.remainingAttempts),
                                    resetToOpen = false,
                                )
                            }
                            is PinVerificationResult.LockedOut -> {
                                isAdvancing = false
                                triggerErrorShake(
                                    context.getString(R.string.security_pin_locked_format, res.retryAfterSeconds),
                                    resetToOpen = false,
                                )
                            }
                            PinVerificationResult.PinNotConfigured -> onCompleted()
                        }
                    } else {
                        when (val res = viewModel.verifyOldPinOnly(completed)) {
                            PinVerificationResult.Success -> {
                                // 修改密码第 1 步：原密码正确 → 完整播放旋开到最右侧动效并定格停顿后进入设置新密码
                                lockOverrideProgress = 1f
                                padlockVisualState = PadlockVisualState.CONFIRMED
                                delay(500)
                                verifiedOldPin = completed
                                currentInput = ""
                                errorMsg = null
                                stage = PinSetupStage.ENTER_NEW
                                padlockVisualState = PadlockVisualState.NORMAL
                                lockOverrideProgress = null
                                isAdvancing = false
                            }
                            is PinVerificationResult.InvalidPin -> {
                                isAdvancing = false
                                triggerErrorShake(
                                    context.getString(R.string.security_pin_wrong_format, res.remainingAttempts),
                                    resetToOpen = false,
                                )
                            }
                            is PinVerificationResult.LockedOut -> {
                                isAdvancing = false
                                triggerErrorShake(
                                    context.getString(R.string.security_pin_locked_format, res.retryAfterSeconds),
                                    resetToOpen = false,
                                )
                            }
                            PinVerificationResult.PinNotConfigured -> onBack()
                        }
                    }
                }

                PinSetupStage.ENTER_NEW -> {
                    // 新密码第 1 次输完：锁钩已旋回左孔正上方，短暂缓冲后切至确认步
                    delay(200)
                    firstNewPin = completed
                    currentInput = ""
                    errorMsg = null
                    stage = PinSetupStage.CONFIRM_NEW
                    isAdvancing = false
                }

                PinSetupStage.CONFIRM_NEW -> {
                    if (completed != firstNewPin) {
                        firstNewPin = ""
                        stage = PinSetupStage.ENTER_NEW
                        isAdvancing = false
                        triggerErrorShake(
                            context.getString(R.string.security_pin_mismatch_error),
                            resetToOpen = true,
                        )
                        return@launch
                    }
                    if (mode == PinSetupMode.ENABLE) {
                        val res = viewModel.enablePin(completed)
                        if (res.isSuccess) {
                            // 确认成功：锁钩完全插紧上锁，完整走完动效并定格停顿后再返回
                            lockOverrideProgress = 0f
                            padlockVisualState = PadlockVisualState.CONFIRMED
                            delay(480)
                            onCompleted()
                        } else {
                            isAdvancing = false
                            triggerErrorShake(
                                res.exceptionOrNull()?.message ?: context.getString(R.string.security_pin_rule_error),
                                resetToOpen = true,
                            )
                        }
                    } else {
                        when (val res = viewModel.changePin(verifiedOldPin, completed)) {
                            PinVerificationResult.Success -> {
                                lockOverrideProgress = 0f
                                padlockVisualState = PadlockVisualState.CONFIRMED
                                delay(480)
                                onCompleted()
                            }
                            is PinVerificationResult.InvalidPin -> {
                                stage = PinSetupStage.VERIFY_OLD
                                isAdvancing = false
                                triggerErrorShake(
                                    context.getString(R.string.security_pin_wrong_format, res.remainingAttempts),
                                    resetToOpen = false,
                                )
                            }
                            is PinVerificationResult.LockedOut -> {
                                isAdvancing = false
                                triggerErrorShake(
                                    context.getString(R.string.security_pin_locked_format, res.retryAfterSeconds),
                                    resetToOpen = false,
                                )
                            }
                            PinVerificationResult.PinNotConfigured -> onBack()
                        }
                    }
                }
            }
        }
    }

    val cs = MaterialTheme.colorScheme

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 顶栏：返回圆钮 + 极简步骤胶囊
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CircleIconButton(onClick = onBack, contentDescription = stringResource(R.string.common_back)) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }
                if (stepPillText != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.primaryContainer)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stepPillText,
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimaryContainer,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                } else {
                    Spacer(Modifier.size(40.dp))
                }
            }

            Spacer(Modifier.height(24.dp))

            // 单屏主角：M3E 机械挂锁动画徽章（原密码解锁上移右滑 / 新密码从右滑回并向下插紧上锁）
            ExpressiveAnimatedPadlockBadge(
                unlockProgress = effectiveLockProgress,
                visualState = padlockVisualState,
                isSnapReset = isSnapReset,
                shakeOffsetX = shakeOffset.value,
                size = 104.dp,
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = stageTitle,
                style = TextStyle(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp,
                    color = cs.onSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = stageSubtitle,
                style = TextStyle(
                    fontSize = 13.sp,
                    color = cs.onSurfaceVariant,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            // 设置新密码第一步提供 4 位 / 6 位简洁切换胶囊
            if (stage == PinSetupStage.ENTER_NEW) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLow)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(4, 6).forEach { len ->
                        val active = desiredLength == len
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) cs.primary else Color.Transparent)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = {
                                        if (desiredLength != len) {
                                            desiredLength = len
                                            currentInput = ""
                                            errorMsg = null
                                        }
                                    },
                                )
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.security_pin_digits_format, len),
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) cs.onPrimary else cs.onSurfaceVariant,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(14.dp))
            }

            Spacer(Modifier.height(22.dp))

            // M3E 弹簧密码指示位
            PinDotIndicatorRow(
                totalLength = activePinLength,
                filledCount = currentInput.length,
                shakeOffsetX = shakeOffset.value,
            )

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier.height(22.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        style = TextStyle(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.error,
                        ),
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // M3E 雕塑感 3×4 数字键盘
            ExpressivePinKeypad(
                leftActionLabel = if (stage == PinSetupStage.CONFIRM_NEW) stringResource(R.string.security_pin_reenter) else null,
                onLeftActionClick = {
                    if (stage == PinSetupStage.CONFIRM_NEW) {
                        firstNewPin = ""
                        currentInput = ""
                        errorMsg = null
                        stage = PinSetupStage.ENTER_NEW
                    }
                },
                onDigitClick = { digit ->
                    if (isAdvancing) return@ExpressivePinKeypad
                    errorMsg = null
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (currentInput.length < activePinLength) {
                        val next = currentInput + digit
                        currentInput = next
                        if (next.length == activePinLength) {
                            handlePinComplete(next)
                        }
                    }
                },
                onBackspaceClick = {
                    if (isAdvancing) return@ExpressivePinKeypad
                    errorMsg = null
                    if (currentInput.isNotEmpty()) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentInput = currentInput.dropLast(1)
                    }
                },
            )

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
internal fun PinDotIndicatorRow(
    totalLength: Int,
    filledCount: Int,
    shakeOffsetX: Float = 0f,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.graphicsLayer { translationX = shakeOffsetX },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(totalLength) { idx ->
            val filled = idx < filledCount
            val isCurrent = idx == filledCount
            val dotScale by animateFloatAsState(
                targetValue = if (filled) 1f else 0.4f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                label = "pin_dot_$idx",
            )
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 46.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (filled) cs.primaryContainer else cs.surfaceContainerLow)
                    .border(
                        width = if (isCurrent) 1.8.dp else 1.dp,
                        color = when {
                            isCurrent -> cs.primary
                            filled -> cs.primary.copy(alpha = 0.25f)
                            else -> cs.outlineVariant.copy(alpha = 0.4f)
                        },
                        shape = RoundedCornerShape(16.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (filled) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .graphicsLayer {
                                scaleX = dotScale
                                scaleY = dotScale
                            }
                            .clip(centloreCookie8Shape())
                            .background(cs.primary),
                    )
                }
            }
        }
    }
}

@Composable
internal fun ExpressivePinKeypad(
    leftActionLabel: String? = null,
    onLeftActionClick: () -> Unit = {},
    onDigitClick: (String) -> Unit,
    onBackspaceClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val digitRows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        digitRows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { digit ->
                    PinDigitKey(
                        digit = digit,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClick(digit) },
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!leftActionLabel.isNullOrBlank()) {
                val leftInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(62.dp)
                        .centlorePressScale(leftInteraction)
                        .clip(RoundedCornerShape(22.dp))
                        .background(cs.primaryContainer.copy(alpha = 0.72f))
                        .clickable(
                            interactionSource = leftInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onLeftActionClick,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = leftActionLabel,
                        style = TextStyle(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            } else {
                Spacer(Modifier.weight(1f).height(62.dp))
            }

            PinDigitKey(
                digit = "0",
                modifier = Modifier.weight(1f),
                onClick = { onDigitClick("0") },
            )

            val backInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(62.dp)
                    .centlorePressScale(backInteraction)
                    .clip(RoundedCornerShape(22.dp))
                    .background(cs.surfaceContainer)
                    .clickable(
                        interactionSource = backInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onBackspaceClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                PinBackspaceIcon(tint = cs.onSurfaceVariant, size = 22.dp)
            }
        }
    }
}

@Composable
private fun PinDigitKey(
    digit: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(62.dp)
            .centlorePressScale(interaction)
            .clip(RoundedCornerShape(22.dp))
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
            text = digit,
            style = TextStyle(
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                fontFeatureSettings = TABULAR_NUMS,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

@Composable
private fun PinBackspaceIcon(
    tint: Color,
    size: Dp = 22.dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 2.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val body = Path().apply {
            moveTo(9.2f * u, 5.5f * u)
            lineTo(20f * u, 5.5f * u)
            lineTo(20f * u, 18.5f * u)
            lineTo(9.2f * u, 18.5f * u)
            lineTo(4f * u, 12f * u)
            close()
        }
        drawPath(body, color = tint, style = stroke)
        drawLine(tint, Offset(12.2f * u, 9.5f * u), Offset(16.8f * u, 14.5f * u), strokeWidth = 2.0f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(16.8f * u, 9.5f * u), Offset(12.2f * u, 14.5f * u), strokeWidth = 2.0f * u, cap = StrokeCap.Round)
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "PinSetup Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "PinSetup Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PinSetupScreenPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        val cs = MaterialTheme.colorScheme
        CentloreCanvas {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CircleIconButton(onClick = {}, contentDescription = "") {
                        ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.primaryContainer)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "1 / 2",
                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.onPrimaryContainer),
                        )
                    }
                    Spacer(Modifier.size(40.dp))
                }
                Spacer(Modifier.height(28.dp))
                ExpressiveAnimatedPadlockBadge(
                    unlockProgress = 0.65f,
                    visualState = PadlockVisualState.NORMAL,
                    size = 104.dp,
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.security_pin_stage_enter_new),
                    style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Black, color = cs.onSurface),
                )
                Spacer(Modifier.height(22.dp))
                PinDotIndicatorRow(totalLength = 6, filledCount = 2)
                Spacer(Modifier.weight(1f))
                ExpressivePinKeypad(onDigitClick = {}, onBackspaceClick = {})
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
