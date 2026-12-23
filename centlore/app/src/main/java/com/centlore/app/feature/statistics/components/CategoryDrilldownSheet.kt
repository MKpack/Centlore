package com.centlore.app.feature.statistics.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.model.formatPhotoCompactTimestamp
import com.centlore.app.core.model.formatPhotoDateTimeLabel
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CentloreMediaViewerDialog
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.LocalMediaThumbnail
import com.centlore.app.core.designsystem.component.MediaViewerItem
import com.centlore.app.core.designsystem.component.TransactionRowItem
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.component.isVideoFilePath
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.feature.statistics.CategoryRankSliceUi
import com.centlore.domain.model.TransactionAttachmentRecord
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import java.io.File

// 统计下钻「单品 / 品牌消费图鉴」面板：
// 展示该一级大类下的细分品牌/单品排行榜（次数 + 累计金额 + 彩色贴纸）、关联生活照片与相关账单明细
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDrilldownSheet(
    slice: CategoryRankSliceUi,
    periodCaption: String,
    allTransactionAttachments: List<TransactionAttachmentRecord> = emptyList(),
    onTransactionClick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val accentColor = resolveStatsSlotColor(slice.colorSlot)

    // 聚合该大类下所有账单的关联影像（直接命中 ViewModel 热流，首帧零闪烁）
    val sliceTxIds = remember(slice.transactions) { slice.transactions.map { it.id }.toSet() }
    val allAttachments = remember(allTransactionAttachments, sliceTxIds) {
        allTransactionAttachments.filter { it.transactionId in sliceTxIds }
    }
    // 聚合门店单品消费排行（如在 KFC 点了多少次香辣鸡腿堡、在瑞幸喝了多少杯生椰拿铁）
    val orderedProductSummary = remember(slice.transactions) {
        data class ProdAgg(val name: String, val merchantName: String, val qty: Int, val cents: Long)
        val map = LinkedHashMap<String, ProdAgg>()
        slice.transactions.forEach { tx ->
            tx.items.filter { !it.productId.isNullOrBlank() }.forEach { item ->
                val key = "${tx.categoryName}::${item.name}"
                val prev = map[key]
                map[key] = if (prev == null) {
                    ProdAgg(item.name, tx.categoryName, item.quantity, item.subtotalCents)
                } else {
                    prev.copy(qty = prev.qty + item.quantity, cents = prev.cents + item.subtotalCents)
                }
            }
        }
        map.values.sortedWith(compareByDescending<ProdAgg> { it.qty }.thenByDescending { it.cents })
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 顶部大类总览头卡
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.primaryContainer)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlowerDiscIcon(
                    glyph = slice.glyph,
                    tone = slice.tone,
                    size = 48.dp,
                    iconSize = 21.dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.stats_drilldown_title_format, slice.name),
                        style = TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = cs.onPrimaryContainer,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = "$periodCaption · ${stringResource(R.string.stats_drilldown_summary_format, slice.transactions.size, formatCentsGrouped(slice.amountCents))}",
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onPrimaryContainer.copy(alpha = 0.78f),
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            if (slice.subItemRanking.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(cs.surfaceContainerLow)
                        .padding(vertical = 26.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.stats_drilldown_empty),
                        style = TextStyle(fontSize = 13.5.sp, color = cs.onSurfaceVariant),
                    )
                }
            } else {
                // 单品 / 品牌排行榜
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.stats_drilldown_ranking_title),
                        modifier = Modifier.padding(start = 2.dp),
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                        ),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        slice.subItemRanking.forEachIndexed { idx, entry ->
                            val rowShape = contiguousGroupItemShape(idx, slice.subItemRanking.size)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .background(cs.surfaceContainerLow)
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // 排名序号
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (idx == 0) cs.primary else cs.surfaceContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = TextStyle(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (idx == 0) cs.onPrimary else cs.onSurfaceVariant,
                                            fontFeatureSettings = TABULAR_NUMS,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }

                                CategoryStickerBadge(
                                    glyph = entry.glyph,
                                    tone = entry.tone,
                                    stickerKind = entry.stickerKind,
                                    stickerValue = entry.stickerValue,
                                    size = 42.dp,
                                    iconSize = 19.dp,
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = entry.name,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = TextStyle(
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cs.onSurface,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                ),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(cs.primaryContainer)
                                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.stats_drilldown_count_format, entry.count),
                                                    style = TextStyle(
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = cs.primary,
                                                        fontFeatureSettings = TABULAR_NUMS,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                    ),
                                                )
                                            }
                                        }
                                        Text(
                                            text = "¥ ${formatCentsGrouped(entry.amountCents)}",
                                            style = TextStyle(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = cs.onSurface,
                                                fontFeatureSettings = TABULAR_NUMS,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(CircleShape)
                                            .background(cs.surfaceContainer),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(entry.barFraction)
                                                .height(5.dp)
                                                .clip(CircleShape)
                                                .background(accentColor),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 门店热门单品统计（按实际点单记录聚合）
                if (orderedProductSummary.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.stats_drilldown_merchant_products_title),
                            modifier = Modifier.padding(start = 2.dp),
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                            ),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            orderedProductSummary.forEachIndexed { idx, prod ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(contiguousGroupItemShape(idx, orderedProductSummary.size))
                                        .background(cs.surfaceContainerLow)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = prod.name,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onSurface,
                                            ),
                                        )
                                        Text(
                                            text = prod.merchantName,
                                            style = TextStyle(
                                                fontSize = 11.5.sp,
                                                color = cs.onSurfaceVariant,
                                            ),
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(cs.secondaryContainer)
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                        ) {
                                            Text(
                                                text = "×${prod.qty}",
                                                style = TextStyle(
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cs.onSecondaryContainer,
                                                    fontFeatureSettings = TABULAR_NUMS,
                                                ),
                                            )
                                        }
                                        if (prod.cents > 0L) {
                                            Text(
                                                text = "¥ ${formatCentsGrouped(prod.cents)}",
                                                style = TextStyle(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = cs.onSurface,
                                                    fontFeatureSettings = TABULAR_NUMS,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 关联生活影像（若有真实拍照/视频记录）
                val existingPhotos = allAttachments.mapNotNull { att ->
                    val f = File(context.filesDir, att.relativePath)
                    if (f.exists()) att to f else null
                }
                if (existingPhotos.isNotEmpty()) {
                    var viewerStartIndex by remember { mutableStateOf<Int?>(null) }
                    val txById = remember(slice.transactions) { slice.transactions.associateBy { it.id } }
                    val viewerItems = remember(existingPhotos, txById, periodCaption) {
                        existingPhotos.map { (att, file) ->
                            val tx = txById[att.transactionId]
                            MediaViewerItem(
                                id = att.id,
                                file = file,
                                isVideo = att.caption.equals("VIDEO", ignoreCase = true) ||
                                    isVideoFilePath(att.relativePath),
                                title = tx?.note?.trim().orEmpty(),
                                dateLabel = formatPhotoDateTimeLabel(att.createdAtEpochMs),
                                amountLabel = tx?.let { "-¥${formatCentsGrouped(it.amountCents)}" }.orEmpty(),
                                glyph = tx?.glyph,
                                tone = tx?.tone ?: FlowerSemanticTone.PRIMARY_CONTAINER,
                                stickerKind = tx?.stickerKind ?: "GLYPH",
                                stickerValue = tx?.stickerValue.orEmpty(),
                                transactionId = tx?.id,
                                relativePath = att.relativePath,
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.stats_drilldown_photos_title),
                            modifier = Modifier.padding(start = 2.dp),
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                            ),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            existingPhotos.forEachIndexed { idx, (att, file) ->
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Image,
                                            onClick = { viewerStartIndex = idx },
                                        ),
                                ) {
                                    LocalMediaThumbnail(
                                        file = file,
                                        isVideo = att.caption.equals("VIDEO", ignoreCase = true) ||
                                            isVideoFilePath(att.relativePath),
                                        timestampLabel = formatPhotoCompactTimestamp(att.createdAtEpochMs),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                    viewerStartIndex?.let { startIdx ->
                        CentloreMediaViewerDialog(
                            items = viewerItems,
                            initialIndex = startIdx,
                            onDismiss = { viewerStartIndex = null },
                            onNavigateToTransaction = { id ->
                                viewerStartIndex = null
                                onDismiss()
                                onTransactionClick(id)
                            },
                        )
                    }
                }

                // 相关账单明细
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.stats_drilldown_recent_title),
                        modifier = Modifier.padding(start = 2.dp),
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                        ),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        slice.transactions.forEachIndexed { idx, tx ->
                            TransactionRowItem(
                                transaction = tx,
                                shape = contiguousGroupItemShape(idx, slice.transactions.size),
                                showEventBadge = true,
                                showDateWithTime = true,
                                onClick = { onTransactionClick(tx.id) },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}
