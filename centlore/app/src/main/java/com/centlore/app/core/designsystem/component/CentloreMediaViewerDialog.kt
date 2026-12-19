package com.centlore.app.core.designsystem.component

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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

// 系统相册级全屏照片 / 视频查看器：
// - 支持左右滑动切换整组照片（HorizontalPager）
// - 支持双指捏合缩放、双击放大/还原、放大后自由拖拽平移
// - 支持本地视频内置 VideoView 播放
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
                .background(Color(0xFF07090B)),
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
                            }
                        },
                        onSingleTap = onDismiss,
                        sampleArtContent = sampleArtContent,
                    )
                }
            }

            // 顶部渐隐遮罩：关闭按钮 + 照片序号
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent),
                        ),
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onDismiss,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    CloseCrossIcon(tint = Color.White, size = 15.dp, strokeWidthDp = 2.4.dp)
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${items.size}",
                        style = TextStyle(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            // 底部照片标题与时间/事件信息
            val currentItem = items.getOrNull(pagerState.currentPage)
            if (currentItem != null && (currentItem.title.isNotBlank() || currentItem.subtitle.isNotBlank())) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                            ),
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (currentItem.title.isNotBlank()) {
                        Text(
                            text = currentItem.title,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            ),
                        )
                    }
                    if (currentItem.subtitle.isNotBlank()) {
                        Text(
                            text = currentItem.subtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.75f),
                                fontFeatureSettings = TABULAR_NUMS,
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
            decodeHighResBitmap(context, item.file, item.uri)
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
                    onTap = {
                        if (scale <= 1.05f) {
                            onSingleTap()
                        }
                    },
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
                            val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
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
                        .padding(horizontal = 16.dp)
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
                GalleryPhotoIcon(tint = Color.White.copy(alpha = 0.45f), size = 48.dp)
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
    maxSidePx: Int = 1600,
): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    if (file != null && file.exists()) {
        BitmapFactory.decodeFile(file.absolutePath, bounds)
    } else if (uri != null) {
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    } else {
        return null
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while ((bounds.outWidth / sample) > maxSidePx || (bounds.outHeight / sample) > maxSidePx) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = if (file != null && file.exists()) {
        BitmapFactory.decodeFile(file.absolutePath, opts)
    } else {
        context.contentResolver.openInputStream(uri!!)?.use { BitmapFactory.decodeStream(it, null, opts) }
    } ?: return null

    // 自动按 Exif 角度纠正竖拍照片方向
    val orientation = runCatching {
        if (file != null && file.exists()) {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } else {
            ExifInterface.ORIENTATION_NORMAL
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
