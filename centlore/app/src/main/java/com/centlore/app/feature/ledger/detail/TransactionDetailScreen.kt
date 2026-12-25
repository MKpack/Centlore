package com.centlore.app.feature.ledger.detail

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.GalleryPhotoIcon
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.LocalMediaThumbnail
import com.centlore.app.core.designsystem.component.MediaViewerItem
import com.centlore.app.core.designsystem.component.TrashCanIcon
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.component.dialog.DeleteConfirmDialog
import com.centlore.app.core.designsystem.component.isVideoFilePath
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.core.model.formatPhotoCompactTimestamp
import com.centlore.app.core.model.formatPhotoDateTimeLabel
import com.centlore.app.feature.onboarding.accounts.SupportedCurrencyOptions
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.MerchantProductRecord
import com.centlore.domain.model.TransactionItemRecord
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

private const val DISCOUNT_ITEM_KEY = "__DISCOUNT__"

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
        onSaveItems = vm::replaceItems,
        onAddMerchantProductToMenu = vm::addMerchantProductToMenu,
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
    onSaveItems: (List<TransactionItemRecord>) -> Unit = {},
    onAddMerchantProductToMenu: (merchantCategoryId: String, name: String, defaultPriceCents: Long?) -> Unit = { _, _, _ -> },
    onDeleteAttachment: (String, String?) -> Unit = { _, _ -> },
    onRequestDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tx = uiState.transaction
    val currencySymbol = SupportedCurrencyOptions.firstOrNull { it.code == uiState.currencyCode }?.symbol ?: "¥"
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var showAddItemSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<TransactionItemRecord?>(null) }
    var showDiscountNoteSheet by remember { mutableStateOf(false) }

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            // 顶栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CircleIconButton(onClick = onBack, contentDescription = stringResource(R.string.common_back)) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }
                Text(
                    text = stringResource(R.string.tx_detail_title),
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                if (tx != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.errorContainer.copy(alpha = 0.85f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onRequestDelete,
                            )
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.common_delete),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.error,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                } else {
                    Spacer(Modifier.size(40.dp))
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
                val matchedCat = remember(uiState.categories, tx.categoryId) {
                    uiState.categories.firstOrNull { it.id == tx.categoryId }
                }
                val isShoppingBill = tx.kind == TransactionKind.EXPENSE && (
                    tx.categoryId == "cat_shopping" ||
                        matchedCat?.parentId == "cat_shopping" ||
                        tx.parentCategoryName == "购物" ||
                        tx.categoryName in setOf("购物", "超市日用", "网购快递", "京东", "淘宝", "拼多多")
                    )
                val isMerchantBill = tx.kind == TransactionKind.EXPENSE && (
                    matchedCat?.isMerchant == true || uiState.merchantProducts.isNotEmpty()
                    )

                val normalItems = remember(uiState.items) {
                    uiState.items.filter { it.categoryId != DISCOUNT_ITEM_KEY }
                }
                val discountMetaItem = remember(uiState.items) {
                    uiState.items.firstOrNull { it.categoryId == DISCOUNT_ITEM_KEY }
                }

                // 购物类、连锁门店类（如 KFC/麦当劳/瑞幸等）或已有商品明细的账单采用「双卡并排 + 物理小票」布局；其余保持经典单笔布局
                val useReceiptSplitLayout = isShoppingBill || isMerchantBill || normalItems.isNotEmpty()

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
                    append(formatCentsGrouped(tx.amountCents))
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

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (useReceiptSplitLayout) {
                        // =========================================================
                        // 模式 B：一行双独立 Component（左：价格+图标卡 | 间距 | 右：账单信息卡）
                        // =========================================================
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // 左侧独立组件：Icon + 分类名 + 实付总金额
                            Column(
                                modifier = Modifier
                                    .weight(0.42f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(cs.primaryContainer)
                                    .padding(horizontal = 12.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                CategoryStickerBadge(
                                    glyph = tx.glyph,
                                    tone = tx.tone,
                                    stickerKind = tx.stickerKind,
                                    stickerValue = tx.stickerValue,
                                    size = 50.dp,
                                    iconSize = 22.dp,
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = tx.categoryName.ifBlank { tx.title },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    style = TextStyle(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = cs.onPrimaryContainer,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = amountText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    style = TextStyle(
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-0.5).sp,
                                        color = if (tx.kind == TransactionKind.INCOME) cs.primary else cs.onPrimaryContainer,
                                        fontFeatureSettings = TABULAR_NUMS,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                Spacer(Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(cs.surface.copy(alpha = 0.72f))
                                        .padding(horizontal = 10.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = stringResource(tx.kind.labelRes),
                                        style = TextStyle(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.primary,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            }

                            // 右侧独立组件：账单基础信息卡
                            Column(
                                modifier = Modifier
                                    .weight(0.58f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(cs.surfaceContainerLow)
                                    .border(1.dp, cs.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                CompactDetailMetaRow(
                                    label = stringResource(R.string.tx_detail_field_account),
                                    value = tx.accountName,
                                )
                                CompactDetailMetaRow(
                                    label = stringResource(R.string.tx_detail_field_category),
                                    value = categoryDisplay,
                                )
                                CompactDetailMetaRow(
                                    label = stringResource(R.string.tx_detail_field_event),
                                    value = "${uiState.eventName} ›",
                                    isAccent = true,
                                    onClick = { onOpenEvent(tx.eventId) },
                                )
                                CompactDetailMetaRow(
                                    label = stringResource(R.string.tx_detail_field_time),
                                    value = detailTimeText,
                                )
                                CompactDetailMetaRow(
                                    label = stringResource(R.string.tx_detail_field_note),
                                    value = tx.note.ifBlank { stringResource(R.string.tx_detail_no_note) },
                                )
                            }
                        }

                        // =========================================================
                        // 紧接其下：商品清单 / 门店点单物理小票卡片（含自动优惠核算）
                        // 公式恒等：总金额 = 已填商品小计 + 优惠/差额（未填商品直接归入优惠/差额）
                        // =========================================================
                        ReceiptItemsAndDiscountCard(
                            tx = tx,
                            isShoppingBill = isShoppingBill,
                            isMerchantBill = isMerchantBill,
                            currencySymbol = currencySymbol,
                            normalItems = normalItems,
                            discountNote = discountMetaItem?.note.orEmpty(),
                            onAddItemClick = { showAddItemSheet = true },
                            onEditItemClick = { editingItem = it },
                            onDeleteItemClick = { itemToDelete ->
                                val next = uiState.items.filterNot { it.id == itemToDelete.id }
                                onSaveItems(next)
                            },
                            onEditDiscountClick = { showDiscountNoteSheet = true },
                            onOpenFullShoppingList = if (isShoppingBill) onOpenShoppingList else null,
                        )
                    } else {
                        // =========================================================
                        // 模式 A：经典单笔账单布局（上：价格+图标大卡，下：详细账单信息）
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
                                    tx.note.ifBlank { stringResource(R.string.tx_detail_no_note) },
                                    null,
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
                    }

                    // 关联影像 / 照片记录（表 6 transaction_attachments）
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.tx_detail_section_photos),
                            modifier = Modifier.padding(start = 4.dp),
                            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                        )
                        if (uiState.attachments.isEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(cs.surfaceContainerLow)
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                GalleryPhotoIcon(tint = cs.onSurfaceVariant.copy(alpha = 0.7f), size = 18.dp)
                                Text(
                                    text = stringResource(R.string.tx_detail_no_photos),
                                    style = TextStyle(fontSize = 12.5.sp, color = cs.onSurfaceVariant),
                                )
                            }
                        } else {
                            val context = LocalContext.current
                            val viewerItems = remember(uiState.attachments, tx, amountText) {
                                uiState.attachments.map { att ->
                                    val f = java.io.File(context.filesDir, att.relativePath)
                                    MediaViewerItem(
                                        id = att.id,
                                        file = f.takeIf { it.exists() },
                                        isVideo = att.caption.equals("VIDEO", ignoreCase = true) ||
                                            isVideoFilePath(att.relativePath),
                                        title = tx.note.trim(),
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
                            }

                            viewerIndex?.let { startIdx ->
                                CentloreMediaViewerDialog(
                                    items = viewerItems,
                                    initialIndex = startIdx,
                                    onDismiss = { viewerIndex = null },
                                    onDeleteBillAttachment = { attId, relPath ->
                                        onDeleteAttachment(attId, relPath)
                                    },
                                )
                            }
                        }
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
                                uiState.items.map { if (it.id == editingItem!!.id) newItem else it }
                            } else {
                                uiState.items + newItem
                            }
                            onSaveItems(updatedList)
                            if (alsoSaveToMenu && isMerchantBill && tx.categoryId.isNotBlank()) {
                                val exists = uiState.merchantProducts.any {
                                    it.name.equals(newItem.name, ignoreCase = true)
                                }
                                if (!exists) {
                                    onAddMerchantProductToMenu(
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

                // 优惠说明编辑抽屉（实时展示：总金额 = 已填商品小计 + 优惠/差额）
                if (showDiscountNoteSheet) {
                    val itemsSum = normalItems.sumOf { it.subtotalCents }
                    val diffCents = tx.amountCents - itemsSum
                    ReceiptDiscountNoteSheet(
                        currencySymbol = currencySymbol,
                        totalCents = tx.amountCents,
                        itemsSumCents = itemsSum,
                        discountOrDiffCents = diffCents,
                        initialNote = discountMetaItem?.note.orEmpty(),
                        onDismiss = { showDiscountNoteSheet = false },
                        onSaveNote = { noteText ->
                            val cleaned = noteText.trim()
                            val withoutOld = uiState.items.filterNot { it.categoryId == DISCOUNT_ITEM_KEY }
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
                            onSaveItems(next)
                            showDiscountNoteSheet = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactDetailMetaRow(
    label: String,
    value: String,
    isAccent: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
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
                color = cs.onSurfaceVariant,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = value,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = if (isAccent) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isAccent) cs.primary else cs.onSurface,
                fontFeatureSettings = TABULAR_NUMS,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

@Composable
private fun ReceiptItemsAndDiscountCard(
    tx: Transaction,
    isShoppingBill: Boolean,
    isMerchantBill: Boolean,
    currencySymbol: String,
    normalItems: List<TransactionItemRecord>,
    discountNote: String,
    onAddItemClick: () -> Unit,
    onEditItemClick: (TransactionItemRecord) -> Unit,
    onDeleteItemClick: (TransactionItemRecord) -> Unit,
    onEditDiscountClick: () -> Unit,
    onOpenFullShoppingList: (() -> Unit)?,
) {
    val cs = MaterialTheme.colorScheme
    val sym = currencySymbol.ifEmpty { "¥" }
    val itemsSumCents = normalItems.sumOf { it.subtotalCents }
    // 严格恒等：总金额 = 已填商品 + 优惠/差额（未填 item 时全部计入优惠/差额）
    val discountOrDiffCents = tx.amountCents - itemsSumCents

    val receiptTitle = when {
        isMerchantBill -> stringResource(R.string.tx_detail_receipt_merchant_title)
        isShoppingBill -> stringResource(R.string.tx_detail_receipt_shopping_title)
        else -> stringResource(R.string.tx_detail_receipt_generic_title)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(cs.surfaceContainerLow)
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.36f), RoundedCornerShape(26.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 小票标题栏 + 醒目「+ 添加商品」主色胶囊按钮
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = receiptTitle,
                    style = TextStyle(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surface)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (onOpenFullShoppingList != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surface)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onOpenFullShoppingList,
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.tx_detail_receipt_full_list_btn),
                            style = TextStyle(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurfaceVariant,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
                val addInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .centlorePressScale(addInteraction)
                        .clip(CircleShape)
                        .background(cs.primary)
                        .clickable(
                            interactionSource = addInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onAddItemClick,
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.tx_detail_receipt_add_item_btn),
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }
        }

        // 商品明细列表或空态
        if (normalItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.surface.copy(alpha = 0.72f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onAddItemClick,
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Text(
                    text = stringResource(R.string.tx_detail_receipt_empty_hint),
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        color = cs.onSurfaceVariant,
                        lineHeight = 18.sp,
                    ),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                normalItems.forEach { item ->
                    val itemGlyph = runCatching { GlyphKind.valueOf(item.glyphKey) }.getOrDefault(GlyphKind.SHOPPING_BAG)
                    val itemTone = runCatching { FlowerSemanticTone.valueOf(item.toneKey) }
                        .getOrDefault(FlowerSemanticTone.SHOPPING_AMBER)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(cs.surface)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { onEditItemClick(item) },
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CategoryStickerBadge(
                            glyph = itemGlyph,
                            tone = itemTone,
                            stickerKind = item.stickerKind,
                            stickerValue = item.stickerValue,
                            size = 34.dp,
                            iconSize = 15.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = item.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                Text(
                                    text = "×${item.quantity}",
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary,
                                        fontFeatureSettings = TABULAR_NUMS,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                            if (item.categoryName.isNotBlank() && item.categoryName != tx.categoryName) {
                                Text(
                                    text = item.categoryName,
                                    style = TextStyle(
                                        fontSize = 11.sp,
                                        color = cs.onSurfaceVariant,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }
                        Text(
                            text = "$sym ${formatCentsGrouped(item.subtotalCents)}",
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = cs.onSurface,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(cs.errorContainer.copy(alpha = 0.65f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onDeleteItemClick(item) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            TrashCanIcon(tint = cs.error, size = 12.dp)
                        }
                    }
                }
            }
        }

        // 小票虚线分隔
        val dashColor = cs.outlineVariant.copy(alpha = 0.7f)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp),
        ) {
            drawLine(
                color = dashColor,
                start = Offset(0f, 0.5f),
                end = Offset(size.width, 0.5f),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
            )
        }

        // 小票核算区：已填商品小计 + 优惠/差额 = 实付总金额
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.tx_detail_receipt_items_subtotal),
                    style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant),
                )
                Text(
                    text = "$sym ${formatCentsGrouped(itemsSumCents)}",
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        fontFeatureSettings = TABULAR_NUMS,
                    ),
                )
            }

            // 优惠 / 差额行（未填商品时自动汇总至优惠项，点击可填写优惠备注）
            val discountLabel = when {
                discountNote.isNotBlank() -> stringResource(R.string.tx_detail_receipt_discount_with_note_format, discountNote)
                normalItems.isEmpty() -> stringResource(R.string.tx_detail_receipt_discount_no_items_label)
                discountOrDiffCents < 0L -> stringResource(R.string.tx_detail_receipt_discount_saved_label)
                discountOrDiffCents > 0L -> stringResource(R.string.tx_detail_receipt_discount_extra_label)
                else -> stringResource(R.string.tx_detail_receipt_discount_label)
            }
            val discountSign = when {
                discountOrDiffCents < 0L -> "- "
                discountOrDiffCents > 0L -> "+ "
                else -> ""
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.primaryContainer.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onEditDiscountClick,
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = discountLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimaryContainer,
                        ),
                    )
                    Text(
                        text = stringResource(R.string.tx_detail_receipt_discount_edit_tag),
                        style = TextStyle(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary,
                        ),
                    )
                }
                Text(
                    text = "$discountSign$sym ${formatCentsGrouped(abs(discountOrDiffCents))}",
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.primary,
                        fontFeatureSettings = TABULAR_NUMS,
                    ),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.tx_detail_receipt_total_label),
                        style = TextStyle(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Black,
                            color = cs.onSurface,
                        ),
                    )
                    Text(
                        text = stringResource(R.string.tx_detail_receipt_formula_hint),
                        style = TextStyle(
                            fontSize = 10.5.sp,
                            color = cs.onSurfaceVariant,
                        ),
                    )
                }
                Text(
                    text = "$sym ${formatCentsGrouped(tx.amountCents)}",
                    style = TextStyle(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        fontFeatureSettings = TABULAR_NUMS,
                    ),
                )
            }
        }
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
                                val priceHint = prod.defaultPriceCents?.takeIf { it > 0L }?.let {
                                    " $sym${formatCentsGrouped(it)}"
                                }.orEmpty()
                                Text(
                                    text = "${prod.name}$priceHint",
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
                                    text = cat.name,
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
