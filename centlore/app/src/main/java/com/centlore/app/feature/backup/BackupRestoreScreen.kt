package com.centlore.app.feature.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreWavyProgress
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.DownloadExportIcon
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.LockShieldIcon
import com.centlore.app.core.designsystem.component.TicketNotchCard
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.centloreCookie8Shape
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.domain.model.BackupLocalStats
import com.centlore.domain.model.BackupSummary
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// =========================================================================
// 1. 备份与导出主枢纽页（极简 M3 Expressive：1 张概览票根卡 + 2 大主入口 + 简洁配置区）
// =========================================================================
@Composable
fun BackupRestoreRoute(
    onBack: () -> Unit,
    onOpenExportFlow: () -> Unit,
    onOpenImportFlow: () -> Unit,
    viewModel: BackupRestoreViewModel = hiltViewModel(),
) {
    val stats by viewModel.localStats.collectAsState()
    val exportDir by viewModel.exportDirectory.collectAsState()

    val dirPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            viewModel.saveCustomExportDirectory(treeUri)
        }
    }

    BackupHubScreen(
        stats = stats,
        exportDir = exportDir,
        onBack = onBack,
        onOpenExportFlow = onOpenExportFlow,
        onOpenImportFlow = onOpenImportFlow,
        onPickExportDir = { dirPickerLauncher.launch(null) },
        onResetExportDir = viewModel::resetDefaultExportDirectory,
    )
}

@Composable
private fun BackupHubScreen(
    stats: BackupLocalStats,
    exportDir: ExportDirectoryUi,
    onBack: () -> Unit,
    onOpenExportFlow: () -> Unit,
    onOpenImportFlow: () -> Unit,
    onPickExportDir: () -> Unit,
    onResetExportDir: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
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

            // 单屏主角异形：M3E 票根概览卡
            TicketNotchCard(
                cornerRadius = 28.dp,
                notchRadius = 11.dp,
                upperContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(centloreCookie8Shape())
                                .background(cs.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            LockShieldIcon(tint = cs.onPrimary, size = 24.dp)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = stringResource(R.string.backup_overview_title),
                                style = TextStyle(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Black,
                                    color = cs.onPrimaryContainer,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = stringResource(R.string.backup_overview_sub),
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.74f),
                                ),
                            )
                        }
                    }
                },
                lowerContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatMiniPill(stringResource(R.string.backup_stat_accounts), "${stats.accountCount}", Modifier.weight(1f))
                        StatMiniPill(stringResource(R.string.backup_stat_events), "${stats.eventCount}", Modifier.weight(1f))
                        StatMiniPill(stringResource(R.string.backup_stat_txs), "${stats.transactionCount}", Modifier.weight(1f))
                        StatMiniPill(stringResource(R.string.backup_stat_media), "${stats.mediaFileCount}", Modifier.weight(1f))
                    }
                },
            )

            // 两大核心操作入口卡片：备份与导出 / 导入数据
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BackupActionHeroCard(
                    title = stringResource(R.string.backup_action_export_title),
                    subtitle = stringResource(R.string.backup_action_export_sub),
                    accentContainer = cs.primaryContainer,
                    accentTint = cs.primary,
                    leading = { DownloadExportIcon(tint = cs.primary, size = 22.dp) },
                    onClick = onOpenExportFlow,
                )

                BackupActionHeroCard(
                    title = stringResource(R.string.backup_action_import_title),
                    subtitle = stringResource(R.string.backup_action_import_sub),
                    accentContainer = cs.secondaryContainer,
                    accentTint = cs.onSecondaryContainer,
                    leading = { UploadImportIcon(tint = cs.onSecondaryContainer, size = 22.dp) },
                    onClick = onOpenImportFlow,
                )
            }

            // 导出设置：默认导出位置
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.backup_settings_section),
                    modifier = Modifier.padding(start = 4.dp),
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(cs.surfaceContainerLow)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onPickExportDir,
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
                            text = stringResource(R.string.backup_default_dir_title),
                            style = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                        )
                        Text(
                            text = exportDir.displayPath,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = cs.primary,
                                fontFeatureSettings = TABULAR_NUMS,
                            ),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (exportDir.isCustom) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(cs.surface)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = onResetExportDir,
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.backup_default_dir_reset),
                                    style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                                )
                            }
                        }
                        Text(
                            text = "›",
                            style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant),
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. 独立流程页：备份与导出（Page 1 填写可选密钥 → Page 2 实时进度与完成跳转文件位置）
// =========================================================================
private enum class ExportFlowStep {
    KEY_INPUT,
    PROGRESS_AND_RESULT,
}

@Composable
fun BackupExportFlowRoute(
    onBack: () -> Unit,
    viewModel: BackupRestoreViewModel = hiltViewModel(),
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val exportDir by viewModel.exportDirectory.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val progressStage by viewModel.progressStage.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()

    var step by remember { mutableStateOf(ExportFlowStep.KEY_INPUT) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var includeMedia by remember { mutableStateOf(true) }
    var inputError by remember { mutableStateOf<String?>(null) }
    var completedResult by remember { mutableStateOf<ExportCompletedResult?>(null) }
    var exportError by remember { mutableStateOf<String?>(null) }
    var openLocationHint by remember { mutableStateOf<String?>(null) }

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .centloreClearFocusOnTap()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            // 顶栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CircleIconButton(
                    onClick = {
                        if (!isBusy) {
                            if (step == ExportFlowStep.PROGRESS_AND_RESULT && exportError != null) {
                                step = ExportFlowStep.KEY_INPUT
                                exportError = null
                            } else {
                                onBack()
                            }
                        }
                    },
                    contentDescription = stringResource(R.string.common_back),
                ) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = if (step == ExportFlowStep.KEY_INPUT) "1 / 2" else "2 / 2",
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimaryContainer,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "backup_export_step",
                modifier = Modifier.weight(1f),
            ) { activeStep ->
                if (activeStep == ExportFlowStep.KEY_INPUT) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 24.dp, bottom = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(centloreCookie8Shape())
                                .background(cs.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            LockShieldIcon(tint = cs.primary, size = 38.dp)
                        }

                        Spacer(Modifier.height(18.dp))

                        Text(
                            text = stringResource(R.string.backup_export_key_title),
                            style = TextStyle(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.4).sp,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.backup_export_key_optional_sub),
                            style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant),
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(26.dp))

                        LabeledExpressiveInputField(
                            label = stringResource(R.string.backup_password_optional_label),
                            value = password,
                            onValueChange = {
                                password = it.take(64)
                                inputError = null
                            },
                            placeholder = stringResource(R.string.backup_password_optional_placeholder),
                            keyboardType = KeyboardType.Password,
                        )

                        if (password.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            LabeledExpressiveInputField(
                                label = stringResource(R.string.backup_password_confirm_label),
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it.take(64)
                                    inputError = null
                                },
                                placeholder = stringResource(R.string.backup_password_confirm_placeholder),
                                keyboardType = KeyboardType.Password,
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        // 保存位置卡片 + 影像开关
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(cs.surfaceContainerLow)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.backup_export_target_dir_label),
                                    style = TextStyle(fontSize = 12.5.sp, color = cs.onSurfaceVariant),
                                )
                                Text(
                                    text = exportDir.displayPath,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary,
                                        fontFeatureSettings = TABULAR_NUMS,
                                    ),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.backup_include_media_title),
                                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface),
                                )
                                Switch(
                                    checked = includeMedia,
                                    onCheckedChange = { includeMedia = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = cs.onPrimary,
                                        checkedTrackColor = cs.primary,
                                    ),
                                )
                            }
                        }

                        if (!inputError.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = inputError!!,
                                style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = cs.error),
                            )
                        }

                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.height(20.dp))

                        ExpressivePrimaryPillButton(
                            text = stringResource(R.string.backup_export_start_btn),
                            heightDp = 54,
                            onClick = {
                                if (password.isNotEmpty() && password != confirmPassword) {
                                    inputError = context.getString(R.string.backup_password_mismatch)
                                    return@ExpressivePrimaryPillButton
                                }
                                inputError = null
                                completedResult = null
                                exportError = null
                                openLocationHint = null
                                step = ExportFlowStep.PROGRESS_AND_RESULT
                                scope.launch {
                                    val res = viewModel.exportToConfiguredLocation(password, includeMedia)
                                    if (res.isSuccess) {
                                        completedResult = res.getOrThrow()
                                    } else {
                                        exportError = res.exceptionOrNull()?.message
                                            ?: context.getString(R.string.backup_export_failed)
                                    }
                                }
                            },
                        )
                    }
                } else {
                    // Page 2：导出进度 → 导出完成（带打开文件位置）
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 44.dp, bottom = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val isDone = completedResult != null
                        val hasError = exportError != null
                        BackupProgressHeroBadge(
                            isRunning = isBusy && !isDone && !hasError,
                            isDone = isDone,
                            isError = hasError,
                        )

                        Spacer(Modifier.height(24.dp))

                        Text(
                            text = when {
                                isDone -> stringResource(R.string.backup_export_done_title)
                                hasError -> stringResource(R.string.backup_export_failed_title)
                                else -> stringResource(R.string.backup_export_running_title)
                            },
                            style = TextStyle(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )

                        Spacer(Modifier.height(8.dp))

                        if (!isDone && !hasError) {
                            Text(
                                text = progressStage.ifBlank { stringResource(R.string.backup_processing) },
                                style = TextStyle(fontSize = 13.5.sp, color = cs.onSurfaceVariant),
                            )
                            Spacer(Modifier.height(24.dp))
                            CentloreWavyProgress(
                                targetProgress = progress.coerceIn(0.05f, 1f),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "${(progress * 100f).roundToInt().coerceIn(0, 100)}%",
                                style = TextStyle(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = cs.primary,
                                    fontFeatureSettings = TABULAR_NUMS,
                                ),
                            )
                        }

                        completedResult?.let { done ->
                            Text(
                                text = stringResource(
                                    R.string.backup_export_done_summary_format,
                                    done.summary.transactionCount,
                                    done.summary.mediaFileCount,
                                    formatByteSize(done.summary.archiveSizeBytes),
                                ),
                                style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant, fontFeatureSettings = TABULAR_NUMS),
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.height(22.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(cs.surfaceContainerLow)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.backup_export_saved_path_label),
                                    style = TextStyle(fontSize = 12.sp, color = cs.onSurfaceVariant),
                                )
                                Text(
                                    text = done.displayPath,
                                    style = TextStyle(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface,
                                        lineHeight = 19.sp,
                                    ),
                                )
                            }

                            if (!openLocationHint.isNullOrBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = openLocationHint!!,
                                    style = TextStyle(fontSize = 12.sp, color = cs.onSurfaceVariant),
                                )
                            }
                        }

                        exportError?.let { err ->
                            Text(
                                text = err,
                                style = TextStyle(fontSize = 13.5.sp, color = cs.error),
                                textAlign = TextAlign.Center,
                            )
                        }

                        Spacer(Modifier.weight(1f))

                        if (completedResult != null) {
                            val done = completedResult!!
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ExpressivePrimaryPillButton(
                                    text = stringResource(R.string.backup_open_file_location_btn),
                                    heightDp = 52,
                                    onClick = {
                                        val ok = viewModel.openExportedLocation(context, done)
                                        if (!ok) {
                                            openLocationHint = context.getString(R.string.backup_open_location_fallback_hint, done.displayPath)
                                        }
                                    },
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .clip(CircleShape)
                                        .background(cs.surfaceContainerLow)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button,
                                            onClick = onBack,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.common_done),
                                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                                    )
                                }
                            }
                        } else if (hasError) {
                            ExpressivePrimaryPillButton(
                                text = stringResource(R.string.backup_retry_btn),
                                heightDp = 52,
                                onClick = {
                                    exportError = null
                                    step = ExportFlowStep.KEY_INPUT
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. 独立流程页：导入数据（Page 1 选文件 → Page 2 输入密钥 → Page 3 进度与完成「进入/重新进入应用」）
// =========================================================================
private enum class ImportFlowStep {
    PICK_FILE,
    ENTER_KEY,
    PROGRESS_AND_RESULT,
}

@Composable
fun BackupImportFlowRoute(
    fromWelcome: Boolean = false,
    onBack: () -> Unit,
    onEnterApp: () -> Unit,
    viewModel: BackupRestoreViewModel = hiltViewModel(),
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val progress by viewModel.progress.collectAsState()
    val progressStage by viewModel.progressStage.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()

    var step by remember { mutableStateOf(ImportFlowStep.PICK_FILE) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedFileName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var restoredSummary by remember { mutableStateOf<BackupSummary?>(null) }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            pickedUri = uri
            pickedFileName = viewModel.queryPickedFileName(uri)
            importError = null
            step = ImportFlowStep.ENTER_KEY
        }
    }

    val stepPill = when (step) {
        ImportFlowStep.PICK_FILE -> "1 / 3"
        ImportFlowStep.ENTER_KEY -> "2 / 3"
        ImportFlowStep.PROGRESS_AND_RESULT -> "3 / 3"
    }

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .centloreClearFocusOnTap()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            // 顶栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CircleIconButton(
                    onClick = {
                        if (!isBusy) {
                            when (step) {
                                ImportFlowStep.PICK_FILE -> onBack()
                                ImportFlowStep.ENTER_KEY -> step = ImportFlowStep.PICK_FILE
                                ImportFlowStep.PROGRESS_AND_RESULT -> {
                                    if (restoredSummary != null) {
                                        onEnterApp()
                                    } else {
                                        importError = null
                                        step = ImportFlowStep.ENTER_KEY
                                    }
                                }
                            }
                        }
                    },
                    contentDescription = stringResource(R.string.common_back),
                ) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = stepPill,
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimaryContainer,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "backup_import_step",
                modifier = Modifier.weight(1f),
            ) { activeStep ->
                when (activeStep) {
                    ImportFlowStep.PICK_FILE -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 48.dp, bottom = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(104.dp)
                                    .clip(centloreCookie8Shape())
                                    .background(cs.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                UploadImportIcon(tint = cs.onSecondaryContainer, size = 42.dp)
                            }

                            Spacer(Modifier.height(22.dp))

                            Text(
                                text = stringResource(R.string.backup_import_pick_title),
                                style = TextStyle(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.backup_import_pick_sub),
                                style = TextStyle(fontSize = 13.5.sp, color = cs.onSurfaceVariant),
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.weight(1f))

                            ExpressivePrimaryPillButton(
                                text = stringResource(R.string.backup_import_pick_btn),
                                heightDp = 54,
                                onClick = { openDocLauncher.launch(arrayOf("*/*")) },
                            )
                        }
                    }

                    ImportFlowStep.ENTER_KEY -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 24.dp, bottom = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(centloreCookie8Shape())
                                    .background(cs.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                LockShieldIcon(tint = cs.primary, size = 38.dp)
                            }

                            Spacer(Modifier.height(18.dp))

                            Text(
                                text = stringResource(R.string.backup_import_key_title),
                                style = TextStyle(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.backup_import_key_sub),
                                style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant),
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.height(20.dp))

                            // 已选文件卡片
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(cs.surfaceContainerLow)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { openDocLauncher.launch(arrayOf("*/*")) },
                                    )
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.backup_import_selected_file_label),
                                        style = TextStyle(fontSize = 11.5.sp, color = cs.onSurfaceVariant),
                                    )
                                    Text(
                                        text = pickedFileName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.backup_import_repick_btn),
                                    style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = cs.primary),
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            LabeledExpressiveInputField(
                                label = stringResource(R.string.backup_import_password_label),
                                value = password,
                                onValueChange = {
                                    password = it.take(64)
                                    importError = null
                                },
                                placeholder = stringResource(R.string.backup_import_password_placeholder),
                                keyboardType = KeyboardType.Password,
                            )

                            if (!importError.isNullOrBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = importError!!,
                                    style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = cs.error),
                                )
                            }

                            Spacer(Modifier.weight(1f))
                            Spacer(Modifier.height(20.dp))

                            ExpressivePrimaryPillButton(
                                text = stringResource(R.string.backup_import_start_btn),
                                heightDp = 54,
                                onClick = {
                                    val uri = pickedUri ?: return@ExpressivePrimaryPillButton
                                    importError = null
                                    restoredSummary = null
                                    step = ImportFlowStep.PROGRESS_AND_RESULT
                                    scope.launch {
                                        val res = viewModel.restoreFromUri(uri, password)
                                        if (res.isSuccess) {
                                            restoredSummary = res.getOrThrow()
                                        } else {
                                            importError = res.exceptionOrNull()?.message
                                                ?: context.getString(R.string.backup_import_failed)
                                        }
                                    }
                                },
                            )
                        }
                    }

                    ImportFlowStep.PROGRESS_AND_RESULT -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 44.dp, bottom = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val isDone = restoredSummary != null
                            val hasError = importError != null

                            BackupProgressHeroBadge(
                                isRunning = isBusy && !isDone && !hasError,
                                isDone = isDone,
                                isError = hasError,
                            )

                            Spacer(Modifier.height(24.dp))

                            Text(
                                text = when {
                                    isDone -> stringResource(R.string.backup_import_done_title)
                                    hasError -> stringResource(R.string.backup_import_failed_title)
                                    else -> stringResource(R.string.backup_import_running_title)
                                },
                                style = TextStyle(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )

                            Spacer(Modifier.height(8.dp))

                            if (!isDone && !hasError) {
                                Text(
                                    text = progressStage.ifBlank { stringResource(R.string.backup_processing) },
                                    style = TextStyle(fontSize = 13.5.sp, color = cs.onSurfaceVariant),
                                )
                                Spacer(Modifier.height(24.dp))
                                CentloreWavyProgress(
                                    targetProgress = progress.coerceIn(0.05f, 1f),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "${(progress * 100f).roundToInt().coerceIn(0, 100)}%",
                                    style = TextStyle(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        color = cs.primary,
                                        fontFeatureSettings = TABULAR_NUMS,
                                    ),
                                )
                            }

                            restoredSummary?.let { sum ->
                                Text(
                                    text = stringResource(
                                        R.string.backup_import_done_summary_format,
                                        sum.accountCount,
                                        sum.eventCount,
                                        sum.transactionCount,
                                        sum.mediaFileCount,
                                    ),
                                    style = TextStyle(
                                        fontSize = 13.5.sp,
                                        color = cs.onSurfaceVariant,
                                        fontFeatureSettings = TABULAR_NUMS,
                                    ),
                                    textAlign = TextAlign.Center,
                                )
                            }

                            importError?.let { err ->
                                Text(
                                    text = err,
                                    style = TextStyle(fontSize = 13.5.sp, color = cs.error),
                                    textAlign = TextAlign.Center,
                                )
                            }

                            Spacer(Modifier.weight(1f))

                            if (isDone) {
                                ExpressivePrimaryPillButton(
                                    text = stringResource(
                                        if (fromWelcome) R.string.backup_enter_app_btn else R.string.backup_reenter_app_btn,
                                    ),
                                    heightDp = 54,
                                    onClick = onEnterApp,
                                )
                            } else if (hasError) {
                                ExpressivePrimaryPillButton(
                                    text = stringResource(R.string.backup_reenter_key_btn),
                                    heightDp = 52,
                                    onClick = {
                                        step = ImportFlowStep.ENTER_KEY
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupActionHeroCard(
    title: String,
    subtitle: String,
    accentContainer: Color,
    accentTint: Color,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .centlorePressScale(interaction)
            .clip(RoundedCornerShape(24.dp))
            .background(cs.surfaceContainerLow)
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(centloreCookie8Shape())
                .background(accentContainer),
            contentAlignment = Alignment.Center,
        ) {
            leading()
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontSize = 12.5.sp,
                    color = cs.onSurfaceVariant,
                ),
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accentContainer.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "›",
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = accentTint),
            )
        }
    }
}

@Composable
private fun BackupProgressHeroBadge(
    isRunning: Boolean,
    isDone: Boolean,
    isError: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    val infinite = rememberInfiniteTransition(label = "backup_spin")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "backup_spin_angle",
    )

    val containerBg = when {
        isError -> cs.errorContainer
        isDone -> cs.primary
        else -> cs.primaryContainer
    }
    val iconTint = when {
        isError -> cs.error
        isDone -> cs.onPrimary
        else -> cs.primary
    }

    Box(
        modifier = Modifier
            .size(116.dp)
            .graphicsLayer {
                if (isRunning) rotationZ = rotation
            }
            .clip(centloreCookie8Shape())
            .background(containerBg),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isDone -> CheckmarkHeroIcon(tint = iconTint, size = 46.dp)
            isError -> ErrorCrossHeroIcon(tint = iconTint, size = 42.dp)
            else -> LockShieldIcon(tint = iconTint, size = 46.dp)
        }
    }
}

@Composable
private fun UploadImportIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 2.1f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(12f * u, 15.5f * u), Offset(12f * u, 4.5f * u), strokeWidth = 2.1f * u, cap = StrokeCap.Round)
        val arrow = Path().apply {
            moveTo(7.5f * u, 9f * u)
            lineTo(12f * u, 4.5f * u)
            lineTo(16.5f * u, 9f * u)
        }
        drawPath(arrow, color = tint, style = stroke)
        val tray = Path().apply {
            moveTo(4.5f * u, 14.5f * u)
            lineTo(4.5f * u, 18.5f * u)
            lineTo(19.5f * u, 18.5f * u)
            lineTo(19.5f * u, 14.5f * u)
        }
        drawPath(tray, color = tint, style = stroke)
    }
}

@Composable
private fun CheckmarkHeroIcon(tint: Color, size: Dp = 44.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(5.2f * u, 12.6f * u)
            lineTo(10.0f * u, 17.4f * u)
            lineTo(19.0f * u, 7.2f * u)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 2.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun ErrorCrossHeroIcon(tint: Color, size: Dp = 40.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        drawLine(tint, Offset(6.5f * u, 6.5f * u), Offset(17.5f * u, 17.5f * u), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(17.5f * u, 6.5f * u), Offset(6.5f * u, 17.5f * u), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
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
            .background(cs.surface.copy(alpha = 0.68f))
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

@androidx.compose.ui.tooling.preview.Preview(
    name = "BackupHub Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "BackupHub Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun BackupHubScreenPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        BackupHubScreen(
            stats = BackupLocalStats(
                accountCount = 4,
                eventCount = 3,
                transactionCount = 128,
                mediaFileCount = 24,
            ),
            exportDir = ExportDirectoryUi(),
            onBack = {},
            onOpenExportFlow = {},
            onOpenImportFlow = {},
            onPickExportDir = {},
            onResetExportDir = {},
        )
    }
}
