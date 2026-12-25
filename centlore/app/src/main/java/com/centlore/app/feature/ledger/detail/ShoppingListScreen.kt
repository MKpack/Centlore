package com.centlore.app.feature.ledger.detail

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.component.TrashCanIcon
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.locale.PresetTextLocalizer
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.feature.onboarding.accounts.SupportedCurrencyOptions
import com.centlore.app.feature.record.components.ShoppingQuantityStepper
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.TransactionItemRecord
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

enum class ShoppingListSortMode {
    BY_ADDED_ORDER,
    BY_AMOUNT_DESC,
}

// 专属「购物清单」独立页面（由账单详情点击购物清单进入）：
// - 顶部仅聚焦展示该笔支出概要（渠道徽章 + 实付金额 + 拆账状态）
// - 下方为可长列表滚动的完整商品清单，支持按添加顺序 / 按金额大小排序，以及逐项新增、编辑、删除与数量调整
@Composable
fun ShoppingListRoute(
    @Suppress("UNUSED_PARAMETER") txId: String,
    onBack: () -> Unit,
    vm: TransactionDetailViewModel = hiltViewModel(),
) {
    val uiState by vm.uiState.collectAsState()
    val discountMeta = uiState.items.firstOrNull { it.categoryId == "__DISCOUNT__" }
    val filteredState = remember(uiState) {
        uiState.copy(items = uiState.items.filterNot { it.categoryId == "__DISCOUNT__" })
    }

    ShoppingListScreen(
        uiState = filteredState,
        onBack = onBack,
        onUpdateItems = { updated ->
            vm.replaceItems(if (discountMeta != null) updated + discountMeta else updated)
        },
    )
}

@Composable
fun ShoppingListScreen(
    uiState: TransactionDetailUiState,
    onBack: () -> Unit,
    onUpdateItems: (List<TransactionItemRecord>) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tx = uiState.transaction
    val currencySymbol = (SupportedCurrencyOptions.firstOrNull { it.code == uiState.currencyCode }?.symbol ?: "¥").ifEmpty { "¥" }

    var sortMode by remember { mutableStateOf(ShoppingListSortMode.BY_ADDED_ORDER) }
    var showAddEditor by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<TransactionItemRecord?>(null) }

    val displayedItems = remember(uiState.items, sortMode) {
        when (sortMode) {
            ShoppingListSortMode.BY_ADDED_ORDER -> uiState.items.sortedBy { it.sortOrder }
            ShoppingListSortMode.BY_AMOUNT_DESC -> uiState.items.sortedWith(
                compareByDescending<TransactionItemRecord> { it.subtotalCents }
                    .thenBy { it.sortOrder },
            )
        }
    }

    val totalPaymentCents = tx?.amountCents ?: 0L
    val itemsSubtotalCents = uiState.items.sumOf { it.subtotalCents }

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            // 顶栏：返回 + 购物清单标题 + 添加商品按钮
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
                    text = stringResource(R.string.shopping_list_screen_title),
                    style = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.primaryContainer)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = { showAddEditor = true },
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PlusGlyphIcon(tint = cs.primary, size = 13.dp, strokeWidthDp = 2.4.dp)
                    Text(
                        text = stringResource(R.string.shopping_list_add_item_short),
                        style = TextStyle(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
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
                // 上半部：仅展示本次支出内容概要（精简聚焦，无多余账单元数据）
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(cs.primaryContainer)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            CategoryStickerBadge(
                                glyph = tx.glyph,
                                tone = tx.tone,
                                stickerKind = tx.stickerKind,
                                stickerValue = tx.stickerValue,
                                size = 44.dp,
                                iconSize = 20.dp,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tx.categoryName.ifBlank { tx.title },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = cs.onPrimaryContainer,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                Text(
                                    text = tx.parentCategoryName.ifBlank { stringResource(R.string.tx_kind_expense) },
                                    maxLines = 1,
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        color = cs.onPrimaryContainer.copy(alpha = 0.7f),
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }

                        Text(
                            text = "- $currencySymbol ${formatCentsGrouped(totalPaymentCents)}",
                            style = TextStyle(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.6).sp,
                                color = cs.onPrimaryContainer,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }

                    val statusText = when {
                        uiState.items.isEmpty() -> stringResource(R.string.shopping_itemize_status_empty)
                        itemsSubtotalCents < totalPaymentCents -> stringResource(
                            R.string.shopping_itemize_status_partial_format,
                            "$currencySymbol${formatCentsGrouped(itemsSubtotalCents)}",
                            "$currencySymbol${formatCentsGrouped(totalPaymentCents - itemsSubtotalCents)}",
                        )
                        itemsSubtotalCents == totalPaymentCents -> stringResource(R.string.shopping_itemize_status_exact)
                        else -> stringResource(
                            R.string.shopping_itemize_status_discount_format,
                            "$currencySymbol${formatCentsGrouped(itemsSubtotalCents - totalPaymentCents)}",
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(cs.surface.copy(alpha = 0.62f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = statusText,
                            style = TextStyle(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onPrimaryContainer,
                                lineHeight = 16.sp,
                                fontFeatureSettings = TABULAR_NUMS,
                            ),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // 清单排序栏（共 N 项 + 「按添加顺序 | 按金额大小」切换）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.shopping_list_count_header_format, uiState.items.size),
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surfaceContainerLow)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        SortModePill(
                            label = stringResource(R.string.shopping_list_sort_added),
                            selected = sortMode == ShoppingListSortMode.BY_ADDED_ORDER,
                            onClick = { sortMode = ShoppingListSortMode.BY_ADDED_ORDER },
                        )
                        SortModePill(
                            label = stringResource(R.string.shopping_list_sort_amount),
                            selected = sortMode == ShoppingListSortMode.BY_AMOUNT_DESC,
                            onClick = { sortMode = ShoppingListSortMode.BY_AMOUNT_DESC },
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // 长条商品清单列表
                if (displayedItems.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(cs.surfaceContainerLow)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { showAddEditor = true },
                            )
                            .padding(horizontal = 20.dp, vertical = 34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.shopping_list_empty_title),
                            style = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                            ),
                        )
                        Text(
                            text = stringResource(R.string.shopping_list_empty_sub),
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                color = cs.onSurfaceVariant,
                            ),
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        itemsIndexed(
                            items = displayedItems,
                            key = { _, item -> item.id },
                        ) { idx, item ->
                            val rowShape = contiguousGroupItemShape(idx, displayedItems.size)
                            val itemGlyph = runCatching { GlyphKind.valueOf(item.glyphKey) }.getOrDefault(GlyphKind.SHOPPING_BAG)
                            val itemTone = runCatching { FlowerSemanticTone.valueOf(item.toneKey) }.getOrDefault(FlowerSemanticTone.SHOPPING_AMBER)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .background(cs.surfaceContainerLow)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { editingItem = item },
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CategoryStickerBadge(
                                    glyph = itemGlyph,
                                    tone = itemTone,
                                    stickerKind = item.stickerKind,
                                    stickerValue = item.stickerValue,
                                    size = 38.dp,
                                    iconSize = 17.dp,
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = item.name,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                            style = TextStyle(
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onSurface,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                        if (item.quantity > 1) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(cs.primaryContainer)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = "×${item.quantity}",
                                                    style = TextStyle(
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = cs.primary,
                                                        fontFeatureSettings = TABULAR_NUMS,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                    ),
                                                )
                                            }
                                        }
                                    }

                                    val metaSub = buildString {
                                        if (item.categoryName.isNotBlank()) {
                                            append(item.categoryName)
                                            if (item.statsGroup.isNotBlank() && item.statsGroup != item.categoryName) {
                                                append(" · ")
                                                append(item.statsGroup)
                                            }
                                        }
                                        if (item.quantity > 1) {
                                            if (isNotEmpty()) append(" · ")
                                            append("$currencySymbol${formatCentsGrouped(item.unitPriceCents)}/件")
                                        }
                                    }
                                    if (metaSub.isNotBlank()) {
                                        Text(
                                            text = metaSub,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(
                                                fontSize = 11.5.sp,
                                                color = cs.onSurfaceVariant,
                                                fontFeatureSettings = TABULAR_NUMS,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                }

                                Text(
                                    text = "$currencySymbol${formatCentsGrouped(item.subtotalCents)}",
                                    style = TextStyle(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = cs.onSurface,
                                        fontFeatureSettings = TABULAR_NUMS,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )

                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(cs.errorContainer.copy(alpha = 0.72f))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button,
                                            onClick = {
                                                val remaining = uiState.items
                                                    .filterNot { it.id == item.id }
                                                    .sortedBy { it.sortOrder }
                                                    .mapIndexed { newOrder, rec -> rec.copy(sortOrder = newOrder) }
                                                onUpdateItems(remaining)
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    TrashCanIcon(tint = cs.error, size = 14.dp)
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddEditor) {
        ShoppingItemEditorSheet(
            editingItem = null,
            categories = uiState.categories,
            currencySymbol = currencySymbol,
            onSave = { created ->
                val nextOrder = (uiState.items.maxOfOrNull { it.sortOrder } ?: -1) + 1
                val updated = uiState.items + created.copy(sortOrder = nextOrder)
                onUpdateItems(updated)
                showAddEditor = false
            },
            onDelete = null,
            onDismiss = { showAddEditor = false },
        )
    }

    editingItem?.let { target ->
        ShoppingItemEditorSheet(
            editingItem = target,
            categories = uiState.categories,
            currencySymbol = currencySymbol,
            onSave = { modified ->
                val updated = uiState.items.map { existing ->
                    if (existing.id == target.id) {
                        modified.copy(id = target.id, sortOrder = target.sortOrder)
                    } else {
                        existing
                    }
                }
                onUpdateItems(updated)
                editingItem = null
            },
            onDelete = {
                val remaining = uiState.items
                    .filterNot { it.id == target.id }
                    .sortedBy { it.sortOrder }
                    .mapIndexed { newOrder, rec -> rec.copy(sortOrder = newOrder) }
                onUpdateItems(remaining)
                editingItem = null
            },
            onDismiss = { editingItem = null },
        )
    }
}

@Composable
private fun SortModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) cs.surface else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 11.dp, vertical = 5.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) cs.onSurface else cs.onSurfaceVariant,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShoppingItemEditorSheet(
    editingItem: TransactionItemRecord?,
    categories: List<CategoryRecord>,
    currencySymbol: String,
    onSave: (TransactionItemRecord) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val targetLevel1 = remember(categories) {
        categories
            .filter { !it.isArchived && !it.isSubCategory && it.kind == DomainTransactionKind.EXPENSE && it.id != "cat_shopping" }
            .ifEmpty {
                categories.filter { !it.isArchived && !it.isSubCategory && it.kind == DomainTransactionKind.EXPENSE }
            }
    }

    val initialCat = remember(editingItem, categories) {
        editingItem?.let { item -> categories.firstOrNull { it.id == item.categoryId } }
    }
    var selectedParentId by remember(editingItem, targetLevel1) {
        val resolvedParent = initialCat?.parentId ?: initialCat?.id ?: targetLevel1.firstOrNull()?.id.orEmpty()
        mutableStateOf(resolvedParent)
    }
    var selectedSubId by remember(editingItem) {
        mutableStateOf(if (initialCat?.isSubCategory == true) initialCat.id else null)
    }
    var itemNameInput by remember(editingItem) { mutableStateOf(editingItem?.name.orEmpty()) }
    var unitPriceInput by remember(editingItem) {
        val initialCents = editingItem?.unitPriceCents?.takeIf { it > 0L } ?: editingItem?.subtotalCents ?: 0L
        val formatted = if (initialCents > 0L) {
            BigDecimal(initialCents).movePointLeft(2).stripTrailingZeros().toPlainString()
        } else {
            ""
        }
        mutableStateOf(formatted)
    }
    var quantity by remember(editingItem) { mutableIntStateOf((editingItem?.quantity ?: 1).coerceIn(1, 99)) }

    val selectedParent = targetLevel1.firstOrNull { it.id == selectedParentId } ?: targetLevel1.firstOrNull()
    val subOptions = remember(categories, selectedParent) {
        if (selectedParent == null) emptyList()
        else categories.filter { !it.isArchived && it.parentId == selectedParent.id }
    }
    val selectedSub = subOptions.firstOrNull { it.id == selectedSubId }
    val effectiveCat = selectedSub ?: selectedParent

    val parsedUnitCents = remember(unitPriceInput) {
        val bd = unitPriceInput.trim().toBigDecimalOrNull()
        if (bd != null && bd > BigDecimal.ZERO) {
            bd.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
        } else {
            0L
        }
    }
    val subtotalCents = parsedUnitCents * quantity

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .centloreClearFocusOnTap()
                .centloreImeAwareBottomPadding()
                .heightIn(max = 660.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (editingItem == null) R.string.shopping_list_editor_add_title else R.string.shopping_list_editor_edit_title,
                    ),
                    style = TextStyle(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                if (onDelete != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.errorContainer.copy(alpha = 0.85f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onDelete,
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.common_delete),
                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.error),
                        )
                    }
                }
            }

            // 真实消费去向大类选择
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                targetLevel1.forEach { cat ->
                    val active = cat.id == selectedParent?.id
                    val g = runCatching { GlyphKind.valueOf(cat.glyphKey) }.getOrDefault(GlyphKind.DINING_BOWL)
                    val t = runCatching { FlowerSemanticTone.valueOf(cat.toneKey) }.getOrDefault(FlowerSemanticTone.PRIMARY_CONTAINER)
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) cs.primary else cs.surfaceContainerLow)
                            .border(1.dp, if (active) cs.primary else cs.outlineVariant.copy(alpha = 0.45f), CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    selectedParentId = cat.id
                                    selectedSubId = null
                                },
                            )
                            .padding(start = 6.dp, end = 11.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        CategoryStickerBadge(glyph = g, tone = t, size = 22.dp, iconSize = 11.dp)
                        Text(
                            text = PresetTextLocalizer.categoryName(cat.id, cat.name),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) cs.onPrimary else cs.onSurface,
                            ),
                        )
                    }
                }
            }

            // 细分贴纸选择
            if (subOptions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    subOptions.forEach { sub ->
                        val active = sub.id == selectedSub?.id
                        val g = runCatching { GlyphKind.valueOf(sub.glyphKey) }.getOrDefault(GlyphKind.DINING_BOWL)
                        val t = runCatching { FlowerSemanticTone.valueOf(sub.toneKey) }.getOrDefault(FlowerSemanticTone.PRIMARY_CONTAINER)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) cs.primaryContainer else cs.surfaceContainerLow)
                                .border(1.dp, if (active) cs.primary else cs.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { selectedSubId = if (selectedSubId == sub.id) null else sub.id },
                                )
                                .padding(start = 5.dp, end = 9.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            CategoryStickerBadge(
                                glyph = g,
                                tone = t,
                                stickerKind = sub.stickerKind,
                                stickerValue = sub.stickerValue,
                                size = 24.dp,
                                iconSize = 12.dp,
                            )
                            Text(
                                text = PresetTextLocalizer.categoryName(sub.id, sub.name),
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) cs.primary else cs.onSurface,
                                ),
                            )
                        }
                    }
                }
            }

            LabeledExpressiveInputField(
                label = stringResource(R.string.shopping_itemize_item_name_label),
                value = itemNameInput,
                onValueChange = { itemNameInput = it.take(18) },
                placeholder = effectiveCat?.name ?: stringResource(R.string.shopping_itemize_item_name_hint),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                LabeledExpressiveInputField(
                    label = stringResource(R.string.shopping_itemize_unit_price_label),
                    value = unitPriceInput,
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() || it == '.' }
                        if (clean.count { it == '.' } <= 1 && clean.substringAfter('.', "").length <= 2) {
                            unitPriceInput = clean.take(9)
                        }
                    },
                    placeholder = "0.00",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                )

                ShoppingQuantityStepper(
                    quantity = quantity,
                    onQuantityChange = { quantity = it },
                )
            }

            if (subtotalCents > 0L && quantity > 1) {
                Text(
                    text = stringResource(
                        R.string.shopping_itemize_subtotal_preview_format,
                        "$currencySymbol${formatCentsGrouped(parsedUnitCents)}",
                        quantity,
                        "$currencySymbol${formatCentsGrouped(subtotalCents)}",
                    ),
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.primary,
                        fontFeatureSettings = TABULAR_NUMS,
                    ),
                )
            }

            Spacer(Modifier.height(4.dp))

            ExpressivePrimaryPillButton(
                text = stringResource(if (editingItem == null) R.string.shopping_itemize_add_btn else R.string.common_save_changes),
                enabled = parsedUnitCents > 0L,
                heightDp = 52,
                onClick = {
                    val cat = effectiveCat ?: return@ExpressivePrimaryPillButton
                    val resolvedName = itemNameInput.trim().ifEmpty { cat.name }
                    onSave(
                        TransactionItemRecord(
                            id = editingItem?.id ?: "item_${UUID.randomUUID()}",
                            transactionId = editingItem?.transactionId.orEmpty(),
                            name = resolvedName,
                            quantity = quantity,
                            unitPriceCents = parsedUnitCents,
                            subtotalCents = subtotalCents,
                            sortOrder = editingItem?.sortOrder ?: 0,
                            categoryId = cat.id,
                            categoryName = cat.name,
                            statsGroup = cat.statsGroup,
                            glyphKey = cat.glyphKey,
                            toneKey = cat.toneKey,
                            stickerKind = cat.stickerKind,
                            stickerValue = cat.stickerValue,
                        ),
                    )
                },
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "ShoppingList Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "ShoppingList Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ShoppingListScreenPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        ShoppingListScreen(
            uiState = TransactionDetailUiState(
                transaction = com.centlore.app.core.model.Transaction(
                    id = "tx_sl1",
                    title = "超市购物",
                    kind = com.centlore.app.core.model.TransactionKind.EXPENSE,
                    categoryId = "cat_shopping",
                    categoryName = "购物",
                    statsGroup = "购物",
                    glyph = GlyphKind.SHOPPING_BAG,
                    tone = FlowerSemanticTone.SHOPPING_AMBER,
                    accountName = "微信支付",
                    amountCents = 6_800L,
                    timeOrDateLabel = "19:20",
                    dateGroupLabel = "今天",
                ),
                items = listOf(
                    TransactionItemRecord(
                        id = "si_1",
                        transactionId = "tx_sl1",
                        name = "鲜牛奶",
                        quantity = 2,
                        unitPriceCents = 1_450L,
                        subtotalCents = 2_900L,
                        categoryId = "cat_drink",
                        categoryName = "饮品",
                        statsGroup = "饮品",
                        glyphKey = "COFFEE_CUP",
                        toneKey = "DINING_PEACH",
                    ),
                ),
            ),
            onBack = {},
            onUpdateItems = {},
        )
    }
}
