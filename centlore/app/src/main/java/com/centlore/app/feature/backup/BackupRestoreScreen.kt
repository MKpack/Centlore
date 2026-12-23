package com.centlore.app.feature.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.centlore.app.core.designsystem.component.DownloadExportIcon
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.domain.model.BackupLocalStats
import com.centlore.domain.model.BackupSummary
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun BackupRestoreRoute(
    onBack: () -> Unit,
    onRestoredSuccess: () -> Unit = {},
    viewModel: BackupRestoreViewModel = hiltViewModel(),
) {
    val stats by viewModel.localStats.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var includeMedia by remember { mutableStateOf(true) }
    var exportPassword by remember { mutableStateOf("") }
    var exportPasswordConfirm by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isStatusError by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                statusMessage = null
                val res = viewModel.exportEncryptedBackup(uri, exportPassword, includeMedia)
                if (res.isSuccess) {
                    val summary = res.getOrThrow()
                    isStatusError = false
                    statusMessage = context.getString(
                        R.string.backup_export_success_format,
                        summary.transactionCount,
                        summary.mediaFileCount,
                        formatByteSize(summary.archiveSizeBytes),
                    )
                    exportPassword = ""
                    exportPasswordConfirm = ""
                } else {
                    isStatusError = true
                    statusMessage = res.exceptionOrNull()?.message ?: context.getString(R.string.backup_export_failed)
                }
            }
        }
    }

    BackupRestoreScreen(
        stats = stats,
        isBusy = isBusy,
        includeMedia = includeMedia,
        exportPassword = exportPassword,
        exportPasswordConfirm = exportPasswordConfirm,
        statusMessage = statusMessage,
        isStatusError = isStatusError,
        onBack = onBack,
        onToggleIncludeMedia = { includeMedia = it },
        onExportPasswordChange = {
            exportPassword = it.take(64)
            statusMessage = null
        },
        onExportPasswordConfirmChange = {
            exportPasswordConfirm = it.take(64)
            statusMessage = null
        },
        onStartExport = {
            if (exportPassword.length < 6) {
                isStatusError = true
                statusMessage = context.getString(R.string.backup_password_too_short)
            } else if (exportPassword != exportPasswordConfirm) {
                isStatusError = true
                statusMessage = context.getString(R.string.backup_password_mismatch)
            } else {
                val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"))
                createBackupLauncher.launch("Centlore_Backup_$stamp.centlore")
            }
        },
        onOpenRestoreClick = { showRestoreDialog = true },
    )

    if (showRestoreDialog) {
        RestoreBackupDialog(
            onDismiss = { showRestoreDialog = false },
            onRestored = { summary ->
                showRestoreDialog = false
                isStatusError = false
                statusMessage = context.getString(
                    R.string.backup_restore_success_format,
                    summary.transactionCount,
                    summary.accountCount,
                )
                onRestoredSuccess()
            },
        )
    }
}

@Composable
fun BackupRestoreScreen(
    stats: BackupLocalStats,
    isBusy: Boolean,
    includeMedia: Boolean,
    exportPassword: String,
    exportPasswordConfirm: String,
    statusMessage: String?,
    isStatusError: Boolean,
    onBack: () -> Unit,
    onToggleIncludeMedia: (Boolean) -> Unit,
    onExportPasswordChange: (String) -> Unit,
    onExportPasswordConfirmChange: (String) -> Unit,
    onStartExport: () -> Unit,
    onOpenRestoreClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .centloreClearFocusOnTap()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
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
                    text = stringResource(R.string.backup_screen_title),
                    style = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Spacer(Modifier.size(40.dp))
            }

            // 本地数据体量概览卡
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(cs.primaryContainer)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(cs.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        DownloadExportIcon(tint = cs.onPrimary, size = 20.dp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.backup_overview_title),
                            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Black, color = cs.onPrimaryContainer),
                        )
                        Text(
                            text = stringResource(R.string.backup_overview_sub),
                            style = TextStyle(fontSize = 12.sp, color = cs.onPrimaryContainer.copy(alpha = 0.78f)),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatMiniPill(stringResource(R.string.backup_stat_accounts), "${stats.accountCount}", Modifier.weight(1f))
                    StatMiniPill(stringResource(R.string.backup_stat_events), "${stats.eventCount}", Modifier.weight(1f))
                    StatMiniPill(stringResource(R.string.backup_stat_txs), "${stats.transactionCount}", Modifier.weight(1f))
                    StatMiniPill(stringResource(R.string.backup_stat_media), "${stats.mediaFileCount}", Modifier.weight(1f))
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isStatusError) cs.errorContainer else cs.secondaryContainer)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = statusMessage,
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isStatusError) cs.error else cs.onSecondaryContainer,
                            lineHeight = 18.sp,
                        ),
                    )
                }
            }

            // 导出加密备份区
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.surfaceContainerLow)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.backup_export_section_title),
                    style = TextStyle(fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface),
                )
                Text(
                    text = stringResource(R.string.backup_export_warning),
                    style = TextStyle(fontSize = 12.sp, color = cs.onSurfaceVariant, lineHeight = 17.sp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.backup_include_media_title),
                            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                        )
                        Text(
                            text = stringResource(
                                R.string.backup_include_media_sub_format,
                                stats.mediaFileCount,
                                formatByteSize(stats.estimatedMediaBytes),
                            ),
                            style = TextStyle(fontSize = 11.5.sp, color = cs.onSurfaceVariant, fontFeatureSettings = TABULAR_NUMS),
                        )
                    }
                    Switch(
                        checked = includeMedia,
                        onCheckedChange = onToggleIncludeMedia,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = cs.onPrimary,
                            checkedTrackColor = cs.primary,
                        ),
                    )
                }

                LabeledExpressiveInputField(
                    label = stringResource(R.string.backup_password_label),
                    value = exportPassword,
                    onValueChange = onExportPasswordChange,
                    placeholder = stringResource(R.string.backup_password_placeholder),
                    keyboardType = KeyboardType.Password,
                )

                LabeledExpressiveInputField(
                    label = stringResource(R.string.backup_password_confirm_label),
                    value = exportPasswordConfirm,
                    onValueChange = onExportPasswordConfirmChange,
                    placeholder = stringResource(R.string.backup_password_confirm_placeholder),
                    keyboardType = KeyboardType.Password,
                )

                ExpressivePrimaryPillButton(
                    text = stringResource(if (isBusy) R.string.backup_processing else R.string.backup_export_cta),
                    enabled = !isBusy,
                    heightDp = 52,
                    onClick = onStartExport,
                )
            }

            // 从 .centlore 备份恢复区
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.surfaceContainerLow)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.backup_restore_section_title),
                    style = TextStyle(fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface),
                )
                Text(
                    text = stringResource(R.string.backup_restore_section_sub),
                    style = TextStyle(fontSize = 12.sp, color = cs.onSurfaceVariant, lineHeight = 17.sp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(cs.primaryContainer)
                        .clickable(
                            enabled = !isBusy,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onOpenRestoreClick,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.backup_restore_pick_cta),
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.primary),
                    )
                }
            }
        }
    }
}

// 通用 3 步式「从加密备份恢复」弹窗：供首次欢迎页「从备份恢复」与设置内恢复共用
@Composable
fun RestoreBackupDialog(
    onDismiss: () -> Unit,
    onRestored: (BackupSummary) -> Unit,
    viewModel: BackupRestoreViewModel = hiltViewModel(),
) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val isBusy by viewModel.isBusy.collectAsState()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var password by remember { mutableStateOf("") }
    var verifiedSummary by remember { mutableStateOf<BackupSummary?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            selectedUri = uri
            verifiedSummary = null
            errorMsg = null
        }
    }

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(cs.surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.backup_restore_dialog_title),
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Black, color = cs.onSurface),
            )

            // 第 1 步：选择 .centlore 文件
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.surfaceContainerLow)
                    .clickable(
                        enabled = !isBusy,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { openDocLauncher.launch(arrayOf("*/*")) },
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(
                    text = if (selectedUri == null) {
                        stringResource(R.string.backup_restore_step1_pick)
                    } else {
                        stringResource(R.string.backup_restore_step1_picked)
                    },
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedUri == null) cs.primary else cs.onSurface,
                    ),
                )
            }

            // 第 2 步：输入密钥校验
            if (selectedUri != null) {
                LabeledExpressiveInputField(
                    label = stringResource(R.string.backup_restore_step2_password),
                    value = password,
                    onValueChange = {
                        password = it.take(64)
                        verifiedSummary = null
                        errorMsg = null
                    },
                    placeholder = stringResource(R.string.backup_password_placeholder),
                    keyboardType = KeyboardType.Password,
                )
            }

            // 第 3 步：校验通过后展示备份摘要预览
            verifiedSummary?.let { sum ->
                val dateStr = Instant.ofEpochMilli(sum.exportedAtEpochMs)
                    .atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cs.primaryContainer.copy(alpha = 0.5f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.backup_restore_verified_title),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.primary),
                    )
                    Text(
                        text = stringResource(
                            R.string.backup_restore_summary_format,
                            dateStr,
                            sum.accountCount,
                            sum.eventCount,
                            sum.transactionCount,
                            sum.mediaFileCount,
                        ),
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = cs.onSurface,
                            lineHeight = 17.sp,
                            fontFeatureSettings = TABULAR_NUMS,
                        ),
                    )
                }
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
                            enabled = !isBusy,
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

                val canAct = selectedUri != null && password.length >= 6 && !isBusy
                ExpressivePrimaryPillButton(
                    text = stringResource(
                        when {
                            isBusy -> R.string.backup_processing
                            verifiedSummary == null -> R.string.backup_restore_verify_btn
                            else -> R.string.backup_restore_confirm_btn
                        },
                    ),
                    enabled = canAct,
                    heightDp = 48,
                    modifier = Modifier.weight(1.4f),
                    onClick = {
                        val uri = selectedUri ?: return@ExpressivePrimaryPillButton
                        scope.launch {
                            errorMsg = null
                            if (verifiedSummary == null) {
                                val res = viewModel.inspectEncryptedBackup(uri, password)
                                if (res.isSuccess) {
                                    verifiedSummary = res.getOrThrow()
                                } else {
                                    errorMsg = res.exceptionOrNull()?.message
                                }
                            } else {
                                val res = viewModel.restoreEncryptedBackup(uri, password)
                                if (res.isSuccess) {
                                    onRestored(res.getOrThrow())
                                } else {
                                    errorMsg = res.exceptionOrNull()?.message
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun StatMiniPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(cs.surface.copy(alpha = 0.65f))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = TextStyle(
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = cs.onPrimaryContainer,
                fontFeatureSettings = TABULAR_NUMS,
            ),
        )
        Text(
            text = label,
            style = TextStyle(fontSize = 10.5.sp, color = cs.onPrimaryContainer.copy(alpha = 0.72f)),
        )
    }
}

private fun formatByteSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
