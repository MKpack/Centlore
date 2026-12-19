package com.centlore.app.feature.record

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centlore.app.R
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronDownSmallIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.CloseCrossIcon
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.GalleryPhotoIcon
import com.centlore.app.core.designsystem.component.LocalMediaThumbnail
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.designsystem.component.dialog.AccountPickerBottomSheet
import com.centlore.app.core.designsystem.component.dialog.SelectEventBottomSheet
import com.centlore.app.core.designsystem.theme.CentloreTheme
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.Account
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.feature.category.AddCustomCategorySheet
import com.centlore.app.feature.onboarding.accounts.SupportedCurrencyOptions
import kotlin.math.abs

// 09_记一笔（M3 Expressive 全面焕新版）：
// - 移除自制数字键盘，完全使用系统数字键盘，点击「完成记账」时再统一校验金额
// - 金额大舞台支持系统输入、清空按钮与校验反馈
// - 丰富预置分类网格（支出 12+ / 收入 6+）+ 内联「+ 自定义」入口 + 顶栏「管理分类」直达
// - 全新支付方式卡片与选择抽屉：清晰展示银行/支付图标、账户备注（subtitle）与余额
// - 真实照片与视频选择（PickMultipleVisualMedia）与缩略图预览，落库至表 6 transaction_attachments
@Composable
fun AddTransactionRoute(
    preselectedEventId: String?,
    onClose: () -> Unit,
    onManageCategories: () -> Unit = {},
    viewModel: AddTransactionViewModel = viewModel(),
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(preselectedEventId) {
        viewModel.bindPreselectedEvent(preselectedEventId)
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(AddTransactionViewModel.MAX_MEDIA_COUNT),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.onAddPickedMedia(context, uris)
        }
    }

    AddTransactionScreen(
        uiState = uiState,
        amountValue = viewModel.amountInput,
        noteValue = viewModel.noteInput,
        onClose = onClose,
        onSelectKind = viewModel::onSelectKind,
        onAmountChanged = viewModel::onAmountChanged,
        onSelectCategory = viewModel::onSelectCategory,
        onAddCustomCategory = viewModel::onAddCustomCategory,
        onManageCategories = onManageCategories,
        onNoteChanged = viewModel::onNoteChanged,
        onSelectAccount = viewModel::onSelectAccount,
        onSelectToAccount = viewModel::onSelectToAccount,
        onSwapTransferAccounts = viewModel::onSwapTransferAccounts,
        onSelectEvent = viewModel::onSelectEvent,
        onApplyQuickTemplate = viewModel::onApplyQuickTemplate,
        onPickMediaClick = {
            mediaPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
            )
        },
        onRemoveMedia = viewModel::onRemoveMedia,
        onSubmit = {
            viewModel.onSubmit(
                context = context,
                onValidationFailed = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onSavedAndClose = onClose,
            )
        },
    )
}

@Composable
fun AddTransactionScreen(
    uiState: AddTransactionUiState,
    amountValue: String = "",
    noteValue: String = "",
    onClose: () -> Unit,
    onSelectKind: (TransactionKind) -> Unit,
    onAmountChanged: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onAddCustomCategory: (String, GlyphKind, FlowerSemanticTone) -> Unit = { _, _, _ -> },
    onManageCategories: () -> Unit = {},
    onNoteChanged: (String) -> Unit,
    onSelectAccount: (String) -> Unit,
    onSelectToAccount: (String) -> Unit = {},
    onSwapTransferAccounts: () -> Unit = {},
    onSelectEvent: (String) -> Unit,
    onApplyQuickTemplate: (amountText: String, targetCategoryNames: Set<String>, remark: String) -> Unit = { _, _, _ -> },
    onPickMediaClick: () -> Unit = {},
    onRemoveMedia: (Uri) -> Unit = {},
    onSubmit: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val currencySymbol = SupportedCurrencyOptions.firstOrNull { it.code == uiState.currencyCode }?.symbol ?: "¥"

    var eventMenuExpanded by remember { mutableStateOf(false) }
    var accountPickerMode by remember { mutableStateOf<AccountPickerTarget?>(null) }
    var showAddCategorySheet by remember { mutableStateOf(false) }

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .centloreImeAwareBottomPadding()
                .padding(horizontal = 20.dp),
        ) {
            // 1. 顶栏：关闭 + 支出/收入/转账胶囊 + 归属事件选择
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CircleIconButton(onClick = onClose, contentDescription = stringResource(R.string.common_close)) {
                    CloseCrossIcon(tint = cs.onSurface, size = 18.dp)
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLow)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TransactionKind.entries.forEach { k ->
                        val active = k == uiState.kind
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) cs.primary else Color.Transparent)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = {
                                        focusManager.clearFocus()
                                        onSelectKind(k)
                                    },
                                )
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = stringResource(k.labelRes),
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) cs.onPrimary else cs.onSurfaceVariant,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.primaryContainer)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                focusManager.clearFocus()
                                eventMenuExpanded = true
                            },
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = uiState.selectedEventName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimaryContainer,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    ChevronDownSmallIcon(tint = cs.onPrimaryContainer, size = 14.dp)
                }
            }

            // 2. 主内容可滚动区（兼容系统软键盘弹出，布局呼吸舒展不拥挤）
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 2.1 M3E 金额大舞台（系统数字键盘直输 + 完成时校验提示）
                val hasError = uiState.validationErrorRes != null
                val heroShape = RoundedCornerShape(28.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(heroShape)
                        .background(cs.primaryContainer)
                        .then(
                            if (hasError) Modifier.border(1.5.dp, cs.error, heroShape) else Modifier,
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val kindLabelRes = when (uiState.kind) {
                            TransactionKind.EXPENSE -> R.string.record_amount_label_expense
                            TransactionKind.INCOME -> R.string.record_amount_label_income
                            TransactionKind.TRANSFER -> R.string.record_amount_label_transfer
                        }
                        Text(
                            text = stringResource(kindLabelRes),
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimaryContainer.copy(alpha = 0.78f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surface.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.record_today_time_format, uiState.timeText),
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.8f),
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (currencySymbol.isNotEmpty()) {
                            Text(
                                text = currencySymbol,
                                style = TextStyle(
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cs.primary,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                        BasicTextField(
                            value = amountValue,
                            onValueChange = onAmountChanged,
                            singleLine = true,
                            cursorBrush = SolidColor(cs.primary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                },
                            ),
                            textStyle = TextStyle(
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-1.4).sp,
                                color = cs.onPrimaryContainer,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (amountValue.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.record_amount_placeholder),
                                            maxLines = 1,
                                            style = TextStyle(
                                                fontSize = 42.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = (-1.4).sp,
                                                color = cs.onPrimaryContainer.copy(alpha = 0.28f),
                                                fontFeatureSettings = TABULAR_NUMS,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                    inner()
                                }
                            },
                        )

                        if (amountValue.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(cs.surface.copy(alpha = 0.7f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { onAmountChanged("") },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                CloseCrossIcon(tint = cs.onPrimaryContainer, size = 12.dp, strokeWidthDp = 2.4.dp)
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = uiState.validationErrorRes != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        uiState.validationErrorRes?.let { errRes ->
                            Text(
                                text = stringResource(errRes),
                                style = TextStyle(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.error,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                }

                // 2.2 高频快捷模板（支出模式下显示）
                if (uiState.kind == TransactionKind.EXPENSE) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val quickPills = listOf(
                            Triple(stringResource(R.string.record_quick_subway_label), "4.00", setOf("通勤", "交通") to stringResource(R.string.record_quick_subway_note)),
                            Triple(stringResource(R.string.record_quick_coffee_label), "15.00", setOf("饮品", "餐饮") to stringResource(R.string.record_quick_coffee_note)),
                            Triple(stringResource(R.string.record_quick_lunch_label), "18.00", setOf("餐饮") to stringResource(R.string.record_quick_lunch_note)),
                        )
                        quickPills.forEach { (pillText, amt, catAndNote) ->
                            val (catNames, remark) = catAndNote
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(cs.surfaceContainerLow)
                                    .border(1.dp, cs.outlineVariant.copy(alpha = 0.7f), CircleShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = {
                                            focusManager.clearFocus()
                                            onApplyQuickTemplate(amt, catNames, remark)
                                        },
                                    )
                                    .padding(horizontal = 13.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = pillText,
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSurface,
                                        fontFeatureSettings = TABULAR_NUMS,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }
                    }
                }

                // 2.3 分类网格（支出 / 收入模式：丰富预置 + 内联「+ 自定义」 + 顶部「管理分类 ›」）
                if (uiState.kind != TransactionKind.TRANSFER) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.record_section_category),
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = stringResource(R.string.record_manage_categories),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = {
                                            focusManager.clearFocus()
                                            onManageCategories()
                                        },
                                    )
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                style = TextStyle(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.primary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }

                        // 构建包含所有活跃分类 + 末尾「+ 自定义」项的 4 列网格
                        val gridEntries: List<RecordCategoryOption?> = uiState.categories + listOf(null)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(cs.surfaceContainerLow)
                                .padding(horizontal = 10.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            gridEntries.chunked(4).forEach { rowEntries ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    rowEntries.forEach { catOrNull ->
                                        if (catOrNull != null) {
                                            val selected = catOrNull.id == uiState.selectedCategoryId
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                FlowerDiscIcon(
                                                    glyph = catOrNull.glyph,
                                                    tone = catOrNull.tone,
                                                    size = 48.dp,
                                                    iconSize = 20.dp,
                                                    selected = selected,
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        onSelectCategory(catOrNull.id)
                                                    },
                                                )
                                                Text(
                                                    text = catOrNull.name,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = TextStyle(
                                                        fontSize = 12.sp,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (selected) cs.primary else cs.onSurfaceVariant,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                    ),
                                                )
                                            }
                                        } else {
                                            // 内联「+ 自定义」分类按钮
                                            val dashColor = cs.primary.copy(alpha = 0.5f)
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(CircleShape)
                                                        .background(cs.primaryContainer.copy(alpha = 0.4f))
                                                        .drawBehind {
                                                            drawCircle(
                                                                color = dashColor,
                                                                radius = (size.minDimension / 2f) - 1.dp.toPx(),
                                                                style = Stroke(
                                                                    width = 1.4.dp.toPx(),
                                                                    pathEffect = PathEffect.dashPathEffect(
                                                                        floatArrayOf(10f, 8f),
                                                                    ),
                                                                ),
                                                            )
                                                        }
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null,
                                                            role = Role.Button,
                                                            onClick = {
                                                                focusManager.clearFocus()
                                                                showAddCategorySheet = true
                                                            },
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    PlusGlyphIcon(tint = cs.primary, size = 18.dp, strokeWidthDp = 2.4.dp)
                                                }
                                                Text(
                                                    text = stringResource(R.string.record_category_custom_add),
                                                    maxLines = 1,
                                                    style = TextStyle(
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = cs.primary,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                    // 补齐末行空位保持 4 列等宽对齐
                                    repeat(4 - rowEntries.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // 2.4 支付方式 / 账户选择卡片（清晰展示图标 + 名称 + 备注 + 余额）
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val accountHeaderRes = when (uiState.kind) {
                        TransactionKind.EXPENSE -> R.string.record_section_account_pay
                        TransactionKind.INCOME -> R.string.record_section_account_receive
                        TransactionKind.TRANSFER -> R.string.record_section_account_transfer
                    }
                    Text(
                        text = stringResource(accountHeaderRes),
                        modifier = Modifier.padding(horizontal = 2.dp),
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )

                    if (uiState.kind == TransactionKind.TRANSFER) {
                        SelectedAccountCard(
                            badgeLabel = stringResource(R.string.record_transfer_from_label),
                            account = uiState.selectedAccount,
                            currencySymbol = currencySymbol,
                            onClick = {
                                focusManager.clearFocus()
                                accountPickerMode = AccountPickerTarget.FROM
                            },
                        )
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(cs.primaryContainer)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = onSwapTransferAccounts,
                                    )
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "⇅",
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary,
                                    ),
                                )
                            }
                        }
                        SelectedAccountCard(
                            badgeLabel = stringResource(R.string.record_transfer_to_label),
                            account = uiState.selectedToAccount,
                            currencySymbol = currencySymbol,
                            onClick = {
                                focusManager.clearFocus()
                                accountPickerMode = AccountPickerTarget.TO
                            },
                        )
                    } else {
                        SelectedAccountCard(
                            badgeLabel = null,
                            account = uiState.selectedAccount,
                            currencySymbol = currencySymbol,
                            onClick = {
                                focusManager.clearFocus()
                                accountPickerMode = AccountPickerTarget.FROM
                            },
                        )
                    }
                }

                // 2.5 备注与照片/视频附件记录
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.record_section_note_and_media),
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        if (uiState.pickedMedia.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.record_media_count_format, uiState.pickedMedia.size),
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.primary,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(cs.surfaceContainerLow)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // 备注输入框
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(cs.surface)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            EditPenIcon(tint = cs.onSurfaceVariant)
                            BasicTextField(
                                value = noteValue,
                                onValueChange = onNoteChanged,
                                singleLine = true,
                                cursorBrush = SolidColor(cs.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    },
                                ),
                                textStyle = TextStyle(
                                    fontSize = 14.sp,
                                    color = cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (noteValue.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.record_note_placeholder),
                                                maxLines = 1,
                                                style = TextStyle(
                                                    fontSize = 14.sp,
                                                    color = cs.onSurfaceVariant.copy(alpha = 0.7f),
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                ),
                                            )
                                        }
                                        inner()
                                    }
                                },
                            )
                            if (noteValue.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(cs.surfaceContainer)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button,
                                            onClick = { onNoteChanged("") },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CloseCrossIcon(tint = cs.onSurfaceVariant, size = 10.dp, strokeWidthDp = 2.4.dp)
                                }
                            }
                        }

                        // 照片 / 视频选择条
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (uiState.pickedMedia.size < AddTransactionViewModel.MAX_MEDIA_COUNT) {
                                val dashColor = cs.outline
                                Column(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(cs.surface)
                                        .drawBehind {
                                            drawRoundRect(
                                                color = dashColor.copy(alpha = 0.55f),
                                                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                                                style = Stroke(
                                                    width = 1.4.dp.toPx(),
                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
                                                ),
                                            )
                                        }
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button,
                                            onClick = {
                                                focusManager.clearFocus()
                                                onPickMediaClick()
                                            },
                                        ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    GalleryPhotoIcon(tint = cs.primary, size = 22.dp)
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = stringResource(R.string.record_media_add_label),
                                        style = TextStyle(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.primary,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            }

                            uiState.pickedMedia.forEach { item ->
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(RoundedCornerShape(18.dp)),
                                ) {
                                    LocalMediaThumbnail(
                                        uri = item.uri,
                                        isVideo = item.isVideo,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.58f))
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                role = Role.Button,
                                                onClick = { onRemoveMedia(item.uri) },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CloseCrossIcon(tint = Color.White, size = 9.dp, strokeWidthDp = 2.4.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. 底部悬浮完成按钮（贴合软键盘或导航栏安全区）
            ExpressivePrimaryPillButton(
                text = if (uiState.isSaving) {
                    stringResource(R.string.record_submit_saving)
                } else {
                    stringResource(R.string.record_submit_done)
                },
                enabled = !uiState.isSaving,
                heightDp = 56,
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onSubmit()
                },
            )
        }
    }

    if (eventMenuExpanded) {
        val snap = LedgerRepository.snapshot.collectAsState().value
        SelectEventBottomSheet(
            title = stringResource(R.string.select_event_default_title),
            events = snap.resolvedEvents,
            selectedEventId = uiState.selectedEventId,
            includeAllOption = false,
            onSelectEvent = { evId ->
                if (evId != null) onSelectEvent(evId)
                eventMenuExpanded = false
            },
            onCreateEvent = { name ->
                val newId = LedgerRepository.createEvent(name)
                onSelectEvent(newId)
                eventMenuExpanded = false
            },
            onDismiss = { eventMenuExpanded = false },
        )
    }

    accountPickerMode?.let { target ->
        AccountPickerBottomSheet(
            title = when (target) {
                AccountPickerTarget.FROM -> if (uiState.kind == TransactionKind.TRANSFER) {
                    stringResource(R.string.record_transfer_from_label)
                } else {
                    stringResource(R.string.record_account_picker_title)
                }
                AccountPickerTarget.TO -> stringResource(R.string.record_transfer_to_label)
            },
            accounts = uiState.accountOptions,
            selectedAccountId = when (target) {
                AccountPickerTarget.FROM -> uiState.selectedAccount?.id
                AccountPickerTarget.TO -> uiState.selectedToAccount?.id
            },
            currencySymbol = currencySymbol,
            onSelectAccount = { acc ->
                when (target) {
                    AccountPickerTarget.FROM -> onSelectAccount(acc.id)
                    AccountPickerTarget.TO -> onSelectToAccount(acc.id)
                }
                accountPickerMode = null
            },
            onDismiss = { accountPickerMode = null },
        )
    }

    if (showAddCategorySheet) {
        AddCustomCategorySheet(
            kind = uiState.kind,
            onDismiss = { showAddCategorySheet = false },
            onConfirm = { name, glyph, tone ->
                onAddCustomCategory(name, glyph, tone)
                showAddCategorySheet = false
            },
        )
    }
}

private enum class AccountPickerTarget { FROM, TO }

@Composable
private fun SelectedAccountCard(
    badgeLabel: String?,
    account: Account?,
    currencySymbol: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cs.surfaceContainerLow)
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.6f), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (account == null) {
            FlowerDiscIcon(
                glyph = GlyphKind.WALLET_OTHER,
                tone = FlowerSemanticTone.NEUTRAL,
                size = 42.dp,
                iconSize = 20.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = stringResource(R.string.record_account_empty_title),
                    style = TextStyle(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = stringResource(R.string.record_account_empty_sub),
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        } else {
            FlowerDiscIcon(
                glyph = account.glyph,
                tone = account.tone,
                size = 42.dp,
                iconSize = 20.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!badgeLabel.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.primaryContainer)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = badgeLabel,
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.primary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                    Text(
                        text = account.profileName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
                if (account.subtitle.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surfaceContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = account.subtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = cs.onSurfaceVariant,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
            }

            val isNeg = account.currentBalanceCents < 0L
            val balText = buildString {
                if (isNeg) append('-')
                if (currencySymbol.isNotEmpty()) {
                    append(currencySymbol)
                    append(' ')
                }
                append(formatCentsGrouped(abs(account.currentBalanceCents)))
            }
            Text(
                text = balText,
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isNeg) cs.error else cs.onSurface,
                    fontFeatureSettings = TABULAR_NUMS,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            ChevronDownSmallIcon(tint = cs.onSurfaceVariant, size = 16.dp)
        }
    }
}

@Composable
private fun EditPenIcon(tint: Color) {
    Canvas(Modifier.size(16.dp)) {
        val u = size.width / 24f
        val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(12f * u, 20f * u), Offset(21f * u, 20f * u), stroke.width, StrokeCap.Round)
        val pen = Path().apply {
            moveTo(16.5f * u, 3.5f * u)
            lineTo(20.5f * u, 7.5f * u)
            lineTo(7f * u, 21f * u)
            lineTo(3f * u, 21f * u)
            lineTo(3f * u, 17f * u)
            close()
        }
        drawPath(pen, color = tint, style = stroke)
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun AddTransactionScreenPreview() {
    CentloreTheme {
        AddTransactionScreen(
            uiState = AddTransactionUiState(),
            onClose = {},
            onSelectKind = {},
            onAmountChanged = {},
            onSelectCategory = {},
            onNoteChanged = {},
            onSelectAccount = {},
            onSelectEvent = {},
            onSubmit = {},
        )
    }
}
