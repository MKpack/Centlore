package com.centlore.app.feature.ledger.detail

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.model.formatPhotoCompactTimestamp
import com.centlore.app.core.model.formatPhotoDateTimeLabel
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreMediaViewerDialog
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.GalleryPhotoIcon
import com.centlore.app.core.designsystem.component.LocalMediaThumbnail
import com.centlore.app.core.designsystem.component.MediaViewerItem
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.component.isVideoFilePath
import com.centlore.app.core.designsystem.component.dialog.DeleteConfirmDialog
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.feature.onboarding.accounts.SupportedCurrencyOptions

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
    onDeleteAttachment: (String, String?) -> Unit = { _, _ -> },
    onRequestDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tx = uiState.transaction
    val currencySymbol = SupportedCurrencyOptions.firstOrNull { it.code == uiState.currencyCode }?.symbol ?: "¥"
    var viewerIndex by remember { mutableStateOf<Int?>(null) }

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
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // 账单主视觉卡片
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

                    // 仅「购物」大类（及其子类：超市日用/网购快递/京东/淘宝/拼多多）支持拆购物清单，其余大类保持单笔记录
                    val isShoppingBill = tx.kind == TransactionKind.EXPENSE && (
                        tx.categoryId == "cat_shopping" ||
                            uiState.categories.firstOrNull { it.id == tx.categoryId }?.parentId == "cat_shopping" ||
                            tx.parentCategoryName == "购物" ||
                            tx.categoryName in setOf("购物", "超市日用", "网购快递", "京东", "淘宝", "拼多多")
                        )
                    if (isShoppingBill) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.tx_detail_section_items),
                                modifier = Modifier.padding(start = 4.dp),
                                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                            )
                            val itemsSubtotal = uiState.items.sumOf { it.subtotalCents }
                            val entrySummary = if (uiState.items.isEmpty()) {
                                stringResource(R.string.tx_detail_itemize_empty_hint)
                            } else {
                                stringResource(
                                    R.string.tx_detail_shopping_entry_summary_format,
                                    uiState.items.size,
                                    "${currencySymbol.ifEmpty { "¥" }}${formatCentsGrouped(itemsSubtotal)}",
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(cs.surfaceContainerLow)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = onOpenShoppingList,
                                    )
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CategoryStickerBadge(
                                    glyph = GlyphKind.SHOPPING_BAG,
                                    tone = FlowerSemanticTone.SHOPPING_AMBER,
                                    size = 38.dp,
                                    iconSize = 18.dp,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.shopping_list_screen_title),
                                        style = TextStyle(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.onSurface,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                    Text(
                                        text = entrySummary,
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            color = cs.onSurfaceVariant,
                                            fontFeatureSettings = TABULAR_NUMS,
                                        ),
                                    )
                                }
                                Text(
                                    text = "›",
                                    style = TextStyle(
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }
                    } else if (uiState.items.isNotEmpty()) {
                        // 门店点单明细（例如在 KFC 点了香辣鸡腿堡 ×1、薯条 ×1）
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.tx_detail_section_merchant_orders),
                                modifier = Modifier.padding(start = 4.dp),
                                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                uiState.items.forEachIndexed { idx, item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(contiguousGroupItemShape(idx, uiState.items.size))
                                            .background(cs.surfaceContainerLow)
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = item.name,
                                                style = TextStyle(
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cs.onSurface,
                                                ),
                                            )
                                            Text(
                                                text = "×${item.quantity}",
                                                style = TextStyle(
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cs.primary,
                                                    fontFeatureSettings = TABULAR_NUMS,
                                                ),
                                            )
                                        }
                                        if (item.subtotalCents > 0L) {
                                            Text(
                                                text = "${currencySymbol.ifEmpty { "¥" }}${formatCentsGrouped(item.subtotalCents)}",
                                                style = TextStyle(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = cs.onSurfaceVariant,
                                                    fontFeatureSettings = TABULAR_NUMS,
                                                ),
                                            )
                                        }
                                    }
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
            }
        }
    }
}
