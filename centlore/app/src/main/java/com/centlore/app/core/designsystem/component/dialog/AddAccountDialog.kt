package com.centlore.app.core.designsystem.component.dialog

import androidx.annotation.StringRes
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.model.Account
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind

private enum class AccountCategoryKind(
    @StringRes val labelRes: Int,
    @StringRes val defaultSubtitleRes: Int,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
) {
    DEBIT_CARD(R.string.account_type_debit, R.string.account_type_debit_sub, GlyphKind.DEBIT_CARD, FlowerSemanticTone.TRANSIT),
    CREDIT_CARD(R.string.account_type_credit, R.string.account_type_credit_sub, GlyphKind.CREDIT_CARD, FlowerSemanticTone.DINING),
    OTHER_PAYMENT(R.string.account_type_other, R.string.account_type_other_sub, GlyphKind.WALLET_OTHER, FlowerSemanticTone.SALAD_WECHAT),
}

private data class InstitutionOption(
    @StringRes val shortNameRes: Int,
    @StringRes val defaultAccountNameRes: Int,
    @StringRes val defaultSubtitleRes: Int,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val isCustom: Boolean = false,
)

// 10 家主流及区域银行官方矢量 Logo + 其他银行自定义
private val BankInstitutionOptions = listOf(
    InstitutionOption(R.string.bank_cmb, R.string.bank_cmb, R.string.account_type_debit_sub, GlyphKind.BANK_CMB, FlowerSemanticTone.FITNESS_BANK),
    InstitutionOption(R.string.bank_icbc, R.string.bank_icbc_full, R.string.account_type_debit_sub, GlyphKind.BANK_ICBC, FlowerSemanticTone.DINING),
    InstitutionOption(R.string.bank_ccb, R.string.bank_ccb_full, R.string.account_type_debit_sub, GlyphKind.BANK_CCB, FlowerSemanticTone.TRANSIT),
    InstitutionOption(R.string.bank_abc, R.string.bank_abc_full, R.string.account_type_debit_sub, GlyphKind.BANK_ABC, FlowerSemanticTone.SALAD_WECHAT),
    InstitutionOption(R.string.bank_boc, R.string.bank_boc, R.string.account_type_debit_sub, GlyphKind.BANK_BOC, FlowerSemanticTone.FITNESS_BANK),
    InstitutionOption(R.string.bank_bocom, R.string.bank_bocom, R.string.account_type_debit_sub, GlyphKind.BANK_BOCOM, FlowerSemanticTone.TRANSIT),
    InstitutionOption(R.string.bank_psbc, R.string.bank_psbc, R.string.account_type_debit_sub, GlyphKind.BANK_PSBC, FlowerSemanticTone.SALAD_WECHAT),
    InstitutionOption(R.string.bank_pingan, R.string.bank_pingan, R.string.account_type_debit_sub, GlyphKind.BANK_PINGAN, FlowerSemanticTone.SHOPPING_AMBER),
    InstitutionOption(R.string.bank_jsb, R.string.bank_jsb, R.string.account_type_debit_sub, GlyphKind.BANK_JSB, FlowerSemanticTone.TRANSIT),
    InstitutionOption(R.string.bank_jsrcb, R.string.bank_jsrcb, R.string.account_type_debit_sub, GlyphKind.BANK_JSRCB, FlowerSemanticTone.FITNESS_BANK),
    InstitutionOption(R.string.bank_other, R.string.bank_other, R.string.bank_other_sub, GlyphKind.BANK_HALL, FlowerSemanticTone.NEUTRAL, isCustom = true),
)

// 其他支付方式（微信支付、支付宝、现金钱包 + 自定义其他支付方式，与银行厂商保持完全统一的展示位）
private val OtherPaymentOptions = listOf(
    InstitutionOption(R.string.payment_wechat, R.string.payment_wechat, R.string.payment_wechat_sub, GlyphKind.WECHAT_BUBBLE, FlowerSemanticTone.SALAD_WECHAT),
    InstitutionOption(R.string.payment_alipay, R.string.payment_alipay, R.string.payment_alipay_sub, GlyphKind.ALIPAY_CARD, FlowerSemanticTone.TRANSIT),
    InstitutionOption(R.string.payment_cash, R.string.payment_cash, R.string.payment_cash_sub, GlyphKind.CASH_WALLET, FlowerSemanticTone.SHOPPING_AMBER),
    InstitutionOption(R.string.payment_custom, R.string.payment_custom, R.string.payment_custom_sub, GlyphKind.SPARKLE_STAR, FlowerSemanticTone.NEUTRAL, isCustom = true),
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
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        rawBalance: String,
        subtitle: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        isCreditCard: Boolean,
    ) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = editingAccount != null
    val creditKeyword = stringResource(R.string.account_type_credit)
    val debitSubDefault = stringResource(R.string.account_type_debit_sub)
    val creditSubDefault = stringResource(R.string.account_type_credit_sub)

    val initialCategory = remember(editingAccount) {
        when {
            editingAccount == null -> AccountCategoryKind.DEBIT_CARD
            editingAccount.isCreditCard -> AccountCategoryKind.CREDIT_CARD
            OtherPaymentOptions.any { it.glyph == editingAccount.glyph } -> AccountCategoryKind.OTHER_PAYMENT
            editingAccount.onboardingName.contains(creditKeyword) || editingAccount.subtitle.contains(creditKeyword) -> AccountCategoryKind.CREDIT_CARD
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

    val defaultInitialBankName = stringResource(BankInstitutionOptions[0].shortNameRes)
    var name by remember(editingAccount) {
        mutableStateOf(editingAccount?.onboardingName ?: defaultInitialBankName)
    }
    var remark by remember(editingAccount) {
        val rawSub = editingAccount?.subtitle.orEmpty()
        mutableStateOf(
            if (rawSub == debitSubDefault || rawSub == creditSubDefault) "" else rawSub,
        )
    }
    var rawBalance by remember(editingAccount) {
        mutableStateOf(editingAccount?.onboardingRawInput?.removePrefix("-").orEmpty())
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
            category == AccountCategoryKind.CREDIT_CARD -> context.getString(
                R.string.account_credit_suffix_format,
                context.getString(option.shortNameRes),
            )
            else -> context.getString(option.shortNameRes)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier
            .statusBarsPadding()
            .padding(top = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .centloreClearFocusOnTap()
                .centloreImeAwareBottomPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(if (isEditing) R.string.account_sheet_edit_title else R.string.account_sheet_add_title),
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                if (isEditing && onDelete != null) {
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
                            .padding(horizontal = 13.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.account_sheet_delete),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.error,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.account_sheet_subtitle),
                style = TextStyle(
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Spacer(Modifier.height(12.dp))

            // 1. 账户大类（3 列宽幅横向卡片：银行卡 / 信用卡 / 其他支付方式）
            SectionLabel(stringResource(R.string.account_sheet_section_type))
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
                                    focusManager.clearFocus()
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
                            text = stringResource(category.labelRes),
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
                stringResource(
                    if (selectedCategory == AccountCategoryKind.OTHER_PAYMENT) {
                        R.string.account_sheet_section_other_channel
                    } else {
                        R.string.account_sheet_section_bank
                    },
                ),
            )
            Spacer(Modifier.height(6.dp))

            val isBankPicker = selectedCategory != AccountCategoryKind.OTHER_PAYMENT
            val pickerContainerMod = if (isBankPicker) {
                Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(cs.surfaceContainerLow.copy(alpha = 0.42f))
                    .padding(6.dp)
                    .verticalScroll(rememberScrollState())
            } else {
                Modifier.fillMaxWidth()
            }
            Column(
                modifier = pickerContainerMod,
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                val columns = if (isBankPicker) 3 else 2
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
                                                focusManager.clearFocus()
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
                                        text = stringResource(option.shortNameRes),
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
                                                focusManager.clearFocus()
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
                                        text = stringResource(option.shortNameRes),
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
                        repeat(columns - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 3. 连续分组输入卡片（名称 / 备注 / 余额）
            SectionLabel(stringResource(R.string.account_sheet_section_info))
            Spacer(Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                SheetInputRow(
                    label = stringResource(R.string.account_sheet_field_name),
                    value = name,
                    placeholder = stringResource(
                        when {
                            activeOption.isCustom && selectedCategory == AccountCategoryKind.OTHER_PAYMENT -> R.string.account_sheet_field_name_placeholder_other
                            activeOption.isCustom -> R.string.account_sheet_field_name_placeholder_bank
                            else -> R.string.account_sheet_field_name_placeholder
                        },
                    ),
                    shape = contiguousGroupItemShape(0, 3),
                    onValueChange = { name = it.take(16) },
                )

                SheetInputRow(
                    label = stringResource(R.string.account_sheet_field_remark),
                    value = remark,
                    placeholder = stringResource(R.string.account_sheet_field_remark_placeholder),
                    shape = contiguousGroupItemShape(1, 3),
                    onValueChange = { remark = it.take(20) },
                )

                val balanceFocusRequester = remember { FocusRequester() }
                var balanceFocused by remember { mutableStateOf(false) }
                val balanceRowShape = contiguousGroupItemShape(2, 3)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(balanceRowShape)
                        .background(cs.surfaceContainerLow)
                        .border(
                            width = if (balanceFocused) 1.6.dp else 0.dp,
                            color = if (balanceFocused) cs.primary else Color.Transparent,
                            shape = balanceRowShape,
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { balanceFocusRequester.requestFocus() },
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val isCredit = selectedCategory == AccountCategoryKind.CREDIT_CARD
                    val hasNonZeroDebt = isCredit && (rawBalance.toBigDecimalOrNull()?.compareTo(java.math.BigDecimal.ZERO) ?: 0) > 0
                    Text(
                        text = stringResource(
                            if (isCredit) {
                                R.string.account_sheet_field_credit_debt
                            } else {
                                R.string.account_sheet_field_balance
                            },
                        ),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = cs.onSurfaceVariant),
                    )
                    if (rawBalance.isNotEmpty() && (currencySymbol.isNotEmpty() || hasNonZeroDebt)) {
                        val prefix = buildString {
                            if (hasNonZeroDebt) append("-")
                            if (currencySymbol.isNotEmpty()) append(currencySymbol)
                        }
                        Text(
                            text = prefix,
                            modifier = Modifier.padding(start = 10.dp),
                            style = TextStyle(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasNonZeroDebt) cs.error else cs.primary,
                            ),
                        )
                    }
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
                            color = if (hasNonZeroDebt) cs.error else cs.onSurface,
                            fontFeatureSettings = TABULAR_NUMS,
                            textAlign = TextAlign.End,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp)
                            .focusRequester(balanceFocusRequester)
                            .onFocusChanged { balanceFocused = it.isFocused },
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                if (rawBalance.isEmpty()) {
                                    Text(
                                        text = stringResource(
                                            if (isCredit) {
                                                R.string.account_sheet_field_credit_debt_placeholder
                                            } else {
                                                R.string.account_sheet_field_balance_placeholder
                                            },
                                        ),
                                        maxLines = 1,
                                        style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant.copy(alpha = 0.65f)),
                                    )
                                }
                                inner()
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
                        text = stringResource(R.string.common_cancel),
                        style = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                    )
                }

                val confirmInteraction = remember { MutableInteractionSource() }
                val isBalanceValid = rawBalance.trim().let {
                    it.isNotEmpty() && it != "." && it.toBigDecimalOrNull() != null
                }
                val canSubmit = name.isNotBlank() && isBalanceValid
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
                                val isCredit = selectedCategory == AccountCategoryKind.CREDIT_CARD
                                val fallbackSubtitle = if (isCredit) {
                                    creditSubDefault
                                } else {
                                    context.getString(activeOption.defaultSubtitleRes)
                                }
                                val resolvedSubtitle = remark.trim().ifEmpty { fallbackSubtitle }
                                onConfirm(
                                    name.trim(),
                                    rawBalance.trim(),
                                    resolvedSubtitle,
                                    activeOption.glyph,
                                    activeOption.tone,
                                    isCredit,
                                )
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(if (isEditing) R.string.common_save_changes else R.string.account_sheet_confirm_add),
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
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(cs.surfaceContainerLow)
            .border(
                width = if (isFocused) 1.6.dp else 0.dp,
                color = if (isFocused) cs.primary else Color.Transparent,
                shape = shape,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { focusRequester.requestFocus() },
            )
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
                .padding(start = 12.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { isFocused = it.isFocused },
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            maxLines = 1,
                            style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant.copy(alpha = 0.65f)),
                        )
                    }
                    inner()
                }
            },
        )
    }
}
