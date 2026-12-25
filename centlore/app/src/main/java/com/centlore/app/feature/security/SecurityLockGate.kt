package com.centlore.app.feature.security

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.LockShieldIcon
import com.centlore.app.core.designsystem.component.centloreCookie8Shape
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.data.biometric.CentloreBiometricAuthenticator
import com.centlore.domain.model.BiometricCapabilities
import com.centlore.domain.model.PinVerificationResult
import com.centlore.domain.model.ProtectedDestination
import com.centlore.domain.model.SecurityLockSettings
import com.centlore.domain.repository.SecurityLockRepository
import com.centlore.domain.usecase.VerifyPageAccessUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SecurityGateViewModel @Inject constructor(
    private val securityLockRepository: SecurityLockRepository,
    private val verifyPageAccessUseCase: VerifyPageAccessUseCase,
    private val biometricAuthenticator: CentloreBiometricAuthenticator,
) : ViewModel() {

    val lockSettings: Flow<SecurityLockSettings> = securityLockRepository.observeLockSettings()
    val unlockedDestinations: Flow<Set<ProtectedDestination>> =
        securityLockRepository.observeSessionUnlockedDestinations()

    fun currentSettings(): SecurityLockSettings = securityLockRepository.currentLockSettings()

    fun currentUnlockedDestinations(): Set<ProtectedDestination> =
        securityLockRepository.currentUnlockedDestinations()

    fun isUnlockRequiredSync(destination: ProtectedDestination): Boolean =
        securityLockRepository.isUnlockRequiredSync(destination)

    suspend fun needsUnlock(destination: ProtectedDestination): Boolean =
        verifyPageAccessUseCase.needsUnlock(destination)

    suspend fun verifyWithPin(rawPin: String, destination: ProtectedDestination): PinVerificationResult =
        verifyPageAccessUseCase.verifyWithPin(rawPin, destination)

    suspend fun unlockWithBiometric(destination: ProtectedDestination) {
        verifyPageAccessUseCase.unlockWithBiometric(destination)
    }

    fun clearDestinationOnExitIfImmediate(destination: ProtectedDestination) {
        if (securityLockRepository.currentLockSettings().autoLockTimeoutSeconds == 0) {
            securityLockRepository.clearUnlockedDestination(destination)
        }
    }

    fun checkCapabilities(): BiometricCapabilities = biometricAuthenticator.checkCapabilities()

    fun authenticateBiometric(
        activity: FragmentActivity,
        title: String,
        negativeButtonText: String,
        preferStrongOnly: Boolean,
        onSuccess: () -> Unit,
        onCanceled: () -> Unit,
        onError: (String) -> Unit,
    ): () -> Unit {
        return biometricAuthenticator.authenticate(
            activity = activity,
            title = title,
            subtitle = "",
            negativeButtonText = negativeButtonText,
            preferStrongOnly = preferStrongOnly,
            onSuccess = onSuccess,
            onCanceled = onCanceled,
            onError = onError,
        )
    }
}

// 通用独立路由页安全锁守卫（用于 APP_LAUNCH / PROFILE_ACCOUNTS / EVENT_DETAIL）
@Composable
fun ProtectedPageGate(
    destination: ProtectedDestination,
    onCancel: (() -> Unit)? = null,
    viewModel: SecurityGateViewModel = hiltViewModel(),
    content: @Composable () -> Unit,
) {
    val initialSettings = remember { viewModel.currentSettings() }
    val initialUnlocked = remember { viewModel.currentUnlockedDestinations() }
    val settings by viewModel.lockSettings.collectAsState(initial = initialSettings)
    val unlockedSet by viewModel.unlockedDestinations.collectAsState(initial = initialUnlocked)

    var needsUnlock by remember(destination, settings, unlockedSet) {
        mutableStateOf(viewModel.isUnlockRequiredSync(destination))
    }

    LaunchedEffect(destination, settings, unlockedSet) {
        needsUnlock = viewModel.needsUnlock(destination)
    }

    DisposableEffect(destination) {
        onDispose {
            if (destination != ProtectedDestination.APP_LAUNCH) {
                viewModel.clearDestinationOnExitIfImmediate(destination)
            }
        }
    }

    if (!needsUnlock) {
        content()
        return
    }

    ProtectedLockOverlay(
        destination = destination,
        settings = settings,
        onUnlocked = { needsUnlock = false },
        onCancel = onCancel,
        viewModel = viewModel,
    )
}

// 全屏安全锁遮罩层：
// - 支持挂载于 MainTabsPagerShell 最顶层（盖住底部 Tab 栏与头像，彻底杜绝键盘与底部栏重合）
// - 仅对当前前台活跃页面触发系统生物识别，切页时每次均可靠弹出指纹/面容
// - 点击弹窗外部 / 取消绝不放行，停留在全屏锁屏页等待验证或点返回离开
@Composable
fun ProtectedLockOverlay(
    destination: ProtectedDestination,
    settings: SecurityLockSettings,
    onUnlocked: () -> Unit,
    onCancel: (() -> Unit)?,
    modifier: Modifier = Modifier,
    viewModel: SecurityGateViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    val capabilities = remember { viewModel.checkCapabilities() }
    val biometricEnabledForUser = (settings.isFingerprintEnabled && capabilities.fingerprintAvailable) ||
        (settings.isFaceEnabled && capabilities.faceAvailable)
    val preferStrongOnly = settings.isFingerprintEnabled && !settings.isFaceEnabled

    val bioLabel = when {
        settings.isFingerprintEnabled && capabilities.fingerprintAvailable &&
            settings.isFaceEnabled && capabilities.faceAvailable -> stringResource(R.string.security_key_bio_both)
        settings.isFaceEnabled && capabilities.faceAvailable -> stringResource(R.string.security_key_face)
        else -> stringResource(R.string.security_key_fingerprint)
    }

    var pinInput by remember(destination) { mutableStateOf("") }
    var isPinCompleting by remember(destination) { mutableStateOf(false) }
    var errorMessage by remember(destination) { mutableStateOf<String?>(null) }
    var biometricPromptActive by remember(destination) { mutableStateOf(false) }
    var cancelActivePrompt by remember(destination) { mutableStateOf<(() -> Unit)?>(null) }
    var biometricAttemptSeq by remember(destination) { mutableIntStateOf(0) }
    val shakeOffset = remember { Animatable(0f) }

    DisposableEffect(lifecycleOwner, destination) {
        val observer = LifecycleEventObserver { _, _ ->
            val nowResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            isResumed = nowResumed
            if (!nowResumed) {
                cancelActivePrompt?.invoke()
                cancelActivePrompt = null
                biometricPromptActive = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            cancelActivePrompt?.invoke()
            cancelActivePrompt = null
            biometricPromptActive = false
        }
    }

    val bioTitle = stringResource(R.string.security_unlock_title_format, destination.displayName)
    val negativeBtnText = if (settings.isPinEnabled) {
        stringResource(R.string.security_bio_fallback_pin)
    } else {
        stringResource(R.string.common_cancel)
    }

    fun triggerPinShake(msg: String) {
        errorMessage = msg
        pinInput = ""
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            shakeOffset.snapTo(0f)
            listOf(-18f, 18f, -12f, 12f, -5f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        }
    }

    fun launchBiometricPrompt() {
        val host = activity ?: return
        if (!biometricEnabledForUser || biometricPromptActive) return
        biometricPromptActive = true
        errorMessage = null
        cancelActivePrompt = viewModel.authenticateBiometric(
            activity = host,
            title = bioTitle,
            negativeButtonText = negativeBtnText,
            preferStrongOnly = preferStrongOnly,
            onSuccess = {
                biometricPromptActive = false
                cancelActivePrompt = null
                scope.launch {
                    viewModel.unlockWithBiometric(destination)
                    onUnlocked()
                }
            },
            onCanceled = {
                // 关键修复：点击外部或取消绝不放行，停留在当前锁屏界面等待用户重新验证或改输密码
                biometricPromptActive = false
                cancelActivePrompt = null
            },
            onError = { msg ->
                biometricPromptActive = false
                cancelActivePrompt = null
                errorMessage = msg
            },
        )
    }

    // 仅当前台页面真正处于 RESUMED 状态时才拉起生物识别，避免后台栈页面提前偷弹
    LaunchedEffect(destination, biometricEnabledForUser, isResumed, biometricAttemptSeq) {
        if (biometricEnabledForUser && isResumed) {
            launchBiometricPrompt()
        }
    }

    val cs = MaterialTheme.colorScheme
    val heroRotation by animateFloatAsState(
        targetValue = pinInput.length * 15f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "lock_hero_rotate",
    )

    // 最外层全屏拦截触摸，确保绝不穿透到底部 Tab 栏或页面内容
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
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
                    horizontalArrangement = Arrangement.Start,
                ) {
                    if (onCancel != null) {
                        CircleIconButton(onClick = onCancel, contentDescription = stringResource(R.string.common_back)) {
                            ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                        }
                    } else {
                        Spacer(Modifier.size(40.dp))
                    }
                }

                Spacer(Modifier.height(if (settings.isPinEnabled) 24.dp else 72.dp))

                // M3E 主角花盘锁徽章
                val heroInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(if (settings.isPinEnabled) 88.dp else 132.dp)
                        .graphicsLayer {
                            translationX = shakeOffset.value
                            rotationZ = heroRotation
                        }
                        .centlorePressScale(heroInteraction)
                        .clip(centloreCookie8Shape())
                        .background(cs.primaryContainer)
                        .then(
                            if (biometricEnabledForUser) {
                                Modifier.clickable(
                                    interactionSource = heroInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { launchBiometricPrompt() },
                                )
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    LockShieldIcon(
                        tint = cs.primary,
                        size = if (settings.isPinEnabled) 36.dp else 54.dp,
                    )
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    text = if (settings.isPinEnabled) {
                        stringResource(R.string.security_enter_pin)
                    } else {
                        stringResource(R.string.security_unlock_title_format, destination.displayName)
                    },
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
                    text = if (settings.isPinEnabled) {
                        stringResource(R.string.security_verify_access_format, destination.displayName)
                    } else {
                        stringResource(R.string.security_bio_only_hint_format, bioLabel)
                    },
                    style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant),
                )

                if (settings.isPinEnabled) {
                    Spacer(Modifier.height(24.dp))
                    PinDotIndicatorRow(
                        totalLength = settings.pinLength.coerceIn(4, 6),
                        filledCount = pinInput.length,
                        shakeOffsetX = shakeOffset.value,
                    )
                }

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier.height(22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage!!,
                            style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = cs.error),
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                if (settings.isPinEnabled) {
                    ExpressivePinKeypad(
                        leftActionLabel = if (biometricEnabledForUser) bioLabel else null,
                        onLeftActionClick = { launchBiometricPrompt() },
                        onDigitClick = { digit ->
                            if (isPinCompleting) return@ExpressivePinKeypad
                            errorMessage = null
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val targetLen = settings.pinLength.coerceIn(4, 6)
                            if (pinInput.length < targetLen) {
                                val next = pinInput + digit
                                pinInput = next
                                if (next.length == targetLen) {
                                    isPinCompleting = true
                                    scope.launch {
                                        // 让最后一位花盘圆点弹跳与徽章旋转动效完整收尾，再平滑进入目标页面
                                        delay(260)
                                        when (val res = viewModel.verifyWithPin(next, destination)) {
                                            PinVerificationResult.Success -> {
                                                delay(80)
                                                onUnlocked()
                                            }
                                            is PinVerificationResult.InvalidPin -> {
                                                isPinCompleting = false
                                                triggerPinShake(context.getString(R.string.security_pin_wrong_format, res.remainingAttempts))
                                            }
                                            is PinVerificationResult.LockedOut -> {
                                                isPinCompleting = false
                                                triggerPinShake(context.getString(R.string.security_pin_locked_format, res.retryAfterSeconds))
                                            }
                                            PinVerificationResult.PinNotConfigured -> {
                                                onUnlocked()
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        onBackspaceClick = {
                            if (isPinCompleting) return@ExpressivePinKeypad
                            errorMessage = null
                            if (pinInput.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                pinInput = pinInput.dropLast(1)
                            }
                        },
                    )
                } else {
                    // 纯生物识别模式（跳过数字密码直接开启指纹/面容）：大胶囊重试按钮，点击外部绝不会跳过
                    ExpressivePrimaryPillButton(
                        text = stringResource(R.string.security_bio_verify_cta_format, bioLabel),
                        heightDp = 54,
                        onClick = { launchBiometricPrompt() },
                    )
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
