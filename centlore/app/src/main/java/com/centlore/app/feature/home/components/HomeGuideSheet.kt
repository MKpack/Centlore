package com.centlore.app.feature.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CloseCrossIcon
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.centloreCookie8Shape
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind

private data class GuideFeatureItem(
    val titleRes: Int,
    val descRes: Int,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
)

// 主页「Centlore 使用指南与设计理念」抽屉页：
// 展示品牌命名与大小写规范（Centlore = Cent + lore）以及 6 大核心/隐藏特色用法
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeGuideSheet(
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val guideItems = remember {
        listOf(
            GuideFeatureItem(
                titleRes = R.string.guide_item_quick_title,
                descRes = R.string.guide_item_quick_desc,
                glyph = GlyphKind.SPARKLE_STAR,
                tone = FlowerSemanticTone.PRIMARY_CONTAINER,
            ),
            GuideFeatureItem(
                titleRes = R.string.guide_item_stickers_title,
                descRes = R.string.guide_item_stickers_desc,
                glyph = GlyphKind.DINING_BOWL,
                tone = FlowerSemanticTone.DINING,
            ),
            GuideFeatureItem(
                titleRes = R.string.guide_item_shopping_title,
                descRes = R.string.guide_item_shopping_desc,
                glyph = GlyphKind.SHOPPING_BAG,
                tone = FlowerSemanticTone.SHOPPING_AMBER,
            ),
            GuideFeatureItem(
                titleRes = R.string.guide_item_events_title,
                descRes = R.string.guide_item_events_desc,
                glyph = GlyphKind.DAILY_JOURNAL,
                tone = FlowerSemanticTone.SALAD_WECHAT,
            ),
            GuideFeatureItem(
                titleRes = R.string.guide_item_calendar_title,
                descRes = R.string.guide_item_calendar_desc,
                glyph = GlyphKind.TREND_INVEST,
                tone = FlowerSemanticTone.TRANSIT,
            ),
            GuideFeatureItem(
                titleRes = R.string.guide_item_privacy_title,
                descRes = R.string.guide_item_privacy_desc,
                glyph = GlyphKind.BANK_HALL,
                tone = FlowerSemanticTone.FITNESS_BANK,
            ),
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(max = 700.dp)
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 18.dp),
        ) {
            // 顶部标题与关闭按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.guide_sheet_title),
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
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
                    CloseCrossIcon(tint = cs.onSurfaceVariant, size = 14.dp, strokeWidthDp = 2.4.dp)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 品牌命名与核心理念卡片（Centlore = Cent + lore）
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(cs.primaryContainer)
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // 复刻正式 App 图标的 M3E 八瓣花 C 印章
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(centloreCookie8Shape())
                                .background(cs.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.size(30.dp)) {
                                val u = size.width / 32f
                                drawArc(
                                    color = Color(0xFFEFF8F5),
                                    startAngle = 45f,
                                    sweepAngle = 270f,
                                    useCenter = false,
                                    topLeft = Offset(6.5f * u, 6.5f * u),
                                    size = androidx.compose.ui.geometry.Size(19f * u, 19f * u),
                                    style = Stroke(width = 4.2f * u, cap = StrokeCap.Round),
                                )
                                drawCircle(
                                    color = Color(0xFFF0AE38),
                                    radius = 3.2f * u,
                                    center = Offset(21.4f * u, 16f * u),
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = TextStyle(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-0.6).sp,
                                    color = cs.onPrimaryContainer,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = stringResource(R.string.guide_brand_etymology),
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.primary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.guide_brand_philosophy),
                        style = TextStyle(
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = cs.onPrimaryContainer.copy(alpha = 0.85f),
                        ),
                    )
                }

                Text(
                    text = stringResource(R.string.guide_section_tips),
                    modifier = Modifier.padding(start = 4.dp),
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    guideItems.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(contiguousGroupItemShape(idx, guideItems.size))
                                .background(cs.surfaceContainerLow)
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FlowerDiscIcon(
                                glyph = item.glyph,
                                tone = item.tone,
                                size = 40.dp,
                                iconSize = 18.dp,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(item.titleRes),
                                    style = TextStyle(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                Text(
                                    text = stringResource(item.descRes),
                                    style = TextStyle(
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.5.sp,
                                        color = cs.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
            }
        }
    }
}
