package com.centlore.app.core.designsystem.component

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.theme.centlorePressScale
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.QuickTemplateItem

// 05d_记账入口_长按模板（M3E FloatingActionButtonMenu + Cookie8Sided 形变关闭钮 × + 3 模板一键入账）
@Composable
fun QuickRecordFabMenuOverlay(
    templates: List<QuickTemplateItem>,
    onSelectTemplate: (QuickTemplateItem) -> Unit,
    onOpenFullRecord: () -> Unit,
    onManageTemplates: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x58101A19))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 顶部说明提示胶囊
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(cs.surface.copy(alpha = 0.92f))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(
                    text = stringResource(R.string.quick_menu_hint_top),
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }

            // 3 个高频快捷模板胶囊
            templates.forEach { tpl ->
                val interaction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .width(268.dp)
                        .centlorePressScale(interaction)
                        .shadow(10.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.2f))
                        .clip(CircleShape)
                        .background(cs.surface)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = { onSelectTemplate(tpl) },
                        )
                        .padding(start = 12.dp, end = 18.dp, top = 11.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CategoryStickerBadge(
                            glyph = tpl.glyph,
                            tone = tpl.tone,
                            stickerKind = tpl.stickerKind,
                            stickerValue = tpl.stickerValue,
                            size = 42.dp,
                            iconSize = 18.dp,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tpl.title,
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = tpl.subtitle,
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    color = cs.onSurfaceVariant,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }

                    val amountStr = if (tpl.amountCents % 100L == 0L) {
                        "${tpl.amountCents / 100L}"
                    } else {
                        formatCentsGrouped(tpl.amountCents)
                    }
                    Text(
                        text = "- ¥ $amountStr",
                        style = TextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = cs.onSurface,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            // 管理预设 + 打开完整记一笔操作行
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onManageTemplates != null) {
                    val manageInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .centlorePressScale(manageInteraction)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(cs.surface)
                            .clickable(
                                interactionSource = manageInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = onManageTemplates,
                            )
                            .padding(horizontal = 15.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SettingsGearIcon(tint = cs.onSurface, size = 15.dp)
                        Text(
                            text = stringResource(R.string.quick_menu_manage_templates),
                            style = TextStyle(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }

                val fullInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .centlorePressScale(fullInteraction)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(cs.primaryContainer)
                        .clickable(
                            interactionSource = fullInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onOpenFullRecord,
                        )
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PencilEditIcon(tint = cs.onPrimaryContainer, size = 16.dp)
                    Text(
                        text = stringResource(R.string.quick_menu_open_full),
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimaryContainer,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            // 底部提示 + Cookie8Sided 形变关闭钮 ×
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = stringResource(R.string.quick_menu_hint_bottom),
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.92f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }

                val closeInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .centlorePressScale(closeInteraction)
                        .shadow(12.dp, centloreCookie8Shape(), ambientColor = cs.primary)
                        .clip(centloreCookie8Shape())
                        .background(cs.primary)
                        .clickable(
                            interactionSource = closeInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onDismiss,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    CloseCrossIcon(tint = cs.onPrimary, size = 20.dp, strokeWidthDp = 2.6.dp)
                }
            }
        }
    }
}
