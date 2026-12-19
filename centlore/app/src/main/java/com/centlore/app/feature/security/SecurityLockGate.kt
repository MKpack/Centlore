package com.centlore.app.feature.security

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import androidx.fragment.app.FragmentActivity
import com.centlore.app.CentloreApplication
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.domain.model.BiometricAvailability
import com.centlore.domain.model.PinVerificationResult
import com.centlore.domain.model.ProtectedDestination
import com.centlore.domain.model.SecurityLockSettings
import kotlinx.coroutines.launch

// 通用页面级安全锁守卫：当某页面开启了自定义数字密码 / 生物识别保护且当前会话未解锁时拦截展示解锁面板
@Composable
fun ProtectedPageGate(
    destination: ProtectedDestination,
    onCancel: () -> Unit,
    content: @Composable () -> Unit,
) {
    val container = remember { CentloreApplication.dataContainer() }
    if (container == null) {
        content()
        return
    }

    val settings by container.securityLockRepository
        .observeLockSettings()
        .collectAsState(initial = SecurityLockSettings())
    val unlockedSet by container.securityLockRepository
        .observeSessionUnlockedDestinations()
        .collectAsState(initial = emptySet())

    var needsUnlock by remember(destination, settings, unlockedSet) {
        mutableStateOf(settings.requiresUnlockFor(destination) && destination !in unlockedSet)
    }

    LaunchedEffect(destination, settings, unlockedSet) {
        needsUnlock = container.verifyPageAccessUseCase.needsUnlock(destination)
    }

    if (!needsUnlock) {
        content()
        return
    }

    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    var pinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val biometricAvailable = remember(settings.isBiometricEnabled) {
        settings.isBiometricEnabled &&
            container.biometricAuthenticator.checkAvailability() == BiometricAvailability.AVAILABLE
    }

    val bioTitle = stringResource(R.string.security_unlock_title_format, destination.displayName)
    val bioSubtitle = stringResource(R.string.security_biometric_subtitle)
    val keyBiometric = stringResource(R.string.security_key_biometric)
    val keyDelete = stringResource(R.string.common_delete)

    fun triggerBiometric() {
        val host = activity ?: return
        container.biometricAuthenticator.authenticate(
            activity = host,
            title = bioTitle,
            subtitle = bioSubtitle,
            onSuccess = {
                scope.launch {
                    container.verifyPageAccessUseCase.unlockWithBiometric(destination)
                    needsUnlock = false
                }
            },
            onFallbackToPin = { /* 保持在当前数字密码面板 */ },
            onError = { msg -> errorMessage = msg },
        )
    }

    LaunchedEffect(biometricAvailable) {
        if (biometricAvailable) {
            triggerBiometric()
        }
    }

    val cs = MaterialTheme.colorScheme
    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
            ) {
                CircleIconButton(onClick = onCancel, contentDescription = stringResource(R.string.common_back)) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }
            }

            Spacer(Modifier.height(36.dp))

            Text(
                text = stringResource(R.string.security_enter_pin),
                style = TextStyle(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = cs.onSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.security_verify_access_format, destination.displayName),
                style = TextStyle(fontSize = 13.5.sp, color = cs.onSurfaceVariant),
            )

            Spacer(Modifier.height(28.dp))

            // 密码圆点指示器
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(settings.pinLength) { idx ->
                    val filled = idx < pinInput.length
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(if (filled) cs.primary else cs.surfaceContainerHigh),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = errorMessage.orEmpty(),
                style = TextStyle(fontSize = 12.5.sp, color = cs.error),
                modifier = Modifier.height(20.dp),
            )

            Spacer(Modifier.weight(1f))

            // 3x4 数字键盘
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(if (biometricAvailable) keyBiometric else "", "0", keyDelete),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        row.forEach { key ->
                            if (key.isEmpty()) {
                                Spacer(Modifier.weight(1f).height(58.dp))
                            } else {
                                val interaction = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(58.dp)
                                        .centlorePressScale(interaction)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(cs.surfaceContainerLow)
                                        .clickable(
                                            interactionSource = interaction,
                                            indication = null,
                                            role = Role.Button,
                                            onClick = {
                                                errorMessage = null
                                                when (key) {
                                                    keyBiometric -> triggerBiometric()
                                                    keyDelete -> if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                                    else -> {
                                                        if (pinInput.length < settings.pinLength) {
                                                            val next = pinInput + key
                                                            pinInput = next
                                                            if (next.length == settings.pinLength) {
                                                                scope.launch {
                                                                    when (val res = container.verifyPageAccessUseCase.verifyWithPin(next, destination)) {
                                                                        PinVerificationResult.Success -> {
                                                                            needsUnlock = false
                                                                        }
                                                                        is PinVerificationResult.InvalidPin -> {
                                                                            pinInput = ""
                                                                            errorMessage = context.getString(R.string.security_pin_wrong_format, res.remainingAttempts)
                                                                        }
                                                                        is PinVerificationResult.LockedOut -> {
                                                                            pinInput = ""
                                                                            errorMessage = context.getString(R.string.security_pin_locked_format, res.retryAfterSeconds)
                                                                        }
                                                                        PinVerificationResult.PinNotConfigured -> {
                                                                            needsUnlock = false
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = key,
                                        style = TextStyle(
                                            fontSize = if (key.length == 1) 22.sp else 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.onSurface,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
