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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.LockShieldIcon
import com.centlore.app.core.designsystem.component.centloreCookie8Shape
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.domain.model.BiometricAvailability
import com.centlore.domain.model.BiometricCapabilities
import com.centlore.domain.model.ProtectedDestination
import com.centlore.domain.model.SecurityLockSettings

// 重新验证间隔下拉选项：0~99 分钟（100 以内所有数字），最后一项为「本次使用内」
private val AUTO_LOCK_TIMEOUT_OPTIONS: List<Int> = (0..99).map { it * 60 } + (-1)

@Composable
fun SecurityLockSettingsRoute(
    onBack: () -> Unit,
    onOpenPinSetup: (PinSetupMode) -> Unit,
    viewModel: SecurityLockSettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsState()
    val capabilities = remember { viewModel.checkBiometricCapabilities() }
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    SecurityLockSettingsScreen(
        settings = settings,
        capabilities = capabilities,
        feedbackBanner = feedbackBanner,
        onBack = onBack,
        onEnablePinClick = {
            feedbackBanner = null
            onOpenPinSetup(PinSetupMode.ENABLE)
        },
        onChangePinClick = {
            feedbackBanner = null
            onOpenPinSetup(PinSetupMode.CHANGE)
        },
        onDisablePinClick = {
            feedbackBanner = null
            onOpenPinSetup(PinSetupMode.DISABLE)
        },
        onToggleFingerprint = { enable ->
            feedbackBanner = null
            if (!enable) {
                viewModel.setFingerprintEnabled(false)
            } else {
                val host = activity
                if (host != null && capabilities.fingerprintAvailable) {
                    viewModel.confirmBiometricEnrollment(
                        activity = host,
                        title = context.getString(R.string.security_verify_fingerprint_enable),
                        preferStrongOnly = true,
                        onSuccess = {
                            viewModel.setFingerprintEnabled(true)
                            feedbackBanner = context.getString(R.string.security_fingerprint_enabled_toast)
                        },
                        onError = { msg -> feedbackBanner = msg },
                    )
                }
            }
        },
        onToggleFace = { enable ->
            feedbackBanner = null
            if (!enable) {
                viewModel.setFaceEnabled(false)
            } else {
                val host = activity
                if (host != null && capabilities.faceAvailable) {
                    viewModel.confirmBiometricEnrollment(
                        activity = host,
                        title = context.getString(R.string.security_verify_face_enable),
                        preferStrongOnly = false,
                        onSuccess = {
                            viewModel.setFaceEnabled(true)
                            feedbackBanner = context.getString(R.string.security_face_enabled_toast)
                        },
                        onError = { msg -> feedbackBanner = msg },
                    )
                }
            }
        },
        onToggleDestination = viewModel::toggleDestination,
        onSelectTimeoutSeconds = viewModel::setAutoLockTimeoutSeconds,
        onLockAllNow = {
            viewModel.lockAllNow()
            feedbackBanner = context.getString(R.string.security_locked_now_toast)
        },
    )
}

@Composable
fun SecurityLockSettingsScreen(
    settings: SecurityLockSettings,
    capabilities: BiometricCapabilities,
    feedbackBanner: String? = null,
    onBack: () -> Unit,
    onEnablePinClick: () -> Unit,
    onChangePinClick: () -> Unit,
    onDisablePinClick: () -> Unit,
    onToggleFingerprint: (Boolean) -> Unit,
    onToggleFace: (Boolean) -> Unit,
    onToggleDestination: (ProtectedDestination, Boolean) -> Unit,
    onSelectTimeoutSeconds: (Int) -> Unit,
    onLockAllNow: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val anyEnabled = settings.isAnyLockEnabled
    var timeoutMenuExpanded by remember { mutableStateOf(false) }

    val fpSub = when (capabilities.fingerprint) {
        BiometricAvailability.AVAILABLE -> if (settings.isFingerprintEnabled) {
            stringResource(R.string.security_state_on)
        } else {
            stringResource(R.string.security_biometric_skip_pin_hint)
        }
        BiometricAvailability.NOT_ENROLLED -> stringResource(R.string.security_bio_not_enrolled)
        BiometricAvailability.LOCKSCREEN_ONLY -> stringResource(R.string.security_bio_lockscreen_only)
        else -> stringResource(R.string.security_bio_unsupported)
    }

    val faceSub = when (capabilities.face) {
        BiometricAvailability.AVAILABLE -> if (settings.isFaceEnabled) {
            stringResource(R.string.security_state_on)
        } else {
            stringResource(R.string.security_biometric_skip_pin_hint)
        }
        BiometricAvailability.NOT_ENROLLED -> stringResource(R.string.security_bio_not_enrolled)
        BiometricAvailability.LOCKSCREEN_ONLY -> stringResource(R.string.security_bio_lockscreen_only)
        else -> stringResource(R.string.security_bio_unsupported)
    }

    val currentTimeoutLabel = when {
        settings.autoLockTimeoutSeconds < 0 -> stringResource(R.string.security_timeout_session)
        settings.autoLockTimeoutSeconds == 0 -> stringResource(R.string.security_timeout_zero_dropdown)
        else -> stringResource(R.string.security_timeout_minutes_format, (settings.autoLockTimeoutSeconds / 60).coerceIn(1, 99))
    }

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 顶栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CircleIconButton(onClick = onBack, contentDescription = stringResource(R.string.common_back)) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }
                Text(
                    text = stringResource(R.string.security_settings_title),
                    style = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Spacer(Modifier.size(40.dp))
            }

            // 极简顶部状态卡
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (anyEnabled) cs.primaryContainer else cs.surfaceContainerLow)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(centloreCookie8Shape())
                        .background(if (anyEnabled) cs.primary else cs.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    LockShieldIcon(
                        tint = if (anyEnabled) cs.onPrimary else cs.onSurfaceVariant,
                        size = 22.dp,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (anyEnabled) R.string.security_status_enabled else R.string.security_status_disabled,
                        ),
                        style = TextStyle(
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Black,
                            color = if (anyEnabled) cs.onPrimaryContainer else cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = if (anyEnabled) {
                            stringResource(R.string.security_status_enabled_count_format, settings.protectedDestinations.size)
                        } else {
                            stringResource(R.string.security_status_disabled_sub)
                        },
                        style = TextStyle(
                            fontSize = 12.5.sp,
                            color = if (anyEnabled) {
                                cs.onPrimaryContainer.copy(alpha = 0.78f)
                            } else {
                                cs.onSurfaceVariant
                            },
                        ),
                    )
                }
            }

            if (!feedbackBanner.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cs.secondaryContainer)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = feedbackBanner,
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSecondaryContainer,
                        ),
                    )
                }
            }

            // 解锁方式（数字密码 / 指纹 / 面容 三项各自独立，可跳过密码直接开指纹或面容）
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.security_methods_section),
                    modifier = Modifier.padding(start = 4.dp),
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                )
                val methodRows = if (settings.isPinEnabled) 4 else 3
                var rowIdx = 0
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    // 1) 数字密码
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(contiguousGroupItemShape(rowIdx++, methodRows))
                            .background(cs.surfaceContainerLow)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Switch,
                                onClick = {
                                    if (settings.isPinEnabled) onDisablePinClick() else onEnablePinClick()
                                },
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.security_pin_toggle_title),
                                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                            )
                            Text(
                                text = if (settings.isPinEnabled) {
                                    stringResource(R.string.security_pin_configured_format, settings.pinLength)
                                } else {
                                    stringResource(R.string.security_pin_toggle_sub)
                                },
                                style = TextStyle(fontSize = 12.sp, color = cs.onSurfaceVariant),
                            )
                        }
                        Switch(
                            checked = settings.isPinEnabled,
                            onCheckedChange = { enable ->
                                if (enable) onEnablePinClick() else onDisablePinClick()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = cs.onPrimary,
                                checkedTrackColor = cs.primary,
                            ),
                        )
                    }

                    if (settings.isPinEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(contiguousGroupItemShape(rowIdx++, methodRows))
                                .background(cs.surfaceContainerLow)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onChangePinClick,
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.security_change_pin_title),
                                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                            )
                            Text(
                                text = "›",
                                style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant),
                            )
                        }
                    }

                    // 2) 指纹解锁（独立选项，可不设密码直接开启）
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(contiguousGroupItemShape(rowIdx++, methodRows))
                            .background(cs.surfaceContainerLow)
                            .clickable(
                                enabled = capabilities.fingerprintAvailable,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Switch,
                                onClick = { onToggleFingerprint(!settings.isFingerprintEnabled) },
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.security_fingerprint_toggle_title),
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (capabilities.fingerprintAvailable) cs.onSurface else cs.onSurfaceVariant,
                                ),
                            )
                            Text(
                                text = fpSub,
                                style = TextStyle(fontSize = 12.sp, color = cs.onSurfaceVariant),
                            )
                        }
                        Switch(
                            checked = settings.isFingerprintEnabled && capabilities.fingerprintAvailable,
                            enabled = capabilities.fingerprintAvailable,
                            onCheckedChange = onToggleFingerprint,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = cs.onPrimary,
                                checkedTrackColor = cs.primary,
                            ),
                        )
                    }

                    // 3) 面容解锁（独立选项，如实检测硬件支持）
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(contiguousGroupItemShape(rowIdx, methodRows))
                            .background(cs.surfaceContainerLow)
                            .clickable(
                                enabled = capabilities.faceAvailable,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Switch,
                                onClick = { onToggleFace(!settings.isFaceEnabled) },
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.security_face_toggle_title),
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (capabilities.faceAvailable) cs.onSurface else cs.onSurfaceVariant,
                                ),
                            )
                            Text(
                                text = faceSub,
                                style = TextStyle(fontSize = 12.sp, color = cs.onSurfaceVariant),
                            )
                        }
                        Switch(
                            checked = settings.isFaceEnabled && capabilities.faceAvailable,
                            enabled = capabilities.faceAvailable,
                            onCheckedChange = onToggleFace,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = cs.onPrimary,
                                checkedTrackColor = cs.primary,
                            ),
                        )
                    }
                }
            }

            if (anyEnabled) {
                // 重新验证间隔：下拉选择框（0~99 分钟 + 本次使用内）
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.security_timeout_section),
                        modifier = Modifier.padding(start = 4.dp),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                    )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(cs.surfaceContainerLow)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.DropdownList,
                                    onClick = { timeoutMenuExpanded = true },
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.security_timeout_row_title),
                                style = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                            )
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(cs.primaryContainer)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = currentTimeoutLabel,
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onPrimaryContainer,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                Text(
                                    text = "▾",
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = timeoutMenuExpanded,
                            onDismissRequest = { timeoutMenuExpanded = false },
                            modifier = Modifier
                                .heightIn(max = 320.dp)
                                .background(cs.surface),
                        ) {
                            AUTO_LOCK_TIMEOUT_OPTIONS.forEach { sec ->
                                val selected = settings.autoLockTimeoutSeconds == sec
                                val itemLabel = when {
                                    sec < 0 -> stringResource(R.string.security_timeout_session)
                                    sec == 0 -> stringResource(R.string.security_timeout_zero_dropdown)
                                    else -> stringResource(R.string.security_timeout_minutes_format, sec / 60)
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = itemLabel,
                                            style = TextStyle(
                                                fontSize = 14.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (selected) cs.primary else cs.onSurface,
                                            ),
                                        )
                                    },
                                    onClick = {
                                        timeoutMenuExpanded = false
                                        onSelectTimeoutSeconds(sec)
                                    },
                                )
                            }
                        }
                    }
                }

                // 受保护页面粒度开关
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.security_protected_pages_section),
                        modifier = Modifier.padding(start = 4.dp),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                    )
                    val allDestinations = ProtectedDestination.entries
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        allDestinations.forEachIndexed { idx, dest ->
                            val checked = dest in settings.protectedDestinations
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(contiguousGroupItemShape(idx, allDestinations.size))
                                    .background(cs.surfaceContainerLow)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Switch,
                                        onClick = { onToggleDestination(dest, !checked) },
                                    )
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = dest.displayName,
                                    style = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface),
                                )
                                Switch(
                                    checked = checked,
                                    onCheckedChange = { onToggleDestination(dest, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = cs.onPrimary,
                                        checkedTrackColor = cs.primary,
                                    ),
                                )
                            }
                        }
                    }
                }

                ExpressivePrimaryPillButton(
                    text = stringResource(R.string.security_lock_all_now_btn),
                    heightDp = 50,
                    onClick = onLockAllNow,
                )
            }
        }
    }
}
