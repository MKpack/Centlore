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
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.TrashCanIcon
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.Account
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.QuickTemplateItem
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import java.math.BigDecimal
import java.math.RoundingMode

// 主页「快捷记账模板」管理面板（同步驱动主页快捷区与长按 + 快捷入账菜单）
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
    ) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val level1Expense = remember(categories) {
        categories.filter { !it.isArchived && !it.isSubCategory && it.kind == DomainTransactionKind.EXPENSE }
    }

    var titleInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var selectedCatId by remember { mutableStateOf(level1Expense.firstOrNull()?.id.orEmpty()) }
    var selectedAccName by remember { mutableStateOf(accounts.firstOrNull()?.profileName ?: "") }

    val selectedCat = level1Expense.firstOrNull { it.id == selectedCatId } ?: level1Expense.firstOrNull()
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
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .centloreClearFocusOnTap()
                .centloreImeAwareBottomPadding()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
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
            Text(
                text = stringResource(R.string.home_quick_tpl_sheet_sub),
                style = TextStyle(fontSize = 12.5.sp, color = cs.onSurfaceVariant),
            )

            // 已有快捷模板列表
            if (templates.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    templates.forEach { tpl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(cs.surfaceContainerLow)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FlowerDiscIcon(
                                glyph = tpl.glyph,
                                tone = tpl.tone,
                                size = 38.dp,
                                iconSize = 17.dp,
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tpl.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                                )
                                Text(
                                    text = "${tpl.categoryName} · ${tpl.accountName.ifBlank { stringResource(R.string.home_quick_tpl_default_acc) }}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(fontSize = 11.5.sp, color = cs.onSurfaceVariant),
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
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(cs.errorContainer.copy(alpha = 0.7f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { onDeleteTemplate(tpl.id) },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                TrashCanIcon(tint = cs.error, size = 14.dp)
                            }
                        }
                    }
                }
            }

            // 新增快捷模板表单
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cs.surfaceContainerLow.copy(alpha = 0.7f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_quick_tpl_add_section),
                    style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LabeledExpressiveInputField(
                        label = stringResource(R.string.home_quick_tpl_name_label),
                        value = titleInput,
                        onValueChange = { titleInput = it.take(12) },
                        placeholder = stringResource(R.string.home_quick_tpl_name_hint),
                        modifier = Modifier.weight(1.2f),
                    )
                    LabeledExpressiveInputField(
                        label = stringResource(R.string.home_quick_tpl_amount_label),
                        value = amountInput,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            if (clean.count { it == '.' } <= 1 && clean.substringAfter('.', "").length <= 2) {
                                amountInput = clean.take(9)
                            }
                        },
                        placeholder = "0.00",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                }

                // 选择分类
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    level1Expense.forEach { cat ->
                        val active = cat.id == selectedCat?.id
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) cs.primary else cs.surface)
                                .border(1.dp, if (active) cs.primary else cs.outlineVariant.copy(alpha = 0.6f), CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { selectedCatId = cat.id },
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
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

                // 选择账户（若用户已添加账户）
                if (accounts.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        accounts.forEach { acc ->
                            val label = if (acc.subtitle.isNotBlank()) "${acc.profileName}·${acc.subtitle}" else acc.profileName
                            val active = acc.profileName == selectedAccName
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) cs.primaryContainer else cs.surface)
                                    .border(1.dp, if (active) cs.primary else cs.outlineVariant.copy(alpha = 0.6f), CircleShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { selectedAccName = acc.profileName },
                                    )
                                    .padding(horizontal = 11.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) cs.primary else cs.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                ExpressivePrimaryPillButton(
                    text = stringResource(R.string.home_quick_tpl_add_btn),
                    enabled = titleInput.trim().isNotEmpty() && parsedCents > 0L,
                    heightDp = 48,
                    onClick = {
                        val cat = selectedCat
                        val glyph = cat?.glyphKey?.let { runCatching { GlyphKind.valueOf(it) }.getOrNull() }
                            ?: GlyphKind.DINING_BOWL
                        val tone = cat?.toneKey?.let { runCatching { FlowerSemanticTone.valueOf(it) }.getOrNull() }
                            ?: FlowerSemanticTone.DINING
                        onAddTemplate(
                            titleInput.trim(),
                            parsedCents,
                            cat?.name ?: "餐饮",
                            glyph,
                            tone,
                            selectedAccName,
                        )
                        titleInput = ""
                        amountInput = ""
                    },
                )
            }
        }
    }
}
