package com.centlore.app.core.designsystem.component.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.model.Account
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind

private enum class AccountCategoryKind(
    val label: String,
    val defaultSubtitle: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
) {
    DEBIT_CARD("银行卡", "储蓄卡", GlyphKind.DEBIT_CARD, FlowerSemanticTone.TRANSIT),
    CREDIT_CARD("信用卡", "信用卡", GlyphKind.CREDIT_CARD, FlowerSemanticTone.DINING),
    OTHER_PAYMENT("其他支付方式", "支付账户", GlyphKind.WALLET_OTHER, FlowerSemanticTone.SALAD_WECHAT),
}

private data class InstitutionOption(
    val shortName: String,
    val defaultAccountName: String,
    val defaultSubtitle: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val isCustom: Boolean = false,
)

// 8 家主流银行官方矢量 Logo + 其他银行自定义
private val BankInstitutionOptions = listOf(
    InstitutionOption("招商银行", "招商银行", "储蓄卡", GlyphKind.BANK_CMB, FlowerSemanticTone.FITNESS_BANK),
    InstitutionOption("工商银行", "中国工商银行", "储蓄卡", GlyphKind.BANK_ICBC, FlowerSemanticTone.DINING),
    InstitutionOption("建设银行", "中国建设银行", "储蓄卡", GlyphKind.BANK_CCB, FlowerSemanticTone.TRANSIT),
    InstitutionOption("农业银行", "中国农业银行", "储蓄卡", GlyphKind.BANK_ABC, FlowerSemanticTone.SALAD_WECHAT),
    InstitutionOption("中国银行", "中国银行", "储蓄卡", GlyphKind.BANK_BOC, FlowerSemanticTone.FITNESS_BANK),
    InstitutionOption("交通银行", "交通银行", "储蓄卡", GlyphKind.BANK_BOCOM, FlowerSemanticTone.TRANSIT),
    InstitutionOption("邮储银行", "邮储银行", "储蓄卡", GlyphKind.BANK_PSBC, FlowerSemanticTone.SALAD_WECHAT),
    InstitutionOption("平安银行", "平安银行", "储蓄卡", GlyphKind.BANK_PINGAN, FlowerSemanticTone.SHOPPING_AMBER),
    InstitutionOption("其他银行", "", "银行账户", GlyphKind.BANK_HALL, FlowerSemanticTone.NEUTRAL, isCustom = true),
)

// 其他支付方式（微信支付、支付宝、现金钱包 + 自定义其他支付方式，与银行厂商保持完全统一的展示位）
private val OtherPaymentOptions = listOf(
    InstitutionOption("微信支付", "微信支付", "零钱支付", GlyphKind.WECHAT_BUBBLE, FlowerSemanticTone.SALAD_WECHAT),
    InstitutionOption("支付宝", "支付宝", "余额宝", GlyphKind.ALIPAY_CARD, FlowerSemanticTone.TRANSIT),
    InstitutionOption("现金钱包", "现金钱包", "随身备用", GlyphKind.CASH_WALLET, FlowerSemanticTone.SHOPPING_AMBER),
    InstitutionOption("其他方式", "", "自定义账户", GlyphKind.SPARKLE_STAR, FlowerSemanticTone.NEUTRAL, isCustom = true),
)

// D02_添加/编辑账户底部抽屉（M3 Expressive ModalBottomSheet）：
// - 顶部保留 statusBarsPadding + 32dp 暗幕呼吸区，彻底杜绝顶入状态栏 Bug
// - 支持「新增」与「编辑已有账户」双模式
// - 第一层：银行卡 / 信用卡 / 其他支付方式；第二层：统一展示高清官方原色矢量 Logo
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAccountDialog(
    currencySymbol: String = "¥",
    editingAccount: Account? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, rawBalance: String, subtitle: String, glyph: GlyphKind, tone: FlowerSemanticTone) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = editingAccount != null

    val initialCategory = remember(editingAccount) {
        when {
            editingAccount == null -> AccountCategoryKind.DEBIT_CARD
            OtherPaymentOptions.any { it.glyph == editingAccount.glyph } -> AccountCategoryKind.OTHER_PAYMENT
            editingAccount.onboardingName.contains("信用") || editingAccount.subtitle.contains("信用") -> AccountCategoryKind.CREDIT_CARD
            else -> AccountCategoryKind.DEBIT_CARD
        }
    }
    val initialBankIdx = remember(editingAccount) {
        if (editingAccount == null) 0
        else BankInstitutionOptions.indexOfFirst { it.glyph == editingAccount.glyph }.takeIf { it >= 0 } ?: 0
    }
    val initialOtherIdx = remember(editingAccount) {
        if (editingAccount == null) 0
        else OtherPaymentOptions.indexOfFirst { it.glyph == editingAccount.glyph }.takeIf { it >= 0 } ?: 0
    }

    var selectedCategory by remember(editingAccount) { mutableStateOf(initialCategory) }
    var selectedBankIdx by remember(editingAccount) { mutableIntStateOf(initialBankIdx) }
    var selectedOtherIdx by remember(editingAccount) { mutableIntStateOf(initialOtherIdx) }

    var name by remember(editingAccount) {
        mutableStateOf(editingAccount?.onboardingName ?: BankInstitutionOptions[0].shortName)
    }
    var remark by remember(editingAccount) {
        val rawSub = editingAccount?.subtitle.orEmpty()
        mutableStateOf(if (rawSub == "不计入总资产" || rawSub == "储蓄卡" || rawSub == "信用卡") "" else rawSub)
    }
    var rawBalance by remember(editingAccount) {
        mutableStateOf(editingAccount?.onboardingRawInput.orEmpty())
    }

    val activeOptions = if (selectedCategory == AccountCategoryKind.OTHER_PAYMENT) {
        OtherPaymentOptions
    } else {
        BankInstitutionOptions
    }
    val activeOptionIdx = if (selectedCategory == AccountCategoryKind.OTHER_PAYMENT) {
        selectedOtherIdx
    } else {
        selectedBankIdx
    }
    val activeOption = activeOptions[activeOptionIdx]

    fun applyDefaultName(category: AccountCategoryKind, option: InstitutionOption) {
        name = when {
            option.isCustom -> ""
            category == AccountCategoryKind.CREDIT_CARD -> "${option.shortName}信用卡"
            else -> option.shortName
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier
            .statusBarsPadding()
            .padding(top = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
        ) {
            Text(
                text = if (isEditing) "编辑账户" else "添加账户",
                style = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp,
                    color = cs.onSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "选择账户类型与所属机构，支持备注区分同银行多张卡",
                style = TextStyle(
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Spacer(Modifier.height(12.dp))

            // 1. 账户大类（3 列宽幅横向卡片：银行卡 / 信用卡 / 其他支付方式）
            SectionLabel("账户类型")
            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AccountCategoryKind.entries.forEach { category ->
                    val isSelected = category == selectedCategory
                    val cardShape = RoundedCornerShape(16.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(cardShape)
                            .background(if (isSelected) cs.primaryContainer else cs.surfaceContainerLow)
                            .border(
                                width = if (isSelected) 1.8.dp else 0.dp,
                                color = if (isSelected) cs.primary else Color.Transparent,
                                shape = cardShape,
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.RadioButton,
                                onClick = {
                                    selectedCategory = category
                                    val opt = if (category == AccountCategoryKind.OTHER_PAYMENT) {
                                        OtherPaymentOptions[selectedOtherIdx]
                                    } else {
                                        BankInstitutionOptions[selectedBankIdx]
                                    }
                                    applyDefaultName(category, opt)
                                },
                            )
                            .padding(vertical = 9.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        FlowerDiscIcon(
                            glyph = category.glyph,
                            tone = category.tone,
                            size = 32.dp,
                            iconSize = 16.dp,
                            selected = isSelected,
                        )
                        Text(
                            text = category.label,
                            maxLines = 1,
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 2. 统一机构 / 渠道选择区
            SectionLabel(
                if (selectedCategory == AccountCategoryKind.OTHER_PAYMENT) {
                    "选择支付方式（可自选或自定义）"
                } else {
                    "选择所属银行（未列出可选「其他银行」自填）"
                },
            )
            Spacer(Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                val columns = if (selectedCategory == AccountCategoryKind.OTHER_PAYMENT) 2 else 3
                activeOptions.chunked(columns).forEachIndexed { rowIdx, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        rowItems.forEachIndexed { colIdx, option ->
                            val idx = rowIdx * columns + colIdx
                            val isSelected = idx == activeOptionIdx
                            val shape = RoundedCornerShape(16.dp)
                            if (columns == 2) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(shape)
                                        .background(if (isSelected) cs.primaryContainer else cs.surfaceContainerLow)
                                        .border(
                                            width = if (isSelected) 1.8.dp else 0.dp,
                                            color = if (isSelected) cs.primary else Color.Transparent,
                                            shape = shape,
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.RadioButton,
                                            onClick = {
                                                selectedOtherIdx = idx
                                                applyDefaultName(selectedCategory, option)
                                            },
                                        )
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    FlowerDiscIcon(
                                        glyph = option.glyph,
                                        tone = option.tone,
                                        size = 34.dp,
                                        iconSize = 17.dp,
                                        selected = isSelected,
                                    )
                                    Text(
                                        text = option.shortName,
                                        maxLines = 1,
                                        style = TextStyle(
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(shape)
                                        .background(if (isSelected) cs.primaryContainer else cs.surfaceContainerLow)
                                        .border(
                                            width = if (isSelected) 1.8.dp else 0.dp,
                                            color = if (isSelected) cs.primary else Color.Transparent,
                                            shape = shape,
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.RadioButton,
                                            onClick = {
                                                selectedBankIdx = idx
                                                applyDefaultName(selectedCategory, option)
                                            },
                                        )
                                        .padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    FlowerDiscIcon(
                                        glyph = option.glyph,
                                        tone = option.tone,
                                        size = 34.dp,
                                        iconSize = 17.dp,
                                        selected = isSelected,
                                    )
                                    Text(
                                        text = option.shortName,
                                        maxLines = 1,
                                        style = TextStyle(
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 3. 连续分组输入卡片（名称 / 备注 / 余额）
            SectionLabel("账户信息")
            Spacer(Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                SheetInputRow(
                    label = "账户名称",
                    value = name,
                    placeholder = when {
                        activeOption.isCustom && selectedCategory == AccountCategoryKind.OTHER_PAYMENT -> "如：Apple Pay / 校园卡"
                        activeOption.isCustom -> "输入银行名称"
                        else -> "输入账户名称"
                    },
                    shape = contiguousGroupItemShape(0, 3),
                    onValueChange = { name = it.take(16) },
                )

                SheetInputRow(
                    label = "备注 / 尾号",
                    value = remark,
                    placeholder = "如：工资卡 · 尾号 4821（选填）",
                    shape = contiguousGroupItemShape(1, 3),
                    onValueChange = { remark = it.take(20) },
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(contiguousGroupItemShape(2, 3))
                        .background(cs.surfaceContainerLow)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (selectedCategory == AccountCategoryKind.CREDIT_CARD) "可用额度/余额" else "当前余额",
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = cs.onSurfaceVariant),
                    )
                    BasicTextField(
                        value = rawBalance,
                        onValueChange = { raw ->
                            val cleaned = raw.replace(",", "")
                            if (cleaned.isEmpty() || Regex("^\\d{0,12}(\\.\\d{0,2})?$").matches(cleaned)) {
                                rawBalance = cleaned
                            }
                        },
                        singleLine = true,
                        cursorBrush = SolidColor(cs.primary),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            fontFeatureSettings = TABULAR_NUMS,
                            textAlign = TextAlign.End,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                if (rawBalance.isEmpty()) {
                                    Text(
                                        text = "留空则仅记流水",
                                        style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant.copy(alpha = 0.65f)),
                                    )
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (currencySymbol.isNotEmpty()) {
                                            Text(
                                                text = "$currencySymbol ",
                                                style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = cs.primary),
                                            )
                                        }
                                        inner()
                                    }
                                }
                            }
                        },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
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
                        text = "取消",
                        style = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                    )
                }

                val confirmInteraction = remember { MutableInteractionSource() }
                val canSubmit = name.isNotBlank()
                Box(
                    modifier = Modifier
                        .weight(1.6f)
                        .height(48.dp)
                        .centlorePressScale(confirmInteraction)
                        .clip(CircleShape)
                        .background(if (canSubmit) cs.primary else cs.surfaceContainerHigh)
                        .clickable(
                            interactionSource = confirmInteraction,
                            indication = null,
                            enabled = canSubmit,
                            role = Role.Button,
                            onClick = {
                                val fallbackSubtitle = if (selectedCategory == AccountCategoryKind.CREDIT_CARD) {
                                    "信用卡"
                                } else {
                                    activeOption.defaultSubtitle
                                }
                                val resolvedSubtitle = when {
                                    remark.isNotBlank() -> remark.trim()
                                    rawBalance.isBlank() -> "不计入总资产"
                                    else -> fallbackSubtitle
                                }
                                onConfirm(
                                    name.trim(),
                                    rawBalance.trim(),
                                    resolvedSubtitle,
                                    activeOption.glyph,
                                    activeOption.tone,
                                )
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isEditing) "保存修改" else "确认添加",
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canSubmit) cs.onPrimary else cs.onSurfaceVariant,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val cs = MaterialTheme.colorScheme
    Text(
        text = text,
        modifier = Modifier.padding(start = 4.dp),
        style = TextStyle(
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurfaceVariant,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
    )
}

@Composable
private fun SheetInputRow(
    label: String,
    value: String,
    placeholder: String,
    shape: androidx.compose.ui.graphics.Shape,
    onValueChange: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(cs.surfaceContainerLow)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = cs.onSurfaceVariant),
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(cs.primary),
            textStyle = TextStyle(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                textAlign = TextAlign.End,
            ),
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant.copy(alpha = 0.65f)),
                        )
                    }
                    inner()
                }
            },
        )
    }
}
