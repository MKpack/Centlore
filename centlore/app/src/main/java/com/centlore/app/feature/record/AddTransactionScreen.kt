package com.centlore.app.feature.record

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.model.formatPhotoCompactTimestamp
import com.centlore.app.core.model.formatPhotoDateTimeLabel
import com.centlore.app.core.designsystem.component.CentlorePhotoEditorDialog
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.PencilEditIcon
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.domain.model.MerchantProductRecord
import kotlinx.coroutines.launch
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CentloreMediaViewerDialog
import com.centlore.app.core.designsystem.component.ChevronDownSmallIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.CloseCrossIcon
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.GalleryPhotoIcon
import com.centlore.app.core.designsystem.component.LocalMediaThumbnail
import com.centlore.app.core.designsystem.component.MediaViewerItem
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.designsystem.component.dialog.AccountPickerBottomSheet
import com.centlore.app.core.designsystem.component.dialog.SelectEventBottomSheet
import com.centlore.app.core.designsystem.theme.CentloreTheme
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.model.Account
import com.centlore.app.core.locale.PresetTextLocalizer
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.feature.onboarding.accounts.SupportedCurrencyOptions
import com.centlore.app.feature.record.components.ShoppingItemizePage
import com.centlore.domain.model.TransactionItemRecord

// 09_记一笔（「默认极简 + 局部超细贴纸 + 细记粗统」版）：
// - 一级分类保持 12 支出 / 6 收入克制八瓣花盘，不选子类也可一步记账
// - 选中一级分类后按需滑出一行「二级细项 / 品牌贴纸」条（如饮品下展开康师傅冰红茶、瑞幸、奶茶等 + 常喝/常买）
// - 点选细项后备注留空即自动记为该细项名与专属贴纸，无需打字
@Composable
fun AddTransactionRoute(
    preselectedEventId: String?,
    onClose: () -> Unit,
    sessionKey: String = "default",
    headerDragModifier: Modifier = Modifier,
) {
    val viewModel: AddTransactionViewModel = hiltViewModel(
        key = "add_tx_${sessionKey}_${preselectedEventId.orEmpty()}",
    )
    LaunchedEffect(preselectedEventId) {
        viewModel.bindPreselectedEvent(preselectedEventId)
    }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    var pendingShoppingStep by remember(sessionKey) { mutableStateOf<SavedShoppingBill?>(null) }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(AddTransactionViewModel.MAX_MEDIA_COUNT),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.onAddPickedMedia(context, uris)
        }
    }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success: Boolean ->
        val captured = pendingCameraUri
        pendingCameraUri = null
        if (success && captured != null) {
            viewModel.onAddCapturedPhoto(captured)
        }
    }

    AnimatedContent(
        targetState = pendingShoppingStep,
        transitionSpec = {
            (slideInHorizontally(tween(260)) { it / 2 } + fadeIn(tween(220)))
                .togetherWith(slideOutHorizontally(tween(220)) { -it / 3 } + fadeOut(tween(180)))
        },
        label = "record_to_shopping_itemize",
    ) { savedShopping ->
        if (savedShopping != null) {
            val currencySymbol = SupportedCurrencyOptions.firstOrNull { it.code == uiState.currencyCode }?.symbol ?: "¥"
            ShoppingItemizePage(
                channelLabel = savedShopping.channelLabel,
                totalPaymentCents = savedShopping.amountCents,
                categories = uiState.allCategoryRecords,
                currencySymbol = currencySymbol.ifEmpty { "¥" },
                headerDragModifier = headerDragModifier,
                onSaveAndClose = { items ->
                    scope.launch {
                        if (items.isNotEmpty()) {
                            viewModel.saveShoppingItemsSuspend(savedShopping.txId, items)
                        }
                        onClose()
                    }
                },
            )
        } else {
            AddTransactionScreen(
                uiState = uiState,
                amountValue = viewModel.amountInput,
                noteValue = viewModel.noteInput,
                headerDragModifier = headerDragModifier,
                onClose = onClose,
                onSelectKind = viewModel::onSelectKind,
                onAmountChanged = viewModel::onAmountChanged,
                onSelectCategory = viewModel::onSelectCategory,
                onToggleSubCategory = viewModel::onToggleSubCategory,
                onToggleMerchantProduct = viewModel::onToggleMerchantProduct,
                onIncrementMerchantProduct = viewModel::onIncrementMerchantProduct,
                onDecrementMerchantProduct = viewModel::onDecrementMerchantProduct,
                onQuickAddMerchantProduct = viewModel::onQuickAddMerchantProduct,
                onNoteChanged = viewModel::onNoteChanged,
                onSelectAccount = viewModel::onSelectAccount,
                onSelectToAccount = viewModel::onSelectToAccount,
                onSwapTransferAccounts = viewModel::onSwapTransferAccounts,
                onSelectEvent = viewModel::onSelectEvent,
                onPickMediaClick = {
                    mediaPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                    )
                },
                onTakePhotoClick = {
                    val uri = viewModel.createPrivateCameraOutputUri()
                    if (uri != null) {
                        pendingCameraUri = uri
                        takePictureLauncher.launch(uri)
                    }
                },
                onEditMedia = { oldUri, newUri ->
                    viewModel.onReplaceMediaUri(oldUri, newUri)
                },
                onRemoveMedia = viewModel::onRemoveMedia,
                onSubmit = {
                    viewModel.onSubmit(
                        onValidationFailed = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onSaved = { savedTxId, isShopping, amountCents, catLabel ->
                            if (isShopping && savedTxId.isNotBlank()) {
                                pendingShoppingStep = SavedShoppingBill(
                                    txId = savedTxId,
                                    amountCents = amountCents,
                                    channelLabel = catLabel,
                                )
                            } else {
                                onClose()
                            }
                        },
                    )
                },
            )
        }
    }
}

private data class SavedShoppingBill(
    val txId: String,
    val amountCents: Long,
    val channelLabel: String,
)

@Composable
fun AddTransactionScreen(
    uiState: AddTransactionUiState,
    amountValue: String = "",
    noteValue: String = "",
    headerDragModifier: Modifier = Modifier,
    onClose: () -> Unit,
    onSelectKind: (TransactionKind) -> Unit,
    onAmountChanged: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleSubCategory: (String) -> Unit = {},
    onToggleMerchantProduct: (String) -> Unit = {},
    onIncrementMerchantProduct: (String) -> Unit = {},
    onDecrementMerchantProduct: (String) -> Unit = {},
    onQuickAddMerchantProduct: (merchantCategoryId: String, name: String, rawPrice: String) -> Unit = { _, _, _ -> },
    onNoteChanged: (String) -> Unit,
    onSelectAccount: (String) -> Unit,
    onSelectToAccount: (String) -> Unit = {},
    onSwapTransferAccounts: () -> Unit = {},
    onSelectEvent: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onApplyQuickTemplate: (amountText: String, targetCategoryNames: Set<String>, remark: String) -> Unit = { _, _, _ -> },
    onPickMediaClick: () -> Unit = {},
    onTakePhotoClick: () -> Unit = {},
    onEditMedia: (oldUri: Uri, newUri: Uri) -> Unit = { _, _ -> },
    onRemoveMedia: (Uri) -> Unit = {},
    onSubmit: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val currencySymbol = SupportedCurrencyOptions.firstOrNull { it.code == uiState.currencyCode }?.symbol ?: "¥"

    var eventMenuExpanded by remember { mutableStateOf(false) }
    var accountPickerMode by remember { mutableStateOf<AccountPickerTarget?>(null) }
    var pickedMediaViewerIndex by remember { mutableStateOf<Int?>(null) }
    var editingMediaUri by remember { mutableStateOf<Uri?>(null) }
    var showQuickAddProductDialog by remember { mutableStateOf(false) }

    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 6.dp)
            .centloreClearFocusOnTap(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = 20.dp,
                    shape = sheetShape,
                    ambientColor = Color.Black.copy(alpha = 0.22f),
                    spotColor = Color.Black.copy(alpha = 0.28f),
                )
                .clip(sheetShape)
                .background(cs.surface)
                .centloreImeAwareBottomPadding()
                .padding(horizontal = 20.dp),
        ) {
            // 顶部可下拉收起的圆润手柄与顶栏区域（由外层 RecordSheetOverlay 统一接管 1:1 跟手位移与底层 Tab 联动缩放）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(headerDragModifier),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .size(width = 38.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(cs.outlineVariant.copy(alpha = 0.85f)),
                )

                // 1. 顶栏
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 12.dp),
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
            }

            // 2. 主内容滚动区
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 2.1 M3E 金额大舞台
                val hasError = uiState.validationErrorRes != null
                val heroShape = RoundedCornerShape(28.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(heroShape)
                        .background(cs.primaryContainer)
                        .then(if (hasError) Modifier.border(1.5.dp, cs.error, heroShape) else Modifier)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 固定 26dp 顶行槽位：预留二级贴纸胶囊高度，点击任意贴纸时金额舞台与下方内容零抖动
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val kindLabelRes = when (uiState.kind) {
                            TransactionKind.EXPENSE -> R.string.record_amount_label_expense
                            TransactionKind.INCOME -> R.string.record_amount_label_income
                            TransactionKind.TRANSFER -> R.string.record_amount_label_transfer
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(kindLabelRes),
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.78f),
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            // 当已选二级贴纸时，在金额舞台左上呈现小巧已选贴纸胶囊
                            uiState.selectedSubCategory?.let { sub ->
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(cs.surface.copy(alpha = 0.8f))
                                        .padding(start = 4.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    CategoryStickerBadge(
                                        glyph = sub.glyph,
                                        tone = sub.tone,
                                        stickerKind = sub.stickerKind,
                                        stickerValue = sub.stickerValue,
                                        size = 20.dp,
                                        iconSize = 11.dp,
                                    )
                                    Text(
                                        text = PresetTextLocalizer.categoryName(sub.id, sub.name),
                                        style = TextStyle(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.primary,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            }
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

                // 2.2 一级分类网格 + 按需滑出的「二级细项 / 品牌贴纸」行（纯选不增，分类管理统一收口于「我与账户 → 分类管理」）
                if (uiState.kind != TransactionKind.TRANSFER) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.record_section_category),
                            modifier = Modifier.padding(horizontal = 2.dp),
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )

                        // 一级大类网格（默认极简，不增加额外步骤）
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(cs.surfaceContainerLow)
                                .padding(horizontal = 10.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            uiState.categories.chunked(4).forEach { rowEntries ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    rowEntries.forEach { cat ->
                                        val selected = cat.id == uiState.selectedCategoryId
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            CategoryStickerBadge(
                                                glyph = cat.glyph,
                                                tone = cat.tone,
                                                stickerKind = cat.stickerKind,
                                                stickerValue = cat.stickerValue,
                                                size = 48.dp,
                                                iconSize = 20.dp,
                                                selected = selected,
                                                onClick = {
                                                    focusManager.clearFocus()
                                                    onSelectCategory(cat.id)
                                                },
                                            )
                                            Text(
                                                text = PresetTextLocalizer.categoryName(cat.id, cat.name),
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
                                    }
                                    repeat(4 - rowEntries.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // 按需滑出的二级「品类通称 + 门店 / 品牌」贴纸区（缓存最近一次非空分组，消除高度抖动）
                        val activeParent = uiState.selectedCategory
                        val hasSubItems = activeParent != null && uiState.subCategories.isNotEmpty()
                        var cachedSubBundle by remember {
                            mutableStateOf(
                                if (activeParent != null && uiState.subCategories.isNotEmpty()) {
                                    Triple(
                                        PresetTextLocalizer.categoryName(activeParent.id, activeParent.name),
                                        uiState.genericSubCategories,
                                        uiState.merchantSubCategories,
                                    )
                                } else {
                                    null
                                },
                            )
                        }
                        if (activeParent != null && uiState.subCategories.isNotEmpty()) {
                            cachedSubBundle = Triple(
                                PresetTextLocalizer.categoryName(activeParent.id, activeParent.name),
                                uiState.genericSubCategories,
                                uiState.merchantSubCategories,
                            )
                        }

                        AnimatedVisibility(
                            visible = hasSubItems,
                            enter = expandVertically(
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                            ) + fadeIn(),
                            exit = shrinkVertically(
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow),
                            ) + fadeOut(),
                        ) {
                            cachedSubBundle?.let { (parentName, generics, merchants) ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(cs.surfaceContainerLow.copy(alpha = 0.85f))
                                        .border(1.dp, cs.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    val showBothGroups = generics.isNotEmpty() && merchants.isNotEmpty()
                                    if (generics.isNotEmpty()) {
                                        Text(
                                            text = if (showBothGroups) {
                                                stringResource(R.string.record_sub_group_generic_format, parentName)
                                            } else {
                                                stringResource(R.string.record_sub_bar_title_format, parentName)
                                            },
                                            style = TextStyle(
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onSurfaceVariant,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                        SubCategoryStickerRow(
                                            items = generics,
                                            selectedSubId = uiState.selectedSubCategoryId,
                                            onSelect = { id ->
                                                focusManager.clearFocus()
                                                onToggleSubCategory(id)
                                            },
                                        )
                                    }
                                    if (merchants.isNotEmpty()) {
                                        Text(
                                            text = if (showBothGroups) {
                                                stringResource(R.string.record_sub_group_merchant_format, parentName)
                                            } else {
                                                stringResource(R.string.record_sub_bar_title_format, parentName)
                                            },
                                            style = TextStyle(
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onSurfaceVariant,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                        SubCategoryStickerRow(
                                            items = merchants,
                                            selectedSubId = uiState.selectedSubCategoryId,
                                            onSelect = { id ->
                                                focusManager.clearFocus()
                                                onToggleSubCategory(id)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        // 第三层：选中「门店 / 品牌」后按需滑出该店商品菜单（例如 KFC -> 香辣鸡腿堡、薯条；可选点单 + 一键加新品）
                        val selectedMerchant = uiState.selectedSubCategory?.takeIf { it.isMerchant }
                        AnimatedVisibility(
                            visible = selectedMerchant != null,
                            enter = expandVertically(
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                            ) + fadeIn(),
                            exit = shrinkVertically(
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow),
                            ) + fadeOut(),
                        ) {
                            selectedMerchant?.let { merchant ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(cs.primaryContainer.copy(alpha = 0.36f))
                                        .border(1.dp, cs.primary.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.record_merchant_products_title_format,
                                                PresetTextLocalizer.categoryName(merchant.id, merchant.name),
                                            ),
                                            style = TextStyle(
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.primary,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                        val selectedCount = uiState.selectedProductQuantities.values.sum()
                                        if (selectedCount > 0) {
                                            Text(
                                                text = stringResource(R.string.record_merchant_products_selected_format, selectedCount),
                                                style = TextStyle(
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cs.primary,
                                                    fontFeatureSettings = TABULAR_NUMS,
                                                ),
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        uiState.merchantProducts.forEach { prod ->
                                            val qty = uiState.selectedProductQuantities[prod.id] ?: 0
                                            val active = qty > 0
                                            val chipShape = RoundedCornerShape(16.dp)
                                            Row(
                                                modifier = Modifier
                                                    .height(38.dp)
                                                    .clip(chipShape)
                                                    .background(if (active) cs.primary else cs.surface)
                                                    .border(
                                                        width = 1.dp,
                                                        color = if (active) cs.primary else cs.outlineVariant.copy(alpha = 0.5f),
                                                        shape = chipShape,
                                                    )
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        role = Role.Checkbox,
                                                        onClick = {
                                                            focusManager.clearFocus()
                                                            onToggleMerchantProduct(prod.id)
                                                        },
                                                    )
                                                    .padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                if (prod.stickerKind == "EMOJI_TEXT" && prod.stickerValue.isNotBlank()) {
                                                    Text(text = prod.stickerValue, fontSize = 14.sp)
                                                }
                                                Text(
                                                    text = PresetTextLocalizer.merchantProductName(prod.id, prod.name),
                                                    maxLines = 1,
                                                    style = TextStyle(
                                                        fontSize = 12.5.sp,
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (active) cs.onPrimary else cs.onSurface,
                                                    ),
                                                )
                                                if (!active && prod.defaultPriceCents != null && prod.defaultPriceCents!! > 0L) {
                                                    Text(
                                                        text = "${currencySymbol.ifEmpty { "¥" }}${formatCentsGrouped(prod.defaultPriceCents!!)}",
                                                        style = TextStyle(
                                                            fontSize = 11.sp,
                                                            color = cs.onSurfaceVariant,
                                                            fontFeatureSettings = TABULAR_NUMS,
                                                        ),
                                                    )
                                                }
                                                if (active) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(20.dp)
                                                                .clip(CircleShape)
                                                                .background(cs.onPrimary.copy(alpha = 0.2f))
                                                                .clickable(
                                                                    interactionSource = remember { MutableInteractionSource() },
                                                                    indication = null,
                                                                    onClick = { onDecrementMerchantProduct(prod.id) },
                                                                ),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            Text("-", color = cs.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                                        }
                                                        Text(
                                                            text = "$qty",
                                                            style = TextStyle(
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = cs.onPrimary,
                                                                fontFeatureSettings = TABULAR_NUMS,
                                                            ),
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .size(20.dp)
                                                                .clip(CircleShape)
                                                                .background(cs.onPrimary.copy(alpha = 0.2f))
                                                                .clickable(
                                                                    interactionSource = remember { MutableInteractionSource() },
                                                                    indication = null,
                                                                    onClick = { onIncrementMerchantProduct(prod.id) },
                                                                ),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            Text("+", color = cs.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // 「+ 添加新品」胶囊
                                        Row(
                                            modifier = Modifier
                                                .height(38.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(cs.surface)
                                                .border(1.dp, cs.primary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    role = Role.Button,
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        showQuickAddProductDialog = true
                                                    },
                                                )
                                                .padding(horizontal = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            PlusGlyphIcon(tint = cs.primary, size = 12.dp, strokeWidthDp = 2.2.dp)
                                            Text(
                                                text = stringResource(R.string.record_merchant_add_product_chip),
                                                style = TextStyle(
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cs.primary,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2.4 支付方式 / 账户选择卡片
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
                            onClick = {
                                focusManager.clearFocus()
                                accountPickerMode = AccountPickerTarget.TO
                            },
                        )
                    } else {
                        SelectedAccountCard(
                            badgeLabel = null,
                            account = uiState.selectedAccount,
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
                        val activeSubName = uiState.selectedSubCategory?.let {
                            PresetTextLocalizer.categoryName(it.id, it.name)
                        }
                        val dynamicNotePlaceholder = if (!activeSubName.isNullOrBlank()) {
                            stringResource(R.string.record_note_placeholder_sub_format, activeSubName)
                        } else {
                            stringResource(R.string.record_note_placeholder)
                        }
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
                                                text = dynamicNotePlaceholder,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (uiState.pickedMedia.size < AddTransactionViewModel.MAX_MEDIA_COUNT) {
                                val dashColor = cs.outline
                                // 直接拍照（存私有目录，绝不写入系统相册）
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
                                                onTakePhotoClick()
                                            },
                                        ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    RecordCameraOutlineIcon(tint = cs.primary, size = 22.dp)
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = stringResource(R.string.record_media_camera_label),
                                        style = TextStyle(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.primary,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }

                                // 从相册选取（自动读取照片原始拍摄日期时间）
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

                            uiState.pickedMedia.forEachIndexed { idx, item ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 86.dp, height = 76.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Image,
                                            onClick = { pickedMediaViewerIndex = idx },
                                        ),
                                ) {
                                    LocalMediaThumbnail(
                                        uri = item.uri,
                                        isVideo = item.isVideo,
                                        timestampLabel = formatPhotoCompactTimestamp(item.capturedAtEpochMs),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    // 左上角「编辑图片」裁剪按钮（支持对选取或拍摄的图片立即裁剪/旋转）
                                    if (!item.isVideo) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(4.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(cs.primary.copy(alpha = 0.88f))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    role = Role.Button,
                                                    onClick = { editingMediaUri = item.uri },
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            PencilEditIcon(tint = cs.onPrimary, size = 11.dp)
                                        }
                                    }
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

            // 3. 底部悬浮完成按钮（统一单按钮完成记账；若选中「购物」，完成后自动平滑跳转至「补充购物清单」第二页）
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

    pickedMediaViewerIndex?.let { startIdx ->
        CentloreMediaViewerDialog(
            items = uiState.pickedMedia.mapIndexed { idx, item ->
                MediaViewerItem(
                    id = "picked_$idx",
                    uri = item.uri,
                    isVideo = item.isVideo,
                    dateLabel = formatPhotoDateTimeLabel(item.capturedAtEpochMs),
                )
            },
            initialIndex = startIdx,
            onDismiss = { pickedMediaViewerIndex = null },
            onEditPhoto = { target ->
                val uri = target.uri ?: return@CentloreMediaViewerDialog
                pickedMediaViewerIndex = null
                editingMediaUri = uri
            },
        )
    }

    editingMediaUri?.let { targetUri ->
        CentlorePhotoEditorDialog(
            sourceUri = targetUri,
            onDismiss = { editingMediaUri = null },
            onEdited = { editedUri ->
                onEditMedia(targetUri, editedUri)
                editingMediaUri = null
            },
        )
    }

    if (eventMenuExpanded) {
        SelectEventBottomSheet(
            title = stringResource(R.string.select_event_default_title),
            events = uiState.allEvents,
            selectedEventId = uiState.selectedEventId,
            includeAllOption = false,
            allowCreate = false,
            onSelectEvent = { evId ->
                if (evId != null) onSelectEvent(evId)
                eventMenuExpanded = false
            },
            onCreateEvent = null,
            onDismiss = { eventMenuExpanded = false },
        )
    }

    if (showQuickAddProductDialog) {
        val activeMerchant = uiState.selectedSubCategory?.takeIf { it.isMerchant }
        if (activeMerchant != null) {
            QuickAddMerchantProductDialog(
                merchantName = activeMerchant.name,
                currencySymbol = currencySymbol.ifEmpty { "¥" },
                onDismiss = { showQuickAddProductDialog = false },
                onConfirm = { prodName, rawPrice ->
                    onQuickAddMerchantProduct(activeMerchant.id, prodName, rawPrice)
                    showQuickAddProductDialog = false
                },
            )
        }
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
}

private enum class AccountPickerTarget { FROM, TO }

@Composable
private fun SelectedAccountCard(
    badgeLabel: String?,
    account: Account?,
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

            ChevronDownSmallIcon(tint = cs.onSurfaceVariant, size = 16.dp)
        }
    }
}

@Composable
private fun SubCategoryStickerRow(
    items: List<RecordCategoryOption>,
    selectedSubId: String?,
    onSelect: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { sub ->
            val subSelected = sub.id == selectedSubId
            val chipShape = RoundedCornerShape(18.dp)
            Row(
                modifier = Modifier
                    .height(44.dp)
                    .clip(chipShape)
                    .background(if (subSelected) cs.primaryContainer else cs.surface)
                    .border(
                        width = if (subSelected) 1.5.dp else 1.dp,
                        color = if (subSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.5f),
                        shape = chipShape,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(sub.id) },
                    )
                    .padding(start = 6.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                CategoryStickerBadge(
                    glyph = sub.glyph,
                    tone = sub.tone,
                    stickerKind = sub.stickerKind,
                    stickerValue = sub.stickerValue,
                    size = 32.dp,
                    iconSize = 15.dp,
                    selected = subSelected,
                )
                Text(
                    text = PresetTextLocalizer.categoryName(sub.id, sub.name),
                    maxLines = 1,
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        fontWeight = if (subSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (subSelected) cs.primary else cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}

@Composable
private fun QuickAddMerchantProductDialog(
    merchantName: String,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, rawPrice: String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var nameInput by remember { mutableStateOf("") }
    var priceInput by remember { mutableStateOf("") }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(cs.surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.record_merchant_add_product_title_format, merchantName),
                style = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = cs.onSurface,
                ),
            )
            LabeledExpressiveInputField(
                label = stringResource(R.string.merchant_product_name_label),
                value = nameInput,
                onValueChange = { nameInput = it.take(20) },
                placeholder = stringResource(R.string.merchant_product_name_placeholder),
            )
            LabeledExpressiveInputField(
                label = stringResource(R.string.merchant_product_price_optional_label, currencySymbol),
                value = priceInput,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' }.take(9)
                    if (filtered.count { it == '.' } <= 1) priceInput = filtered
                },
                placeholder = "0.00",
                keyboardType = KeyboardType.Decimal,
            )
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
                    text = stringResource(R.string.merchant_product_add_confirm),
                    enabled = nameInput.trim().isNotEmpty(),
                    heightDp = 48,
                    modifier = Modifier.weight(1.4f),
                    onClick = { onConfirm(nameInput.trim(), priceInput.trim()) },
                )
            }
        }
    }
}

@Composable
private fun RecordCameraOutlineIcon(tint: Color, size: androidx.compose.ui.unit.Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val body = Path().apply {
            moveTo(4f * u, 8.2f * u)
            lineTo(7.4f * u, 8.2f * u)
            lineTo(9.1f * u, 5.6f * u)
            lineTo(14.9f * u, 5.6f * u)
            lineTo(16.6f * u, 8.2f * u)
            lineTo(20f * u, 8.2f * u)
            quadraticTo(21.4f * u, 8.2f * u, 21.4f * u, 9.6f * u)
            lineTo(21.4f * u, 17.8f * u)
            quadraticTo(21.4f * u, 19.2f * u, 20f * u, 19.2f * u)
            lineTo(4f * u, 19.2f * u)
            quadraticTo(2.6f * u, 19.2f * u, 2.6f * u, 17.8f * u)
            lineTo(2.6f * u, 9.6f * u)
            quadraticTo(2.6f * u, 8.2f * u, 4f * u, 8.2f * u)
            close()
        }
        drawPath(body, color = tint, style = stroke)
        drawCircle(
            color = tint,
            radius = 3.5f * u,
            center = Offset(12f * u, 13.7f * u),
            style = stroke,
        )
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
