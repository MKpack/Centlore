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

    val shakeOffset = remember { Animatable(0f) }

    fun triggerErrorShake(message: String) {
        errorMsg = message
        currentInput = ""
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            shakeOffset.snapTo(0f)
            listOf(-18f, 18f, -12f, 12f, -5f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        }
    }

    val activePinLength = when (stage) {
        PinSetupStage.VERIFY_OLD -> settings.pinLength.coerceIn(4, 6)
        PinSetupStage.ENTER_NEW, PinSetupStage.CONFIRM_NEW -> desiredLength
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
        scope.launch {
            // 让末位花盘圆点与徽章旋转动效完整跑完再切换步骤或关闭页面
            delay(260)
            when (stage) {
                PinSetupStage.VERIFY_OLD -> {
                    if (mode == PinSetupMode.DISABLE) {
                        when (val res = viewModel.disablePin(completed)) {
                            PinVerificationResult.Success -> {
                                delay(80)
                                onCompleted()
                            }
                            is PinVerificationResult.InvalidPin -> {
                                isAdvancing = false
                                triggerErrorShake(context.getString(R.string.security_pin_wrong_format, res.remainingAttempts))
                            }
                            is PinVerificationResult.LockedOut -> {
                                isAdvancing = false
                                triggerErrorShake(context.getString(R.string.security_pin_locked_format, res.retryAfterSeconds))
                            }
                            PinVerificationResult.PinNotConfigured -> onCompleted()
                        }
                    } else {
                        when (val res = viewModel.verifyOldPinOnly(completed)) {
                            PinVerificationResult.Success -> {
                                verifiedOldPin = completed
                                currentInput = ""
                                errorMsg = null
                                stage = PinSetupStage.ENTER_NEW
                                isAdvancing = false
                            }
                            is PinVerificationResult.InvalidPin -> {
                                isAdvancing = false
                                triggerErrorShake(context.getString(R.string.security_pin_wrong_format, res.remainingAttempts))
                            }
                            is PinVerificationResult.LockedOut -> {
                                isAdvancing = false
                                triggerErrorShake(context.getString(R.string.security_pin_locked_format, res.retryAfterSeconds))
                            }
                            PinVerificationResult.PinNotConfigured -> onBack()
                        }
                    }
                }

                PinSetupStage.ENTER_NEW -> {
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
                        triggerErrorShake(context.getString(R.string.security_pin_mismatch_error))
                        return@launch
                    }
                    if (mode == PinSetupMode.ENABLE) {
                        val res = viewModel.enablePin(completed)
                        if (res.isSuccess) {
                            delay(80)
                            onCompleted()
                        } else {
                            isAdvancing = false
                            triggerErrorShake(res.exceptionOrNull()?.message ?: context.getString(R.string.security_pin_rule_error))
                        }
                    } else {
                        when (val res = viewModel.changePin(verifiedOldPin, completed)) {
                            PinVerificationResult.Success -> {
                                delay(80)
                                onCompleted()
                            }
                            is PinVerificationResult.InvalidPin -> {
                                stage = PinSetupStage.VERIFY_OLD
                                isAdvancing = false
                                triggerErrorShake(context.getString(R.string.security_pin_wrong_format, res.remainingAttempts))
                            }
                            is PinVerificationResult.LockedOut -> {
                                isAdvancing = false
                                triggerErrorShake(context.getString(R.string.security_pin_locked_format, res.retryAfterSeconds))
                            }
                            PinVerificationResult.PinNotConfigured -> onBack()
                        }
                    }
                }
            }
        }
    }

    val cs = MaterialTheme.colorScheme
    val heroRotation by animateFloatAsState(
        targetValue = currentInput.length * 15f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "pin_hero_rotate",
    )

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

            Spacer(Modifier.height(26.dp))

            // 单屏主角：96dp M3E 八瓣花盘盾牌徽章
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .graphicsLayer {
                        translationX = shakeOffset.value
                        rotationZ = heroRotation
                    }
                    .clip(centloreCookie8Shape())
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                LockShieldIcon(
                    tint = cs.primary,
                    size = 38.dp,
                )
            }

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
