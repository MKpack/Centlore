package com.centlore.app.feature.home.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CloseCrossIcon
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.TrashCanIcon
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.designsystem.component.dialog.AccountPickerBottomSheet
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.Account
import com.centlore.app.core.locale.PresetTextLocalizer
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.QuickTemplateItem
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import java.math.BigDecimal
import java.math.RoundingMode

// 沿用「+ 记一笔」同款模板交互的快捷预设管理面板：
// - 金额大舞台 + 4 列八瓣花盘分类网格 + 二级品牌贴纸 + 同款支付方式选择器 + 留空自动命名
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickTemplateSettingsSheet(
    templates: List<QuickTemplateItem>,
    categories: List<CategoryRecord>,
    accounts: List<Account>,
    onAddTemplate: (
        title: String,
        amountCents: Long,
        categoryName: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        accountName: String,
        stickerKind: String,
        stickerValue: String,
    ) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val level1Expense = remember(categories) {
        categories.filter { !it.isArchived && !it.isSubCategory && it.kind == DomainTransactionKind.EXPENSE }
    }

    var amountInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var selectedCatId by remember(level1Expense) { mutableStateOf(level1Expense.firstOrNull()?.id.orEmpty()) }
    var selectedSubId by remember { mutableStateOf<String?>(null) }
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id) }
    var showAccountPicker by remember { mutableStateOf(false) }

    val selectedCat = level1Expense.firstOrNull { it.id == selectedCatId } ?: level1Expense.firstOrNull()
    val subOptions = remember(categories, selectedCat) {
        if (selectedCat == null) emptyList()
        else categories.filter { !it.isArchived && it.parentId == selectedCat.id }
    }
    val selectedSub = subOptions.firstOrNull { it.id == selectedSubId }
    val effectiveCat = selectedSub ?: selectedCat
    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId } ?: accounts.firstOrNull()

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
                .heightIn(max = 700.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.home_quick_tpl_sheet_title),
                style = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = cs.onSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            // 使用说明卡片
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cs.primaryContainer.copy(alpha = 0.55f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FlowerDiscIcon(
                    glyph = GlyphKind.SPARKLE_STAR,
                    tone = FlowerSemanticTone.PRIMARY_CONTAINER,
                    size = 30.dp,
                    iconSize = 14.dp,
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = stringResource(R.string.home_quick_tpl_usage_title),
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimaryContainer,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = stringResource(R.string.home_quick_tpl_usage_desc),
                        style = TextStyle(
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = cs.onPrimaryContainer.copy(alpha = 0.80f),
                        ),
                    )
                }
            }

            // 已有快捷模板（带品牌贴纸）
            if (templates.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    templates.forEach { tpl ->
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
                                glyph = tpl.glyph,
                                tone = tpl.tone,
                                stickerKind = tpl.stickerKind,
                                stickerValue = tpl.stickerValue,
                                size = 36.dp,
                                iconSize = 16.dp,
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tpl.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                                )
                                Text(
                                    text = tpl.subtitle.ifBlank {
                                        "${tpl.categoryName} · ${tpl.accountName.ifBlank { stringResource(R.string.home_quick_tpl_default_acc) }}"
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(fontSize = 11.sp, color = cs.onSurfaceVariant),
                                )
                            }
                            Text(
                                text = "¥ ${formatCentsGrouped(tpl.amountCents)}",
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
                                        onClick = { onDeleteTemplate(tpl.id) },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                TrashCanIcon(tint = cs.error, size = 13.dp)
                            }
                        }
                    }
                }
            }

            // 「+ 记一笔」同款金额大舞台
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(cs.primaryContainer)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.home_quick_tpl_add_section),
                        style = TextStyle(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimaryContainer.copy(alpha = 0.78f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    effectiveCat?.let { cat ->
                        val g = runCatching { GlyphKind.valueOf(cat.glyphKey) }.getOrDefault(GlyphKind.DINING_BOWL)
                        val t = runCatching { FlowerSemanticTone.valueOf(cat.toneKey) }.getOrDefault(FlowerSemanticTone.DINING)
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surface.copy(alpha = 0.8f))
                                .padding(start = 4.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            CategoryStickerBadge(
                                glyph = g,
                                tone = t,
                                stickerKind = cat.stickerKind,
                                stickerValue = cat.stickerValue,
                                size = 18.dp,
                                iconSize = 10.dp,
                            )
                            Text(
                                text = PresetTextLocalizer.categoryName(cat.id, cat.name),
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "¥",
                        style = TextStyle(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.primary,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    BasicTextField(
                        value = amountInput,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            if (clean.count { it == '.' } <= 1 && clean.substringAfter('.', "").length <= 2) {
                                amountInput = clean.take(9)
                            }
                        },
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
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-1.2).sp,
                            color = cs.onPrimaryContainer,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (amountInput.isEmpty()) {
                                    Text(
                                        text = "0.00",
                                        style = TextStyle(
                                            fontSize = 36.sp,
                                            fontWeight = FontWeight.Black,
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
                    if (amountInput.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(cs.surface.copy(alpha = 0.7f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { amountInput = "" },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            CloseCrossIcon(tint = cs.onSurfaceVariant, size = 10.dp, strokeWidthDp = 2.4.dp)
                        }
                    }
                }
            }

            // 「+ 记一笔」同款 4 列八瓣花盘分类网格
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                level1Expense.chunked(4).forEach { rowCats ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowCats.forEach { cat ->
                            val active = cat.id == selectedCat?.id
                            val g = runCatching { GlyphKind.valueOf(cat.glyphKey) }.getOrDefault(GlyphKind.DINING_BOWL)
                            val t = runCatching { FlowerSemanticTone.valueOf(cat.toneKey) }.getOrDefault(FlowerSemanticTone.DINING)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.RadioButton,
                                        onClick = {
                                            focusManager.clearFocus()
                                            selectedCatId = cat.id
                                            selectedSubId = null
                                        },
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                FlowerDiscIcon(
                                    glyph = g,
                                    tone = t,
                                    size = 46.dp,
                                    iconSize = 20.dp,
                                    selected = active,
                                )
                                Text(
                                    text = PresetTextLocalizer.categoryName(cat.id, cat.name),
                                    maxLines = 1,
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) cs.primary else cs.onSurfaceVariant,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }
                        repeat(4 - rowCats.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // 「+ 记一笔」同款二级单品 / 品牌贴纸横排（固定高度防抖动）
            if (subOptions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(cs.surfaceContainerLow.copy(alpha = 0.72f))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    subOptions.forEach { sub ->
                        val active = sub.id == selectedSub?.id
                        val g = runCatching { GlyphKind.valueOf(sub.glyphKey) }.getOrDefault(GlyphKind.DINING_BOWL)
                        val t = runCatching { FlowerSemanticTone.valueOf(sub.toneKey) }.getOrDefault(FlowerSemanticTone.DINING)
                        Row(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) cs.primaryContainer else cs.surface)
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) cs.primary else cs.outlineVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        focusManager.clearFocus()
                                        selectedSubId = if (selectedSubId == sub.id) null else sub.id
                                    },
                                )
                                .padding(start = 5.dp, end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            CategoryStickerBadge(
                                glyph = g,
                                tone = t,
                                stickerKind = sub.stickerKind,
                                stickerValue = sub.stickerValue,
                                size = 26.dp,
                                iconSize = 13.dp,
                            )
                            Text(
                                text = PresetTextLocalizer.categoryName(sub.id, sub.name),
                                maxLines = 1,
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) cs.primary else cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                }
            }

            // 同款支付方式选择行 + 备注名称行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1.15f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(cs.surfaceContainerLow)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it.take(12) },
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
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (noteInput.isEmpty()) {
                                    Text(
                                        text = effectiveCat?.let {
                                            stringResource(R.string.record_note_placeholder_sub_format, it.name)
                                        } ?: stringResource(R.string.home_quick_tpl_name_hint),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(
                                            fontSize = 12.5.sp,
                                            color = cs.onSurfaceVariant.copy(alpha = 0.72f),
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }

                if (accounts.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .weight(0.85f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(cs.surfaceContainerLow)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    focusManager.clearFocus()
                                    showAccountPicker = true
                                },
                            )
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        val acc = selectedAccount
                        if (acc != null) {
                            FlowerDiscIcon(
                                glyph = acc.glyph,
                                tone = acc.tone,
                                size = 28.dp,
                                iconSize = 14.dp,
                            )
                            Text(
                                text = acc.profileName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                                style = TextStyle(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                        Text(
                            text = "⌄",
                            style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant),
                        )
                    }
                }
            }

            ExpressivePrimaryPillButton(
                text = stringResource(R.string.home_quick_tpl_add_btn),
                enabled = parsedCents > 0L && effectiveCat != null,
                heightDp = 50,
                onClick = {
                    val cat = effectiveCat ?: return@ExpressivePrimaryPillButton
                    val glyph = runCatching { GlyphKind.valueOf(cat.glyphKey) }.getOrDefault(GlyphKind.DINING_BOWL)
                    val tone = runCatching { FlowerSemanticTone.valueOf(cat.toneKey) }.getOrDefault(FlowerSemanticTone.DINING)
                    val title = noteInput.trim().ifEmpty { cat.name }
                    onAddTemplate(
                        title,
                        parsedCents,
                        cat.name,
                        glyph,
                        tone,
                        selectedAccount?.profileName.orEmpty(),
                        cat.stickerKind,
                        cat.stickerValue,
                    )
                    amountInput = ""
                    noteInput = ""
                    focusManager.clearFocus()
                },
            )
        }
    }

    if (showAccountPicker) {
        AccountPickerBottomSheet(
            title = stringResource(R.string.record_account_picker_title),
            accounts = accounts,
            selectedAccountId = selectedAccount?.id,
            onSelectAccount = { acc ->
                selectedAccountId = acc.id
                showAccountPicker = false
            },
            onDismiss = { showAccountPicker = false },
        )
    }
}
