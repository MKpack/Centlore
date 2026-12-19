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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CheckSmallIcon
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.Account
import kotlin.math.abs

// M3E 支付方式 / 账户选择底部面板：清晰展示银行/支付图标、账户名称、备注信息与当前余额
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountPickerBottomSheet(
    title: String,
    accounts: List<Account>,
    selectedAccountId: String?,
    currencySymbol: String,
    onSelectAccount: (Account) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Text(
                    text = stringResource(R.string.record_account_picker_count_format, accounts.size),
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }

            Spacer(Modifier.height(2.dp))

            if (accounts.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(cs.surfaceContainerLow)
                        .padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.record_account_empty_title),
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                        ),
                    )
                    Text(
                        text = stringResource(R.string.record_account_empty_sub),
                        style = TextStyle(
                            fontSize = 12.5.sp,
                            color = cs.onSurfaceVariant,
                        ),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    accounts.forEach { acc ->
                        val selected = acc.id == selectedAccountId
                        val isNegative = acc.currentBalanceCents < 0L
                        val balanceText = buildString {
                            if (isNegative) append('-')
                            if (currencySymbol.isNotEmpty()) {
                                append(currencySymbol)
                                append(' ')
                            }
                            append(formatCentsGrouped(abs(acc.currentBalanceCents)))
                        }
                        val rowShape = RoundedCornerShape(22.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(if (selected) cs.primaryContainer.copy(alpha = 0.65f) else cs.surfaceContainerLow)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.55f),
                                    shape = rowShape,
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = { onSelectAccount(acc) },
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FlowerDiscIcon(
                                glyph = acc.glyph,
                                tone = acc.tone,
                                size = 44.dp,
                                iconSize = 21.dp,
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = acc.profileName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                // 突出展示账户备注（多张同名银行卡时一目了然）
                                if (acc.subtitle.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) cs.surface.copy(alpha = 0.78f)
                                                else cs.surfaceContainer,
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = acc.subtitle,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (selected) cs.primary else cs.onSurfaceVariant,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = balanceText,
                                    style = TextStyle(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isNegative) cs.error else cs.onSurface,
                                        fontFeatureSettings = TABULAR_NUMS,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                Text(
                                    text = if (isNegative) {
                                        stringResource(R.string.record_account_picker_credit_debt)
                                    } else {
                                        stringResource(R.string.record_account_picker_balance_prefix)
                                    },
                                    style = TextStyle(
                                        fontSize = 10.5.sp,
                                        color = cs.onSurfaceVariant,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }

                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(cs.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CheckSmallIcon(tint = cs.onPrimary, size = 12.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
