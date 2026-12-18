package com.centlore.app.feature.onboarding.accounts

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CheckSmallIcon
import com.centlore.app.core.designsystem.component.ChevronDownSmallIcon
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.OnboardingStepTopBar
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.component.SplitAmountText
import com.centlore.app.core.designsystem.component.centloreCookie8Shape
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.component.dialog.AddAccountDialog
import com.centlore.app.core.designsystem.theme.CentloreTheme
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatWholeGrouped
import com.centlore.app.core.model.Account
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// 03_初始余额（最新定稿）：
// - 初始零账户空态，由用户自主添加所需账户（无预置支付宝/微信/银行）
// - 顶部采用 M3 Expressive 对称波浪外框包裹总资产数字 + 精致币种选择底部面板
// - 每行账户支持实时填余额（按所填原样展示、上方汇总到分）以及一键「编辑」和「删除」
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
                onDeleteAccount = viewModel::deleteAccount,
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
    onDeleteAccount: (String) -> Unit = {},
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onDraftNameChanged: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onDraftBalanceChanged: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onConfirmAddAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = 14.dp),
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
            Spacer(Modifier.height(6.dp))
            Text(
                text = "按需添加常用账户，留空余额则仅作支付渠道记流水",
                style = TextStyle(
                    fontSize = 13.sp,
                    color = cs.onSurfaceVariant,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Spacer(Modifier.height(18.dp))

            // 对称柔美波浪框包裹总资产数字
            val trackedCount = uiState.accounts.count { it.onboardingRawInput.isNotBlank() && it.trackBalance }
            WavyScallopAssetFrame(
                totalBalanceCents = uiState.totalBalanceCents,
                currencyCode = uiState.currencyCode,
                currencySymbol = uiState.currencySymbol,
                trackedCount = trackedCount,
                totalAccountCount = uiState.accounts.size,
                onOpenCurrencyPicker = { showCurrencyPicker = true },
            )
        }

        Spacer(Modifier.height(18.dp))

        if (uiState.accounts.isEmpty()) {
            // 初始零账户空态引导卡片
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cs.surfaceContainerLow.copy(alpha = 0.72f))
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "还没有添加任何账户",
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = "点击下方添加银行卡、信用卡或微信 / 支付宝等支付方式，也可以直接继续稍后再设。",
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = cs.onSurfaceVariant,
                    ),
                )
            }
        } else {
            // 连续分组账户输入列表（每行支持实时改余额 + 编辑 + 删除）
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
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
                        onEditClick = {
                            focusManager.clearFocus()
                            editingAccount = acc
                        },
                        onDeleteClick = {
                            focusManager.clearFocus()
                            onDeleteAccount(acc.id)
                        },
                        onDone = { focusManager.clearFocus() },
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 满宽「+ 添加账户」卡片（与上方宽幅列表视觉对齐）
        val dashColor = cs.outlineVariant
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(cs.surfaceContainerLow.copy(alpha = 0.55f))
                .drawBehind {
                    drawRoundRect(
                        color = dashColor,
                        cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                        style = Stroke(
                            width = 1.4.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)),
                        ),
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onOpenAddDialog,
                )
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                PlusGlyphIcon(tint = cs.primary, size = 13.dp, strokeWidthDp = 2.6.dp)
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "添加账户（银行卡 / 信用卡 / 其他支付方式）",
                style = TextStyle(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.primary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }

        Spacer(Modifier.height(16.dp))
    }

    // 新增账户抽屉
    if (uiState.isAddDialogVisible) {
        AddAccountDialog(
            currencySymbol = uiState.currencySymbol,
            onDismiss = onDismissAddDialog,
            onConfirm = { name, balance, subtitle, glyph, tone ->
                LedgerRepository.addAccount(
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

    // 编辑已有账户抽屉
    editingAccount?.let { target ->
        AddAccountDialog(
            currencySymbol = uiState.currencySymbol,
            editingAccount = target,
            onDismiss = { editingAccount = null },
            onConfirm = { name, balance, subtitle, glyph, tone ->
                LedgerRepository.updateAccount(
                    accountId = target.id,
                    name = name,
                    initialRawBalance = balance,
                    subtitle = subtitle,
                    glyph = glyph,
                    tone = tone,
                )
                editingAccount = null
            },
        )
    }

    // 精致 M3E 币种选择底部面板
    if (showCurrencyPicker) {
        CurrencyPickerBottomSheet(
            selectedCode = uiState.currencyCode,
            onSelect = { code ->
                onSelectCurrency(code)
                showCurrencyPicker = false
            },
            onDismiss = { showCurrencyPicker = false },
        )
    }
}

// M3 Expressive 对称波浪外框总资产舞台（沿圆角矩形边界做柔和连续正弦波浪）
@Composable
private fun WavyScallopAssetFrame(
    totalBalanceCents: Long,
    currencyCode: String,
    currencySymbol: String,
    trackedCount: Int,
    totalAccountCount: Int,
    onOpenCurrencyPicker: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val fillColor = cs.primaryContainer
    val strokeColor = cs.primary.copy(alpha = 0.30f)

    val wholeDigits = kotlin.math.abs(totalBalanceCents / 100L).toString().length
    val (currSp, wholeSp, decSp) = when {
        wholeDigits <= 6 -> Triple(20.sp, 40.sp, 21.sp)
        wholeDigits <= 8 -> Triple(17.sp, 33.sp, 18.sp)
        wholeDigits <= 10 -> Triple(15.sp, 26.sp, 15.sp)
        else -> Triple(13.sp, 21.sp, 13.sp)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(136.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val path = buildSymmetricWavyFramePath(
                width = size.width,
                height = size.height,
                amplitude = 4.2.dp.toPx(),
                inset = 5.dp.toPx(),
            )
            drawPath(path = path, color = fillColor)
            drawPath(path = path, color = strokeColor, style = Stroke(width = 1.6.dp.toPx()))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "初始总资产",
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surface.copy(alpha = 0.80f))
                        .border(1.dp, cs.primary.copy(alpha = 0.24f), CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onOpenCurrencyPicker,
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    val badgeText = if (currencyCode == "NONE") "无符号" else "$currencyCode $currencySymbol"
                    Text(
                        text = badgeText,
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    ChevronDownSmallIcon(tint = cs.primary, size = 12.dp)
                }
            }

            Spacer(Modifier.height(6.dp))

            SplitAmountText(
                cents = totalBalanceCents,
                currencySymbol = currencySymbol,
                currencySize = currSp,
                wholeSize = wholeSp,
                decimalSize = decSp,
                currencyColor = cs.primary,
                wholeColor = cs.onPrimaryContainer,
                decimalColor = cs.onPrimaryContainer.copy(alpha = 0.56f),
            )

            Spacer(Modifier.height(5.dp))

            val statusLabel = when {
                totalAccountCount == 0 -> "暂未添加账户 · 精确至分"
                trackedCount == 0 -> "已添加 $totalAccountCount 个账户 · 均仅记流水"
                else -> "已追踪 $trackedCount / $totalAccountCount 个账户 · 精确至分"
            }
            Text(
                text = statusLabel,
                style = TextStyle(
                    fontSize = 11.5.sp,
                    color = cs.onPrimaryContainer.copy(alpha = 0.65f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }
}

// 构造对称柔美波浪圆角框 Path（使用超椭圆参数曲线 + 20 瓣平滑正弦波调制）
private fun buildSymmetricWavyFramePath(
    width: Float,
    height: Float,
    amplitude: Float,
    inset: Float,
    lobes: Int = 20,
): Path {
    val cx = width / 2f
    val cy = height / 2f
    val rx = (width / 2f - inset - amplitude).coerceAtLeast(10f)
    val ry = (height / 2f - inset - amplitude).coerceAtLeast(10f)
    val steps = 240
    val exponent = 0.44 // 柔滑圆角矩形超椭圆指数

    return Path().apply {
        for (i in 0..steps) {
            val t = (2.0 * PI * i) / steps
            val ct = cos(t)
            val st = sin(t)
            val signX = if (ct >= 0.0) 1.0 else -1.0
            val signY = if (st >= 0.0) 1.0 else -1.0
            val baseX = signX * Math.pow(kotlin.math.abs(ct), exponent) * rx
            val baseY = signY * Math.pow(kotlin.math.abs(st), exponent) * ry

            // 法向方向近似径向单位向量，叠加平滑正弦波
            val dist = kotlin.math.hypot(baseX, baseY).coerceAtLeast(1.0)
            val wave = amplitude * sin(lobes * t)
            val px = (cx + baseX + (baseX / dist) * wave).toFloat()
            val py = (cy + baseY + (baseY / dist) * wave).toFloat()

            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencyPickerBottomSheet(
    selectedCode: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cookieShape = centloreCookie8Shape()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier
            .statusBarsPadding()
            .padding(top = 48.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = "选择默认币种",
                style = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp,
                    color = cs.onSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "切换后将同步更新金额前缀符号，也可选择纯净无符号模式",
                style = TextStyle(
                    fontSize = 12.5.sp,
                    color = cs.onSurfaceVariant,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Spacer(Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SupportedCurrencyOptions.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { opt ->
                            val isSelected = opt.code == selectedCode
                            val cardShape = RoundedCornerShape(18.dp)
                            val badgeGlyph = when {
                                opt.code == "NONE" -> "∅"
                                opt.code == "JPY" -> "JP¥"
                                else -> opt.symbol
                            }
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
                                        onClick = { onSelect(opt.code) },
                                    )
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(cookieShape)
                                            .background(if (isSelected) cs.primary else cs.surface),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = badgeGlyph,
                                            style = TextStyle(
                                                fontSize = if (badgeGlyph.length >= 3) 11.sp else 15.sp,
                                                fontWeight = FontWeight.Black,
                                                color = if (isSelected) cs.onPrimary else cs.primary,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = opt.label,
                                            style = TextStyle(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                        Text(
                                            text = if (opt.code == "NONE") "纯数字" else opt.code,
                                            style = TextStyle(
                                                fontSize = 11.sp,
                                                color = if (isSelected) cs.onPrimaryContainer.copy(alpha = 0.72f) else cs.onSurfaceVariant,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                }

                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(cs.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CheckSmallIcon(tint = cs.onPrimary, size = 11.dp)
                                    }
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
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
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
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

    // 同步本地输入态：编辑期间直接同步驱动 BasicTextField，杜绝经过 Flow.combine 异步回流导致光标回跳
    var localRawInput by remember(account.id) { mutableStateOf(account.onboardingRawInput) }
    androidx.compose.runtime.LaunchedEffect(account.onboardingRawInput, isEditingNow) {
        if (!isEditingNow && localRawInput != account.onboardingRawInput) {
            localRawInput = account.onboardingRawInput
        }
    }

    // 下方输入框严格按用户填写原样展示（非编辑态仅加千分位逗号，绝不强行补 .00）
    val shownText = when {
        isEditingNow -> localRawInput
        localRawInput.isBlank() -> ""
        else -> formatRawInputGrouped(localRawInput)
    }
    val inputFontSize = when {
        shownText.length <= 10 -> 17.sp
        shownText.length <= 13 -> 15.sp
        else -> 13.5.sp
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(1.8.dp, borderColor, shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onEditClick,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlowerDiscIcon(
                    glyph = account.glyph,
                    tone = account.tone,
                    size = 38.dp,
                    iconSize = 18.dp,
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
                onValueChange = { raw ->
                    val cleaned = raw.replace(",", "")
                    if (cleaned.isEmpty()) {
                        localRawInput = ""
                        onValueChange("")
                    } else {
                        val normalized = if (cleaned.startsWith(".")) "0$cleaned" else cleaned
                        if (Regex("^\\d{0,12}(\\.\\d{0,2})?$").matches(normalized)) {
                            localRawInput = cleaned
                            onValueChange(cleaned)
                        }
                    }
                },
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
                    .padding(start = 12.dp)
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
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = cs.onSurfaceVariant.copy(alpha = 0.65f),
                                ),
                            )
                        } else {
                            inner()
                        }
                    }
                },
            )
        }

        Spacer(Modifier.height(9.dp))
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.42f), thickness = 0.7.dp)
        Spacer(Modifier.height(7.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (account.onboardingRawInput.isNotBlank()) "已计入初始总资产" else "仅作支付渠道记流水",
                style = TextStyle(
                    fontSize = 11.sp,
                    color = cs.onSurfaceVariant.copy(alpha = 0.8f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surfaceContainer)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onEditClick,
                        )
                        .padding(horizontal = 11.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "编辑",
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.errorContainer.copy(alpha = 0.75f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onDeleteClick,
                        )
                        .padding(horizontal = 11.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "删除",
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.error,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }
        }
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
                        accounts = emptyList(),
                        totalBalanceCents = 0L,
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
