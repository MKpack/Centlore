package com.centlore.app.feature.event.detail

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.model.StandaloneEventPhoto
import com.centlore.app.core.model.formatPhotoCompactTimestamp
import com.centlore.app.core.model.formatPhotoDateTimeLabel
import com.centlore.domain.model.MediaPersistInput
import com.centlore.app.core.designsystem.component.CentlorePhotoEditorDialog
import com.centlore.app.core.designsystem.component.CloseCrossIcon
import kotlinx.coroutines.launch
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreMediaViewerDialog
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ConnectedExpressiveFilterGroup
import com.centlore.app.core.designsystem.component.ExpressiveActionChip
import com.centlore.app.core.designsystem.component.ExpressiveActionChipStyle
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.LocalMediaThumbnail
import com.centlore.app.core.designsystem.component.MediaViewerItem
import com.centlore.app.core.designsystem.component.PencilEditIcon
import com.centlore.app.core.designsystem.component.PlusGlyphIcon
import com.centlore.app.core.designsystem.component.SplitAmountText
import com.centlore.app.core.designsystem.component.TicketNotchCard
import com.centlore.app.core.designsystem.component.TransactionRowItem
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.component.isVideoFilePath
import com.centlore.app.core.designsystem.theme.LocalCentloreSemanticPalettes
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.feature.memories.components.EventEditorDialog
import com.centlore.app.feature.statistics.components.resolveStatsSlotColor
import com.centlore.domain.model.TransactionAttachmentRecord
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import java.io.File

// 08_事件详情：
// - 日期波浪进度条票根总览（持续时长 + 真实相册张数）
// - 「相册 | 账目 | 统计」三视图挤压切换
// - 真实关联影像相册网格 + 事件账目时间线 + 底部固定「+ 记一笔到此事件」主按钮
@Composable
fun EventDetailRoute(
    eventId: String,
    initialSubTab: Int = 1,
    onBack: () -> Unit,
    onRecordIntoEvent: (String) -> Unit,
    onTransactionClick: (String) -> Unit = {},
    viewModel: EventDetailViewModel = hiltViewModel(),
) {
    androidx.compose.runtime.LaunchedEffect(eventId) {
        viewModel.bindEvent(eventId)
    }
    val uiState by viewModel.uiState.collectAsState()
    val standalonePhotosByEvent by viewModel.standaloneEventPhotos.collectAsState()
    val allBillAttachments by viewModel.allTransactionAttachments.collectAsState()
    val customEventIcons by viewModel.customEventIcons.collectAsState()
    var showEditEventDialog by remember { mutableStateOf(false) }

    EventDetailScreen(
        uiState = uiState,
        standalonePhotosByEvent = standalonePhotosByEvent,
        allBillAttachments = allBillAttachments,
        initialSubTab = initialSubTab,
        onBack = onBack,
        onEditEventClick = { showEditEventDialog = true },
        onRecordIntoEvent = { onRecordIntoEvent(uiState.eventId) },
        onTransactionClick = onTransactionClick,
        onCreateCameraOutputUri = viewModel::createPrivateCameraOutputUri,
        onExtractCaptureEpochMs = viewModel::extractCaptureEpochMs,
        onAddStandaloneMediaInputs = { reqs -> viewModel.addStandaloneMediaInputs(reqs) },
        onDeleteStandalonePhoto = viewModel::deleteStandalonePhoto,
    )

    if (showEditEventDialog) {
        EventEditorDialog(
            editingEvent = uiState.event,
            customIcons = customEventIcons,
            onDismiss = { showEditEventDialog = false },
            onConfirm = { draft ->
                viewModel.updateEvent(
                    name = draft.name,
                    glyph = draft.glyph,
                    tone = draft.tone,
                    iconKind = draft.iconKind,
                    iconValue = draft.iconValue,
                    startDateIso = draft.startDateIso,
                    endDateIso = draft.endDateIso,
                )
                showEditEventDialog = false
            },
        )
    }
}

@Composable
fun EventDetailScreen(
    uiState: EventDetailUiState,
    standalonePhotosByEvent: Map<String, List<StandaloneEventPhoto>> = emptyMap(),
    allBillAttachments: List<TransactionAttachmentRecord> = emptyList(),
    initialSubTab: Int = 1,
    onBack: () -> Unit,
    onEditEventClick: () -> Unit = {},
    onRecordIntoEvent: () -> Unit,
    onTransactionClick: (String) -> Unit = {},
    onCreateCameraOutputUri: () -> Uri? = { null },
    onExtractCaptureEpochMs: suspend (Uri, Boolean) -> Long = { _, _ -> System.currentTimeMillis() },
    onAddStandaloneMediaInputs: (List<MediaPersistInput>) -> Unit = {},
    onDeleteStandalonePhoto: (String, String) -> Unit = { _, _ -> },
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalCentloreSemanticPalettes.current.isDark
    val stubBg = if (isDark) cs.surface.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.62f)
    var selectedSubTab by rememberSaveable(initialSubTab) { mutableIntStateOf(initialSubTab.coerceIn(0, 2)) }

    val standalonePhotos = remember(standalonePhotosByEvent, uiState.eventId) {
        standalonePhotosByEvent[uiState.eventId].orEmpty().sortedByDescending { it.createdAtEpochMs }
    }

    // 待确认添加的相册照片队列（支持选图/拍照后先预览拍摄日期时间与裁剪编辑，再确认写入事件相册）
    var pendingUploads by remember { mutableStateOf<List<MediaPersistInput>>(emptyList()) }
    var editingPendingUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(12),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val resolver = context.applicationContext.contentResolver
                val staged = uris.map { uri ->
                    val mime = resolver.getType(uri).orEmpty()
                    val isVideo = mime.startsWith("video/")
                    val ts = onExtractCaptureEpochMs(uri, isVideo)
                    MediaPersistInput(sourceUriString = uri.toString(), isVideo = isVideo, capturedAtEpochMs = ts)
                }
                pendingUploads = pendingUploads + staged
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success: Boolean ->
        val captured = pendingCameraUri
        pendingCameraUri = null
        if (success && captured != null) {
            pendingUploads = pendingUploads + MediaPersistInput(
                sourceUriString = captured.toString(),
                isVideo = false,
                capturedAtEpochMs = System.currentTimeMillis(),
            )
        }
    }

    fun launchPrivateCamera() {
        val uri = onCreateCameraOutputUri()
        if (uri != null) {
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }
    }

    val txById = remember(uiState.transactions) { uiState.transactions.associateBy { it.id } }
    val existingBillMedia = remember(allBillAttachments, txById) {
        allBillAttachments
            .asSequence()
            .filter { it.transactionId in txById }
            .sortedByDescending { it.createdAtEpochMs }
            .mapNotNull { att ->
                val file = File(context.filesDir, att.relativePath)
                if (file.exists()) att to file else null
            }
            .toList()
    }

    // 合并预览序列：独立生活照严格置于账单备注照片之前，每张均携带精确拍摄日期时间
    val viewerItemsWithCompactTs = remember(standalonePhotos, existingBillMedia, txById, uiState.title, uiState.glyph, uiState.eventId) {
        val standaloneItems = standalonePhotos.map { sp ->
            MediaViewerItem(
                id = sp.id,
                file = sp.file,
                isVideo = sp.isVideo,
                title = uiState.title,
                dateLabel = formatPhotoDateTimeLabel(sp.createdAtEpochMs),
                amountLabel = "",
                glyph = uiState.glyph,
                tone = FlowerSemanticTone.PRIMARY_CONTAINER,
                standaloneEventId = uiState.eventId,
            ) to formatPhotoCompactTimestamp(sp.createdAtEpochMs)
        }
        val billItems = existingBillMedia.map { (att, file) ->
            val tx = txById[att.transactionId]
            val amtText = tx?.let {
                val sign = when (it.kind) {
                    TransactionKind.INCOME -> "+"
                    TransactionKind.EXPENSE -> "-"
                    TransactionKind.TRANSFER -> ""
                }
                "${sign}¥${formatCentsGrouped(it.amountCents)}"
            }.orEmpty()
            MediaViewerItem(
                id = att.id,
                file = file,
                isVideo = att.caption == "VIDEO" || isVideoFilePath(file.name),
                title = tx?.note?.trim().orEmpty(),
                dateLabel = formatPhotoDateTimeLabel(att.createdAtEpochMs),
                amountLabel = amtText,
                glyph = tx?.glyph,
                tone = tx?.tone ?: FlowerSemanticTone.PRIMARY_CONTAINER,
                stickerKind = tx?.stickerKind ?: "GLYPH",
                stickerValue = tx?.stickerValue.orEmpty(),
                transactionId = tx?.id,
                relativePath = att.relativePath,
            ) to formatPhotoCompactTimestamp(att.createdAtEpochMs)
        }
        standaloneItems + billItems
    }
    val viewerItems = remember(viewerItemsWithCompactTs) { viewerItemsWithCompactTs.map { it.first } }
    var viewerStartIndex by remember { mutableStateOf<Int?>(null) }

    CentloreCanvas {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp),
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
                        text = stringResource(R.string.event_detail_title),
                        style = TextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    ExpressiveActionChip(
                        label = stringResource(R.string.common_edit_short),
                        style = ExpressiveActionChipStyle.TOP_BAR_TONAL,
                        leadingIcon = { tint -> PencilEditIcon(tint = tint, size = 14.dp) },
                        onClick = onEditEventClick,
                    )
                }

                // 精简物理票根卡（支持内置矢量与自定义 Emoji/图片图标，支持编辑改名与调整日期区间）
                TicketNotchCard(
                    cornerRadius = 30.dp,
                    notchRadius = 11.dp,
                    upperContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CategoryStickerBadge(
                                glyph = uiState.glyph,
                                tone = if (uiState.iconKind == "GLYPH") {
                                    FlowerSemanticTone.WHITE_TRANSLUCENT
                                } else {
                                    uiState.tone
                                },
                                stickerKind = uiState.iconKind,
                                stickerValue = uiState.iconValue,
                                size = 48.dp,
                                iconSize = 22.dp,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = uiState.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-0.5).sp,
                                        color = cs.onPrimaryContainer,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                                if (uiState.hasDateRange && uiState.dateLocationSubtitle.isNotBlank()) {
                                    Text(
                                        text = uiState.dateLocationSubtitle,
                                        style = TextStyle(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onPrimaryContainer.copy(alpha = 0.72f),
                                            fontFeatureSettings = TABULAR_NUMS,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        SplitAmountText(
                            cents = uiState.spendCents,
                            currencySize = 18.sp,
                            wholeSize = 40.sp,
                            decimalSize = 20.sp,
                        )
                    },
                    lowerContent = {
                        if (uiState.spectrumSegments.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(stubBg)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.event_detail_spectrum_empty_hint),
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = cs.onPrimaryContainer.copy(alpha = 0.68f),
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                // 1) 消费色带光谱：多色按占比拼成一条生活色带，点击切至统计分栏
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(stubBg)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { selectedSubTab = 2 },
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        uiState.spectrumSegments.forEach { seg ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(seg.fraction.coerceAtLeast(0.06f))
                                                    .height(8.dp)
                                                    .clip(CircleShape)
                                                    .background(resolveStatsSlotColor(seg.colorSlot)),
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        uiState.spectrumSegments.take(3).forEach { seg ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(resolveStatsSlotColor(seg.colorSlot)),
                                                )
                                                Text(
                                                    text = "${seg.name} ${seg.percent}%",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = TextStyle(
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = cs.onPrimaryContainer.copy(alpha = 0.82f),
                                                        fontFeatureSettings = TABULAR_NUMS,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                }

                                // 2) 本篇高光印章：展示单笔最大支出及其彩色品牌/分类贴纸，轻点直达该笔账单
                                uiState.highlightStamp?.let { stamp ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(stubBg)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = { onTransactionClick(stamp.txId) },
                                            )
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    ) {
                                        CategoryStickerBadge(
                                            glyph = stamp.glyph,
                                            tone = stamp.tone,
                                            stickerKind = stamp.stickerKind,
                                            stickerValue = stamp.stickerValue,
                                            size = 30.dp,
                                            iconSize = 14.dp,
                                        )
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(cs.primary.copy(alpha = 0.16f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.event_detail_highlight_badge),
                                                    style = TextStyle(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = cs.primary,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                    ),
                                                )
                                            }
                                            Text(
                                                text = stamp.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = TextStyle(
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cs.onPrimaryContainer,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                ),
                                            )
                                        }
                                        Text(
                                            text = "¥ ${formatCentsGrouped(stamp.amountCents)} ›",
                                            style = TextStyle(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = cs.primary,
                                                fontFeatureSettings = TABULAR_NUMS,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    },
                )

                Spacer(Modifier.height(16.dp))

                // 相册 | 账目 | 统计 三视图切换
                ConnectedExpressiveFilterGroup(
                    options = listOf(
                        stringResource(R.string.event_detail_tab_memories),
                        stringResource(R.string.event_detail_tab_ledger),
                        stringResource(R.string.event_detail_tab_stats),
                    ),
                    selectedIndex = selectedSubTab,
                    onSelect = { selectedSubTab = it },
                )

                Spacer(Modifier.height(14.dp))

                if (selectedSubTab == 0) {
                    // 相册视图：支持「+」随时添加无消费风景/生活照，且无消费照片排在账单备注照片之前
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.event_album_header_count_format, viewerItems.size),
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurfaceVariant,
                                fontFeatureSettings = TABULAR_NUMS,
                            ),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(cs.primaryContainer)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = ::launchPrivateCamera,
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.event_album_take_photo_btn),
                                    style = TextStyle(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(cs.primaryContainer)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                            )
                                        },
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                PlusGlyphIcon(tint = cs.primary, size = 13.dp, strokeWidthDp = 2.4.dp)
                                Text(
                                    text = stringResource(R.string.event_album_add_photo_btn),
                                    style = TextStyle(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (viewerItems.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(cs.surfaceContainerLow)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                        )
                                    },
                                )
                                .padding(horizontal = 20.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.event_album_empty_title),
                                style = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                            )
                            Text(
                                text = stringResource(R.string.event_album_empty_hint),
                                style = TextStyle(fontSize = 12.sp, color = cs.onSurfaceVariant),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            viewerItemsWithCompactTs.chunked(3).forEachIndexed { rowIdx, rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    rowItems.forEachIndexed { colIdx, (item, compactTs) ->
                                        val flatIdx = rowIdx * 3 + colIdx
                                        val file = item.file
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(104.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = { viewerStartIndex = flatIdx },
                                                ),
                                        ) {
                                            if (file != null) {
                                                LocalMediaThumbnail(
                                                    file = file,
                                                    isVideo = item.isVideo,
                                                    timestampLabel = compactTs,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                } else if (selectedSubTab == 2) {
                    // 统计视图：事件内分类构成
                    val grouped = uiState.transactions.groupBy { it.categoryName }
                    val total = uiState.spendCents.coerceAtLeast(1L)
                    if (grouped.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(cs.surfaceContainerLow)
                                .padding(horizontal = 20.dp, vertical = 32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.event_detail_records_empty),
                                style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            val entries = grouped.entries.sortedByDescending { e -> e.value.sumOf { it.amountCents } }
                            entries.forEachIndexed { idx, (catName, list) ->
                                val sum = list.sumOf { it.amountCents }
                                val frac = (sum.toFloat() / total.toFloat()).coerceIn(0.08f, 1f)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(contiguousGroupItemShape(idx, entries.size))
                                        .background(cs.surfaceContainerLow)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(catName, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.onSurface))
                                        Text(
                                            text = "¥ ${com.centlore.app.core.designsystem.util.formatCentsGrouped(sum)}",
                                            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.onSurface, fontFeatureSettings = TABULAR_NUMS),
                                        )
                                    }
                                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(cs.surfaceContainer)) {
                                        Box(Modifier.fillMaxWidth(frac).height(6.dp).clip(RoundedCornerShape(3.dp)).background(cs.primary))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // 账目视图：专注展示事件账目明细，不再重复展示照片（照片集中于「相册」栏）
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = stringResource(R.string.event_detail_records_title),
                            style = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Text(
                            text = stringResource(R.string.event_detail_sort_desc),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = cs.onSurfaceVariant,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    if (uiState.transactions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(cs.surfaceContainerLow)
                                .padding(horizontal = 20.dp, vertical = 30.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.event_detail_records_empty),
                                style = TextStyle(fontSize = 13.sp, color = cs.onSurfaceVariant),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            uiState.transactions.forEachIndexed { idx, tx ->
                                TransactionRowItem(
                                    transaction = tx,
                                    shape = contiguousGroupItemShape(idx, uiState.transactions.size),
                                    showEventBadge = false,
                                    showDateWithTime = true,
                                    onClick = { onTransactionClick(tx.id) },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(112.dp))
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0.0f to cs.surface.copy(alpha = 0f),
                            0.50f to cs.surface.copy(alpha = 0.94f),
                            1.0f to cs.surface,
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp),
            ) {
                ExpressivePrimaryPillButton(
                    text = stringResource(R.string.event_detail_record_cta),
                    onClick = onRecordIntoEvent,
                    heightDp = 56,
                    leadingPlus = true,
                )
            }

            viewerStartIndex?.let { startIdx ->
                CentloreMediaViewerDialog(
                    items = viewerItems,
                    initialIndex = startIdx,
                    onDismiss = { viewerStartIndex = null },
                    onDeleteStandalonePhoto = { evId, photoId ->
                        onDeleteStandalonePhoto(evId, photoId)
                    },
                    onNavigateToTransaction = onTransactionClick,
                )
            }

            if (pendingUploads.isNotEmpty()) {
                PendingEventPhotosSheet(
                    items = pendingUploads,
                    onTakeMore = ::launchPrivateCamera,
                    onPickMore = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                        )
                    },
                    onEditItem = { req -> editingPendingUri = Uri.parse(req.sourceUriString) },
                    onRemoveItem = { req ->
                        pendingUploads = pendingUploads.filterNot { it.sourceUriString == req.sourceUriString }
                    },
                    onConfirmSave = {
                        onAddStandaloneMediaInputs(pendingUploads)
                        pendingUploads = emptyList()
                    },
                    onDismiss = { pendingUploads = emptyList() },
                )
            }

            editingPendingUri?.let { targetUri ->
                val targetStr = targetUri.toString()
                CentlorePhotoEditorDialog(
                    sourceUri = targetUri,
                    onDismiss = { editingPendingUri = null },
                    onEdited = { editedUri ->
                        pendingUploads = pendingUploads.map { req ->
                            if (req.sourceUriString == targetStr) {
                                req.copy(sourceUriString = editedUri.toString())
                            } else {
                                req
                            }
                        }
                        editingPendingUri = null
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PendingEventPhotosSheet(
    items: List<MediaPersistInput>,
    onTakeMore: () -> Unit,
    onPickMore: () -> Unit,
    onEditItem: (MediaPersistInput) -> Unit,
    onRemoveItem: (MediaPersistInput) -> Unit,
    onConfirmSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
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
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.event_album_staging_title_format, items.size),
                    style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Black, color = cs.onSurface),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.primaryContainer)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onTakeMore,
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.event_album_take_photo_btn),
                            style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = cs.primary),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surfaceContainerLow)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onPickMore,
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.event_album_add_photo_btn),
                            style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.forEach { req ->
                    val ts = req.capturedAtEpochMs ?: System.currentTimeMillis()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(cs.surfaceContainerLow)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(14.dp)),
                        ) {
                            LocalMediaThumbnail(
                                uri = Uri.parse(req.sourceUriString),
                                isVideo = req.isVideo,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = formatPhotoDateTimeLabel(ts),
                                style = TextStyle(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    fontFeatureSettings = TABULAR_NUMS,
                                ),
                            )
                            if (!req.isVideo) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(cs.primaryContainer)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { onEditItem(req) },
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    PencilEditIcon(tint = cs.primary, size = 11.dp)
                                    Text(
                                        text = stringResource(R.string.photo_editor_btn_label),
                                        style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = cs.primary),
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(cs.surfaceContainer)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onRemoveItem(req) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            CloseCrossIcon(tint = cs.onSurfaceVariant, size = 11.dp, strokeWidthDp = 2.4.dp)
                        }
                    }
                }
            }

            ExpressivePrimaryPillButton(
                text = stringResource(R.string.event_album_staging_confirm_format, items.size),
                heightDp = 52,
                onClick = onConfirmSave,
            )
        }
    }
}

@Composable
private fun EventStatStubPill(
    label: String,
    value: String,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(fontSize = 10.5.sp, color = cs.onPrimaryContainer.copy(alpha = 0.65f)),
        )
        Text(
            text = value,
            style = TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onPrimaryContainer,
                fontFeatureSettings = TABULAR_NUMS,
            ),
        )
    }
}

@Composable
private fun VerticalMoreDotsIcon(tint: Color) {
    Canvas(Modifier.size(18.dp)) {
        val u = size.width / 24f
        val r = 1.8f * u
        drawCircle(tint, r, Offset(12f * u, 5f * u))
        drawCircle(tint, r, Offset(12f * u, 12f * u))
        drawCircle(tint, r, Offset(12f * u, 19f * u))
    }
}
