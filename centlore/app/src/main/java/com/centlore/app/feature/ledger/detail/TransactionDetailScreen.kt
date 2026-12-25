package com.centlore.app.feature.ledger.detail

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreMediaViewerDialog
import com.centlore.app.core.designsystem.component.CentlorePhotoEditorDialog
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ExpressiveActionChip
import com.centlore.app.core.designsystem.component.ExpressiveActionChipStyle
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.GalleryPhotoIcon
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.LocalMediaThumbnail
import com.centlore.app.core.designsystem.component.MediaViewerItem
import com.centlore.app.core.designsystem.component.PencilEditIcon
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.component.TrashCanIcon
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.component.dialog.DeleteConfirmDialog
import com.centlore.app.core.designsystem.component.isVideoFilePath
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.locale.PresetTextLocalizer
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.core.model.formatPhotoCompactTimestamp
import com.centlore.app.core.model.formatPhotoDateTimeLabel
import com.centlore.app.feature.onboarding.accounts.SupportedCurrencyOptions
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.MediaPersistInput
import com.centlore.domain.model.MerchantProductRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.model.TransactionItemRecord
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

private const val DISCOUNT_ITEM_KEY = "__DISCOUNT__"

// 预留给后期「自定义账单卡片模板」的结构配置：
// 未来允许用户按账单类型/全局自定义显示哪些字段、是否默认展开小票清单、排序偏好及卡片风格
private data class ReceiptCardTemplateSpec(
    val showAccountTag: Boolean = true,
    val showCategoryTag: Boolean = true,
    val showEventTag: Boolean = true,
    val showNoteTag: Boolean = true,
    val expandItemsListByDefault: Boolean = false,
)

private enum class ReceiptItemsSortMode {
    ADDED_ORDER,
    PRICE_DESC,
}

@Composable
fun TransactionDetailRoute(
    txId: String,
    onBack: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenShoppingList: (String) -> Unit = {},
    vm: TransactionDetailViewModel = hiltViewModel(),
) {
    val uiState by vm.uiState.collectAsState()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    TransactionDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onOpenEvent = onOpenEvent,
        onOpenShoppingList = { onOpenShoppingList(txId) },
        onCreateCameraOutputUri = vm::createPrivateCameraCaptureUri,
        onExtractCaptureEpochMs = vm::extractCaptureEpochMs,
        onSaveAllEdits = { amountCents, note, items, addedMedia, pendingMenus ->
            vm.saveTransactionEdits(
                newAmountCents = amountCents,
                newNote = note,
                updatedItems = items,
                addedMediaInputs = addedMedia,
                pendingMenuProducts = pendingMenus,
            )
        },
        onDeleteAttachment = vm::deleteTransactionAttachment,
        onRequestDelete = { showDeleteConfirm = true },
    )

    val tx = uiState.transaction
    if (showDeleteConfirm && tx != null) {
        DeleteConfirmDialog(
            transaction = tx,
            onDismiss = { showDeleteConfirm = false },
            onConfirmDelete = {
                showDeleteConfirm = false
                vm.deleteCurrentTransaction()
                onBack()
            },
        )
    }
}

@Composable
fun TransactionDetailScreen(
    uiState: TransactionDetailUiState,
    onBack: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenShoppingList: () -> Unit = {},
    onCreateCameraOutputUri: () -> Uri? = { null },
    onExtractCaptureEpochMs: suspend (Uri, Boolean) -> Long = { _, _ -> System.currentTimeMillis() },
    onSaveAllEdits: (
        newAmountCents: Long,
        newNote: String,
        updatedItems: List<TransactionItemRecord>?,
        addedMediaInputs: List<MediaPersistInput>,
        pendingMenuProducts: List<Triple<String, String, Long?>>,
    ) -> Unit = { _, _, _, _, _ -> },
    onDeleteAttachment: (String, String?) -> Unit = { _, _ -> },
    onRequestDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tx = uiState.transaction
    val currencySymbol = SupportedCurrencyOptions.firstOrNull { it.code == uiState.currencyCode }?.symbol ?: "¥"
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var isEditing by remember { mutableStateOf(false) }
    var draftAmountCents by remember(tx?.amountCents, isEditing) {
        mutableStateOf(tx?.amountCents ?: 0L)
    }
    var draftNote by remember(tx?.note, isEditing) {
        mutableStateOf(tx?.note.orEmpty())
    }
    var draftAddedMedia by remember(isEditing) {
        mutableStateOf<List<MediaPersistInput>>(emptyList())
    }
    var draftItems by remember(uiState.items, isEditing) {
        mutableStateOf(uiState.items)
    }
    var pendingSaveMenuProducts by remember(isEditing) {
        mutableStateOf<List<Triple<String, String, Long?>>>(emptyList())
    }
    var showSaveConfirmDialog by remember { mutableStateOf(false) }
    var exitAfterSavePrompt by remember { mutableStateOf(false) }
    var showEditAmountSheet by remember { mutableStateOf(false) }
    var showEditNoteSheet by remember { mutableStateOf(false) }
    var showAddItemSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<TransactionItemRecord?>(null) }
    var showDiscountNoteSheet by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var editingPendingMediaUri by remember { mutableStateOf<Uri?>(null) }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val resolver = context.applicationContext.contentResolver
                val staged = uris.map { uri ->
                    val mime = resolver.getType(uri).orEmpty()
                    val isVideo = mime.startsWith("video/")
                    val ts = onExtractCaptureEpochMs(uri, isVideo)
                    MediaPersistInput(sourceUriString = uri.toString(), isVideo = isVideo, capturedAtEpochMs = ts)
                }
                draftAddedMedia = draftAddedMedia + staged
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success: Boolean ->
        val captured = pendingCameraUri
        pendingCameraUri = null
        if (success && captured != null) {
            draftAddedMedia = draftAddedMedia + MediaPersistInput(
                sourceUriString = captured.toString(),
                isVideo = false,
                capturedAtEpochMs = System.currentTimeMillis(),
            )
        }
    }

    fun launchPrivateCamera() {
        val uri = onCreateCameraOutputUri()
        if (uri != null) {
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }
    }

    fun launchMediaGallery() {
        mediaPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
        )
    }

    val activeItems = if (isEditing) draftItems else uiState.items
    val displayAmountCents = if (isEditing) draftAmountCents else (tx?.amountCents ?: 0L)
    val displayNote = if (isEditing) draftNote else (tx?.note.orEmpty())
    val hasItemsChanged = draftItems != uiState.items
    val hasDraftChanges = isEditing && tx != null && (
        draftAmountCents != tx.amountCents ||
            draftNote.trim() != tx.note.trim() ||
            draftAddedMedia.isNotEmpty() ||
            hasItemsChanged ||
            pendingSaveMenuProducts.isNotEmpty()
        )

    fun requestFinishEditing(leaveScreenAfter: Boolean = false) {
        if (!isEditing) {
            if (leaveScreenAfter) onBack()
            return
        }
        if (hasDraftChanges) {
            exitAfterSavePrompt = leaveScreenAfter
            showSaveConfirmDialog = true
        } else {
            isEditing = false
            if (leaveScreenAfter) onBack()
        }
    }

    BackHandler(enabled = isEditing) {
        requestFinishEditing(leaveScreenAfter = false)
    }

    val matchedCatTop = remember(uiState.categories, tx?.categoryId) {
        uiState.categories.firstOrNull { it.id == tx?.categoryId }
    }
    val isShoppingBillTop = tx != null && tx.kind == TransactionKind.EXPENSE && (
        tx.categoryId == "cat_shopping" ||
            matchedCatTop?.parentId == "cat_shopping" ||
            tx.parentCategoryName == "购物" ||
            tx.categoryName in setOf("购物", "超市日用", "网购快递", "京东", "淘宝", "拼多多")
        )
    val isMerchantBillTop = tx != null && tx.kind == TransactionKind.EXPENSE && (
        matchedCatTop?.isMerchant == true || uiState.merchantProducts.isNotEmpty()
        )
    val hasNormalItemsTop = activeItems.any { it.categoryId != DISCOUNT_ITEM_KEY }
    val useUnifiedReceiptLayout = isShoppingBillTop || isMerchantBillTop || hasNormalItemsTop
    val screenHorizontalPadding = if (useUnifiedReceiptLayout) 12.dp else 20.dp

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = screenHorizontalPadding),
        ) {
            // 顶栏（绝对居中标题 + 固定 76dp 宽「编辑 / 完成」占位，切换零抖动）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (useUnifiedReceiptLayout) 4.dp else 0.dp,
                        end = if (useUnifiedReceiptLayout) 4.dp else 0.dp,
                        top = 6.dp,
                        bottom = if (useUnifiedReceiptLayout) 10.dp else 16.dp,
                    ),
            ) {
                CircleIconButton(
                    onClick = {
                        if (isEditing) requestFinishEditing(leaveScreenAfter = true) else onBack()
                    },
                    contentDescription = stringResource(R.string.common_back),
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }
                Text(
                    text = stringResource(R.string.tx_detail_title),
                    modifier = Modifier.align(Alignment.Center),
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                if (tx != null) {
                    ExpressiveActionChip(
                        label = stringResource(if (isEditing) R.string.common_done_short else R.string.common_edit_short),
                        style = if (isEditing) ExpressiveActionChipStyle.TOP_BAR_PRIMARY else ExpressiveActionChipStyle.TOP_BAR_TONAL,
                        fixedWidth = 76.dp,
                        leadingIcon = if (!isEditing) {
                            { tint -> PencilEditIcon(tint = tint, size = 14.dp) }
                        } else {
                            null
                        },
                        onClick = {
                            if (isEditing) {
                                requestFinishEditing(leaveScreenAfter = false)
                            } else {
                                draftAmountCents = tx.amountCents
                                draftNote = tx.note
                                draftAddedMedia = emptyList()
                                draftItems = uiState.items
                                pendingSaveMenuProducts = emptyList()
                                isEditing = true
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }

            if (tx == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.tx_detail_not_found),
                        style = TextStyle(fontSize = 14.sp, color = cs.onSurfaceVariant),
                    )
                }
            } else {
                val isShoppingBill = isShoppingBillTop
                val isMerchantBill = isMerchantBillTop

                val normalItems = remember(activeItems) {
                    activeItems.filter { it.categoryId != DISCOUNT_ITEM_KEY }
                }
                val discountMetaItem = remember(activeItems) {
                    activeItems.firstOrNull { it.categoryId == DISCOUNT_ITEM_KEY }
                }
                var sortMode by remember { mutableStateOf(ReceiptItemsSortMode.ADDED_ORDER) }
                val sortedNormalItems = remember(normalItems, sortMode) {
                    when (sortMode) {
                        ReceiptItemsSortMode.ADDED_ORDER -> normalItems
                        ReceiptItemsSortMode.PRICE_DESC -> normalItems.sortedByDescending { it.subtotalCents }
                    }
                }

                val templateSpec = remember(useUnifiedReceiptLayout) {
                    ReceiptCardTemplateSpec(
                        expandItemsListByDefault = useUnifiedReceiptLayout,
                    )
                }

                val signedPrefix = when (tx.kind) {
                    TransactionKind.INCOME -> "+"
                    TransactionKind.EXPENSE -> "-"
                    TransactionKind.TRANSFER -> ""
                }
                val amountText = buildString {
                    append(signedPrefix)
                    if (currencySymbol.isNotEmpty()) {
                        append(currencySymbol)
                        append(' ')
                    }
                    append(formatCentsGrouped(displayAmountCents))
                }
                val categoryDisplay = if (tx.parentCategoryName.isNotBlank() && tx.parentCategoryName != tx.categoryName) {
                    "${tx.parentCategoryName} · ${tx.categoryName}"
                } else {
                    tx.categoryName
                }
                val detailTimeText = if (tx.timestampEpochMs > 0L) {
                    formatPhotoDateTimeLabel(tx.timestampEpochMs)
                } else {
                    "${tx.dateGroupLabel} ${tx.timeOrDateLabel}".trim()
                }

                val viewerItems = remember(uiState.attachments, tx, amountText, displayNote) {
                    uiState.attachments.map { att ->
                        val f = java.io.File(context.filesDir, att.relativePath)
                        MediaViewerItem(
                            id = att.id,
                            file = f.takeIf { it.exists() },
                            isVideo = att.caption.equals("VIDEO", ignoreCase = true) ||
                                isVideoFilePath(att.relativePath),
                            title = displayNote.trim(),
                            dateLabel = formatPhotoDateTimeLabel(att.createdAtEpochMs),
                            amountLabel = amountText,
                            glyph = tx.glyph,
                            tone = tx.tone,
                            stickerKind = tx.stickerKind,
                            stickerValue = tx.stickerValue,
                            transactionId = tx.id,
                            relativePath = att.relativePath,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(top = if (useUnifiedReceiptLayout) 2.dp else 6.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (useUnifiedReceiptLayout) {
                        // =========================================================
                        // 模式 B（仅购物 & 实体店账单）：大尺寸一体化大组件
                        // - 顶部：大尺寸分体双栏（右侧每项信息独占一行）
                        // - 中间：宽幅小票（编辑态将「+ 添加商品」置于最后一条商品下方）
                        // - 底部：同容器内大缩略图「关联影像」
                        // =========================================================
                        UnifiedTransactionReceiptCard(
                            tx = tx,
                            effectiveAmountCents = displayAmountCents,
                            effectiveNote = displayNote,
                            amountText = amountText,
                            categoryDisplay = categoryDisplay,
                            eventName = uiState.eventName,
                            detailTimeText = detailTimeText,
                            currencySymbol = currencySymbol,
                            isShoppingBill = isShoppingBill,
                            isMerchantBill = isMerchantBill,
                            isEditing = isEditing,
                            templateSpec = templateSpec,
                            normalItems = sortedNormalItems,
                            sortMode = sortMode,
                            discountNote = discountMetaItem?.note.orEmpty(),
                            attachments = uiState.attachments,
                            stagedMedia = draftAddedMedia,
                            onToggleSortMode = {
                                sortMode = if (sortMode == ReceiptItemsSortMode.ADDED_ORDER) {
                                    ReceiptItemsSortMode.PRICE_DESC
                                } else {
                                    ReceiptItemsSortMode.ADDED_ORDER
                                }
                            },
                            onOpenEvent = { onOpenEvent(tx.eventId) },
                            onEditAmountClick = { if (isEditing) showEditAmountSheet = true },
                            onEditNoteClick = { if (isEditing) showEditNoteSheet = true },
                            onAddItemClick = { showAddItemSheet = true },
                            onEditItemClick = { if (isEditing) editingItem = it },
                            onDeleteItemClick = { itemToDelete ->
                                draftItems = draftItems.filterNot { it.id == itemToDelete.id }
                            },
                            onEditDiscountClick = { if (isEditing) showDiscountNoteSheet = true },
                            onPhotoClick = { idx -> viewerIndex = idx },
                            onTakePhotoClick = ::launchPrivateCamera,
                            onPickPhotoClick = ::launchMediaGallery,
                            onEditStagedMediaClick = { req ->
                                if (!req.isVideo) editingPendingMediaUri = Uri.parse(req.sourceUriString)
                            },
                            onRemoveStagedMediaClick = { req ->
                                draftAddedMedia = draftAddedMedia.filterNot { it.sourceUriString == req.sourceUriString }
                            },
                        )
                    } else {
                        // =========================================================
                        // 模式 A（普通单笔账单，完全还原经典布局）：
                        // 上：价格+图标大卡 | 中：连续分组基础信息 | 下：关联影像
                        // =========================================================
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(cs.primaryContainer)
                                .padding(horizontal = 22.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CategoryStickerBadge(
                                glyph = tx.glyph,
                                tone = tx.tone,
                                stickerKind = tx.stickerKind,
                                stickerValue = tx.stickerValue,
                                size = 58.dp,
                                iconSize = 24.dp,
                            )
                            Text(
                                text = tx.categoryName.ifBlank { tx.title },
                                style = TextStyle(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cs.onPrimaryContainer,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .then(
                                        if (isEditing) {
                                            Modifier
                                                .background(cs.surface.copy(alpha = 0.56f))
                                                .border(1.dp, cs.primary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    role = Role.Button,
                                                    onClick = { showEditAmountSheet = true },
                                                )
                                                .padding(horizontal = 14.dp, vertical = 4.dp)
                                        } else {
                                            Modifier
                                        },
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = amountText,
                                    style = TextStyle(
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-1.0).sp,
                                        color = if (tx.kind == TransactionKind.INCOME) cs.primary else cs.onPrimaryContainer,
                                        fontFeatureSettings = TABULAR_NUMS,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                if (isEditing) {
                                    PencilEditIcon(tint = cs.primary, size = 16.dp)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(cs.surface.copy(alpha = 0.72f))
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = stringResource(tx.kind.labelRes),
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }

                        // 账单基础元数据（连续分组）
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = stringResource(R.string.tx_detail_section_info),
                                modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
                                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                            )
                            val rows = listOf(
                                Triple(stringResource(R.string.tx_detail_field_account), tx.accountName, null as (() -> Unit)?),
                                Triple(stringResource(R.string.tx_detail_field_category), categoryDisplay, null),
                                Triple(stringResource(R.string.tx_detail_field_event), uiState.eventName, { onOpenEvent(tx.eventId) }),
                                Triple(stringResource(R.string.tx_detail_field_time), detailTimeText, null),
                                Triple(
                                    stringResource(R.string.tx_detail_field_note),
                                    displayNote.ifBlank { stringResource(R.string.tx_detail_no_note) },
                                    if (isEditing) ({ showEditNoteSheet = true }) else null,
                                ),
                            )
                            rows.forEachIndexed { idx, (label, value, clickAction) ->
                                val rowShape = contiguousGroupItemShape(idx, rows.size)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(rowShape)
                                        .background(cs.surfaceContainerLow)
                                        .then(
                                            if (clickAction != null) {
                                                Modifier.clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    role = Role.Button,
                                                    onClick = clickAction,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = label,
                                        style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant),
                                    )
                                    Text(
                                        text = if (clickAction != null) "$value ›" else value,
                                        style = TextStyle(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (clickAction != null) cs.primary else cs.onSurface,
                                        ),
                                    )
                                }
                            }
                        }

                        // 关联影像（普通账单独立块，编辑态支持拍照 / 从相册添加备注图片并裁剪）
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.tx_detail_section_photos),
                                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                                )
                                if (isEditing) {
                                    PhotoAddActionRow(
                                        onTakePhoto = ::launchPrivateCamera,
                                        onPickPhoto = ::launchMediaGallery,
                                    )
                                }
                            }
                            if (uiState.attachments.isEmpty() && draftAddedMedia.isEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(cs.surfaceContainerLow)
                                        .then(
                                            if (isEditing) {
                                                Modifier.clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    role = Role.Button,
                                                    onClick = ::launchMediaGallery,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(horizontal = 16.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    GalleryPhotoIcon(tint = if (isEditing) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.7f), size = 18.dp)
                                    Text(
                                        text = stringResource(
                                            if (isEditing) R.string.tx_detail_add_photos_hint else R.string.tx_detail_no_photos,
                                        ),
                                        style = TextStyle(
                                            fontSize = 12.5.sp,
                                            color = if (isEditing) cs.primary else cs.onSurfaceVariant,
                                            fontWeight = if (isEditing) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    uiState.attachments.forEachIndexed { idx, att ->
                                        val localFile = remember(att.relativePath) {
                                            java.io.File(context.filesDir, att.relativePath)
                                        }
                                        val isVideo = att.caption.equals("VIDEO", ignoreCase = true) ||
                                            isVideoFilePath(att.relativePath)
                                        Box(
                                            modifier = Modifier
                                                .size(104.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    role = Role.Image,
                                                    onClick = { viewerIndex = idx },
                                                ),
                                        ) {
                                            if (localFile.exists()) {
                                                LocalMediaThumbnail(
                                                    file = localFile,
                                                    isVideo = isVideo,
                                                    timestampLabel = formatPhotoCompactTimestamp(att.createdAtEpochMs),
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(cs.primary.copy(alpha = 0.65f), cs.primaryContainer),
                                                            ),
                                                        )
                                                        .padding(10.dp),
                                                ) {
                                                    Text(
                                                        text = att.caption.ifBlank { "#${idx + 1}" },
                                                        modifier = Modifier.align(Alignment.BottomStart),
                                                        style = TextStyle(
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = Color.White,
                                                        ),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    draftAddedMedia.forEach { req ->
                                        StagedMediaThumbTile(
                                            req = req,
                                            sizeDp = 104.dp,
                                            onEdit = {
                                                if (!req.isVideo) editingPendingMediaUri = Uri.parse(req.sourceUriString)
                                            },
                                            onRemove = {
                                                draftAddedMedia = draftAddedMedia.filterNot { it.sourceUriString == req.sourceUriString }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 仅在点击「编辑」后展示隐藏的删除账单入口
                    AnimatedVisibility(visible = isEditing) {
                        val delInteraction = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .centlorePressScale(delInteraction)
                                .clip(CircleShape)
                                .background(cs.errorContainer)
                                .border(1.dp, cs.error.copy(alpha = 0.24f), CircleShape)
                                .clickable(
                                    interactionSource = delInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onRequestDelete,
                                ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TrashCanIcon(tint = cs.error, size = 16.dp)
                            Text(
                                text = stringResource(R.string.tx_detail_delete_bill_btn),
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.error,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                }

                viewerIndex?.let { startIdx ->
                    if (viewerItems.isNotEmpty()) {
                        CentloreMediaViewerDialog(
                            items = viewerItems,
                            initialIndex = startIdx.coerceIn(0, viewerItems.lastIndex),
                            onDismiss = { viewerIndex = null },
                            onDeleteBillAttachment = { attId, relPath ->
                                onDeleteAttachment(attId, relPath)
                            },
                        )
                    }
                }

                // 新增 / 编辑小票商品抽屉（门店支持一键点选常点菜单，购物支持选种类）
                if (showAddItemSheet || editingItem != null) {
                    val level1ExpenseCats = remember(uiState.categories) {
                        uiState.categories.filter {
                            !it.isArchived && !it.isSubCategory && it.kind == DomainTransactionKind.EXPENSE
                        }
                    }
                    ReceiptItemEditorSheet(
                        transaction = tx,
                        isShoppingBill = isShoppingBill,
                        isMerchantBill = isMerchantBill,
                        currencySymbol = currencySymbol,
                        editingItem = editingItem,
                        merchantProducts = uiState.merchantProducts,
                        expenseCategories = level1ExpenseCats,
                        onDismiss = {
                            showAddItemSheet = false
                            editingItem = null
                        },
                        onConfirm = { newItem, alsoSaveToMenu ->
                            val updatedList = if (editingItem != null) {
                                draftItems.map { if (it.id == editingItem!!.id) newItem else it }
                            } else {
                                draftItems + newItem
                            }
                            draftItems = updatedList
                            if (alsoSaveToMenu && isMerchantBill && tx.categoryId.isNotBlank()) {
                                val exists = uiState.merchantProducts.any {
                                    it.name.equals(newItem.name, ignoreCase = true)
                                } || pendingSaveMenuProducts.any {
                                    it.second.equals(newItem.name, ignoreCase = true)
                                }
                                if (!exists) {
                                    pendingSaveMenuProducts = pendingSaveMenuProducts + Triple(
                                        tx.categoryId,
                                        newItem.name,
                                        newItem.unitPriceCents.takeIf { it > 0L },
                                    )
                                }
                            }
                            showAddItemSheet = false
                            editingItem = null
                        },
                    )
                }

                // 优惠说明编辑抽屉（编辑态仅写入草稿，点「完成」确认后才落库）
                if (showDiscountNoteSheet) {
                    val itemsSum = normalItems.sumOf { it.subtotalCents }
                    val diffCents = displayAmountCents - itemsSum
                    ReceiptDiscountNoteSheet(
                        currencySymbol = currencySymbol,
                        totalCents = displayAmountCents,
                        itemsSumCents = itemsSum,
                        discountOrDiffCents = diffCents,
                        initialNote = discountMetaItem?.note.orEmpty(),
                        onDismiss = { showDiscountNoteSheet = false },
                        onSaveNote = { noteText ->
                            val cleaned = noteText.trim()
                            val withoutOld = draftItems.filterNot { it.categoryId == DISCOUNT_ITEM_KEY }
                            val next = if (cleaned.isEmpty()) {
                                withoutOld
                            } else {
                                withoutOld + TransactionItemRecord(
                                    id = discountMetaItem?.id ?: "item_disc_${UUID.randomUUID()}",
                                    transactionId = tx.id,
                                    name = "优惠",
                                    quantity = 1,
                                    unitPriceCents = 0L,
                                    subtotalCents = 0L,
                                    note = cleaned,
                                    categoryId = DISCOUNT_ITEM_KEY,
                                    categoryName = "优惠",
                                    statsGroup = "",
                                    glyphKey = "SPARKLE_STAR",
                                    toneKey = "PRIMARY_CONTAINER",
                                )
                            }
                            draftItems = next
                            showDiscountNoteSheet = false
                        },
                    )
                }

                // 编辑账单价格抽屉（任何账单均支持修改价格，确认保存后自动同步差额至账户余额）
                if (showEditAmountSheet) {
                    EditTransactionAmountSheet(
                        currencySymbol = currencySymbol,
                        initialAmountCents = draftAmountCents,
                        onDismiss = { showEditAmountSheet = false },
                        onConfirm = { newCents ->
                            draftAmountCents = newCents
                            showEditAmountSheet = false
                        },
                    )
                }

                // 编辑账单备注抽屉
                if (showEditNoteSheet) {
                    EditTransactionNoteSheet(
                        initialNote = draftNote,
                        onDismiss = { showEditNoteSheet = false },
                        onConfirm = { newNote ->
                            draftNote = newNote
                            showEditNoteSheet = false
                        },
                    )
                }

                // 待添加照片裁剪编辑器
                editingPendingMediaUri?.let { targetUri ->
                    val targetStr = targetUri.toString()
                    CentlorePhotoEditorDialog(
                        sourceUri = targetUri,
                        onDismiss = { editingPendingMediaUri = null },
                        onEdited = { editedUri ->
                            draftAddedMedia = draftAddedMedia.map { req ->
                                if (req.sourceUriString == targetStr) {
                                    req.copy(sourceUriString = editedUri.toString())
                                } else {
                                    req
                                }
                            }
                            editingPendingMediaUri = null
                        },
                    )
                }

                // 编辑完成确认弹窗：确定才真正写入数据库，取消则还原为编辑前的内容
                if (showSaveConfirmDialog) {
                    AlertDialog(
                        onDismissRequest = { showSaveConfirmDialog = false },
                        containerColor = cs.surface,
                        shape = RoundedCornerShape(26.dp),
                        title = {
                            Text(
                                text = stringResource(R.string.tx_detail_save_confirm_title),
                                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Black, color = cs.onSurface),
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.tx_detail_save_confirm_message),
                                style = TextStyle(fontSize = 13.5.sp, color = cs.onSurfaceVariant, lineHeight = 20.sp),
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showSaveConfirmDialog = false
                                    onSaveAllEdits(
                                        draftAmountCents,
                                        draftNote,
                                        if (hasItemsChanged) draftItems else null,
                                        draftAddedMedia,
                                        pendingSaveMenuProducts,
                                    )
                                    draftAddedMedia = emptyList()
                                    pendingSaveMenuProducts = emptyList()
                                    isEditing = false
                                    if (exitAfterSavePrompt) onBack()
                                },
                            ) {
                                Text(
                                    text = stringResource(R.string.tx_detail_save_confirm_ok),
                                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.primary),
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showSaveConfirmDialog = false
                                    draftAmountCents = tx.amountCents
                                    draftNote = tx.note
                                    draftAddedMedia = emptyList()
                                    draftItems = uiState.items
                                    pendingSaveMenuProducts = emptyList()
                                    isEditing = false
                                    if (exitAfterSavePrompt) onBack()
                                },
                            ) {
                                Text(
                                    text = stringResource(R.string.tx_detail_save_confirm_discard),
                                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant),
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun UnifiedTransactionReceiptCard(
    tx: Transaction,
    effectiveAmountCents: Long,
    effectiveNote: String,
    amountText: String,
    categoryDisplay: String,
    eventName: String,
    detailTimeText: String,
    currencySymbol: String,
    isShoppingBill: Boolean,
    isMerchantBill: Boolean,
    isEditing: Boolean,
    templateSpec: ReceiptCardTemplateSpec,
    normalItems: List<TransactionItemRecord>,
    sortMode: ReceiptItemsSortMode,
    discountNote: String,
    attachments: List<TransactionAttachmentRecord>,
    stagedMedia: List<MediaPersistInput>,
    onToggleSortMode: () -> Unit,
    onOpenEvent: () -> Unit,
    onEditAmountClick: () -> Unit,
    onEditNoteClick: () -> Unit,
    onAddItemClick: () -> Unit,
    onEditItemClick: (TransactionItemRecord) -> Unit,
    onDeleteItemClick: (TransactionItemRecord) -> Unit,
    onEditDiscountClick: () -> Unit,
    onPhotoClick: (Int) -> Unit,
    onTakePhotoClick: () -> Unit,
    onPickPhotoClick: () -> Unit,
    onEditStagedMediaClick: (MediaPersistInput) -> Unit,
    onRemoveStagedMediaClick: (MediaPersistInput) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val sym = currencySymbol.ifEmpty { "¥" }
    val itemsSumCents = normalItems.sumOf { it.subtotalCents }
    // 恒等核算：总金额 = 已填商品小计 + 优惠（未填任何商品时直接算在优惠行）
    val discountOrDiffCents = effectiveAmountCents - itemsSumCents

    val listTitle = when {
        isMerchantBill -> stringResource(R.string.tx_detail_receipt_merchant_title)
        isShoppingBill -> stringResource(R.string.tx_detail_receipt_shopping_title)
        else -> stringResource(R.string.tx_detail_receipt_generic_title)
    }

    val dashColor = cs.outlineVariant.copy(alpha = 0.72f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(cs.surfaceContainerLow)
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.42f), RoundedCornerShape(26.dp)),
    ) {
        // =============================================================
        // 1) 头部：大尺寸连接分体双栏条（右侧每项基础信息独占一行，更舒展清晰）
        // =============================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)
                .height(IntrinsicSize.Min)
                .heightIn(min = 148.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // 左块（外圆角大，右侧贴缝近直角；编辑态点击金额可直接改价）
            Column(
                modifier = Modifier
                    .weight(0.35f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 3.dp, bottomEnd = 3.dp))
                    .background(cs.primaryContainer)
                    .then(
                        if (isEditing) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onEditAmountClick,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CategoryStickerBadge(
                    glyph = tx.glyph,
                    tone = tx.tone,
                    stickerKind = tx.stickerKind,
                    stickerValue = tx.stickerValue,
                    size = 42.dp,
                    iconSize = 18.dp,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .then(
                            if (isEditing) {
                                Modifier
                                    .background(cs.surface.copy(alpha = 0.56f))
                                    .border(1.dp, cs.primary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            } else {
                                Modifier
                            },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = amountText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.5).sp,
                            color = if (tx.kind == TransactionKind.INCOME) cs.primary else cs.onPrimaryContainer,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    if (isEditing) {
                        PencilEditIcon(tint = cs.primary, size = 12.dp)
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = tx.categoryName.ifBlank { tx.title },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onPrimaryContainer.copy(alpha = 0.82f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surface.copy(alpha = 0.78f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = stringResource(tx.kind.labelRes),
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            // 右块（每项账单信息严格独占一行，左右对齐、字号更大更易读）
            Column(
                modifier = Modifier
                    .weight(0.65f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 20.dp, bottomEnd = 20.dp))
                    .background(cs.primaryContainer)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                if (templateSpec.showAccountTag) {
                    SplitHeaderInfoPair(
                        label = stringResource(R.string.tx_detail_field_account),
                        value = tx.accountName,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (templateSpec.showCategoryTag) {
                    SplitHeaderInfoPair(
                        label = stringResource(R.string.tx_detail_field_category),
                        value = categoryDisplay,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (templateSpec.showEventTag) {
                    SplitHeaderInfoPair(
                        label = stringResource(R.string.tx_detail_field_event),
                        value = "$eventName ›",
                        isAccent = true,
                        onClick = onOpenEvent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                SplitHeaderInfoPair(
                    label = stringResource(R.string.tx_detail_field_time),
                    value = detailTimeText,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (templateSpec.showNoteTag) {
                    SplitHeaderInfoPair(
                        label = stringResource(R.string.tx_detail_field_note),
                        value = if (isEditing) {
                            "${effectiveNote.ifBlank { stringResource(R.string.tx_detail_no_note) }} ✎"
                        } else {
                            effectiveNote.ifBlank { stringResource(R.string.tx_detail_no_note) }
                        },
                        isAccent = isEditing,
                        onClick = if (isEditing) onEditNoteClick else null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // 小票虚线分隔（头部 -> 中间宽幅小票）
        ReceiptDashedDivider(color = dashColor)

        // =============================================================
        // 2) 中间：宽幅小票清单卡（减小左右与顶部留白，放大内容可视面积）
        //    编辑态将「+ 添加商品」置于最后一条商品下方，顶部零多余按钮
        // =============================================================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(cs.surface)
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.34f), RoundedCornerShape(18.dp)),
        ) {
            // 小票标题条（仅标题 + 件数 + 可选排序）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = listTitle,
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surfaceContainerLow)
                            .padding(horizontal = 8.dp, vertical = 2.5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.tx_detail_receipt_count_format, normalItems.size),
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurfaceVariant,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }

                if (normalItems.size > 1) {
                    ExpressiveActionChip(
                        label = stringResource(
                            if (sortMode == ReceiptItemsSortMode.ADDED_ORDER) {
                                R.string.tx_detail_receipt_sort_added
                            } else {
                                R.string.tx_detail_receipt_sort_price
                            },
                        ),
                        style = ExpressiveActionChipStyle.SECONDARY_NAV,
                        onClick = onToggleSortMode,
                    )
                }
            }

            // 3 列表头：商品 | 数量 | 价格
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.surfaceContainerLow.copy(alpha = 0.72f))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.tx_detail_receipt_col_item),
                    modifier = Modifier.weight(1f),
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = stringResource(R.string.tx_detail_receipt_col_qty),
                    modifier = Modifier.width(46.dp),
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = stringResource(R.string.tx_detail_receipt_col_price),
                    modifier = Modifier.width(80.dp),
                    textAlign = TextAlign.End,
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                if (isEditing) {
                    Spacer(Modifier.width(28.dp))
                }
            }

            // 商品列表项
            if (normalItems.isEmpty() && !isEditing) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.tx_detail_receipt_empty_hint),
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = cs.onSurfaceVariant,
                            lineHeight = 17.sp,
                        ),
                    )
                }
            } else {
                normalItems.forEachIndexed { idx, item ->
                    if (idx > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .height(0.6.dp)
                                .background(cs.outlineVariant.copy(alpha = 0.4f)),
                        )
                    }
                    val itemGlyph = runCatching { GlyphKind.valueOf(item.glyphKey) }.getOrDefault(GlyphKind.SHOPPING_BAG)
                    val itemTone = runCatching { FlowerSemanticTone.valueOf(item.toneKey) }
                        .getOrDefault(FlowerSemanticTone.SHOPPING_AMBER)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isEditing) {
                                    Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { onEditItemClick(item) },
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CategoryStickerBadge(
                                glyph = itemGlyph,
                                tone = itemTone,
                                stickerKind = item.stickerKind,
                                stickerValue = item.stickerValue,
                                size = 28.dp,
                                iconSize = 13.dp,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = PresetTextLocalizer.merchantProductName(item.productId, item.name),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSurface,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                if (item.categoryName.isNotBlank() && item.categoryName != tx.categoryName) {
                                    Text(
                                        text = PresetTextLocalizer.categoryName(item.categoryId, item.categoryName),
                                        maxLines = 1,
                                        style = TextStyle(
                                            fontSize = 10.5.sp,
                                            color = cs.onSurfaceVariant,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            }
                        }
                        Text(
                            text = "×${item.quantity}",
                            modifier = Modifier.width(46.dp),
                            textAlign = TextAlign.Center,
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Text(
                            text = "$sym${formatCentsGrouped(item.subtotalCents)}",
                            modifier = Modifier.width(80.dp),
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            style = TextStyle(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        if (isEditing) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(cs.errorContainer.copy(alpha = 0.72f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { onDeleteItemClick(item) },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                TrashCanIcon(tint = cs.error, size = 11.dp)
                            }
                        }
                    }
                }
            }

            // 编辑态：把「+ 添加商品」放在商品栏最后一条商品的正下方，紧接优惠行之上
            AnimatedVisibility(visible = isEditing) {
                val addRowInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .centlorePressScale(addRowInteraction, pressedScale = 0.985f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.primary)
                        .clickable(
                            interactionSource = addRowInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onAddItemClick,
                        )
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlusGlyphIcon(tint = cs.onPrimary, size = 14.dp, strokeWidthDp = 2.5.dp)
                    Text(
                        text = stringResource(R.string.tx_detail_receipt_add_item_btn).removePrefix("+ ").removePrefix("+"),
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            // 清单最后一项：优惠行
            val discountTitle = when {
                discountNote.isNotBlank() -> stringResource(R.string.tx_detail_receipt_discount_with_note_format, discountNote)
                else -> stringResource(R.string.tx_detail_receipt_discount_short)
            }
            val discountSign = when {
                discountOrDiffCents < 0L -> "-"
                discountOrDiffCents > 0L -> "+"
                else -> ""
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.primaryContainer.copy(alpha = 0.36f))
                    .then(
                        if (isEditing) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onEditDiscountClick,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = discountTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimaryContainer,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    if (isEditing) {
                        Text(
                            text = stringResource(R.string.tx_detail_receipt_discount_edit_tag),
                            style = TextStyle(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.primary,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
                Text(
                    text = "—",
                    modifier = Modifier.width(46.dp),
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = "$discountSign$sym${formatCentsGrouped(abs(discountOrDiffCents))}",
                    modifier = Modifier.width(80.dp),
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.primary,
                        fontFeatureSettings = TABULAR_NUMS,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                if (isEditing) {
                    Spacer(Modifier.width(24.dp))
                }
            }

            // 底部精简合计公式行
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.tx_detail_receipt_subtotal_formula_format,
                        "$sym${formatCentsGrouped(itemsSumCents)}",
                        "$discountSign$sym${formatCentsGrouped(abs(discountOrDiffCents))}",
                    ),
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        color = cs.onSurfaceVariant,
                        fontFeatureSettings = TABULAR_NUMS,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = "${stringResource(R.string.tx_detail_receipt_total_label)} $sym${formatCentsGrouped(effectiveAmountCents)}",
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        fontFeatureSettings = TABULAR_NUMS,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }

        // 小票虚线分隔（中间小票 -> 底部关联影像）
        ReceiptDashedDivider(color = dashColor)

        // =============================================================
        // 3) 底部：大尺寸关联影像区（紧贴小边距，放大缩略图占比）
        // =============================================================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.tx_detail_section_photos),
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    val totalPhotoCount = attachments.size + stagedMedia.size
                    if (totalPhotoCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surface)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "$totalPhotoCount",
                                style = TextStyle(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurfaceVariant,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                }
                if (isEditing) {
                    PhotoAddActionRow(
                        onTakePhoto = onTakePhotoClick,
                        onPickPhoto = onPickPhotoClick,
                    )
                }
            }

            if (attachments.isEmpty() && stagedMedia.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cs.surface.copy(alpha = 0.78f))
                        .then(
                            if (isEditing) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onPickPhotoClick,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GalleryPhotoIcon(
                        tint = if (isEditing) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.65f),
                        size = 17.dp,
                    )
                    Text(
                        text = stringResource(
                            if (isEditing) R.string.tx_detail_add_photos_hint else R.string.tx_detail_no_photos,
                        ),
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = if (isEditing) cs.primary else cs.onSurfaceVariant,
                            fontWeight = if (isEditing) FontWeight.SemiBold else FontWeight.Normal,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    attachments.forEachIndexed { idx, att ->
                        val localFile = remember(att.relativePath) {
                            java.io.File(context.filesDir, att.relativePath)
                        }
                        val isVideo = att.caption.equals("VIDEO", ignoreCase = true) ||
                            isVideoFilePath(att.relativePath)
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Image,
                                    onClick = { onPhotoClick(idx) },
                                ),
                        ) {
                            if (localFile.exists()) {
                                LocalMediaThumbnail(
                                    file = localFile,
                                    isVideo = isVideo,
                                    timestampLabel = formatPhotoCompactTimestamp(att.createdAtEpochMs),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(cs.primary.copy(alpha = 0.65f), cs.primaryContainer),
                                            ),
                                        )
                                        .padding(8.dp),
                                ) {
                                    Text(
                                        text = att.caption.ifBlank { "#${idx + 1}" },
                                        modifier = Modifier.align(Alignment.BottomStart),
                                        style = TextStyle(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                    stagedMedia.forEach { req ->
                        StagedMediaThumbTile(
                            req = req,
                            sizeDp = 96.dp,
                            onEdit = { onEditStagedMediaClick(req) },
                            onRemove = { onRemoveStagedMediaClick(req) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptDashedDivider(color: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(1.dp),
    ) {
        drawLine(
            color = color,
            start = Offset(0f, 0.5f),
            end = Offset(size.width, 0.5f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
        )
    }
}

@Composable
private fun SplitHeaderInfoPair(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    isAccent: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier.then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
            } else {
                Modifier
            },
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 11.5.sp,
                color = cs.onPrimaryContainer.copy(alpha = 0.66f),
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = value,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontSize = 12.5.sp,
                fontWeight = if (isAccent) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isAccent) cs.primary else cs.onPrimaryContainer,
                fontFeatureSettings = TABULAR_NUMS,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReceiptItemEditorSheet(
    transaction: Transaction,
    isShoppingBill: Boolean,
    isMerchantBill: Boolean,
    currencySymbol: String,
    editingItem: TransactionItemRecord?,
    merchantProducts: List<MerchantProductRecord>,
    expenseCategories: List<CategoryRecord>,
    onDismiss: () -> Unit,
    onConfirm: (TransactionItemRecord, Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sym = currencySymbol.ifEmpty { "¥" }

    var nameInput by remember(editingItem) { mutableStateOf(editingItem?.name.orEmpty()) }
    var priceInput by remember(editingItem) {
        mutableStateOf(
            editingItem?.unitPriceCents?.takeIf { it > 0L }?.let { cents ->
                if (cents % 100L == 0L) (cents / 100L).toString()
                else String.format(Locale.US, "%.2f", cents / 100.0)
            }.orEmpty(),
        )
    }
    var quantity by remember(editingItem) { mutableIntStateOf(editingItem?.quantity?.coerceAtLeast(1) ?: 1) }
    var selectedCatId by remember(editingItem, expenseCategories) {
        mutableStateOf(
            editingItem?.categoryId?.takeIf { it.isNotBlank() }
                ?: if (isShoppingBill) {
                    expenseCategories.firstOrNull { it.id == "cat_daily_goods" }?.id
                        ?: expenseCategories.firstOrNull()?.id.orEmpty()
                } else {
                    transaction.categoryId
                },
        )
    }
    var selectedStickerKind by remember(editingItem) {
        mutableStateOf(editingItem?.stickerKind ?: if (isMerchantBill) "EMOJI_TEXT" else "GLYPH")
    }
    var selectedStickerValue by remember(editingItem) {
        mutableStateOf(editingItem?.stickerValue ?: if (isMerchantBill) "🍽️" else "")
    }
    var selectedProductId by remember(editingItem) { mutableStateOf(editingItem?.productId) }
    var saveToMerchantMenu by remember { mutableStateOf(isMerchantBill && editingItem == null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .centloreClearFocusOnTap()
                .centloreImeAwareBottomPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(
                    if (editingItem != null) R.string.tx_detail_receipt_edit_item_title
                    else R.string.tx_detail_receipt_add_item_title,
                ),
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Black, color = cs.onSurface),
            )

            // 门店常点菜单快速点选（如 KFC 汉堡/薯条/可乐一键填入）
            if (isMerchantBill && merchantProducts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.tx_detail_receipt_merchant_quick_pick),
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        merchantProducts.forEach { prod ->
                            val picked = selectedProductId == prod.id
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (picked) cs.primary else cs.surfaceContainerLow)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = {
                                            selectedProductId = prod.id
                                            nameInput = prod.name
                                            selectedStickerKind = prod.stickerKind
                                            selectedStickerValue = prod.stickerValue
                                            prod.defaultPriceCents?.takeIf { it > 0L }?.let { cents ->
                                                priceInput = if (cents % 100L == 0L) {
                                                    (cents / 100L).toString()
                                                } else {
                                                    String.format(Locale.US, "%.2f", cents / 100.0)
                                                }
                                            }
                                            saveToMerchantMenu = false
                                        },
                                    )
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                val prodDisplay = PresetTextLocalizer.merchantProductName(prod.id, prod.name)
                                val priceHint = prod.defaultPriceCents?.takeIf { it > 0L }?.let {
                                    " $sym${formatCentsGrouped(it)}"
                                }.orEmpty()
                                Text(
                                    text = "$prodDisplay$priceHint",
                                    style = TextStyle(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (picked) cs.onPrimary else cs.onSurface,
                                        fontFeatureSettings = TABULAR_NUMS,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            LabeledExpressiveInputField(
                label = stringResource(R.string.tx_detail_receipt_item_name_label),
                value = nameInput,
                onValueChange = {
                    nameInput = it.take(24)
                    selectedProductId = null
                },
                placeholder = stringResource(
                    if (isMerchantBill) R.string.merchant_product_name_placeholder
                    else R.string.tx_detail_receipt_item_name_placeholder,
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Box(modifier = Modifier.weight(1.2f)) {
                    LabeledExpressiveInputField(
                        label = stringResource(R.string.tx_detail_receipt_item_price_label_format, sym),
                        value = priceInput,
                        onValueChange = { raw ->
                            val cleaned = raw.filter { it.isDigit() || it == '.' }.take(10)
                            if (cleaned.count { it == '.' } <= 1) priceInput = cleaned
                        },
                        placeholder = "0.00",
                        keyboardType = KeyboardType.Decimal,
                    )
                }

                // 数量步进器
                Column(
                    modifier = Modifier.weight(0.8f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.tx_detail_receipt_item_qty_label),
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cs.surfaceContainerLow)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(cs.surface)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { if (quantity > 1) quantity-- },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("−", style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = cs.onSurface))
                        }
                        Text(
                            text = "$quantity",
                            style = TextStyle(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = cs.onSurface,
                                fontFeatureSettings = TABULAR_NUMS,
                            ),
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(cs.primaryContainer)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { if (quantity < 99) quantity++ },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("+", style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = cs.primary))
                        }
                    }
                }
            }

            // 购物账单支持选择该商品的真实归属种类
            if (isShoppingBill && expenseCategories.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.tx_detail_receipt_item_category_label),
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        expenseCategories.forEach { cat ->
                            val active = selectedCatId == cat.id
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) cs.primary else cs.surfaceContainerLow)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.RadioButton,
                                        onClick = { selectedCatId = cat.id },
                                    )
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = PresetTextLocalizer.categoryName(cat.id, cat.name),
                                    style = TextStyle(
                                        fontSize = 12.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) cs.onPrimary else cs.onSurface,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            // 门店手写新菜品时，提供「同步存入门店菜单」快捷开关
            if (isMerchantBill && selectedProductId == null && editingItem == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cs.surfaceContainerLow)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.tx_detail_receipt_save_to_menu),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface),
                    )
                    Switch(
                        checked = saveToMerchantMenu,
                        onCheckedChange = { saveToMerchantMenu = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = cs.onPrimary,
                            checkedTrackColor = cs.primary,
                        ),
                    )
                }
            }

            val unitPriceCents = remember(priceInput) {
                val bd = priceInput.trim().toBigDecimalOrNull()
                if (bd != null && bd >= BigDecimal.ZERO) {
                    bd.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
                } else {
                    0L
                }
            }
            val canSave = nameInput.trim().isNotEmpty()
            ExpressivePrimaryPillButton(
                text = stringResource(R.string.common_confirm),
                enabled = canSave,
                heightDp = 50,
                onClick = {
                    val chosenCat = expenseCategories.firstOrNull { it.id == selectedCatId }
                    val item = TransactionItemRecord(
                        id = editingItem?.id ?: "item_${UUID.randomUUID()}",
                        transactionId = transaction.id,
                        name = nameInput.trim(),
                        quantity = quantity,
                        unitPriceCents = unitPriceCents,
                        subtotalCents = unitPriceCents * quantity,
                        categoryId = chosenCat?.id ?: transaction.categoryId,
                        categoryName = chosenCat?.name ?: transaction.categoryName,
                        statsGroup = chosenCat?.statsGroup ?: transaction.statsGroup,
                        glyphKey = chosenCat?.glyphKey ?: transaction.glyph.name,
                        toneKey = chosenCat?.toneKey ?: transaction.tone.name,
                        stickerKind = if (isShoppingBill) "GLYPH" else selectedStickerKind,
                        stickerValue = if (isShoppingBill) "" else selectedStickerValue,
                        productId = selectedProductId,
                    )
                    onConfirm(item, saveToMerchantMenu)
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReceiptDiscountNoteSheet(
    currencySymbol: String,
    totalCents: Long,
    itemsSumCents: Long,
    discountOrDiffCents: Long,
    initialNote: String,
    onDismiss: () -> Unit,
    onSaveNote: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sym = currencySymbol.ifEmpty { "¥" }
    var noteInput by remember(initialNote) { mutableStateOf(initialNote) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .centloreClearFocusOnTap()
                .centloreImeAwareBottomPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.tx_detail_receipt_discount_sheet_title),
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Black, color = cs.onSurface),
            )

            // 自动核算预览卡片
            val sign = when {
                discountOrDiffCents < 0L -> "- "
                discountOrDiffCents > 0L -> "+ "
                else -> ""
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cs.primaryContainer.copy(alpha = 0.45f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.tx_detail_receipt_discount_calc_format,
                        "$sym${formatCentsGrouped(totalCents)}",
                        "$sym${formatCentsGrouped(itemsSumCents)}",
                        "$sign$sym${formatCentsGrouped(abs(discountOrDiffCents))}",
                    ),
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onPrimaryContainer,
                        fontFeatureSettings = TABULAR_NUMS,
                    ),
                )
                Text(
                    text = stringResource(R.string.tx_detail_receipt_discount_calc_hint),
                    style = TextStyle(fontSize = 11.5.sp, color = cs.onPrimaryContainer.copy(alpha = 0.78f)),
                )
            }

            LabeledExpressiveInputField(
                label = stringResource(R.string.tx_detail_receipt_discount_note_label),
                value = noteInput,
                onValueChange = { noteInput = it.take(24) },
                placeholder = stringResource(R.string.tx_detail_receipt_discount_note_placeholder),
            )

            ExpressivePrimaryPillButton(
                text = stringResource(R.string.common_confirm),
                heightDp = 50,
                onClick = { onSaveNote(noteInput) },
            )
        }
    }
}

@Composable
private fun PhotoAddActionRow(
    onTakePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(cs.primaryContainer)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onTakePhoto,
                )
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = stringResource(R.string.event_album_take_photo_btn),
                style = TextStyle(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.primary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(cs.primary)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onPickPhoto,
                )
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = stringResource(R.string.tx_detail_add_photo_gallery_btn),
                style = TextStyle(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onPrimary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }
}

@Composable
private fun StagedMediaThumbTile(
    req: MediaPersistInput,
    sizeDp: androidx.compose.ui.unit.Dp,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, cs.primary, RoundedCornerShape(16.dp)),
    ) {
        LocalMediaThumbnail(
            uri = Uri.parse(req.sourceUriString),
            isVideo = req.isVideo,
            modifier = Modifier.fillMaxSize(),
        )
        // 右上角移除按钮
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onRemove,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "×",
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
        // 左下角待保存 / 裁剪标签
        if (!req.isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp)
                    .clip(CircleShape)
                    .background(cs.primary)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onEdit,
                    )
                    .padding(horizontal = 7.dp, vertical = 2.5.dp),
            ) {
                Text(
                    text = stringResource(R.string.tx_detail_photo_crop_tag),
                    style = TextStyle(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onPrimary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTransactionAmountSheet(
    currencySymbol: String,
    initialAmountCents: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sym = currencySymbol.ifEmpty { "¥" }
    var amountInput by remember(initialAmountCents) {
        mutableStateOf(
            if (initialAmountCents % 100L == 0L) {
                (initialAmountCents / 100L).toString()
            } else {
                String.format(Locale.US, "%.2f", initialAmountCents / 100.0)
            },
        )
    }
    val parsedCents = remember(amountInput) {
        val bd = amountInput.trim().toBigDecimalOrNull()
        if (bd != null && bd > BigDecimal.ZERO) {
            bd.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
        } else {
            0L
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .centloreClearFocusOnTap()
                .centloreImeAwareBottomPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.tx_detail_edit_amount_title),
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Black, color = cs.onSurface),
            )
            Text(
                text = stringResource(R.string.tx_detail_edit_amount_hint),
                style = TextStyle(fontSize = 12.sp, color = cs.onSurfaceVariant),
            )
            LabeledExpressiveInputField(
                label = stringResource(R.string.tx_detail_edit_amount_label_format, sym),
                value = amountInput,
                onValueChange = { raw ->
                    val cleaned = raw.filter { it.isDigit() || it == '.' }.take(12)
                    if (cleaned.count { it == '.' } <= 1) amountInput = cleaned
                },
                placeholder = "0.00",
                keyboardType = KeyboardType.Decimal,
            )
            ExpressivePrimaryPillButton(
                text = stringResource(R.string.common_confirm),
                enabled = parsedCents > 0L,
                heightDp = 50,
                onClick = { onConfirm(parsedCents) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTransactionNoteSheet(
    initialNote: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var noteInput by remember(initialNote) { mutableStateOf(initialNote) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .centloreClearFocusOnTap()
                .centloreImeAwareBottomPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.tx_detail_edit_note_title),
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Black, color = cs.onSurface),
            )
            LabeledExpressiveInputField(
                label = stringResource(R.string.tx_detail_field_note),
                value = noteInput,
                onValueChange = { noteInput = it.take(120) },
                placeholder = "",
            )
            ExpressivePrimaryPillButton(
                text = stringResource(R.string.common_confirm),
                heightDp = 50,
                onClick = { onConfirm(noteInput.trim()) },
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "Receipt Detail Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "Receipt Detail Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TransactionDetailReceiptPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        TransactionDetailScreen(
            uiState = TransactionDetailUiState(
                transaction = Transaction(
                    id = "tx_prev_shop",
                    title = "肯德基",
                    kind = TransactionKind.EXPENSE,
                    categoryId = "cat_shopping",
                    categoryName = "肯德基",
                    parentCategoryName = "餐饮",
                    statsGroup = "餐饮",
                    glyph = GlyphKind.DINING_BOWL,
                    tone = FlowerSemanticTone.DINING,
                    accountName = "微信支付",
                    amountCents = 3_800L,
                    note = "疯狂星期四",
                    timeOrDateLabel = "12:30",
                    dateGroupLabel = "今天",
                ),
                eventName = "日常开销",
                items = listOf(
                    TransactionItemRecord(
                        id = "it_1",
                        transactionId = "tx_prev_shop",
                        name = "香辣鸡腿堡",
                        quantity = 1,
                        unitPriceCents = 2_200L,
                        subtotalCents = 2_200L,
                        categoryId = "cat_dining",
                        categoryName = "餐饮",
                        statsGroup = "餐饮",
                        glyphKey = "DINING_BOWL",
                        toneKey = "DINING_PEACH",
                    ),
                    TransactionItemRecord(
                        id = "it_2",
                        transactionId = "tx_prev_shop",
                        name = "黄金脆皮鸡",
                        quantity = 2,
                        unitPriceCents = 1_100L,
                        subtotalCents = 2_200L,
                        categoryId = "cat_dining",
                        categoryName = "餐饮",
                        statsGroup = "餐饮",
                        glyphKey = "DINING_BOWL",
                        toneKey = "DINING_PEACH",
                    ),
                ),
            ),
            onBack = {},
            onOpenEvent = {},
            onRequestDelete = {},
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "Classic Detail Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@Composable
private fun TransactionDetailClassicPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        TransactionDetailScreen(
            uiState = TransactionDetailUiState(
                transaction = Transaction(
                    id = "tx_prev_bus",
                    title = "地铁通勤",
                    kind = TransactionKind.EXPENSE,
                    categoryId = "cat_transit_metro",
                    categoryName = "地铁",
                    parentCategoryName = "交通",
                    statsGroup = "交通",
                    glyph = GlyphKind.TRANSIT,
                    tone = FlowerSemanticTone.TRANSIT,
                    accountName = "支付宝",
                    amountCents = 400L,
                    timeOrDateLabel = "08:40",
                    dateGroupLabel = "今天",
                ),
                eventName = "日常开销",
            ),
            onBack = {},
            onOpenEvent = {},
            onRequestDelete = {},
        )
    }
}
