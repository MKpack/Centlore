package com.centlore.app.core.designsystem.component

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.centlore.app.R
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class MediaViewerItem(
    val id: String,
    val file: File? = null,
    val uri: Uri? = null,
    val isVideo: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val dateLabel: String = "",
    val amountLabel: String = "",
    val glyph: GlyphKind? = null,
    val tone: FlowerSemanticTone = FlowerSemanticTone.PRIMARY_CONTAINER,
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
    val transactionId: String? = null,
    val standaloneEventId: String? = null,
    val relativePath: String? = null,
    val sampleArtKey: String? = null,
)

// M3 Expressive 高清全屏相册查看器：
// - 强绑定当前主题色（primaryContainer / primary）与对应分类/事件八瓣花盘图标
// - 支持直接删除事件无消费照片；账单备注照片仅允许在账单详情中删除，其他入口引导前往该账单
// - 轻点画面一键清屏，双指捏合 / 双击自由缩放
@Composable
fun CentloreMediaViewerDialog(
    items: List<MediaViewerItem>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit,
    onEditPhoto: ((MediaViewerItem) -> Unit)? = null,
    onDeleteStandalonePhoto: ((eventId: String, photoId: String) -> Unit)? = null,
    onDeleteBillAttachment: ((attachmentId: String, relativePath: String?) -> Unit)? = null,
    onNavigateToTransaction: ((txId: String) -> Unit)? = null,
    sampleArtContent: (@Composable (artKey: String, caption: String, modifier: Modifier) -> Unit)? = null,
) {
    if (items.isEmpty()) {
        onDismiss()
        return
    }
    val cs = MaterialTheme.colorScheme
    val safeInitial = initialIndex.coerceIn(0, items.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { items.size })
    var isCurrentZoomed by remember { mutableStateOf(false) }
    var isCleanScreen by remember { mutableStateOf(false) }
    var pendingDirectDeleteItem by remember { mutableStateOf<MediaViewerItem?>(null) }
    var pendingBillRedirectTxId by remember { mutableStateOf<String?>(null) }

    val currentItem = items.getOrNull(pagerState.currentPage.coerceIn(0, items.lastIndex))
    val canDirectDeleteStandalone = currentItem?.standaloneEventId != null && onDeleteStandalonePhoto != null
    val canDirectDeleteBill = currentItem?.transactionId != null && onDeleteBillAttachment != null
    val canRedirectToBill = currentItem?.transactionId != null && onDeleteBillAttachment == null && onNavigateToTransaction != null
    val showDeleteAction = canDirectDeleteStandalone || canDirectDeleteBill || canRedirectToBill

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0C0D)),
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isCurrentZoomed,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val item = items[page]
                if (item.isVideo && (item.file != null || item.uri != null)) {
                    FullscreenVideoPage(
                        file = item.file,
                        uri = item.uri,
                    )
                } else {
                    ZoomablePhotoPage(
                        item = item,
                        isActivePage = pagerState.currentPage == page,
                        onZoomStateChanged = { zoomed ->
                            if (pagerState.currentPage == page) {
                                isCurrentZoomed = zoomed
                                if (zoomed) isCleanScreen = true
                            }
                        },
                        onSingleTap = { isCleanScreen = !isCleanScreen },
                        sampleArtContent = sampleArtContent,
                    )
                }
            }

            // 顶部 M3 Expressive 主题色操作栏（返回 + 主题色页码 + 删除/账单管理）
            AnimatedVisibility(
                visible = !isCleanScreen,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalIconButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = cs.primaryContainer,
                            contentColor = cs.onPrimaryContainer,
                        ),
                        modifier = Modifier.size(44.dp),
                    ) {
                        ChevronLeftIcon(tint = cs.onPrimaryContainer, size = 20.dp)
                    }

                    if (items.size > 1) {
                        Surface(
                            shape = CircleShape,
                            color = cs.primary,
                            tonalElevation = 2.dp,
                        ) {
                            Text(
                                text = "${(pagerState.currentPage + 1).coerceAtMost(items.size)} / ${items.size}",
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cs.onPrimary,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    } else {
                        Spacer(Modifier.size(44.dp))
                    }

                    val canEditCurrent = onEditPhoto != null &&
                        currentItem != null &&
                        !currentItem.isVideo &&
                        (currentItem.uri != null || currentItem.file != null)

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (canEditCurrent && currentItem != null) {
                            FilledTonalIconButton(
                                onClick = { onEditPhoto(currentItem) },
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = cs.primaryContainer,
                                    contentColor = cs.onPrimaryContainer,
                                ),
                                modifier = Modifier.size(44.dp),
                            ) {
                                PencilEditIcon(
                                    tint = cs.onPrimaryContainer,
                                    size = 18.dp,
                                )
                            }
                        }

                        if (showDeleteAction && currentItem != null) {
                            val isDirect = canDirectDeleteStandalone || canDirectDeleteBill
                            FilledTonalIconButton(
                                onClick = {
                                    if (isDirect) {
                                        pendingDirectDeleteItem = currentItem
                                    } else {
                                        pendingBillRedirectTxId = currentItem.transactionId
                                    }
                                },
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (isDirect) cs.errorContainer else cs.primaryContainer,
                                    contentColor = if (isDirect) cs.error else cs.onPrimaryContainer,
                                ),
                                modifier = Modifier.size(44.dp),
                            ) {
                                TrashCanIcon(
                                    tint = if (isDirect) cs.error else cs.onPrimaryContainer,
                                    size = 18.dp,
                                )
                            }
                        } else if (!canEditCurrent) {
                            Spacer(Modifier.size(44.dp))
                        }
                    }
                }
            }

            // 底部高表现力 M3E 主题色信息卡（绑定当前主题主容器色 + 分类/事件八瓣花盘图标 + 备注/日期/金钱）
            val resolvedPrimary = currentItem?.title.orEmpty().trim()
            val resolvedDate = currentItem?.dateLabel?.ifBlank { currentItem.subtitle }.orEmpty().trim()
            val resolvedAmount = currentItem?.amountLabel.orEmpty().trim()
            val hasInfo = resolvedPrimary.isNotBlank() || resolvedDate.isNotBlank() || resolvedAmount.isNotBlank()
            AnimatedVisibility(
                visible = !isCleanScreen && hasInfo && currentItem != null,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                if (currentItem != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(28.dp),
                            color = cs.primaryContainer,
                            tonalElevation = 4.dp,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (currentItem.glyph != null) {
                                    CategoryStickerBadge(
                                        glyph = currentItem.glyph,
                                        tone = if (currentItem.stickerKind == "GLYPH") {
                                            FlowerSemanticTone.WHITE_TRANSLUCENT
                                        } else {
                                            currentItem.tone
                                        },
                                        stickerKind = currentItem.stickerKind,
                                        stickerValue = currentItem.stickerValue,
                                        size = 44.dp,
                                        iconSize = 20.dp,
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    if (resolvedPrimary.isNotBlank()) {
                                        Text(
                                            text = resolvedPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = cs.onPrimaryContainer,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                    if (resolvedDate.isNotBlank()) {
                                        Text(
                                            text = resolvedDate,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = cs.primary,
                                                fontFeatureSettings = TABULAR_NUMS,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                }
                                if (resolvedAmount.isNotBlank()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = cs.primary,
                                    ) {
                                        Text(
                                            text = resolvedAmount,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Black,
                                                color = cs.onPrimary,
                                                fontFeatureSettings = TABULAR_NUMS,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 直接删除确认框（事件直接添加的无消费照片，或当前已在账单详情页内的账单附图）
    pendingDirectDeleteItem?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDirectDeleteItem = null },
            containerColor = cs.surface,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = stringResource(R.string.media_delete_confirm_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.media_delete_confirm_desc),
                    style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDirectDeleteItem = null
                        val willBeEmpty = items.size <= 1
                        if (target.standaloneEventId != null && onDeleteStandalonePhoto != null) {
                            onDeleteStandalonePhoto(target.standaloneEventId, target.id)
                        } else if (onDeleteBillAttachment != null) {
                            onDeleteBillAttachment(target.id, target.relativePath)
                        }
                        if (willBeEmpty) onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.error,
                        contentColor = cs.onError,
                    ),
                    shape = CircleShape,
                ) {
                    Text(stringResource(R.string.common_delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDirectDeleteItem = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    // 账单备注照片在非账单页删除时：引导跳转至对应账单详情页删除
    pendingBillRedirectTxId?.let { txId ->
        AlertDialog(
            onDismissRequest = { pendingBillRedirectTxId = null },
            containerColor = cs.surface,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = stringResource(R.string.media_delete_bill_redirect_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.media_delete_bill_redirect_desc),
                    style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingBillRedirectTxId = null
                        onDismiss()
                        onNavigateToTransaction?.invoke(txId)
                    },
                    shape = CircleShape,
                ) {
                    Text(stringResource(R.string.media_delete_bill_redirect_cta), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBillRedirectTxId = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun ZoomablePhotoPage(
    item: MediaViewerItem,
    isActivePage: Boolean,
    onZoomStateChanged: (Boolean) -> Unit,
    onSingleTap: () -> Unit,
    sampleArtContent: (@Composable (artKey: String, caption: String, modifier: Modifier) -> Unit)?,
) {
    val context = LocalContext.current
    var scale by remember(item.id) { mutableFloatStateOf(1f) }
    var offset by remember(item.id) { mutableStateOf(Offset.Zero) }

    if (!isActivePage && scale != 1f) {
        scale = 1f
        offset = Offset.Zero
    }

    val fullCacheKey = remember(item.file?.absolutePath, item.uri) {
        when {
            item.file != null -> "full_file:${item.file.absolutePath}:${item.file.lastModified()}"
            item.uri != null -> "full_uri:${item.uri}"
            else -> null
        }
    }
    val thumbFallbackKey = remember(item.file?.absolutePath, item.uri) {
        when {
            item.file != null -> "thumb_file:${item.file.absolutePath}:${item.file.lastModified()}:false"
            item.uri != null -> "thumb_uri:${item.uri}:false"
            else -> null
        }
    }
    val initialImageBitmap = remember(fullCacheKey, thumbFallbackKey) {
        fullCacheKey?.let { CentloreBitmapCache.get(it) }
            ?: thumbFallbackKey?.let { CentloreBitmapCache.get(it) }
    }
    val imageBitmap by produceState<ImageBitmap?>(initialValue = initialImageBitmap, fullCacheKey) {
        if (fullCacheKey == null) return@produceState
        CentloreBitmapCache.get(fullCacheKey)?.let { hit ->
            value = hit
            return@produceState
        }
        val decoded = withContext(Dispatchers.IO) {
            decodeHighResBitmap(context, item.file, item.uri, maxLongSidePx = 2400)?.asImageBitmap()
        }
        if (decoded != null) {
            CentloreBitmapCache.put(fullCacheKey, decoded)
            value = decoded
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(item.id) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.1f) {
                            scale = 1f
                            offset = Offset.Zero
                            onZoomStateChanged(false)
                        } else {
                            scale = 2.5f
                            onZoomStateChanged(true)
                        }
                    },
                    onTap = { onSingleTap() },
                )
            }
            .pointerInput(item.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        val centroidSize = event.calculateCentroidSize(useCurrent = false)
                        val shouldHandleTransform = pointerCount >= 2 || scale > 1.02f || (zoomChange != 1f && centroidSize > 0f)
                        if (shouldHandleTransform) {
                            val nextScale = (scale * zoomChange).coerceIn(1f, 4.5f)
                            scale = nextScale
                            if (nextScale <= 1.02f) {
                                offset = Offset.Zero
                                onZoomStateChanged(false)
                            } else {
                                val maxX = (size.width * (nextScale - 1f)) / 2f
                                val maxY = (size.height * (nextScale - 1f)) / 2f
                                offset = Offset(
                                    x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (offset.y + panChange.y).coerceIn(-maxY, maxY),
                                )
                                onZoomStateChanged(true)
                            }
                            event.changes.forEach { change ->
                                if (change.positionChanged()) change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        when {
            imageBitmap != null -> {
                Image(
                    bitmap = imageBitmap!!,
                    contentDescription = item.title,
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.High,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        },
                )
            }
            !item.sampleArtKey.isNullOrBlank() && sampleArtContent != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        },
                ) {
                    sampleArtContent(item.sampleArtKey, item.title, Modifier.fillMaxSize())
                }
            }
            else -> {
                GalleryPhotoIcon(tint = Color.White.copy(alpha = 0.55f), size = 48.dp)
            }
        }
    }
}

@Composable
private fun FullscreenVideoPage(
    file: File?,
    uri: Uri?,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    val mediaController = MediaController(ctx)
                    mediaController.setAnchorView(this)
                    setMediaController(mediaController)
                    when {
                        file != null && file.exists() -> setVideoPath(file.absolutePath)
                        uri != null -> setVideoURI(uri)
                    }
                    setOnPreparedListener { mp ->
                        mp.isLooping = true
                        start()
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 16f),
        )
    }
}

private fun decodeHighResBitmap(
    context: Context,
    file: File?,
    uri: Uri?,
    maxLongSidePx: Int = 2400,
): Bitmap? = runCatching {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    if (file != null && file.exists()) {
        BitmapFactory.decodeFile(file.absolutePath, bounds)
    } else if (uri != null) {
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    } else {
        return null
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    // 精确按 2 的幂次降采样：确保解码后长边 >= maxLongSidePx（除非原图本身更小），彻底避免过度降采样变糊
    val longSide = maxOf(bounds.outWidth, bounds.outHeight)
    var sample = 1
    while ((longSide / (sample * 2)) >= maxLongSidePx) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply {
        inSampleSize = sample.coerceAtLeast(1)
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val raw = if (file != null && file.exists()) {
        BitmapFactory.decodeFile(file.absolutePath, opts)
    } else {
        resolver.openInputStream(uri!!)?.use { BitmapFactory.decodeStream(it, null, opts) }
    } ?: return null

    val orientation = runCatching {
        when {
            file != null && file.exists() -> ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
            uri != null -> resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
            else -> ExifInterface.ORIENTATION_NORMAL
        }
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (degrees == 0f) {
        raw
    } else {
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) raw.recycle()
        rotated
    }
}.getOrNull()
