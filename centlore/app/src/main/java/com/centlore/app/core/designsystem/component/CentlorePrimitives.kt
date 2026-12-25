package com.centlore.app.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.theme.CentloreMotion
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.splitCentsFormatted

// 合并底部系统导航栏与软键盘安全区（取并集），避免键盘弹出时双重叠加底部留白
@Composable
fun Modifier.centloreImeAwareBottomPadding(): Modifier =
    this.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))

// 全局统一交互规则：点击输入框以外区域时自动清除焦点并收起软键盘
fun Modifier.centloreClearFocusOnTap(): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    this.pointerInput(Unit) {
        detectTapGestures(
            onTap = {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
            },
        )
    }
}

@Composable
fun CentloreCanvas(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .centloreClearFocusOnTap(),
        content = content,
    )
}

// M3 Expressive 微型日历月份胶囊（对齐 05_home / 06_ledger / 07_stats 顶栏 11月 徽章）
@Composable
fun MonthMicroBadge(
    monthNumber: Int = 11,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .clip(shape)
            .background(cs.surfaceContainer)
            .border(1.dp, cs.outlineVariant, shape)
            .then(clickMod)
            .padding(start = 5.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(cs.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            CalendarMiniIcon(tint = cs.primary, size = 13.dp)
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = monthNumber.toString(),
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onSurface,
                    fontFeatureSettings = TABULAR_NUMS,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Text(
                text = stringResource(R.string.common_month_unit),
                modifier = Modifier.padding(start = 1.dp, bottom = 0.5.dp),
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    color = cs.onSurfaceVariant,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }
}

// 大号海报级等宽金额展示（仅整数部分使用 FontWeight.Black，符号与小数轻盈克制）
@Composable
fun SplitAmountText(
    cents: Long,
    modifier: Modifier = Modifier,
    currencySymbol: String = "¥",
    currencySize: TextUnit = 20.sp,
    wholeSize: TextUnit = 42.sp,
    decimalSize: TextUnit = 21.sp,
    currencyColor: Color = MaterialTheme.colorScheme.primary,
    wholeColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    decimalColor: Color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.65f),
    animateChanges: Boolean = true,
) {
    if (animateChanges) {
        AnimatedContent(
            targetState = cents to currencySymbol,
            modifier = modifier,
            transitionSpec = {
                val up = targetState.first >= initialState.first
                (fadeIn(tween(180)) + slideInVertically(CentloreMotion.spatialSpring()) { if (up) it / 4 else -it / 4 })
                    .togetherWith(
                        fadeOut(tween(140)) + slideOutVertically(CentloreMotion.spatialSpring()) { if (up) -it / 4 else it / 4 },
                    )
            },
            label = "m3e_split_amount",
        ) { (targetCents, targetSymbol) ->
            SplitAmountRowContent(
                cents = targetCents,
                currencySymbol = targetSymbol,
                currencySize = currencySize,
                wholeSize = wholeSize,
                decimalSize = decimalSize,
                currencyColor = currencyColor,
                wholeColor = wholeColor,
                decimalColor = decimalColor,
            )
        }
    } else {
        SplitAmountRowContent(
            cents = cents,
            currencySymbol = currencySymbol,
            modifier = modifier,
            currencySize = currencySize,
            wholeSize = wholeSize,
            decimalSize = decimalSize,
            currencyColor = currencyColor,
            wholeColor = wholeColor,
            decimalColor = decimalColor,
        )
    }
}

@Composable
private fun SplitAmountRowContent(
    cents: Long,
    currencySymbol: String,
    modifier: Modifier = Modifier,
    currencySize: TextUnit,
    wholeSize: TextUnit,
    decimalSize: TextUnit,
    currencyColor: Color,
    wholeColor: Color,
    decimalColor: Color,
) {
    val isNegative = cents < 0L
    val (whole, dec) = splitCentsFormatted(kotlin.math.abs(cents))
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (isNegative) {
            Text(
                text = "-",
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(end = 2.dp, bottom = 3.dp),
                style = TextStyle(
                    fontSize = wholeSize * 0.8f,
                    fontWeight = FontWeight.Black,
                    color = wholeColor,
                    fontFeatureSettings = TABULAR_NUMS,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
        if (currencySymbol.isNotEmpty()) {
            Text(
                text = currencySymbol,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(end = 4.dp, bottom = 4.dp),
                style = TextStyle(
                    fontSize = currencySize,
                    fontWeight = FontWeight.Bold,
                    color = currencyColor,
                    fontFeatureSettings = TABULAR_NUMS,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
        Text(
            text = whole,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontSize = wholeSize,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1.4).sp,
                color = wholeColor,
                fontFeatureSettings = TABULAR_NUMS,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
        Text(
            text = dec,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(bottom = 4.dp),
            style = TextStyle(
                fontSize = decimalSize,
                fontWeight = FontWeight.Normal,
                color = decimalColor,
                fontFeatureSettings = TABULAR_NUMS,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

// 首登顶部导航栏（左侧 40dp 圆形返回键 + 居中弹性伸缩 32dp<->44dp 三段进度条，无跳过按钮）
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingStepTopBar(
    currentStep: Int?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CircleIconButton(
            onClick = onBack,
            contentDescription = stringResource(R.string.common_back),
        ) {
            ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
        }

        if (currentStep != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(3) { idx ->
                    val isActive = idx == currentStep
                    val isDone = idx < currentStep
                    val barWidth by animateDpAsState(
                        targetValue = if (isActive) 44.dp else 32.dp,
                        animationSpec = CentloreMotion.bouncyStepSpring(),
                        label = "step_bar_width_$idx",
                    )
                    val barColor by animateColorAsState(
                        targetValue = when {
                            isActive -> cs.primary
                            isDone -> cs.primary.copy(alpha = 0.45f)
                            else -> cs.surfaceContainer
                        },
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                        label = "step_bar_color_$idx",
                    )
                    Box(
                        modifier = Modifier
                            .width(barWidth)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(barColor),
                    )
                }
            }
        } else {
            Spacer(Modifier.width(1.dp))
        }

        Spacer(Modifier.size(40.dp))
    }
}

@Composable
fun CircleIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(40.dp)
            .centlorePressScale(interaction)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

// 带外部标签的 20dp 圆角输入框（对齐 02_profile.html 与 04_default_event.html）
@Composable
fun LabeledExpressiveInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    showClearButton: Boolean = false,
    keyboardType: androidx.compose.ui.text.input.KeyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
    onDone: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val extraBottomMarginPx = with(density) { 18.dp.toPx() }

    LaunchedEffect(isFocused, imeBottomPx, containerSize) {
        if (isFocused && containerSize.height > 0) {
            bringIntoViewRequester.bringIntoView(
                Rect(
                    left = 0f,
                    top = 0f,
                    right = containerSize.width.toFloat(),
                    bottom = containerSize.height.toFloat() + extraBottomMarginPx,
                ),
            )
        }
    }

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) cs.primary else cs.outlineVariant,
        animationSpec = tween(150),
        label = "expressive_input_border",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 2.dp else 1.2.dp,
        animationSpec = tween(150),
        label = "expressive_input_border_width",
    )
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .onSizeChanged { containerSize = it },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(start = 4.dp),
            style = TextStyle(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurfaceVariant,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(shape)
                .background(cs.surfaceContainerLow)
                .border(borderWidth, borderColor, shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { focusRequester.requestFocus() },
                )
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                cursorBrush = SolidColor(cs.primary),
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                textStyle = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .onFocusChanged { isFocused = it.isFocused },
                decorationBox = { inner ->
                    // 必须撑满整行可用宽度：未铺满输入框时禁止横向滚动，仅在文本超出框宽后才允许滚动查看
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                maxLines = 1,
                                style = TextStyle(
                                    fontSize = 18.sp,
                                    color = cs.onSurfaceVariant.copy(alpha = 0.6f),
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                        inner()
                    }
                },
            )

            if (showClearButton && value.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainer)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = { onValueChange("") },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    CloseCrossIcon(
                        tint = cs.onSurfaceVariant,
                        size = 11.dp,
                        strokeWidthDp = 2.6.dp,
                    )
                }
            }
        }
    }
}

// M3 Expressive 60dp 满宽胶囊主操作按钮（带柔和主题投影与按压缩放）
@Composable
fun ExpressivePrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    heightDp: Int = 60,
    leadingPlus: Boolean = false,
    trailingArrowCircle: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val bgColor = if (enabled) cs.primary else cs.surfaceContainerHigh
    val fgColor = if (enabled) cs.onPrimary else cs.onSurfaceVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .centlorePressScale(interaction)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = CircleShape,
                ambientColor = cs.primary.copy(alpha = 0.35f),
                spotColor = cs.primary.copy(alpha = 0.42f),
            )
            .clip(CircleShape)
            .background(bgColor)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingPlus) {
            PlusGlyphIcon(tint = fgColor, size = 19.dp, strokeWidthDp = 2.6.dp)
            Spacer(Modifier.width(8.dp))
        }

        AnimatedContent(
            targetState = text,
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
            label = "expressive_cta_text",
        ) { label ->
            Text(
                text = label,
                style = TextStyle(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    color = fgColor,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }

        if (trailingArrowCircle) {
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(cs.onPrimary.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center,
            ) {
                ArrowRightIcon(tint = fgColor, size = 16.dp, strokeWidthDp = 2.4.dp)
            }
        }
    }
}

// M3 Expressive 挤压式连接按钮组（对齐 06_ledger.html 与 11_theme_settings.html：外 21dp / 内 10dp + 选中项 flex 1.35 弹性伸展）
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConnectedExpressiveFilterGroup(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val itemWeight by animateFloatAsState(
                targetValue = if (selected) 1.32f else 1f,
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                label = "connected_btn_weight_$idx",
            )
            val shape = when (idx) {
                0 -> RoundedCornerShape(topStart = 21.dp, bottomStart = 21.dp, topEnd = 10.dp, bottomEnd = 10.dp)
                options.lastIndex -> RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 21.dp, bottomEnd = 21.dp)
                else -> RoundedCornerShape(10.dp)
            }
            Box(
                modifier = Modifier
                    .weight(itemWeight)
                    .height(42.dp)
                    .clip(shape)
                    .background(if (selected) cs.primaryContainer else cs.surfaceContainerLow)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(idx) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}

// =========================================================================
// M3 Expressive 方案 A + C 统一分级操作胶囊（彻底消除边角小字/低存在感按钮）
// - PRIMARY_CREATE：创建/新增类主动作（实心 primary + 柔影 + 清晰图标，高度 34dp）
// - SECONDARY_NAV：查看全部/编辑/次级跳转（surfaceContainerHigh 实底 + 精细描边 + 箭头，高度 32dp）
// - TOP_BAR_PRIMARY：顶栏右侧核心新建动作（实心 primary 图标+短字胶囊，高度 38dp，与左侧中性返回钮清晰区隔）
// - TOP_BAR_TONAL：顶栏右侧功能操作（primaryContainer + 描边 + 图标+短字胶囊，高度 38dp）
// - TOP_BAR_DANGER：顶栏右侧危险操作（errorContainer + 描边 + 图标+短字，高度 38dp）
// =========================================================================
enum class ExpressiveActionChipStyle {
    PRIMARY_CREATE,
    SECONDARY_NAV,
    TOP_BAR_PRIMARY,
    TOP_BAR_TONAL,
    TOP_BAR_DANGER,
}

@Composable
fun ExpressiveActionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ExpressiveActionChipStyle = ExpressiveActionChipStyle.SECONDARY_NAV,
    fixedWidth: Dp? = null,
    leadingPlus: Boolean = false,
    trailingChevron: Boolean = false,
    leadingIcon: (@Composable (tint: Color) -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }

    val heightDp = when (style) {
        ExpressiveActionChipStyle.TOP_BAR_PRIMARY,
        ExpressiveActionChipStyle.TOP_BAR_TONAL,
        ExpressiveActionChipStyle.TOP_BAR_DANGER,
        -> 38.dp
        ExpressiveActionChipStyle.PRIMARY_CREATE -> 34.dp
        ExpressiveActionChipStyle.SECONDARY_NAV -> 32.dp
    }
    val containerColor = when (style) {
        ExpressiveActionChipStyle.PRIMARY_CREATE,
        ExpressiveActionChipStyle.TOP_BAR_PRIMARY,
        -> cs.primary
        ExpressiveActionChipStyle.TOP_BAR_TONAL -> cs.primaryContainer
        ExpressiveActionChipStyle.TOP_BAR_DANGER -> cs.errorContainer
        ExpressiveActionChipStyle.SECONDARY_NAV -> cs.surfaceContainerHigh
    }
    val contentColor = when (style) {
        ExpressiveActionChipStyle.PRIMARY_CREATE,
        ExpressiveActionChipStyle.TOP_BAR_PRIMARY,
        -> cs.onPrimary
        ExpressiveActionChipStyle.TOP_BAR_TONAL -> cs.onPrimaryContainer
        ExpressiveActionChipStyle.TOP_BAR_DANGER -> cs.error
        ExpressiveActionChipStyle.SECONDARY_NAV -> cs.onSurface
    }
    val borderColor = when (style) {
        ExpressiveActionChipStyle.PRIMARY_CREATE,
        ExpressiveActionChipStyle.TOP_BAR_PRIMARY,
        -> Color.Transparent
        ExpressiveActionChipStyle.TOP_BAR_TONAL -> cs.primary.copy(alpha = 0.28f)
        ExpressiveActionChipStyle.TOP_BAR_DANGER -> cs.error.copy(alpha = 0.24f)
        ExpressiveActionChipStyle.SECONDARY_NAV -> cs.outlineVariant.copy(alpha = 0.65f)
    }
    val shadowElevation = when (style) {
        ExpressiveActionChipStyle.PRIMARY_CREATE,
        ExpressiveActionChipStyle.TOP_BAR_PRIMARY,
        -> 4.dp
        else -> 0.dp
    }
    val textSizeSp = when (style) {
        ExpressiveActionChipStyle.TOP_BAR_PRIMARY,
        ExpressiveActionChipStyle.TOP_BAR_TONAL,
        ExpressiveActionChipStyle.TOP_BAR_DANGER,
        -> 13.sp
        ExpressiveActionChipStyle.PRIMARY_CREATE -> 12.5.sp
        ExpressiveActionChipStyle.SECONDARY_NAV -> 12.sp
    }

    Row(
        modifier = modifier
            .height(heightDp)
            .then(if (fixedWidth != null) Modifier.width(fixedWidth) else Modifier)
            .centlorePressScale(interaction)
            .then(
                if (shadowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = CircleShape,
                        ambientColor = cs.primary.copy(alpha = 0.28f),
                        spotColor = cs.primary.copy(alpha = 0.34f),
                    )
                } else {
                    Modifier
                },
            )
            .clip(CircleShape)
            .background(containerColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.dp, borderColor, CircleShape)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(
                start = if (fixedWidth != null) 0.dp else if (leadingPlus || leadingIcon != null) 11.dp else 12.dp,
                end = if (fixedWidth != null) 0.dp else if (trailingChevron) 9.dp else 12.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        if (leadingPlus) {
            PlusGlyphIcon(tint = contentColor, size = 13.dp, strokeWidthDp = 2.4.dp)
        } else if (leadingIcon != null) {
            leadingIcon(contentColor)
        }

        Text(
            text = label,
            maxLines = 1,
            style = TextStyle(
                fontSize = textSizeSp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )

        if (trailingChevron) {
            Text(
                text = "›",
                style = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (style == ExpressiveActionChipStyle.SECONDARY_NAV) cs.primary else contentColor,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }
}
