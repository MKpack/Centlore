package com.centlore.app.core.designsystem.component

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private val VIDEO_EXTENSIONS = setOf("mp4", "mov", "mkv", "webm", "3gp", "avi", "m4v")

// 进程级缩略图 / 头像内存 LruCache：页面往返重建时首帧同步命中，彻底消除返回时的图片闪烁与重解码
internal object CentloreBitmapCache {
    private val maxKb: Int = run {
        val heapKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        (heapKb / 6).coerceIn(16 * 1024, 64 * 1024)
    }

    private val cache = object : LruCache<String, ImageBitmap>(maxKb) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            // ARGB_8888 每像素 4 字节，按 KB 计
            return ((value.width.toLong() * value.height.toLong() * 4L) / 1024L).toInt().coerceAtLeast(1)
        }
    }

    fun get(key: String): ImageBitmap? = synchronized(cache) { cache.get(key) }

    fun put(key: String, bitmap: ImageBitmap) {
        synchronized(cache) {
            cache.put(key, bitmap)
        }
    }
}

fun isVideoFilePath(path: String): Boolean {
    val ext = path.substringAfterLast('.', "").lowercase()
    return ext in VIDEO_EXTENSIONS
}

@Composable
fun LocalMediaThumbnail(
    uri: Uri? = null,
    file: File? = null,
    isVideo: Boolean = false,
    timestampLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val effectiveIsVideo = isVideo || (file != null && isVideoFilePath(file.name))

    val cacheKey = remember(uri, file?.absolutePath, effectiveIsVideo) {
        when {
            file != null -> "thumb_file:${file.absolutePath}:${file.lastModified()}:$effectiveIsVideo"
            uri != null -> "thumb_uri:$uri:$effectiveIsVideo"
            else -> null
        }
    }
    val cachedBitmap = remember(cacheKey) { cacheKey?.let { CentloreBitmapCache.get(it) } }

    val bitmap by produceState<ImageBitmap?>(initialValue = cachedBitmap, cacheKey) {
        if (cacheKey == null) {
            value = null
            return@produceState
        }
        CentloreBitmapCache.get(cacheKey)?.let { hit ->
            value = hit
            return@produceState
        }
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                val bmp = when {
                    uri != null && effectiveIsVideo -> decodeVideoFrameFromUri(context, uri)
                    uri != null -> decodeThumbnailFromUri(context, uri, targetShortSidePx = 640)
                    file != null && file.exists() && effectiveIsVideo -> decodeVideoFrameFromFile(file)
                    file != null && file.exists() -> decodeThumbnailFromFile(file, targetShortSidePx = 640)
                    else -> null
                }
                bmp?.asImageBitmap()
            }.getOrNull()
        }
        if (decoded != null) {
            CentloreBitmapCache.put(cacheKey, decoded)
            value = decoded
        }
    }

    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    listOf(
                        cs.primaryContainer.copy(alpha = 0.85f),
                        cs.surfaceContainerHigh,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            GalleryPhotoIcon(
                tint = cs.onSurfaceVariant.copy(alpha = 0.55f),
                size = 22.dp,
            )
        }

        if (effectiveIsVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.54f))
                    .padding(start = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(12.dp)) {
                    val path = Path().apply {
                        moveTo(size.width * 0.18f, size.height * 0.12f)
                        lineTo(size.width * 0.88f, size.height * 0.50f)
                        lineTo(size.width * 0.18f, size.height * 0.88f)
                        close()
                    }
                    drawPath(path, color = Color.White)
                }
            }
        }

        if (!timestampLabel.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)),
                        ),
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                Text(
                    text = timestampLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    style = TextStyle(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.94f),
                        fontFeatureSettings = TABULAR_NUMS,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}

private fun computeThumbnailSampleSize(width: Int, height: Int, targetShortSidePx: Int): Int {
    val shortSide = minOf(width, height)
    var sample = 1
    while ((shortSide / (sample * 2)) >= targetShortSidePx) {
        sample *= 2
    }
    return sample.coerceAtLeast(1)
}

private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (degrees == 0f) return bitmap
    val matrix = Matrix().apply { postRotate(degrees) }
    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    if (rotated !== bitmap) bitmap.recycle()
    return rotated
}

private fun decodeThumbnailFromUri(context: Context, uri: Uri, targetShortSidePx: Int): Bitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts = BitmapFactory.Options().apply {
        inSampleSize = computeThumbnailSampleSize(bounds.outWidth, bounds.outHeight, targetShortSidePx)
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
    val orientation = runCatching {
        resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    return applyExifRotation(raw, orientation)
}

private fun decodeThumbnailFromFile(file: File, targetShortSidePx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts = BitmapFactory.Options().apply {
        inSampleSize = computeThumbnailSampleSize(bounds.outWidth, bounds.outHeight, targetShortSidePx)
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
    val orientation = runCatching {
        ExifInterface(file.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    return applyExifRotation(raw, orientation)
}

private fun decodeVideoFrameFromUri(context: Context, uri: Uri): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

private fun decodeVideoFrameFromFile(file: File): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(file.absolutePath)
        retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}
