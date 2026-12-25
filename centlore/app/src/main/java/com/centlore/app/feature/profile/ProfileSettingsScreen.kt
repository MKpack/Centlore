package com.centlore.app.feature.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CategoriesGridIcon
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.DownloadExportIcon
import com.centlore.app.core.designsystem.component.EyeVisibilityIcon
import com.centlore.app.core.designsystem.component.LockShieldIcon
import com.centlore.app.core.designsystem.component.PaletteBrushIcon
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.feature.home.components.HomeGuideSheet
import com.centlore.app.feature.home.components.QuickTemplateSettingsSheet

// 账户与偏好设置页：收纳默认隐私开关、隐私与安全锁、分类管理、主题与外观、备份与导出及使用指南
@Composable
fun ProfileSettingsRoute(
    onBack: () -> Unit,
    onOpenSecurityLock: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenCategoryManagement: () -> Unit,
    onOpenThemeSettings: () -> Unit,
    viewModel: ProfileSettingsViewModel = hiltViewModel(),
) {
    val hideAssetsByDefault by viewModel.hideAssetsByDefault.collectAsState()
    val hideMonthlyExpenseByDefault by viewModel.hideMonthlyExpenseByDefault.collectAsState()
    val snapshot by viewModel.snapshot.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val customEventIcons by viewModel.customEventIcons.collectAsState()
    var showQuickTemplateSheet by remember { mutableStateOf(false) }
    var showEventIconsSheet by remember { mutableStateOf(false) }
    var showGuideSheet by remember { mutableStateOf(false) }

    ProfileSettingsScreen(
        hideAssetsByDefault = hideAssetsByDefault,
        hideMonthlyExpenseByDefault = hideMonthlyExpenseByDefault,
        quickTemplateCount = snapshot.quickTemplates.size,
        customEventIconCount = customEventIcons.size,
        onToggleHideAssetsByDefault = viewModel::setHideAssetsByDefault,
        onToggleHideMonthlyExpenseByDefault = viewModel::setHideMonthlyExpenseByDefault,
        onBack = onBack,
        onOpenSecurityLock = onOpenSecurityLock,
        onOpenBackupRestore = onOpenBackupRestore,
        onOpenQuickTemplates = { showQuickTemplateSheet = true },
        onOpenEventIcons = { showEventIconsSheet = true },
        onOpenCategoryManagement = onOpenCategoryManagement,
        onOpenThemeSettings = onOpenThemeSettings,
        onOpenAboutGuide = { showGuideSheet = true },
    )

    if (showEventIconsSheet) {
        EventIconManagementSheet(
            customIcons = customEventIcons,
            onPersistStickerImage = viewModel::persistStickerImage,
            onAddIcon = viewModel::addCustomEventIcon,
            onDeleteIcon = viewModel::deleteCustomEventIcon,
            onDismiss = { showEventIconsSheet = false },
        )
    }

    if (showGuideSheet) {
        HomeGuideSheet(onDismiss = { showGuideSheet = false })
    }

    if (showQuickTemplateSheet) {
        QuickTemplateSettingsSheet(
            templates = snapshot.quickTemplates,
            categories = categories,
            accounts = snapshot.accounts,
            onAddTemplate = { title, cents, catName, glyph, tone, accName, sKind, sVal ->
                viewModel.addQuickTemplate(title, cents, catName, glyph, tone, accName, sKind, sVal)
            },
            onDeleteTemplate = viewModel::deleteQuickTemplate,
            onDismiss = { showQuickTemplateSheet = false },
        )
    }
}

@Composable
fun ProfileSettingsScreen(
    hideAssetsByDefault: Boolean,
    hideMonthlyExpenseByDefault: Boolean = false,
    quickTemplateCount: Int = 0,
    customEventIconCount: Int = 0,
    onToggleHideAssetsByDefault: (Boolean) -> Unit,
    onToggleHideMonthlyExpenseByDefault: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    onOpenSecurityLock: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onOpenQuickTemplates: () -> Unit = {},
    onOpenEventIcons: () -> Unit = {},
    onOpenCategoryManagement: () -> Unit,
    onOpenThemeSettings: () -> Unit,
    onOpenAboutGuide: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CircleIconButton(onClick = onBack, contentDescription = stringResource(R.string.common_back)) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }
                Text(
                    text = stringResource(R.string.profile_settings_title),
                    style = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Spacer(Modifier.size(40.dp))
            }

            // 隐私与资产展示偏好
            Text(
                text = stringResource(R.string.profile_settings_section_privacy),
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurfaceVariant,
                ),
            )

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(contiguousGroupItemShape(0, 3))
                        .background(cs.surfaceContainerLow)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Switch,
                            onClick = { onToggleHideAssetsByDefault(!hideAssetsByDefault) },
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    EyeVisibilityIcon(
                        masked = hideAssetsByDefault,
                        tint = cs.primary,
                        size = 22.dp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.profile_settings_hide_assets_title),
                            style = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Text(
                            text = if (hideAssetsByDefault) {
                                stringResource(R.string.profile_settings_hide_assets_sub_on)
                            } else {
                                stringResource(R.string.profile_settings_hide_assets_sub_off)
                            },
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = cs.onSurfaceVariant,
                                lineHeight = 17.sp,
                            ),
                        )
                    }
                    Switch(
                        checked = hideAssetsByDefault,
                        onCheckedChange = onToggleHideAssetsByDefault,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = cs.onPrimary,
                            checkedTrackColor = cs.primary,
                        ),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(contiguousGroupItemShape(1, 3))
                        .background(cs.surfaceContainerLow)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Switch,
                            onClick = { onToggleHideMonthlyExpenseByDefault(!hideMonthlyExpenseByDefault) },
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    EyeVisibilityIcon(
                        masked = hideMonthlyExpenseByDefault,
                        tint = cs.primary,
                        size = 22.dp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.profile_settings_hide_monthly_expense_title),
                            style = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Text(
                            text = if (hideMonthlyExpenseByDefault) {
                                stringResource(R.string.profile_settings_hide_monthly_expense_sub_on)
                            } else {
                                stringResource(R.string.profile_settings_hide_monthly_expense_sub_off)
                            },
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = cs.onSurfaceVariant,
                                lineHeight = 17.sp,
                            ),
                        )
                    }
                    Switch(
                        checked = hideMonthlyExpenseByDefault,
                        onCheckedChange = onToggleHideMonthlyExpenseByDefault,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = cs.onPrimary,
                            checkedTrackColor = cs.primary,
                        ),
                    )
                }

                SettingsLinkRow(
                    title = stringResource(R.string.profile_action_security),
                    subtitle = stringResource(R.string.profile_settings_security_sub),
                    shape = contiguousGroupItemShape(2, 3),
                    leading = { LockShieldIcon(tint = cs.primary, size = 20.dp) },
                    onClick = onOpenSecurityLock,
                )
            }

            Spacer(Modifier.height(20.dp))

            // 记账与外观偏好
            Text(
                text = stringResource(R.string.profile_settings_section_general),
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurfaceVariant,
                ),
            )

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                SettingsLinkRow(
                    title = stringResource(R.string.home_quick_tpl_sheet_title),
                    subtitle = stringResource(R.string.profile_quick_tpl_sub_format, quickTemplateCount),
                    shape = contiguousGroupItemShape(0, 5),
                    leading = { QuickBoltOutlineIcon(tint = cs.primary, size = 20.dp) },
                    onClick = onOpenQuickTemplates,
                )
                SettingsLinkRow(
                    title = stringResource(R.string.event_icons_mgmt_title),
                    subtitle = stringResource(R.string.event_icons_settings_sub_format, customEventIconCount),
                    shape = contiguousGroupItemShape(1, 5),
                    leading = { com.centlore.app.core.designsystem.component.CentloreGlyph(com.centlore.app.core.model.GlyphKind.SPARKLE_STAR, cs.primary, 20.dp) },
                    onClick = onOpenEventIcons,
                )
                SettingsLinkRow(
                    title = stringResource(R.string.profile_action_categories),
                    subtitle = stringResource(R.string.profile_settings_categories_sub),
                    shape = contiguousGroupItemShape(2, 5),
                    leading = { CategoriesGridIcon(tint = cs.primary, size = 20.dp) },
                    onClick = onOpenCategoryManagement,
                )
                SettingsLinkRow(
                    title = stringResource(R.string.profile_action_theme),
                    subtitle = stringResource(R.string.profile_settings_theme_sub),
                    shape = contiguousGroupItemShape(3, 5),
                    leading = { PaletteBrushIcon(tint = cs.primary, size = 20.dp) },
                    onClick = onOpenThemeSettings,
                )
                SettingsLinkRow(
                    title = stringResource(R.string.profile_action_backup),
                    subtitle = stringResource(R.string.profile_settings_backup_sub),
                    shape = contiguousGroupItemShape(4, 5),
                    leading = { DownloadExportIcon(tint = cs.primary, size = 20.dp) },
                    onClick = onOpenBackupRestore,
                )
            }

            Spacer(Modifier.height(20.dp))

            // 关于我们与使用指南
            Text(
                text = stringResource(R.string.profile_settings_section_about),
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurfaceVariant,
                ),
            )

            SettingsLinkRow(
                title = stringResource(R.string.guide_sheet_title),
                subtitle = stringResource(R.string.profile_settings_about_guide_sub),
                shape = RoundedCornerShape(24.dp),
                leading = { GuideBookOutlineIcon(tint = cs.primary, size = 20.dp) },
                onClick = onOpenAboutGuide,
            )
        }
    }
}

@Composable
private fun GuideBookOutlineIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 2.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val leftPage = Path().apply {
            moveTo(12f * u, 6.2f * u)
            cubicTo(10.2f * u, 4.9f * u, 6.6f * u, 4.6f * u, 3.5f * u, 5.4f * u)
            lineTo(3.5f * u, 18.2f * u)
            cubicTo(6.6f * u, 17.4f * u, 10.2f * u, 17.8f * u, 12f * u, 19.2f * u)
        }
        val rightPage = Path().apply {
            moveTo(12f * u, 6.2f * u)
            cubicTo(13.8f * u, 4.9f * u, 17.4f * u, 4.6f * u, 20.5f * u, 5.4f * u)
            lineTo(20.5f * u, 18.2f * u)
            cubicTo(17.4f * u, 17.4f * u, 13.8f * u, 17.8f * u, 12f * u, 19.2f * u)
        }
        drawPath(leftPage, color = tint, style = stroke)
        drawPath(rightPage, color = tint, style = stroke)
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(12f * u, 6.2f * u),
            end = androidx.compose.ui.geometry.Offset(12f * u, 19.2f * u),
            strokeWidth = 2.0f * u,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun SettingsLinkRow(
    title: String,
    subtitle: String,
    shape: RoundedCornerShape,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cs.surfaceContainerLow)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
        Text(
            text = "›",
            style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant),
        )
    }
}

@Composable
private fun QuickBoltOutlineIcon(
    tint: Color,
    size: Dp = 20.dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(13.2f * u, 2.8f * u)
            lineTo(5.6f * u, 13.4f * u)
            lineTo(11.6f * u, 13.4f * u)
            lineTo(10.6f * u, 21.2f * u)
            lineTo(18.4f * u, 10.6f * u)
            lineTo(12.4f * u, 10.6f * u)
            close()
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "Settings Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "Settings Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProfileSettingsScreenPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        ProfileSettingsScreen(
            hideAssetsByDefault = true,
            hideMonthlyExpenseByDefault = false,
            quickTemplateCount = 3,
            customEventIconCount = 2,
            onToggleHideAssetsByDefault = {},
            onBack = {},
            onOpenCategoryManagement = {},
            onOpenThemeSettings = {},
        )
    }
}
