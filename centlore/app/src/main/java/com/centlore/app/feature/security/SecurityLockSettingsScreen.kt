package com.centlore.app.feature.security

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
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
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.locale.PresetTextLocalizer
import com.centlore.app.core.locale.findFragmentActivity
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
    val activity = remember(context) { context.findFragmentActivity() }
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
                // 重新验证间隔：M3 Expressive 下拉选择框（花盘时钟图标 + 旋转箭头胶囊 + 圆角浮层列表自动滚动定位）
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.security_timeout_section),
                        modifier = Modifier.padding(start = 4.dp),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                    )
                    ExpressiveTimeoutDropdownCard(
                        selectedSeconds = settings.autoLockTimeoutSeconds,
                        currentLabel = currentTimeoutLabel,
                        expanded = timeoutMenuExpanded,
                        onExpandedChange = { timeoutMenuExpanded = it },
                        onSelectSeconds = onSelectTimeoutSeconds,
                    )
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
                                    text = PresetTextLocalizer.protectedDestination(dest),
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
private fun ExpressiveTimeoutDropdownCard(
    selectedSeconds: Int,
    currentLabel: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectSeconds: (Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "timeout_chevron_rotate",
    )
    val triggerInteraction = remember { MutableInteractionSource() }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .centlorePressScale(triggerInteraction, pressedScale = 0.985f)
                .clip(RoundedCornerShape(24.dp))
                .background(cs.surfaceContainerLow)
                .clickable(
                    interactionSource = triggerInteraction,
                    indication = null,
                    role = Role.DropdownList,
                    onClick = { onExpandedChange(!expanded) },
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(centloreCookie8Shape())
                        .background(cs.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    ClockRingIcon(tint = cs.primary, size = 18.dp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.security_timeout_row_title),
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = stringResource(R.string.security_timeout_dropdown_hint),
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            color = cs.onSurfaceVariant,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (expanded) cs.primary else cs.primaryContainer)
                    .padding(start = 13.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = currentLabel,
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (expanded) cs.onPrimary else cs.onPrimaryContainer,
                        fontFeatureSettings = TABULAR_NUMS,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                DropdownChevronIcon(
                    tint = if (expanded) cs.onPrimary else cs.primary,
                    size = 14.dp,
                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            offset = DpOffset(x = 0.dp, y = 8.dp),
            shape = RoundedCornerShape(26.dp),
            containerColor = cs.surfaceContainerHigh,
            tonalElevation = 0.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.width(256.dp),
        ) {
            val selectedIndex = AUTO_LOCK_TIMEOUT_OPTIONS
                .indexOfFirst { it == selectedSeconds }
                .coerceAtLeast(0)
            val listState = rememberLazyListState()

            LaunchedEffect(expanded) {
                if (expanded) {
                    listState.scrollToItem((selectedIndex - 2).coerceAtLeast(0))
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                // 浮层顶部标题条
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 14.dp, top = 6.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.security_timeout_section),
                        style = TextStyle(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.primaryContainer.copy(alpha = 0.72f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "0~99",
                            style = TextStyle(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .height(1.dp)
                        .background(cs.outlineVariant.copy(alpha = 0.35f)),
                )

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(296.dp),
                ) {
                    itemsIndexed(
                        items = AUTO_LOCK_TIMEOUT_OPTIONS,
                        key = { _, sec -> sec },
                    ) { _, sec ->
                        val selected = selectedSeconds == sec
                        val itemLabel = when {
                            sec < 0 -> stringResource(R.string.security_timeout_session)
                            sec == 0 -> stringResource(R.string.security_timeout_zero_dropdown)
                            else -> stringResource(R.string.security_timeout_minutes_format, sec / 60)
                        }
                        val badgeLabel = when {
                            sec == 0 -> stringResource(R.string.security_timeout_tag_instant)
                            sec < 0 -> stringResource(R.string.security_timeout_tag_session)
                            else -> null
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) cs.primaryContainer else Color.Transparent)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onExpandedChange(false)
                                        onSelectSeconds(sec)
                                    },
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = itemLabel,
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                                        fontFeatureSettings = TABULAR_NUMS,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                if (badgeLabel != null && !selected) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(cs.surface)
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = badgeLabel,
                                            style = TextStyle(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = cs.onSurfaceVariant,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                }
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(centloreCookie8Shape())
                                        .background(cs.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    MiniCheckIcon(tint = cs.onPrimary, size = 11.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockRingIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 2.1f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(color = tint, radius = 8.8f * u, style = stroke)
        drawLine(tint, Offset(12f * u, 7.2f * u), Offset(12f * u, 12.2f * u), strokeWidth = 2.1f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(12f * u, 12.2f * u), Offset(15.6f * u, 14.2f * u), strokeWidth = 2.1f * u, cap = StrokeCap.Round)
    }
}

@Composable
private fun DropdownChevronIcon(
    tint: Color,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(6.5f * u, 9.5f * u)
            lineTo(12f * u, 15.0f * u)
            lineTo(17.5f * u, 9.5f * u)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 2.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun MiniCheckIcon(tint: Color, size: Dp = 11.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(5.2f * u, 12.5f * u)
            lineTo(10.0f * u, 17.2f * u)
            lineTo(19.0f * u, 7.2f * u)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 3.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "SecuritySettings Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "SecuritySettings Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun SecurityLockSettingsScreenPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        SecurityLockSettingsScreen(
            settings = SecurityLockSettings(
                isPinEnabled = true,
                isFingerprintEnabled = true,
                pinLength = 6,
                autoLockTimeoutSeconds = 60,
            ),
            capabilities = BiometricCapabilities(
                fingerprint = BiometricAvailability.AVAILABLE,
                face = BiometricAvailability.LOCKSCREEN_ONLY,
            ),
            onBack = {},
            onEnablePinClick = {},
            onChangePinClick = {},
            onDisablePinClick = {},
            onToggleFingerprint = {},
            onToggleFace = {},
            onToggleDestination = { _, _ -> },
            onSelectTimeoutSeconds = {},
            onLockAllNow = {},
        )
    }
}
