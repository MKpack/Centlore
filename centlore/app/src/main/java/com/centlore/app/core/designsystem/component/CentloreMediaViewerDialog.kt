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
import androidx.compose.material3.Text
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
    val sampleArtKey: String? = null,
)

// 重新设计的相册级高清全屏查看器：
// - 高清无损感原图解码（2400px ARGB_8888 + Exif 自动纠偏 + FilterQuality.High），彻底告别模糊
// - 高对比深色磨砂顶/底操作层，在纯白小票与夜景照片上图标与文字均清晰可辨
// - 支持「清屏模式」：轻点图片或点右上「清屏」一键隐藏全部 UI 浮层，再次轻点平滑恢复
// - 支持左右滑看整组相册、双击 2.5x 缩放、双指自由捏合缩放与平移
@Composable
fun CentloreMediaViewerDialog(
    items: List<MediaViewerItem>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit,
    sampleArtContent: (@Composable (artKey: String, caption: String, modifier: Modifier) -> Unit)? = null,
) {
    if (items.isEmpty()) return
    val safeInitial = initialIndex.coerceIn(0, items.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { items.size })
    var isCurrentZoomed by remember { mutableStateOf(false) }
    var isCleanScreen by remember { mutableStateOf(false) }

    val chromePillBg = Color(0xC20E1216)
    val chromePillBorder = Color.White.copy(alpha = 0.24f)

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
                .background(Color(0xFF050709)),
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

            // 顶部高对比操作栏（清屏时平滑淡出）
            AnimatedVisibility(
                visible = !isCleanScreen,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0xCC000000),
                                0.65f to Color(0x66000000),
                                1.0f to Color.Transparent,
                            ),
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(chromePillBg)
                            .border(1.dp, chromePillBorder, CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onDismiss,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        CloseCrossIcon(tint = Color.White, size = 15.dp, strokeWidthDp = 2.6.dp)
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(chromePillBg)
                            .border(1.dp, chromePillBorder, CircleShape)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${items.size}",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontFeatureSettings = TABULAR_NUMS,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(chromePillBg)
                            .border(1.dp, chromePillBorder, CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { isCleanScreen = true },
                            )
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.media_viewer_clean_screen),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
            }

            // 底部高对比信息栏（清屏时平滑淡出）
            val currentItem = items.getOrNull(pagerState.currentPage)
            AnimatedVisibility(
                visible = !isCleanScreen && currentItem != null,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                if (currentItem != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.35f to Color(0x88000000),
                                    1.0f to Color(0xE0000000),
                                ),
                            )
                            .navigationBarsPadding()
                            .padding(horizontal = 22.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (currentItem.title.isNotBlank()) {
                            Text(
                                text = currentItem.title,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                        if (currentItem.subtitle.isNotBlank()) {
                            Text(
                                text = currentItem.subtitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.86f),
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                        Text(
                            text = stringResource(R.string.media_viewer_gesture_hint),
                            style = TextStyle(
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.62f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
            }
        }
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

    val bitmap by produceState<Bitmap?>(initialValue = null, item.file?.absolutePath, item.uri) {
        value = withContext(Dispatchers.IO) {
            decodeHighResBitmap(context, item.file, item.uri, maxLongSidePx = 2400)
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
            bitmap != null -> {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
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
