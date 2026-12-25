package com.centlore.app.feature.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ConnectedExpressiveFilterGroup
import com.centlore.app.core.designsystem.component.TicketNotchCard
import com.centlore.app.core.designsystem.component.centloreCookie8Shape
import com.centlore.app.core.designsystem.theme.AppearanceMode
import com.centlore.app.core.designsystem.theme.CentlorePalettePreset
import com.centlore.app.core.designsystem.theme.CentloreTheme
import com.centlore.app.core.designsystem.theme.CentloreThemeSettings
import com.centlore.app.core.designsystem.theme.LocalCentloreSemanticPalettes
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import kotlin.math.roundToInt

// 11_主题与外观（严格复刻 11_theme_settings.html 与 11_主题与外观.png）：
// - 顶栏：左侧 40dp 返回键 + 居中「主题与外观」
// - 整屏唯一大异形主角：28dp 实时主题预览票根卡 TicketNotchCard（随主题切换实时重绘 70/20/10 色阶）
// - 显示模式：挤压式连接按钮组（浅色 / 深色 / 跟随系统）
// - 精选主题色：2×3 共 6 套 HCT 精选色板卡片（46dp Cookie8Sided 花盘色卡 + 选中打勾弹簧旋转）
// - 自定义主题色与壁纸取色：HCT 360° 连续色相滑杆 + 等宽 Hex 色值徽章 + Android 12+ Material You 动态取色开关
@Composable
fun ThemeSettingsRoute(
    onBack: () -> Unit,
    onQuickRecord: () -> Unit,
    viewModel: ThemeSettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.themeSettings.collectAsState()
    val snapshot by viewModel.snapshot.collectAsState()

    ThemeSettingsScreen(
        settings = settings,
        previewExpenseCents = snapshot.monthlyExpenseCents,
        onBack = onBack,
        onQuickRecord = onQuickRecord,
        onSelectMode = viewModel::setAppearanceMode,
        onSelectPreset = viewModel::selectPreset,
        onUpdateCustomHue = viewModel::updateCustomHue,
        onToggleDynamicColor = viewModel::setDynamicColorEnabled,
    )
}

@Composable
fun ThemeSettingsScreen(
    settings: CentloreThemeSettings,
    previewExpenseCents: Long,
    onBack: () -> Unit,
    onQuickRecord: () -> Unit,
    onSelectMode: (AppearanceMode) -> Unit,
    onSelectPreset: (CentlorePalettePreset) -> Unit,
    onUpdateCustomHue: (Float) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalCentloreSemanticPalettes.current.isDark

    val presetTitle = stringResource(settings.preset.titleRes)
    val activeTagLabel = when {
        settings.useDynamicColor -> stringResource(R.string.theme_badge_dynamic)
        settings.useCustomSeed -> stringResource(R.string.theme_badge_custom_format, settings.hexLabel)
        settings.preset == CentlorePalettePreset.NORDIC_TEAL -> stringResource(R.string.theme_badge_default_format, presetTitle)
        else -> stringResource(R.string.theme_badge_current_format, presetTitle)
    }

    val tagPillBg = if (isDark) cs.surface.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.72f)
    val presets = CentlorePalettePreset.entries

    CentloreCanvas(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            // 顶部导航栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 6.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CircleIconButton(
                    onClick = onBack,
                    contentDescription = stringResource(R.string.common_back),
                ) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }

                Text(
                    text = stringResource(R.string.theme_title),
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )

                Spacer(Modifier.size(40.dp))
            }

            // 整屏唯一大异形主角：实时主题预览票根卡
            TicketNotchCard(
                cornerRadius = 28.dp,
                notchRadius = 10.dp,
                topPadding = 16.dp,
                bottomPadding = 14.dp,
                upperContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tagPillBg)
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = activeTagLabel,
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.primary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }

                        Text(
                            text = stringResource(R.string.theme_preview_label),
                            style = TextStyle(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = "¥ ${formatCentsGrouped(previewExpenseCents)}",
                        style = TextStyle(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-1.2).sp,
                            color = cs.onPrimaryContainer,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                },
                lowerContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.theme_preview_hct_active),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onPrimaryContainer.copy(alpha = 0.78f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )

                        val pillInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .centlorePressScale(pillInteraction)
                                .clip(CircleShape)
                                .background(cs.primary)
                                .clickable(
                                    interactionSource = pillInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onQuickRecord,
                                )
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.nav_add_record),
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onPrimary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                },
            )

            Spacer(Modifier.height(18.dp))

            // 显示模式（浅色 / 深色 / 跟随系统）
            Text(
                text = stringResource(R.string.theme_section_mode),
                modifier = Modifier.padding(horizontal = 2.dp),
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Spacer(Modifier.height(10.dp))

            ConnectedExpressiveFilterGroup(
                options = AppearanceMode.entries.map { stringResource(it.labelRes) },
                selectedIndex = settings.appearanceMode.ordinal,
                onSelect = { idx -> onSelectMode(AppearanceMode.entries[idx]) },
            )

            Spacer(Modifier.height(18.dp))

            // 精选主题色（2×3 共 6 套 HCT 调色板）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.theme_section_presets),
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = stringResource(R.string.theme_presets_count_format, presets.size),
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }

            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                presets.chunked(3).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowPresets.forEach { preset ->
                            val isSelected = !settings.useCustomSeed &&
                                !settings.useDynamicColor &&
                                settings.preset == preset
                            PaletteSwatchCard(
                                preset = preset,
                                selected = isSelected,
                                onClick = { onSelectPreset(preset) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // 自定义种子色 + Android 12+ 动态取色卡片
            CustomSeedAndDynamicCard(
                settings = settings,
                onUpdateCustomHue = onUpdateCustomHue,
                onToggleDynamicColor = onToggleDynamicColor,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PaletteSwatchCard(
    preset: CentlorePalettePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalCentloreSemanticPalettes.current.isDark
    val interaction = remember { MutableInteractionSource() }
    var tapCount by remember { mutableIntStateOf(0) }

    val discContainer = if (isDark) preset.darkScheme.primaryContainer else preset.swatchContainer
    val discDot = if (isDark) preset.darkScheme.primary else preset.swatchPrimary
    val checkColor = if (isDark) preset.darkScheme.onPrimary else Color.White

    val cardBg by animateColorAsState(
        targetValue = if (selected) cs.surfaceContainer else cs.surfaceContainerLow,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "swatch_card_bg_${preset.name}",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) cs.primary else Color.Transparent,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "swatch_card_border_${preset.name}",
    )
    val discRotation by animateFloatAsState(
        targetValue = (tapCount * 24f) + (if (selected) 24f else 0f),
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "swatch_disc_rot_${preset.name}",
    )

    val cardShape = RoundedCornerShape(22.dp)
    val cookieShape = centloreCookie8Shape()

    Column(
        modifier = modifier
            .centlorePressScale(interaction, pressedScale = 0.96f)
            .clip(cardShape)
            .background(cardBg)
            .border(2.dp, borderColor, cardShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = {
                    tapCount = (tapCount + 1) % 15
                    onClick()
                },
            )
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier.size(46.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = discRotation }
                    .clip(cookieShape)
                    .background(discContainer),
            )
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(discDot),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Canvas(Modifier.size(11.dp)) {
                        val u = this.size.width / 24f
                        val path = Path().apply {
                            moveTo(20f * u, 6f * u)
                            lineTo(9f * u, 17f * u)
                            lineTo(4f * u, 12f * u)
                        }
                        drawPath(
                            path = path,
                            color = checkColor,
                            style = Stroke(
                                width = 3.2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(preset.titleRes),
            style = TextStyle(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )

        Text(
            text = stringResource(preset.tagRes),
            style = TextStyle(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) cs.primary else cs.onSurfaceVariant,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

@Composable
private fun CustomSeedAndDynamicCard(
    settings: CentloreThemeSettings,
    onUpdateCustomHue: (Float) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalCentloreSemanticPalettes.current.isDark
    val thumbBorderColor = if (isDark) cs.onSurface else Color.White
    val thumbFraction = if (settings.useCustomSeed) {
        (settings.customHue / 360f).coerceIn(0f, 1f)
    } else {
        when (settings.preset) {
            CentlorePalettePreset.NORDIC_TEAL -> 0.52f
            CentlorePalettePreset.NEBULA_VIOLET -> 0.78f
            CentlorePalettePreset.AURORA_IRIS -> 0.72f
            CentlorePalettePreset.VELVET_ROSE -> 0.94f
            CentlorePalettePreset.WARM_TERRACOTTA -> 0.06f
            CentlorePalettePreset.COBALT_SALT -> 0.65f
            CentlorePalettePreset.POMELO_GROVE -> 0.36f
            CentlorePalettePreset.FIG_PLUM -> 0.88f
            CentlorePalettePreset.AMBER_GOLD -> 0.16f
        }
    }

    val spectrumBrush = remember {
        Brush.horizontalGradient(
            0.00f to Color(0xFFE0533C),
            0.18f to Color(0xFFE6A12E),
            0.36f to Color(0xFF479938),
            0.52f to Color(0xFF0E8A81),
            0.68f to Color(0xFF2468DB),
            0.86f to Color(0xFF9B3C82),
            1.00f to Color(0xFFE0533C),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cs.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.theme_section_custom),
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(cs.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = settings.hexLabel,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }

        // 连续色相光谱滑杆（支持点按与水平拖拽实时派生 HCT 色阶）
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onUpdateCustomHue(frac * 360f)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onUpdateCustomHue(frac * 360f)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            val thumbSize = 24.dp
            val usableWidthPx = (constraints.maxWidth - with(androidx.compose.ui.platform.LocalDensity.current) { thumbSize.toPx() })
                .coerceAtLeast(0f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(spectrumBrush),
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset((usableWidthPx * thumbFraction).roundToInt(), 0) }
                    .size(thumbSize)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(settings.seedColor)
                    .border(3.dp, thumbBorderColor, CircleShape),
            )
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = cs.outlineVariant,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onToggleDynamicColor(!settings.useDynamicColor) },
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.theme_section_dynamic),
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = "Android 12+ Material You",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }

            Switch(
                checked = settings.useDynamicColor,
                onCheckedChange = onToggleDynamicColor,
                modifier = Modifier.scale(0.84f),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = cs.onPrimary,
                    checkedTrackColor = cs.primary,
                    uncheckedThumbColor = cs.onSurfaceVariant,
                    uncheckedTrackColor = cs.surfaceContainer,
                    uncheckedBorderColor = cs.outlineVariant,
                ),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ThemeSettingsScreenPreview() {
    CentloreTheme {
        ThemeSettingsScreen(
            settings = CentloreThemeSettings(),
            previewExpenseCents = 342_850L,
            onBack = {},
            onQuickRecord = {},
            onSelectMode = {},
            onSelectPreset = {},
            onUpdateCustomHue = {},
            onToggleDynamicColor = {},
        )
    }
}
