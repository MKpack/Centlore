package com.centlore.app.feature.onboarding.accounts

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centlore.app.core.data.LedgerSnapshot
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronDownSmallIcon
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.OnboardingStepTopBar
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.component.SplitAmountText
import com.centlore.app.core.designsystem.component.TotalAssetsHaloBlobShape
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.component.dialog.AddAccountDialog
import com.centlore.app.core.designsystem.theme.CentloreTheme
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.designsystem.util.formatWholeGrouped
import com.centlore.app.core.model.Account

// 03_初始余额（严格复刻 03_balance.html）：
// - 居中标题「填写初始余额」+ 柔和有机光晕舞台 TotalAssetsHaloBlobShape 包裹「总资产 ¥ 12,860.50」
// - 连续分组列表（外 22dp / 内 6dp + 3dp 间距）+ 38dp 支付方式语义粉彩花盘图标
// - 底部「+ 添加账户」胶囊按钮支持自由录入自定义账户与初始余额
@Composable
fun InitialBalanceStandaloneRoute(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: InitialBalanceViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp),
        ) {
            OnboardingStepTopBar(currentStep = null, onBack = onBack)
            InitialBalanceStepContent(
                uiState = uiState,
                onSelectCurrency = viewModel::selectCurrency,
                onRowFocusChanged = viewModel::onRowFocusChanged,
                onBalanceInputChanged = viewModel::onBalanceInputChanged,
                onOpenAddDialog = viewModel::openAddAccountDialog,
                onDismissAddDialog = viewModel::dismissAddAccountDialog,
                onDraftNameChanged = viewModel::onDraftAccountNameChanged,
                onDraftBalanceChanged = viewModel::onDraftBalanceChanged,
                onConfirmAddAccount = viewModel::confirmAddAccount,
                modifier = Modifier.weight(1f),
            )
            ExpressivePrimaryPillButton(
                text = "保存修改",
                onClick = {
                    focusManager.clearFocus()
                    onSaved()
                },
                modifier = Modifier.padding(bottom = 22.dp),
            )
        }
    }
}

@Composable
fun InitialBalanceStepContent(
    uiState: InitialBalanceUiState,
    onSelectCurrency: (String) -> Unit = {},
    onRowFocusChanged: (String, Boolean) -> Unit,
    onBalanceInputChanged: (String, String) -> Unit,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onDraftNameChanged: (String) -> Unit,
    onDraftBalanceChanged: (String) -> Unit,
    onConfirmAddAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    var currencyMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = 18.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "填写初始余额",
                style = TextStyle(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.8).sp,
                    color = cs.onSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "填入余额开启追踪，留空则仅作支付渠道记流水",
                style = TextStyle(
                    fontSize = 13.5.sp,
                    color = cs.onSurfaceVariant,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Spacer(Modifier.height(22.dp))

            // 居中总资产 + 自适应有机光晕底座（支持大额自适应字号防溢出 + 币种切换）
            val trackedCount = uiState.accounts.count { it.onboardingRawInput.isNotBlank() && it.trackBalance }
            val wholeDigits = kotlin.math.abs(uiState.totalBalanceCents / 100L).toString().length
            val (currSp, wholeSp, decSp) = when {
                wholeDigits <= 6 -> Triple(20.sp, 40.sp, 21.sp)
                wholeDigits <= 8 -> Triple(17.sp, 33.sp, 18.sp)
                wholeDigits <= 10 -> Triple(15.sp, 26.sp, 15.sp)
                else -> Triple(13.sp, 21.sp, 13.sp)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .height(110.dp)
                        .clip(TotalAssetsHaloBlobShape)
                        .background(cs.primaryContainer),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "总资产（已追踪 $trackedCount 个账户）",
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(cs.surface.copy(alpha = 0.72f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { currencyMenuExpanded = true },
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                val badgeText = if (uiState.currencyCode == "NONE") "无符号" else "${uiState.currencyCode} ${uiState.currencySymbol}"
                                Text(
                                    text = badgeText,
                                    style = TextStyle(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                ChevronDownSmallIcon(tint = cs.primary, size = 12.dp)
                            }
                            DropdownMenu(
                                expanded = currencyMenuExpanded,
                                onDismissRequest = { currencyMenuExpanded = false },
                            ) {
                                SupportedCurrencyOptions.forEach { opt ->
                                    DropdownMenuItem(
                                        text = {
                                            val display = if (opt.symbol.isEmpty()) opt.label else "${opt.symbol}  ${opt.label} (${opt.code})"
                                            Text(
                                                text = display,
                                                fontWeight = if (opt.code == uiState.currencyCode) FontWeight.Bold else FontWeight.Normal,
                                                color = if (opt.code == uiState.currencyCode) cs.primary else cs.onSurface,
                                            )
                                        },
                                        onClick = {
                                            onSelectCurrency(opt.code)
                                            currencyMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    SplitAmountText(
                        cents = uiState.totalBalanceCents,
                        currencySymbol = uiState.currencySymbol,
                        currencySize = currSp,
                        wholeSize = wholeSp,
                        decimalSize = decSp,
                        currencyColor = cs.primary,
                        wholeColor = cs.onPrimaryContainer,
                        decimalColor = cs.onPrimaryContainer.copy(alpha = 0.55f),
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // 连续分组账户输入列表
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            uiState.accounts.forEachIndexed { idx, acc ->
                val shape = contiguousGroupItemShape(index = idx, count = uiState.accounts.size)
                ExpressiveAccountInputRow(
                    account = acc,
                    shape = shape,
                    isActive = uiState.activeAccountId == acc.id,
                    isEditingNow = uiState.editingAccountId == acc.id,
                    onFocusChanged = { focused -> onRowFocusChanged(acc.id, focused) },
                    onValueChange = { onBalanceInputChanged(acc.id, it) },
                    onDone = { focusManager.clearFocus() },
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // 左对齐「+ 添加账户」胶囊
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(cs.surfaceContainerLow)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onOpenAddDialog,
                )
                .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                PlusGlyphIcon(tint = cs.primary, size = 12.dp, strokeWidthDp = 2.6.dp)
            }
            Text(
                text = "添加账户",
                style = TextStyle(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.primary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }

    if (uiState.isAddDialogVisible) {
        AddAccountDialog(
            currencySymbol = uiState.currencySymbol,
            onDismiss = onDismissAddDialog,
            onConfirm = { name, balance, subtitle, glyph, tone ->
                com.centlore.app.core.data.LedgerRepository.addAccount(
                    name = name,
                    initialRawBalance = balance,
                    subtitle = subtitle,
                    glyph = glyph,
                    tone = tone,
                )
                onDismissAddDialog()
            },
        )
    }
}

@Composable
private fun ExpressiveAccountInputRow(
    account: Account,
    shape: Shape,
    isActive: Boolean,
    isEditingNow: Boolean,
    onFocusChanged: (Boolean) -> Unit,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val bgColor by animateColorAsState(
        targetValue = if (isActive) cs.surface else cs.surfaceContainerLow,
        animationSpec = tween(150),
        label = "acc_row_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) cs.primary else Color.Transparent,
        animationSpec = tween(150),
        label = "acc_row_border",
    )

    // 下方输入框严格按用户填写原样展示（非编辑态仅加千分位逗号，绝不强行补 .00），上方总资产再精确汇总到分
    val shownText = when {
        isEditingNow -> account.onboardingRawInput
        account.onboardingRawInput.isBlank() -> ""
        else -> formatRawInputGrouped(account.onboardingRawInput)
    }
    val inputFontSize = when {
        shownText.length <= 10 -> 17.sp
        shownText.length <= 13 -> 15.sp
        else -> 13.5.sp
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(2.dp, borderColor, shape)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FlowerDiscIcon(
                glyph = account.glyph,
                tone = account.tone,
                size = 38.dp,
                iconSize = 17.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = account.onboardingName,
                    maxLines = 1,
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                if (account.subtitle.isNotBlank() && account.subtitle != "不计入总资产") {
                    Text(
                        text = account.subtitle,
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            color = cs.onSurfaceVariant,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }
        }

        BasicTextField(
            value = shownText,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(cs.primary),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            textStyle = TextStyle(
                fontSize = inputFontSize,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                color = cs.onSurface,
                fontFeatureSettings = TABULAR_NUMS,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp)
                .onFocusChanged { onFocusChanged(it.isFocused) },
            decorationBox = { inner ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (shownText.isEmpty() && !isEditingNow) {
                        Text(
                            text = "不填则仅记流水",
                            style = TextStyle(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = cs.onSurfaceVariant.copy(alpha = 0.65f),
                            ),
                        )
                    } else {
                        inner()
                    }
                    if (isActive && !isEditingNow) {
                        Spacer(Modifier.width(2.dp))
                        Box(
                            modifier = Modifier
                                .size(width = 2.dp, height = 20.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(cs.primary),
                        )
                    }
                }
            },
        )
    }
}

private fun formatRawInputGrouped(raw: String): String {
    val cleaned = raw.trim().replace(",", "")
    if (cleaned.isEmpty()) return ""
    val parts = cleaned.split('.', limit = 2)
    val wholePart = parts[0].ifEmpty { "0" }
    val groupedWhole = wholePart.toLongOrNull()?.let { formatWholeGrouped(it) } ?: wholePart
    return if (parts.size == 2 && parts[1].isNotEmpty()) {
        "$groupedWhole.${parts[1]}"
    } else {
        groupedWhole
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun InitialBalanceStepPreview() {
    val seed = LedgerSnapshot()
    CentloreTheme {
        CentloreCanvas {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
            ) {
                OnboardingStepTopBar(currentStep = 1, onBack = {})
                InitialBalanceStepContent(
                    uiState = InitialBalanceUiState(
                        accounts = seed.accounts.filter { it.showInOnboarding },
                        totalBalanceCents = seed.onboardingTotalCents,
                        activeAccountId = "cmb",
                    ),
                    onRowFocusChanged = { _, _ -> },
                    onBalanceInputChanged = { _, _ -> },
                    onOpenAddDialog = {},
                    onDismissAddDialog = {},
                    onDraftNameChanged = {},
                    onDraftBalanceChanged = {},
                    onConfirmAddAccount = {},
                    modifier = Modifier.weight(1f),
                )
                ExpressivePrimaryPillButton(
                    text = "继续",
                    onClick = {},
                    modifier = Modifier.padding(bottom = 22.dp),
                )
            }
        }
    }
}
