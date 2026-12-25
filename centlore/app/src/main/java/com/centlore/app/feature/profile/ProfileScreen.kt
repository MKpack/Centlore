package com.centlore.app.feature.profile

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.model.LedgerSnapshot
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CategoriesGridIcon
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.DownloadExportIcon
import com.centlore.app.core.designsystem.component.ExpressiveActionChip
import com.centlore.app.core.designsystem.component.ExpressiveActionChipStyle
import com.centlore.app.core.designsystem.component.EyeVisibilityIcon
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.LockShieldIcon
import com.centlore.app.core.designsystem.component.PaletteBrushIcon
import com.centlore.app.core.designsystem.component.PencilEditIcon
import com.centlore.app.core.designsystem.component.ReorderableAccountColumn
import com.centlore.app.core.designsystem.component.SettingsGearIcon
import com.centlore.app.core.designsystem.component.SplitAmountText
import com.centlore.app.core.designsystem.component.dialog.AddAccountDialog
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.Account
import com.centlore.app.feature.onboarding.accounts.SupportedCurrencyOptions
import kotlin.math.abs

// 10_个人与账户：
// - 单一总资产卡片（已自动扣减信用卡负余额）+ 隐私小眼睛遮罩 + 右上「+ 添加账户」
// - 我的账户：限高独立上下滚动区域；短按直接弹出编辑/删除抽屉，长按拖动重新排序
// - 底部 3 栏快捷设置卡：隐私与安全锁 / 备份与导出 / 主题与外观
@Composable
fun ProfileRoute(
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onEditAccounts: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenSecurityLock: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onOpenThemeSettings: () -> Unit,
    onOpenCategoryManagement: () -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val snapshot by viewModel.snapshot.collectAsState()
    val currCode by viewModel.currencyCode.collectAsState()
    val hideAssetsByDefault by viewModel.hideAssetsByDefault.collectAsState()
    val currencyOpt = SupportedCurrencyOptions.firstOrNull { it.code == currCode }
        ?: SupportedCurrencyOptions.first()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }

    ProfileScreen(
        snapshot = snapshot,
        currencyCode = currencyOpt.code,
        currencySymbol = currencyOpt.symbol,
        defaultHideAssets = hideAssetsByDefault,
        onBack = onBack,
        onEditProfile = onEditProfile,
        onAccountClick = { acc -> editingAccount = acc },
        onReorderAccounts = viewModel::reorderAccounts,
        onOpenSettings = onOpenSettings,
        onOpenSecurityLock = onOpenSecurityLock,
        onOpenBackupRestore = onOpenBackupRestore,
        onOpenThemeSettings = onOpenThemeSettings,
        onOpenCategoryManagement = onOpenCategoryManagement,
        onAddNewAccountClick = { showAddDialog = true },
    )

    if (showAddDialog) {
        AddAccountDialog(
            currencySymbol = currencyOpt.symbol,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, balance, subtitle, glyph, tone, isCreditCard ->
                viewModel.addAccount(
                    name = name,
                    initialRawBalance = balance,
                    subtitle = subtitle,
                    glyph = glyph,
                    tone = tone,
                    isCreditCard = isCreditCard,
                )
                showAddDialog = false
            },
        )
    }

    editingAccount?.let { target ->
        AddAccountDialog(
            currencySymbol = currencyOpt.symbol,
            editingAccount = target,
            onDelete = {
                viewModel.deleteAccount(target.id)
                editingAccount = null
            },
            onDismiss = { editingAccount = null },
            onConfirm = { name, balance, subtitle, glyph, tone, isCreditCard ->
                viewModel.updateAccount(
                    accountId = target.id,
                    name = name,
                    initialRawBalance = balance,
                    subtitle = subtitle,
                    glyph = glyph,
                    tone = tone,
                    isCreditCard = isCreditCard,
                )
                editingAccount = null
            },
        )
    }
}

@Composable
fun ProfileScreen(
    snapshot: LedgerSnapshot,
    currencyCode: String = "CNY",
    currencySymbol: String = "¥",
    defaultHideAssets: Boolean = true,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onAccountClick: (Account) -> Unit = {},
    onReorderAccounts: (List<String>) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenSecurityLock: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onOpenThemeSettings: () -> Unit,
    onOpenCategoryManagement: () -> Unit = {},
    onAddNewAccountClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    var isEditing by remember { mutableStateOf(false) }
    var isMasked by remember(defaultHideAssets) { mutableStateOf(defaultHideAssets) }
    var revealedAccountIds by remember(defaultHideAssets) { mutableStateOf<Set<String>>(emptySet()) }

    CentloreCanvas(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 6.dp, bottom = 14.dp),
            ) {
                CircleIconButton(
                    onClick = onBack,
                    contentDescription = stringResource(R.string.common_back),
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }
                Text(
                    text = stringResource(R.string.profile_title),
                    modifier = Modifier.align(Alignment.Center),
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpressiveActionChip(
                        label = stringResource(if (isEditing) R.string.common_done_short else R.string.common_edit_short),
                        style = if (isEditing) ExpressiveActionChipStyle.TOP_BAR_PRIMARY else ExpressiveActionChipStyle.TOP_BAR_TONAL,
                        fixedWidth = 76.dp,
                        leadingIcon = if (!isEditing) {
                            { tint -> PencilEditIcon(tint = tint, size = 14.dp) }
                        } else {
                            null
                        },
                        onClick = { isEditing = !isEditing },
                    )
                    CircleIconButton(onClick = onOpenSettings, contentDescription = stringResource(R.string.profile_settings_title)) {
                        SettingsGearIcon(tint = cs.onSurface, size = 18.dp)
                    }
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
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }

                AnimatedVisibility(visible = isEditing) {
                    ExpressiveActionChip(
                        label = stringResource(R.string.profile_edit_btn),
                        style = ExpressiveActionChipStyle.SECONDARY_NAV,
                        trailingChevron = true,
                        onClick = onEditProfile,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // 单一总资产卡片（已扣减全部信用卡负余额）
            val maskedText = if (currencySymbol.isNotEmpty()) "$currencySymbol ****" else "****"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.primaryContainer)
                    .padding(horizontal = 22.dp, vertical = 20.dp),
            ) {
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
                            onClick = {
                                isMasked = !isMasked
                                revealedAccountIds = emptySet()
                            },
                        ),
                    ) {
                        val headerTitle = if (currencyCode == "NONE") {
                            stringResource(R.string.profile_total_assets)
                        } else {
                            stringResource(R.string.profile_total_assets_currency_format, currencyCode)
                        }
                        Text(
                            text = headerTitle,
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                            ),
                        )
                        EyeVisibilityIcon(
                            masked = isMasked,
                            tint = cs.onPrimaryContainer.copy(alpha = 0.65f),
                            size = 15.dp,
                        )
                    }

                    AnimatedVisibility(visible = isEditing) {
                        ExpressiveActionChip(
                            label = stringResource(R.string.profile_add_account_label),
                            style = ExpressiveActionChipStyle.PRIMARY_CREATE,
                            leadingPlus = true,
                            onClick = onAddNewAccountClick,
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // 固定宽高占位槽位，确保隐藏/显示切换时零高度跳动、不影响下方任何组件
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (isMasked) {
                        Text(
                            text = maskedText,
                            maxLines = 1,
                            style = TextStyle(
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Black,
                                color = cs.onPrimaryContainer,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    } else {
                        SplitAmountText(
                            cents = snapshot.totalAssetsCents,
                            currencySymbol = currencySymbol,
                            currencySize = 18.sp,
                            wholeSize = 38.sp,
                            decimalSize = 19.sp,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                val caption = if (snapshot.creditLiabilityCents > 0L) {
                    val debtFormatted = if (isMasked) {
                        maskedText
                    } else if (currencySymbol.isNotEmpty()) {
                        "$currencySymbol ${formatCentsGrouped(snapshot.creditLiabilityCents)}"
                    } else {
                        formatCentsGrouped(snapshot.creditLiabilityCents)
                    }
                    stringResource(R.string.profile_total_assets_with_debt_format, debtFormatted)
                } else {
                    stringResource(R.string.profile_total_assets_summary_format, snapshot.accounts.size)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = caption,
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = cs.onPrimaryContainer.copy(alpha = 0.66f),
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 累计总消费与累计总收入双卡组件（同步响应隐私小眼睛遮罩）
            val fmtAmount: (Long) -> String = { cents ->
                if (isMasked) {
                    maskedText
                } else if (currencySymbol.isNotEmpty()) {
                    "$currencySymbol ${formatCentsGrouped(cents)}"
                } else {
                    formatCentsGrouped(cents)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(cs.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.profile_total_expense_label),
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = cs.onSurfaceVariant,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = fmtAmount(snapshot.totalExpenseCents),
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = cs.onSurface,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(cs.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.profile_total_income_label),
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = cs.onSurfaceVariant,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = fmtAmount(snapshot.totalIncomeCents),
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = cs.primary,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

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
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = cs.onSurfaceVariant),
                )
            }

            Spacer(Modifier.height(10.dp))

            // 固定最大高度的独立滚动账户区（约 3.5 行可见，超出后容器内部上下滑动，短按直接编辑，长按拖动排序）
            if (snapshot.accounts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(cs.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.profile_accounts_empty_hint),
                        style = TextStyle(fontSize = 12.5.sp, color = cs.onSurfaceVariant),
                    )
                }
            } else {
                val accountsScrollState = rememberScrollState()
                // 隔离内部账户列表滚动：吸收所有垂直余量与惯性，避免在「我的账户」区域上下滑时牵动外层整页滚动
                val isolateAccountsScroll = remember {
                    object : NestedScrollConnection {
                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset = Offset(0f, available.y)

                        override suspend fun onPostFling(
                            consumed: Velocity,
                            available: Velocity,
                        ): Velocity = Velocity(0f, available.y)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .nestedScroll(isolateAccountsScroll)
                        .verticalScroll(accountsScrollState),
                ) {
                    ReorderableAccountColumn(
                        accounts = snapshot.accounts,
                        onReorder = onReorderAccounts,
                    ) { account, shape, isDragging, guardTap ->
                        AccountContiguousRow(
                            account = account,
                            currencySymbol = currencySymbol,
                            isGlobalMasked = isMasked,
                            isIndividuallyRevealed = account.id in revealedAccountIds,
                            shape = shape,
                            isDragging = isDragging,
                            onToggleIndividualReveal = {
                                revealedAccountIds = if (account.id in revealedAccountIds) {
                                    revealedAccountIds - account.id
                                } else {
                                    revealedAccountIds + account.id
                                }
                            },
                            onClick = { if (isEditing) guardTap { onAccountClick(account) } },
                        )
                    }
                }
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
private fun AccountContiguousRow(
    account: Account,
    currencySymbol: String,
    isGlobalMasked: Boolean,
    isIndividuallyRevealed: Boolean,
    shape: RoundedCornerShape,
    isDragging: Boolean = false,
    onToggleIndividualReveal: () -> Unit = {},
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val cents = account.currentBalanceCents
    val isNegative = cents < 0L
    val effectivelyMasked = isGlobalMasked && !isIndividuallyRevealed
    val formattedBalance = if (effectivelyMasked) {
        if (currencySymbol.isNotEmpty()) "$currencySymbol ****" else "****"
    } else {
        buildString {
            if (isNegative) append("-")
            if (currencySymbol.isNotEmpty()) {
                append(currencySymbol)
                append(' ')
            }
            append(formatCentsGrouped(abs(cents)))
        }
    }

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

        // 处于隐藏态时点击右侧金额区域仅切换该行显隐，不触发进入编辑弹窗；预设最小宽度防止显隐时挤压左侧文字
        val amountBoxModifier = Modifier
            .widthIn(min = 104.dp)
            .clip(RoundedCornerShape(10.dp))
            .then(
                if (isGlobalMasked) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onToggleIndividualReveal,
                    )
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
        Box(
            modifier = amountBoxModifier,
            contentAlignment = Alignment.CenterEnd,
        ) {
            Text(
                text = formattedBalance,
                maxLines = 1,
                style = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (!effectivelyMasked && isNegative) cs.error else cs.onSurface,
                    fontFeatureSettings = TABULAR_NUMS,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "Profile Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "Profile Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProfileScreenPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        ProfileScreen(
            snapshot = LedgerSnapshot(
                userProfile = com.centlore.app.core.model.UserProfile(nickname = "潘"),
                accounts = listOf(
                    Account(
                        id = "acc_1",
                        onboardingName = "招商银行",
                        subtitle = "储蓄卡 · 尾号 4821",
                        glyph = com.centlore.app.core.model.GlyphKind.BANK_CMB,
                        tone = com.centlore.app.core.model.FlowerSemanticTone.DINING,
                        onboardingRawInput = "20000",
                    ),
                    Account(
                        id = "acc_2",
                        onboardingName = "微信支付",
                        subtitle = "零钱",
                        glyph = com.centlore.app.core.model.GlyphKind.WECHAT_BUBBLE,
                        tone = com.centlore.app.core.model.FlowerSemanticTone.SALAD_WECHAT,
                        onboardingRawInput = "1880",
                    ),
                ),
                transactions = emptyList(),
                events = emptyList(),
            ),
            defaultHideAssets = false,
            onBack = {},
            onEditProfile = {},
            onOpenThemeSettings = {},
            onAddNewAccountClick = {},
        )
    }
}
