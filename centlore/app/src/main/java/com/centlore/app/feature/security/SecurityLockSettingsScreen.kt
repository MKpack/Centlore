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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.LockShieldIcon
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.domain.model.BiometricAvailability
import com.centlore.domain.model.PinVerificationResult
import com.centlore.domain.model.ProtectedDestination
import com.centlore.domain.model.SecurityLockSettings
import kotlinx.coroutines.launch

private enum class PinDialogMode {
    ENABLE,
    CHANGE,
    DISABLE,
}

@Composable
fun SecurityLockSettingsRoute(
    onBack: () -> Unit,
    viewModel: SecurityLockSettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsState()
    val biometricAvailability = remember { viewModel.checkBiometricAvailability() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var dialogMode by remember { mutableStateOf<PinDialogMode?>(null) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    SecurityLockSettingsScreen(
        settings = settings,
        biometricAvailability = biometricAvailability,
        feedbackBanner = feedbackBanner,
        onBack = onBack,
        onEnablePinClick = {
            feedbackBanner = null
            dialogMode = PinDialogMode.ENABLE
        },
        onChangePinClick = {
            feedbackBanner = null
            dialogMode = PinDialogMode.CHANGE
        },
        onDisablePinClick = {
            feedbackBanner = null
            dialogMode = PinDialogMode.DISABLE
        },
        onToggleBiometric = viewModel::toggleBiometric,
        onToggleDestination = viewModel::toggleDestination,
        onLockAllNow = {
            viewModel.lockAllNow()
            feedbackBanner = context.getString(R.string.security_locked_now_toast)
        },
    )

    dialogMode?.let { mode ->
        PinConfigDialog(
            mode = mode,
            onDismiss = { dialogMode = null },
            onSubmit = { oldPin, newPin, confirmPin, onError ->
                scope.launch {
                    when (mode) {
                        PinDialogMode.ENABLE -> {
                            if (!newPin.matches(Regex("^\\d{4,6}$"))) {
                                onError(context.getString(R.string.security_pin_rule_error))
                                return@launch
                            }
                            if (newPin != confirmPin) {
                                onError(context.getString(R.string.security_pin_mismatch_error))
                                return@launch
                            }
                            val res = viewModel.enablePin(newPin)
                            if (res.isSuccess) {
                                dialogMode = null
                                feedbackBanner = context.getString(R.string.security_pin_enabled_toast)
                            } else {
                                onError(res.exceptionOrNull()?.message ?: context.getString(R.string.security_pin_rule_error))
                            }
                        }

                        PinDialogMode.CHANGE -> {
                            if (!newPin.matches(Regex("^\\d{4,6}$"))) {
                                onError(context.getString(R.string.security_pin_rule_error))
                                return@launch
                            }
                            if (newPin != confirmPin) {
                                onError(context.getString(R.string.security_pin_mismatch_error))
                                return@launch
                            }
                            when (val res = viewModel.changePin(oldPin, newPin)) {
                                PinVerificationResult.Success -> {
                                    dialogMode = null
                                    feedbackBanner = context.getString(R.string.security_pin_changed_toast)
                                }
                                is PinVerificationResult.InvalidPin -> {
                                    onError(context.getString(R.string.security_pin_wrong_format, res.remainingAttempts))
                                }
                                is PinVerificationResult.LockedOut -> {
                                    onError(context.getString(R.string.security_pin_locked_format, res.retryAfterSeconds))
                                }
                                PinVerificationResult.PinNotConfigured -> {
                                    dialogMode = null
                                }
                            }
                        }

                        PinDialogMode.DISABLE -> {
                            when (val res = viewModel.disablePin(oldPin)) {
                                PinVerificationResult.Success -> {
                                    dialogMode = null
                                    feedbackBanner = context.getString(R.string.security_pin_disabled_toast)
                                }
                                is PinVerificationResult.InvalidPin -> {
                                    onError(context.getString(R.string.security_pin_wrong_format, res.remainingAttempts))
                                }
                                is PinVerificationResult.LockedOut -> {
                                    onError(context.getString(R.string.security_pin_locked_format, res.retryAfterSeconds))
                                }
                                PinVerificationResult.PinNotConfigured -> {
                                    dialogMode = null
                                }
                            }
                        }
                    }
                }
            },
        )
    }
}

@Composable
fun SecurityLockSettingsScreen(
    settings: SecurityLockSettings,
    biometricAvailability: BiometricAvailability,
    feedbackBanner: String? = null,
    onBack: () -> Unit,
    onEnablePinClick: () -> Unit,
    onChangePinClick: () -> Unit,
    onDisablePinClick: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleDestination: (ProtectedDestination, Boolean) -> Unit,
    onLockAllNow: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val bioReady = biometricAvailability == BiometricAvailability.AVAILABLE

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

            // 顶部状态大卡
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (settings.isPinEnabled) cs.primaryContainer else cs.surfaceContainerLow)
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (settings.isPinEnabled) cs.primary else cs.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    LockShieldIcon(
                        tint = if (settings.isPinEnabled) cs.onPrimary else cs.onSurfaceVariant,
                        size = 24.dp,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (settings.isPinEnabled) R.string.security_status_enabled else R.string.security_status_disabled,
                        ),
                        style = TextStyle(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            color = if (settings.isPinEnabled) cs.onPrimaryContainer else cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = stringResource(
                            if (settings.isPinEnabled) {
                                R.string.security_status_enabled_sub
                            } else {
                                R.string.security_status_disabled_sub
                            },
                        ),
                        style = TextStyle(
                            fontSize = 12.5.sp,
                            color = if (settings.isPinEnabled) {
                                cs.onPrimaryContainer.copy(alpha = 0.78f)
                            } else {
                                cs.onSurfaceVariant
                            },
                            lineHeight = 17.sp,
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

            // 数字密码与生物识别控制区
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val totalTopRows = if (settings.isPinEnabled) 3 else 1
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(contiguousGroupItemShape(0, totalTopRows))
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
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.security_pin_toggle_title),
                            style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                        )
                        Text(
                            text = stringResource(R.string.security_pin_toggle_sub),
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
                            .clip(contiguousGroupItemShape(1, totalTopRows))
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(contiguousGroupItemShape(2, totalTopRows))
                            .background(cs.surfaceContainerLow)
                            .clickable(
                                enabled = bioReady,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Switch,
                                onClick = { onToggleBiometric(!settings.isBiometricEnabled) },
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.security_biometric_toggle_title),
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (bioReady) cs.onSurface else cs.onSurfaceVariant,
                                ),
                            )
                            Text(
                                text = stringResource(
                                    if (bioReady) R.string.security_biometric_ready_sub else R.string.security_biometric_unavailable_sub,
                                ),
                                style = TextStyle(fontSize = 12.sp, color = cs.onSurfaceVariant),
                            )
                        }
                        Switch(
                            checked = settings.isBiometricEnabled && bioReady,
                            enabled = bioReady,
                            onCheckedChange = onToggleBiometric,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = cs.onPrimary,
                                checkedTrackColor = cs.primary,
                            ),
                        )
                    }
                }
            }

            // 受保护页面粒度开关
            if (settings.isPinEnabled) {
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

@Composable
private fun PinConfigDialog(
    mode: PinDialogMode,
    onDismiss: () -> Unit,
    onSubmit: (oldPin: String, newPin: String, confirmPin: String, onError: (String) -> Unit) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var oldPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(cs.surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(
                    when (mode) {
                        PinDialogMode.ENABLE -> R.string.security_dialog_enable_title
                        PinDialogMode.CHANGE -> R.string.security_dialog_change_title
                        PinDialogMode.DISABLE -> R.string.security_dialog_disable_title
                    },
                ),
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Black, color = cs.onSurface),
            )

            if (mode == PinDialogMode.CHANGE || mode == PinDialogMode.DISABLE) {
                LabeledExpressiveInputField(
                    label = stringResource(R.string.security_dialog_old_pin_label),
                    value = oldPin,
                    onValueChange = {
                        oldPin = it.filter { ch -> ch.isDigit() }.take(6)
                        errorMsg = null
                    },
                    placeholder = "4~6 位数字",
                    keyboardType = KeyboardType.NumberPassword,
                )
            }

            if (mode == PinDialogMode.ENABLE || mode == PinDialogMode.CHANGE) {
                LabeledExpressiveInputField(
                    label = stringResource(R.string.security_dialog_new_pin_label),
                    value = newPin,
                    onValueChange = {
                        newPin = it.filter { ch -> ch.isDigit() }.take(6)
                        errorMsg = null
                    },
                    placeholder = "4~6 位数字",
                    keyboardType = KeyboardType.NumberPassword,
                )
                LabeledExpressiveInputField(
                    label = stringResource(R.string.security_dialog_confirm_pin_label),
                    value = confirmPin,
                    onValueChange = {
                        confirmPin = it.filter { ch -> ch.isDigit() }.take(6)
                        errorMsg = null
                    },
                    placeholder = "再次输入以确认",
                    keyboardType = KeyboardType.NumberPassword,
                )
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg!!,
                    style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = cs.error),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLow)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onDismiss,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.common_cancel),
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                    )
                }
                ExpressivePrimaryPillButton(
                    text = stringResource(R.string.common_confirm),
                    heightDp = 48,
                    modifier = Modifier.weight(1.3f),
                    onClick = { onSubmit(oldPin, newPin, confirmPin) { err -> errorMsg = err } },
                )
            }
        }
    }
}
