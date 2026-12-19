package com.centlore.app.core.designsystem.component

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

fun isVideoFilePath(path: String): Boolean {
    val ext = path.substringAfterLast('.', "").lowercase()
    return ext in VIDEO_EXTENSIONS
}

@Composable
fun LocalMediaThumbnail(
    uri: Uri? = null,
    file: File? = null,
    isVideo: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val effectiveIsVideo = isVideo || (file != null && isVideoFilePath(file.name))

    val bitmap by produceState<ImageBitmap?>(initialValue = null, uri, file, effectiveIsVideo) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bmp = when {
                    uri != null && effectiveIsVideo -> decodeVideoFrameFromUri(context, uri)
                    uri != null -> decodeImageFromUri(context, uri, targetPx = 280)
                    file != null && file.exists() && effectiveIsVideo -> decodeVideoFrameFromFile(file)
                    file != null && file.exists() -> decodeImageFromFile(file, targetPx = 280)
                    else -> null
                }
                bmp?.asImageBitmap()
            }.getOrNull()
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
    }
}

private fun computeInSampleSize(width: Int, height: Int, targetPx: Int): Int {
    var sample = 1
    if (width > targetPx || height > targetPx) {
        val halfW = width / 2
        val halfH = height / 2
        while (halfW / sample >= targetPx && halfH / sample >= targetPx) {
            sample *= 2
        }
    }
    return sample.coerceAtLeast(1)
}

private fun decodeImageFromUri(context: Context, uri: Uri, targetPx: Int): Bitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts = BitmapFactory.Options().apply {
        inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
    }
    return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}

private fun decodeImageFromFile(file: File, targetPx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts = BitmapFactory.Options().apply {
        inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
    }
    return BitmapFactory.decodeFile(file.absolutePath, opts)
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
