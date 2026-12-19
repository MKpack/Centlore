package com.centlore.app.feature.profile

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centlore.app.R
import com.centlore.app.core.data.LedgerSnapshot
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.DownloadExportIcon
import com.centlore.app.core.designsystem.component.EyeVisibilityIcon
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.LockShieldIcon
import com.centlore.app.core.designsystem.component.PaletteBrushIcon
import com.centlore.app.core.designsystem.component.ReorderableAccountColumn
import com.centlore.app.core.designsystem.component.SettingsGearIcon
import com.centlore.app.core.designsystem.component.SplitAmountText
import com.centlore.app.core.designsystem.component.TicketNotchCard
import com.centlore.app.core.designsystem.component.dialog.AddAccountDialog
import com.centlore.app.core.designsystem.theme.LocalCentloreSemanticPalettes
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.Account

// 10_个人与账户（对齐 2026-12-12 定稿 10_个人与账户.png）：
// - 净资产票根：支持隐私小眼睛遮罩 + 右上「+ 添加账户」（弹出 D02 添加账户弹窗）
// - 我的账户：展示全部已添加账户及当前余额
// - 底部 3 栏快捷设置卡：隐私与安全锁 / 备份与导出 / 主题与外观
@Composable
fun ProfileRoute(
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onEditAccounts: () -> Unit,
    onOpenThemeSettings: () -> Unit,
    viewModel: ProfileViewModel = viewModel(),
) {
    val snapshot by viewModel.snapshot.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    ProfileScreen(
        snapshot = snapshot,
        onBack = onBack,
        onEditProfile = onEditProfile,
        onEditAccounts = onEditAccounts,
        onReorderAccounts = viewModel::reorderAccounts,
        onOpenThemeSettings = onOpenThemeSettings,
        onAddNewAccountClick = { showAddDialog = true },
    )

    if (showAddDialog) {
        AddAccountDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, balance, subtitle, glyph, tone ->
                com.centlore.app.core.data.LedgerRepository.addAccount(
                    name = name,
                    initialRawBalance = balance,
                    subtitle = subtitle,
                    glyph = glyph,
                    tone = tone,
                )
                showAddDialog = false
            },
        )
    }
}

@Composable
fun ProfileScreen(
    snapshot: LedgerSnapshot,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onEditAccounts: () -> Unit,
    onReorderAccounts: (List<String>) -> Unit = {},
    onOpenThemeSettings: () -> Unit,
    onAddNewAccountClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalCentloreSemanticPalettes.current.isDark
    val stubBg = if (isDark) cs.surface.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.62f)
    var isMasked by remember { mutableStateOf(false) }

    CentloreCanvas(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 6.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CircleIconButton(onClick = onBack, contentDescription = stringResource(R.string.common_back)) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }
                Text(
                    text = stringResource(R.string.profile_title),
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                CircleIconButton(onClick = onOpenThemeSettings, contentDescription = stringResource(R.string.profile_action_theme)) {
                    SettingsGearIcon(tint = cs.onSurface, size = 18.dp)
                }
            }

            // 个人资料横条
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(cs.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    CentloreUserAvatar(
                        avatarUri = snapshot.userProfile.avatarUri,
                        size = 54.dp,
                        frameKind = AvatarFrameKind.COOKIE_FLOWER,
                        contentDescriptionText = stringResource(R.string.profile_edit_avatar_desc),
                        onClick = onEditProfile,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = snapshot.userProfile.nickname.ifBlank { stringResource(R.string.profile_unnamed_nickname) },
                            style = TextStyle(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Text(
                            text = stringResource(R.string.profile_recorded_summary_format, snapshot.userProfile.recordedDays, snapshot.totalRecordedTxCount),
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = cs.onSurfaceVariant,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surfaceContainer)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onEditProfile,
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.profile_edit_btn),
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // 净资产物理票根
            TicketNotchCard(
                cornerRadius = 28.dp,
                notchRadius = 11.dp,
                upperContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { isMasked = !isMasked },
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.profile_net_worth_cny),
                                style = TextStyle(
                                    fontSize = 12.5.sp,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                                ),
                            )
                            EyeVisibilityIcon(
                                masked = isMasked,
                                tint = cs.onPrimaryContainer.copy(alpha = 0.65f),
                                size = 15.dp,
                            )
                        }

                        Text(
                            text = stringResource(R.string.profile_add_account_btn),
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onAddNewAccountClick,
                            ),
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary,
                            ),
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    if (isMasked) {
                        Text(
                            text = "¥ ****",
                            style = TextStyle(
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Black,
                                color = cs.onPrimaryContainer,
                            ),
                        )
                    } else {
                        SplitAmountText(
                            cents = snapshot.netWorthCents,
                            currencySize = 18.sp,
                            wholeSize = 38.sp,
                            decimalSize = 19.sp,
                        )
                    }
                },
                lowerContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        NetWorthStubPill(
                            label = stringResource(R.string.profile_total_assets),
                            valueText = if (isMasked) "¥ ****" else "¥ ${formatCentsGrouped(snapshot.totalAssetsCents)}",
                            backgroundColor = stubBg,
                            modifier = Modifier.weight(1f),
                        )
                        NetWorthStubPill(
                            label = stringResource(R.string.profile_pending_liability),
                            valueText = if (isMasked) "¥ ****" else "¥ ${formatCentsGrouped(snapshot.pendingLiabilityCents)}",
                            backgroundColor = stubBg,
                            modifier = Modifier.weight(1f),
                        )
                    }
                },
            )

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = stringResource(R.string.profile_my_accounts),
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                )
                Text(
                    text = stringResource(R.string.profile_accounts_count_format, snapshot.accounts.size),
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onEditAccounts,
                    ),
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = cs.onSurfaceVariant),
                )
            }

            Spacer(Modifier.height(10.dp))

            ReorderableAccountColumn(
                accounts = snapshot.accounts,
                onReorder = onReorderAccounts,
            ) { account, shape, isDragging, guardTap ->
                AccountContiguousRow(
                    account = account,
                    isMasked = isMasked,
                    shape = shape,
                    isDragging = isDragging,
                    onClick = { guardTap { onEditAccounts() } },
                )
            }

            Spacer(Modifier.height(16.dp))

            // 底部三联快捷功能卡片（隐私与安全锁 / 备份与导出 / 主题与外观）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProfileSettingTile(
                    label = stringResource(R.string.profile_action_security),
                    icon = { LockShieldIcon(tint = cs.primary, size = 20.dp) },
                    onClick = { /* 后续接入隐私锁配置页 */ },
                    modifier = Modifier.weight(1f),
                )
                ProfileSettingTile(
                    label = stringResource(R.string.profile_action_backup),
                    icon = { DownloadExportIcon(tint = cs.primary, size = 20.dp) },
                    onClick = { /* 后续接入加密备份导出 */ },
                    modifier = Modifier.weight(1f),
                )
                ProfileSettingTile(
                    label = stringResource(R.string.profile_action_theme),
                    icon = { PaletteBrushIcon(tint = cs.primary, size = 20.dp) },
                    onClick = onOpenThemeSettings,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ProfileSettingTile(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .centlorePressScale(interaction)
            .clip(RoundedCornerShape(22.dp))
            .background(cs.surfaceContainerLow)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        icon()
        Text(
            text = label,
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

@Composable
private fun NetWorthStubPill(
    label: String,
    valueText: String,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(fontSize = 11.sp, color = cs.onPrimaryContainer.copy(alpha = 0.65f)),
        )
        Text(
            text = valueText,
            style = TextStyle(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onPrimaryContainer,
                fontFeatureSettings = TABULAR_NUMS,
            ),
        )
    }
}

@Composable
private fun AccountContiguousRow(
    account: Account,
    isMasked: Boolean,
    shape: RoundedCornerShape,
    isDragging: Boolean = false,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .centlorePressScale(interaction, pressedScale = 0.985f)
            .clip(shape)
            .background(if (isDragging) cs.surfaceContainer else cs.surfaceContainerLow)
            .border(
                width = if (isDragging) 1.6.dp else 0.dp,
                color = if (isDragging) cs.primary else Color.Transparent,
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            FlowerDiscIcon(
                glyph = account.glyph,
                tone = account.tone,
                size = 42.dp,
                iconSize = 18.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = account.profileName,
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface),
                )
                Text(
                    text = account.subtitle,
                    style = TextStyle(fontSize = 11.5.sp, color = cs.onSurfaceVariant),
                )
            }
        }

        Text(
            text = if (isMasked) "¥ ****" else "¥ ${formatCentsGrouped(account.currentBalanceCents)}",
            style = TextStyle(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                fontFeatureSettings = TABULAR_NUMS,
            ),
        )
    }
}
