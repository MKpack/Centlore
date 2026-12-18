package com.centlore.app.core.designsystem.component.dialog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind

private data class AccountTypePreset(
    val id: String,
    val label: String,
    val defaultName: String,
    val defaultSubtitle: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val supportsBankPicker: Boolean = false,
)

private data class BankBrandPreset(
    val shortName: String,
    val fullName: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val isCustomOther: Boolean = false,
)

private val AccountTypePresets = listOf(
    AccountTypePreset("wechat", "微信", "微信零钱", "零钱支付", GlyphKind.WECHAT_BUBBLE, FlowerSemanticTone.SALAD_WECHAT),
    AccountTypePreset("alipay", "支付宝", "支付宝", "余额宝", GlyphKind.ALIPAY_CARD, FlowerSemanticTone.TRANSIT),
    AccountTypePreset("bank", "银行卡", "招商银行", "储蓄卡", GlyphKind.BANK_CMB, FlowerSemanticTone.FITNESS_BANK, supportsBankPicker = true),
    AccountTypePreset("credit", "信用卡", "招商银行信用卡", "信用账户", GlyphKind.BANK_CMB, FlowerSemanticTone.DINING, supportsBankPicker = true),
    AccountTypePreset("cash", "现金", "现金钱包", "随身备用", GlyphKind.CASH_WALLET, FlowerSemanticTone.SHOPPING_AMBER),
    AccountTypePreset("custom", "自定义", "", "自定义账户", GlyphKind.SPARKLE_STAR, FlowerSemanticTone.NEUTRAL),
)

private val CommonBankPresets = listOf(
    BankBrandPreset("招商银行", "招商银行", GlyphKind.BANK_CMB, FlowerSemanticTone.FITNESS_BANK),
    BankBrandPreset("工商银行", "中国工商银行", GlyphKind.BANK_ICBC, FlowerSemanticTone.DINING),
    BankBrandPreset("建设银行", "中国建设银行", GlyphKind.BANK_CCB, FlowerSemanticTone.TRANSIT),
    BankBrandPreset("农业银行", "中国农业银行", GlyphKind.BANK_ABC, FlowerSemanticTone.SALAD_WECHAT),
    BankBrandPreset("中国银行", "中国银行", GlyphKind.BANK_BOC, FlowerSemanticTone.FITNESS_BANK),
    BankBrandPreset("交通银行", "交通银行", GlyphKind.BANK_BOCOM, FlowerSemanticTone.TRANSIT),
    BankBrandPreset("邮储银行", "邮储银行", GlyphKind.BANK_PSBC, FlowerSemanticTone.SALAD_WECHAT),
    BankBrandPreset("平安银行", "平安银行", GlyphKind.BANK_PINGAN, FlowerSemanticTone.SHOPPING_AMBER),
    BankBrandPreset("其他银行", "", GlyphKind.BANK_HALL, FlowerSemanticTone.NEUTRAL, isCustomOther = true),
)

// D02_添加账户底部面板（M3 Expressive ModalBottomSheet）：
// - 舒展底部抽屉形态，替代局促居中弹窗
// - 选择「银行卡 / 信用卡」时展开常见银行选择器（每家银行配专属矢量 Logo，支持「其他银行」手填）
// - 新增「备注 / 卡号尾号」字段，便于区分同一家银行的多张卡
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAccountDialog(
    currencySymbol: String = "¥",
    onDismiss: () -> Unit,
    onConfirm: (name: String, rawBalance: String, subtitle: String, glyph: GlyphKind, tone: FlowerSemanticTone) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTypeIdx by remember { mutableIntStateOf(2) } // 默认「银行卡」
    var selectedBankIdx by remember { mutableIntStateOf(0) } // 默认「招商银行」
    var name by remember { mutableStateOf(CommonBankPresets[0].shortName) }
    var remark by remember { mutableStateOf("") }
    var rawBalance by remember { mutableStateOf("") }

    val activeType = AccountTypePresets[selectedTypeIdx]
    val activeBank = CommonBankPresets[selectedBankIdx]

    val resolvedGlyph = if (activeType.supportsBankPicker) activeBank.glyph else activeType.glyph
    val resolvedTone = if (activeType.supportsBankPicker) activeBank.tone else activeType.tone

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
        ) {
            Text(
                text = "添加账户",
                style = TextStyle(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp,
                    color = cs.onSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "选择支付方式与所属银行，可填备注区分同银行多张卡",
                style = TextStyle(
                    fontSize = 12.5.sp,
                    color = cs.onSurfaceVariant,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Spacer(Modifier.height(16.dp))

            // 1. 账户类型（3x2 紧凑卡片）
            SectionLabel("账户类型")
            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountTypePresets.chunked(3).forEachIndexed { rowIdx, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEachIndexed { colIdx, preset ->
                            val idx = rowIdx * 3 + colIdx
                            val isSelected = idx == selectedTypeIdx
                            val cardShape = RoundedCornerShape(18.dp)
                            Row(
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
                                            selectedTypeIdx = idx
                                            if (preset.supportsBankPicker) {
                                                val b = CommonBankPresets[selectedBankIdx]
                                                name = if (b.isCustomOther) {
                                                    ""
                                                } else if (preset.id == "credit") {
                                                    "${b.shortName}信用卡"
                                                } else {
                                                    b.shortName
                                                }
                                            } else {
                                                name = preset.defaultName
                                            }
                                        },
                                    )
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                FlowerDiscIcon(
                                    glyph = preset.glyph,
                                    tone = preset.tone,
                                    size = 30.dp,
                                    iconSize = 14.dp,
                                    selected = isSelected,
                                )
                                Text(
                                    text = preset.label,
                                    maxLines = 1,
                                    style = TextStyle(
                                        fontSize = 12.5.sp,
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

            // 2. 银行品牌选择器（仅银行卡/信用卡时展开，附每家银行专属 Logo）
            AnimatedVisibility(
                visible = activeType.supportsBankPicker,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    SectionLabel("选择银行（未列出可选「其他银行」自填）")
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CommonBankPresets.chunked(3).forEachIndexed { rowIdx, rowBanks ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowBanks.forEachIndexed { colIdx, bank ->
                                    val idx = rowIdx * 3 + colIdx
                                    val isSelected = idx == selectedBankIdx
                                    val shape = RoundedCornerShape(16.dp)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(shape)
                                            .background(if (isSelected) cs.primaryContainer else cs.surfaceContainerLow)
                                            .border(
                                                width = if (isSelected) 1.6.dp else 0.dp,
                                                color = if (isSelected) cs.primary else Color.Transparent,
                                                shape = shape,
                                            )
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                role = Role.RadioButton,
                                                onClick = {
                                                    selectedBankIdx = idx
                                                    name = if (bank.isCustomOther) {
                                                        ""
                                                    } else if (activeType.id == "credit") {
                                                        "${bank.shortName}信用卡"
                                                    } else {
                                                        bank.shortName
                                                    }
                                                },
                                            )
                                            .padding(vertical = 9.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        FlowerDiscIcon(
                                            glyph = bank.glyph,
                                            tone = bank.tone,
                                            size = 34.dp,
                                            iconSize = 16.dp,
                                            selected = isSelected,
                                        )
                                        Text(
                                            text = bank.shortName,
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
            }

            Spacer(Modifier.height(16.dp))

            // 3. 连续分组输入卡片（名称 / 备注 / 余额）
            SectionLabel("账户信息")
            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                // 账户名称
                SheetInputRow(
                    label = "账户名称",
                    value = name,
                    placeholder = if (activeType.supportsBankPicker && activeBank.isCustomOther) "输入自定义银行名称" else "输入账户名称",
                    shape = contiguousGroupItemShape(0, 3),
                    onValueChange = { name = it.take(16) },
                )

                // 备注 / 卡号尾号（区分同一银行多张卡）
                SheetInputRow(
                    label = "备注 / 尾号",
                    value = remark,
                    placeholder = "如：工资卡 · 尾号 4821（选填）",
                    shape = contiguousGroupItemShape(1, 3),
                    onValueChange = { remark = it.take(20) },
                )

                // 当前余额（按用户填写展示，支持大额 12 位整数）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(contiguousGroupItemShape(2, 3))
                        .background(cs.surfaceContainerLow)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "当前余额",
                        style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = cs.onSurfaceVariant),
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
                            fontSize = 15.5.sp,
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
                                        style = TextStyle(fontSize = 13.5.sp, color = cs.onSurfaceVariant.copy(alpha = 0.65f)),
                                    )
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (currencySymbol.isNotEmpty()) {
                                            Text(
                                                text = "$currencySymbol ",
                                                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.primary),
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

            Spacer(Modifier.height(20.dp))

            // 4. 底部舒展双按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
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
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                    )
                }

                val confirmInteraction = remember { MutableInteractionSource() }
                val canSubmit = name.isNotBlank()
                Box(
                    modifier = Modifier
                        .weight(1.6f)
                        .height(52.dp)
                        .centlorePressScale(confirmInteraction)
                        .clip(CircleShape)
                        .background(if (canSubmit) cs.primary else cs.surfaceContainerHigh)
                        .clickable(
                            interactionSource = confirmInteraction,
                            indication = null,
                            enabled = canSubmit,
                            role = Role.Button,
                            onClick = {
                                val resolvedSubtitle = when {
                                    remark.isNotBlank() -> remark.trim()
                                    rawBalance.isBlank() -> "不计入总资产"
                                    else -> activeType.defaultSubtitle
                                }
                                onConfirm(
                                    name.trim(),
                                    rawBalance.trim(),
                                    resolvedSubtitle,
                                    resolvedGlyph,
                                    resolvedTone,
                                )
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "确认添加",
                        style = TextStyle(
                            fontSize = 15.5.sp,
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
            .height(54.dp)
            .clip(shape)
            .background(cs.surfaceContainerLow)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = cs.onSurfaceVariant),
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
                            style = TextStyle(fontSize = 13.5.sp, color = cs.onSurfaceVariant.copy(alpha = 0.65f)),
                        )
                    }
                    inner()
                }
            },
        )
    }
}
