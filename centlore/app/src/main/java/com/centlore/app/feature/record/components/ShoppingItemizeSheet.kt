package com.centlore.app.feature.record.components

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.TrashCanIcon
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.TransactionItemRecord
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

// 购物拆账 / 二次分类清单面板：
// - 支持记账中实时拆账与账单详情事后补拆
// - 余额不足自动归入「日常购物」兜底；小计超出实付（满减/优惠券）时统计自动按比例分摊
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingItemizeSheet(
    totalPaymentCents: Long,
    initialItems: List<TransactionItemRecord>,
    categories: List<CategoryRecord>,
    currencySymbol: String = "¥",
    onConfirm: (List<TransactionItemRecord>) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // 供二次分类选择的真实去向一级大类（排除“购物”本身，优先展示具体生活去向）
    val targetLevel1 = remember(categories) {
        categories
            .filter { !it.isArchived && !it.isSubCategory && it.kind == DomainTransactionKind.EXPENSE && it.id != "cat_shopping" }
            .ifEmpty {
                categories.filter { !it.isArchived && !it.isSubCategory && it.kind == DomainTransactionKind.EXPENSE }
            }
    }

    val draftItems = remember(initialItems) {
        mutableStateListOf<TransactionItemRecord>().apply { addAll(initialItems) }
    }
    var selectedParentId by remember(targetLevel1) { mutableStateOf(targetLevel1.firstOrNull()?.id.orEmpty()) }
    var selectedSubId by remember { mutableStateOf<String?>(null) }
    var itemNameInput by remember { mutableStateOf("") }
    var itemPriceInput by remember { mutableStateOf("") }

    val selectedParent = targetLevel1.firstOrNull { it.id == selectedParentId } ?: targetLevel1.firstOrNull()
    val subOptions = remember(categories, selectedParent) {
        if (selectedParent == null) emptyList()
        else categories.filter { !it.isArchived && it.parentId == selectedParent.id }
    }
    val selectedSub = subOptions.firstOrNull { it.id == selectedSubId }
    val effectiveCat = selectedSub ?: selectedParent

    val parsedPriceCents = remember(itemPriceInput) {
        val bd = itemPriceInput.trim().toBigDecimalOrNull()
        if (bd != null && bd > BigDecimal.ZERO) {
            bd.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
        } else {
            0L
        }
    }

    val itemsSubtotalCents = draftItems.sumOf { it.subtotalCents }
    val displayTotalCents = if (totalPaymentCents > 0L) totalPaymentCents else itemsSubtotalCents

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
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 标题与实付汇总
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.shopping_itemize_title),
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                if (displayTotalCents > 0L) {
                    Text(
                        text = stringResource(
                            R.string.shopping_itemize_paid_format,
                            "$currencySymbol${formatCentsGrouped(displayTotalCents)}",
                        ),
                        style = TextStyle(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.primary,
                            fontFeatureSettings = TABULAR_NUMS,
                        ),
                    )
                }
            }

            // 实时拆账状态提示条（余数兜底 / 全额拆分 / 满减按比例折算）
            val statusText = when {
                draftItems.isEmpty() -> stringResource(R.string.shopping_itemize_status_empty)
                totalPaymentCents <= 0L -> stringResource(
                    R.string.shopping_itemize_status_autosum_format,
                    draftItems.size,
                    "$currencySymbol${formatCentsGrouped(itemsSubtotalCents)}",
                )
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
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.primaryContainer.copy(alpha = 0.55f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    text = statusText,
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onPrimaryContainer,
                        lineHeight = 17.sp,
                        fontFeatureSettings = TABULAR_NUMS,
                    ),
                )
            }

            // 已加入的购物清单明细
            if (draftItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    draftItems.forEachIndexed { idx, item ->
                        val itemGlyph = runCatching { GlyphKind.valueOf(item.glyphKey) }.getOrDefault(GlyphKind.SHOPPING_BAG)
                        val itemTone = runCatching { FlowerSemanticTone.valueOf(item.toneKey) }.getOrDefault(FlowerSemanticTone.SHOPPING_AMBER)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(cs.surfaceContainerLow)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CategoryStickerBadge(
                                glyph = itemGlyph,
                                tone = itemTone,
                                stickerKind = item.stickerKind,
                                stickerValue = item.stickerValue,
                                size = 36.dp,
                                iconSize = 16.dp,
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                                )
                                Text(
                                    text = "${item.categoryName} · ${item.statsGroup}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(fontSize = 11.sp, color = cs.onSurfaceVariant),
                                )
                            }
                            Text(
                                text = "$currencySymbol${formatCentsGrouped(item.subtotalCents)}",
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cs.onSurface,
                                    fontFeatureSettings = TABULAR_NUMS,
                                ),
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(cs.errorContainer.copy(alpha = 0.72f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { draftItems.removeAt(idx) },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                TrashCanIcon(tint = cs.error, size = 13.dp)
                            }
                        }
                    }
                }
            }

            // 添加物品表单（二次分类 + 贴纸 + 名称 + 价格）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cs.surfaceContainerLow.copy(alpha = 0.78f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.shopping_itemize_add_header),
                    style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                )

                // 选择真实消费去向大类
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
                                .background(if (active) cs.primary else cs.surface)
                                .border(1.dp, if (active) cs.primary else cs.outlineVariant.copy(alpha = 0.5f), CircleShape)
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
                            CategoryStickerBadge(
                                glyph = g,
                                tone = t,
                                size = 22.dp,
                                iconSize = 11.dp,
                            )
                            Text(
                                text = cat.name,
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) cs.onPrimary else cs.onSurface,
                                ),
                            )
                        }
                    }
                }

                // 若该大类下有细分贴纸，展示一层轻巧细项行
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
                                    .background(if (active) cs.primaryContainer else cs.surface)
                                    .border(1.dp, if (active) cs.primary else cs.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            selectedSubId = if (selectedSubId == sub.id) null else sub.id
                                        },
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
                                    text = sub.name,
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

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LabeledExpressiveInputField(
                        label = stringResource(R.string.shopping_itemize_item_name_label),
                        value = itemNameInput,
                        onValueChange = { itemNameInput = it.take(18) },
                        placeholder = effectiveCat?.name ?: stringResource(R.string.shopping_itemize_item_name_hint),
                        modifier = Modifier.weight(1.25f),
                    )
                    LabeledExpressiveInputField(
                        label = stringResource(R.string.shopping_itemize_item_price_label),
                        value = itemPriceInput,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            if (clean.count { it == '.' } <= 1 && clean.substringAfter('.', "").length <= 2) {
                                itemPriceInput = clean.take(9)
                            }
                        },
                        placeholder = "0.00",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(0.95f),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(if (parsedPriceCents > 0L) cs.primaryContainer else cs.surfaceContainer)
                        .clickable(
                            enabled = parsedPriceCents > 0L,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                val cat = effectiveCat ?: return@clickable
                                val resolvedName = itemNameInput.trim().ifEmpty { cat.name }
                                draftItems.add(
                                    TransactionItemRecord(
                                        id = "item_${UUID.randomUUID()}",
                                        transactionId = "",
                                        name = resolvedName,
                                        quantity = 1,
                                        unitPriceCents = parsedPriceCents,
                                        subtotalCents = parsedPriceCents,
                                        sortOrder = draftItems.size,
                                        categoryId = cat.id,
                                        categoryName = cat.name,
                                        statsGroup = cat.statsGroup,
                                        glyphKey = cat.glyphKey,
                                        toneKey = cat.toneKey,
                                        stickerKind = cat.stickerKind,
                                        stickerValue = cat.stickerValue,
                                    ),
                                )
                                itemNameInput = ""
                                itemPriceInput = ""
                            },
                        )
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.shopping_itemize_add_btn),
                        style = TextStyle(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (parsedPriceCents > 0L) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.5f),
                        ),
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            ExpressivePrimaryPillButton(
                text = if (draftItems.isEmpty()) {
                    stringResource(R.string.shopping_itemize_save_empty_btn)
                } else {
                    stringResource(R.string.shopping_itemize_save_btn_format, draftItems.size)
                },
                heightDp = 52,
                onClick = { onConfirm(draftItems.toList()) },
            )
        }
    }
}

// 购物「完成记账」后自动流转的独立第二页「补充购物清单」（全屏卡片页）：
// - 上方提供「跳过」与账单实付概要；支持按真实消费种类（大类 + 品牌贴纸）逐项补充物品
// - 顶部预留「AI 识别小票（即将上线）」入口占位（详细规范已记录于产品文档附录 B）
@Composable
fun ShoppingItemizePage(
    channelLabel: String,
    totalPaymentCents: Long,
    categories: List<CategoryRecord>,
    currencySymbol: String = "¥",
    onSaveAndClose: (List<TransactionItemRecord>) -> Unit,
    onSkip: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val targetLevel1 = remember(categories) {
        categories
            .filter { !it.isArchived && !it.isSubCategory && it.kind == DomainTransactionKind.EXPENSE && it.id != "cat_shopping" }
            .ifEmpty {
                categories.filter { !it.isArchived && !it.isSubCategory && it.kind == DomainTransactionKind.EXPENSE }
            }
    }

    val draftItems = remember { mutableStateListOf<TransactionItemRecord>() }
    var selectedParentId by remember(targetLevel1) { mutableStateOf(targetLevel1.firstOrNull()?.id.orEmpty()) }
    var selectedSubId by remember { mutableStateOf<String?>(null) }
    var itemNameInput by remember { mutableStateOf("") }
    var itemPriceInput by remember { mutableStateOf("") }

    val selectedParent = targetLevel1.firstOrNull { it.id == selectedParentId } ?: targetLevel1.firstOrNull()
    val subOptions = remember(categories, selectedParent) {
        if (selectedParent == null) emptyList()
        else categories.filter { !it.isArchived && it.parentId == selectedParent.id }
    }
    val selectedSub = subOptions.firstOrNull { it.id == selectedSubId }
    val effectiveCat = selectedSub ?: selectedParent

    val parsedPriceCents = remember(itemPriceInput) {
        val bd = itemPriceInput.trim().toBigDecimalOrNull()
        if (bd != null && bd > BigDecimal.ZERO) {
            bd.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
        } else {
            0L
        }
    }
    val itemsSubtotalCents = draftItems.sumOf { it.subtotalCents }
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
                .clip(sheetShape)
                .background(cs.surface)
                .navigationBarsPadding()
                .centloreImeAwareBottomPadding()
                .padding(horizontal = 20.dp),
        ) {
            // 顶栏：标题 + 跳过
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.shopping_itemize_page_title),
                        style = TextStyle(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = "$channelLabel · ${stringResource(R.string.shopping_itemize_paid_format, "$currencySymbol${formatCentsGrouped(totalPaymentCents)}")}",
                        style = TextStyle(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary,
                            fontFeatureSettings = TABULAR_NUMS,
                        ),
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLow)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onSkip,
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.shopping_itemize_skip_btn),
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 实时拆账状态提示
                val statusText = when {
                    draftItems.isEmpty() -> stringResource(R.string.shopping_itemize_status_empty)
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
                        .clip(RoundedCornerShape(18.dp))
                        .background(cs.primaryContainer.copy(alpha = 0.58f))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    Text(
                        text = statusText,
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onPrimaryContainer,
                            lineHeight = 17.sp,
                            fontFeatureSettings = TABULAR_NUMS,
                        ),
                    )
                }

                // 已添加清单项
                if (draftItems.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        draftItems.forEachIndexed { idx, item ->
                            val itemGlyph = runCatching { GlyphKind.valueOf(item.glyphKey) }.getOrDefault(GlyphKind.SHOPPING_BAG)
                            val itemTone = runCatching { FlowerSemanticTone.valueOf(item.toneKey) }.getOrDefault(FlowerSemanticTone.SHOPPING_AMBER)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(cs.surfaceContainerLow)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CategoryStickerBadge(
                                    glyph = itemGlyph,
                                    tone = itemTone,
                                    stickerKind = item.stickerKind,
                                    stickerValue = item.stickerValue,
                                    size = 36.dp,
                                    iconSize = 16.dp,
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                                    )
                                    Text(
                                        text = "${item.categoryName} · ${item.statsGroup}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(fontSize = 11.sp, color = cs.onSurfaceVariant),
                                    )
                                }
                                Text(
                                    text = "$currencySymbol${formatCentsGrouped(item.subtotalCents)}",
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = cs.onSurface,
                                        fontFeatureSettings = TABULAR_NUMS,
                                    ),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(cs.errorContainer.copy(alpha = 0.72f))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button,
                                            onClick = { draftItems.removeAt(idx) },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    TrashCanIcon(tint = cs.error, size = 13.dp)
                                }
                            }
                        }
                    }
                }

                // 按消费种类添加物品表单
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(cs.surfaceContainerLow.copy(alpha = 0.82f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    Text(
                        text = stringResource(R.string.shopping_itemize_add_header),
                        style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                    )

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
                                    .background(if (active) cs.primary else cs.surface)
                                    .border(1.dp, if (active) cs.primary else cs.outlineVariant.copy(alpha = 0.5f), CircleShape)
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
                                    text = cat.name,
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) cs.onPrimary else cs.onSurface,
                                    ),
                                )
                            }
                        }
                    }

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
                                        .background(if (active) cs.primaryContainer else cs.surface)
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
                                        text = sub.name,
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

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LabeledExpressiveInputField(
                            label = stringResource(R.string.shopping_itemize_item_name_label),
                            value = itemNameInput,
                            onValueChange = { itemNameInput = it.take(18) },
                            placeholder = effectiveCat?.name ?: stringResource(R.string.shopping_itemize_item_name_hint),
                            modifier = Modifier.weight(1.25f),
                        )
                        LabeledExpressiveInputField(
                            label = stringResource(R.string.shopping_itemize_item_price_label),
                            value = itemPriceInput,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() || it == '.' }
                                if (clean.count { it == '.' } <= 1 && clean.substringAfter('.', "").length <= 2) {
                                    itemPriceInput = clean.take(9)
                                }
                            },
                            placeholder = "0.00",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(0.95f),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(if (parsedPriceCents > 0L) cs.primaryContainer else cs.surfaceContainer)
                            .clickable(
                                enabled = parsedPriceCents > 0L,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    val cat = effectiveCat ?: return@clickable
                                    val resolvedName = itemNameInput.trim().ifEmpty { cat.name }
                                    draftItems.add(
                                        TransactionItemRecord(
                                            id = "item_${UUID.randomUUID()}",
                                            transactionId = "",
                                            name = resolvedName,
                                            quantity = 1,
                                            unitPriceCents = parsedPriceCents,
                                            subtotalCents = parsedPriceCents,
                                            sortOrder = draftItems.size,
                                            categoryId = cat.id,
                                            categoryName = cat.name,
                                            statsGroup = cat.statsGroup,
                                            glyphKey = cat.glyphKey,
                                            toneKey = cat.toneKey,
                                            stickerKind = cat.stickerKind,
                                            stickerValue = cat.stickerValue,
                                        ),
                                    )
                                    itemNameInput = ""
                                    itemPriceInput = ""
                                },
                            )
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.shopping_itemize_add_btn),
                            style = TextStyle(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (parsedPriceCents > 0L) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.5f),
                            ),
                        )
                    }
                }
            }

            ExpressivePrimaryPillButton(
                text = if (draftItems.isEmpty()) {
                    stringResource(R.string.shopping_itemize_done_no_items)
                } else {
                    stringResource(R.string.shopping_itemize_save_btn_format, draftItems.size)
                },
                heightDp = 54,
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
                onClick = { onSaveAndClose(draftItems.toList()) },
            )
        }
    }
}
