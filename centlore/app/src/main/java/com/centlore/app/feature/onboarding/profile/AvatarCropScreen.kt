package com.centlore.app.feature.onboarding.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.centloreCookie8Shape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// 02a_头像裁剪（对齐 02a_头像裁剪.png）：
// - 暗房画布 (#101716) + 居中 1:1 裁剪舞台 + Cookie8Sided 实时轮廓与三分参考线
// - 支持双指捏合缩放（1x–4x）与单指拖拽定位，严格钳制边界避免黑边
// - 点击「确定」按所选局部区域精确裁剪并保存至私有目录 avatars/，返回本地文件 URI
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AvatarCropDialog(
    sourceUri: Uri,
    onDismiss: () -> Unit,
    onRepickImage: () -> Unit,
    onCropped: (String) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        AvatarCropScreen(
            sourceUri = sourceUri,
            onCancel = onDismiss,
            onRepickImage = onRepickImage,
            onCropped = onCropped,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AvatarCropScreen(
    sourceUri: Uri,
    onCancel: () -> Unit,
    onRepickImage: () -> Unit,
    onCropped: (String) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val darkSurface = Color(0xFF101716)
    val darkSurfaceLow = Color(0xFF17201F)
    val darkSurfaceContainer = Color(0xFF1E2928)
    val darkOnSurface = Color(0xFFE7F0EE)
    val darkOnSurfaceVariant = Color(0xFF9EB0AD)
    val darkPrimary = Color(0xFF8AD5CE)
    val darkOnPrimary = Color(0xFF003733)

    var loadedBitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(sourceUri) { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var zoom by remember(sourceUri) { mutableFloatStateOf(1f) }
    var offsetX by remember(sourceUri) { mutableFloatStateOf(0f) }
    var offsetY by remember(sourceUri) { mutableFloatStateOf(0f) }

    LaunchedEffect(sourceUri) {
        isLoading = true
        loadedBitmap = withContext(Dispatchers.IO) {
            decodeSampledOrientedBitmap(context, sourceUri, maxDimension = 1600)
        }
        zoom = 1f
        offsetX = 0f
        offsetY = 0f
        isLoading = false
    }

    BackHandler(enabled = !isSaving) {
        onCancel()
    }

    val cookieShape = centloreCookie8Shape()
    var latestCropSizePx by remember { mutableFloatStateOf(0f) }
    var latestBaseScale by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(darkSurface)
            .statusBarsPadding()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // 顶栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(darkSurfaceLow)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        enabled = !isSaving,
                        onClick = onCancel,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(18.dp)) {
                    val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    val p = size.width * 0.2f
                    drawLine(darkOnSurface, Offset(p, p), Offset(size.width - p, size.height - p), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    drawLine(darkOnSurface, Offset(size.width - p, p), Offset(p, size.height - p), strokeWidth = stroke.width, cap = StrokeCap.Round)
                }
            }

            Text(
                text = stringResource(R.string.avatar_crop_title),
                style = TextStyle(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = darkOnSurface,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(darkSurfaceLow)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        enabled = !isSaving,
                        onClick = {
                            zoom = 1f
                            offsetX = 0f
                            offsetY = 0f
                        },
                    )
                    .padding(horizontal = 13.dp, vertical = 7.dp),
            ) {
                Text(
                    text = stringResource(R.string.avatar_crop_reset),
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = darkOnSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }

        // 中央全视口裁剪舞台（主流头像裁剪器体验）：
        // - 初始 zoom = 1f 时完整展示整张原图居中（最小态），裁剪框贴合原图短边，零黑边且可见全图上下文
        // - 用户可双指放大（1x–6x）、双击快捷放大/还原、单指拖动任意局部区域进入裁剪框
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(0.dp))
                .background(Color(0xFF0A0F0E)),
            contentAlignment = Alignment.Center,
        ) {
            val availWpx = with(density) { (maxWidth - 20.dp).coerceAtLeast(180.dp).toPx() }
            val availHpx = with(density) { (maxHeight - 52.dp).coerceAtLeast(180.dp).toPx() }

            val bmp = loadedBitmap
            val bmpW = (bmp?.width ?: 1).toFloat().coerceAtLeast(1f)
            val bmpH = (bmp?.height ?: 1).toFloat().coerceAtLeast(1f)

            // 初始缩放：完整容纳整张图片在中间视口内（Fit Inside）
            val fitScale = if (bmp != null) {
                min(availWpx / bmpW, availHpx / bmpH)
            } else {
                1f
            }
            val fittedWpx = bmpW * fitScale
            val fittedHpx = bmpH * fitScale

            // 裁剪框边长 = 初始完整显示图片后的短边（保证初始态既能看全图，又无黑边；用户放大即可精裁局部）
            val cropSizePx = if (bmp != null) {
                min(fittedWpx, fittedHpx).coerceAtLeast(with(density) { 160.dp.toPx() })
            } else {
                min(availWpx, availHpx) * 0.72f
            }
            latestCropSizePx = cropSizePx
            latestBaseScale = fitScale

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(loadedBitmap, cropSizePx, fitScale) {
                        if (bmp == null) return@pointerInput
                        detectTapGestures(
                            onDoubleTap = {
                                if (zoom > 1.25f) {
                                    zoom = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    val nextZoom = 2.5f
                                    val effScale = fitScale * nextZoom
                                    val maxX = ((bmpW * effScale) - cropSizePx).coerceAtLeast(0f) / 2f
                                    val maxY = ((bmpH * effScale) - cropSizePx).coerceAtLeast(0f) / 2f
                                    zoom = nextZoom
                                    offsetX = offsetX.coerceIn(-maxX, maxX)
                                    offsetY = offsetY.coerceIn(-maxY, maxY)
                                }
                            },
                        )
                    }
                    .pointerInput(loadedBitmap, cropSizePx, fitScale) {
                        if (bmp == null) return@pointerInput
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val nextZoom = (zoom * gestureZoom).coerceIn(1f, 6f)
                            val effScale = fitScale * nextZoom
                            val maxX = ((bmpW * effScale) - cropSizePx).coerceAtLeast(0f) / 2f
                            val maxY = ((bmpH * effScale) - cropSizePx).coerceAtLeast(0f) / 2f
                            zoom = nextZoom
                            offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
                            offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = darkPrimary,
                        modifier = Modifier.size(34.dp),
                        strokeWidth = 3.dp,
                    )
                } else if (bmp != null) {
                    val drawWidthDp = with(density) { fittedWpx.toDp() }
                    val drawHeightDp = with(density) { fittedHpx.toDp() }

                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = stringResource(R.string.avatar_crop_image_desc),
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .requiredSize(width = drawWidthDp, height = drawHeightDp)
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = offsetX
                                translationY = offsetY
                            },
                    )
                } else {
                    Text(
                        text = stringResource(R.string.avatar_crop_load_error),
                        style = TextStyle(fontSize = 14.sp, color = darkOnSurfaceVariant),
                    )
                }

                // 全区域半透明暗幕 + 居中 Cookie8Sided 透明镂空 + 1:1 辅助线
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
                ) {
                    val cropLeft = (size.width - cropSizePx) / 2f
                    val cropTop = (size.height - cropSizePx) / 2f
                    val cropTopLeft = Offset(cropLeft, cropTop)
                    val cropBoxSize = Size(cropSizePx, cropSizePx)

                    // 全图半透明遮罩
                    drawRect(color = Color(0xFF101716).copy(alpha = 0.62f))

                    // 镂空 Cookie8Sided 预览区域
                    val outline = cookieShape.createOutline(cropBoxSize, layoutDirection, this)
                    val cookiePath = Path().apply {
                        when (outline) {
                            is androidx.compose.ui.graphics.Outline.Generic -> addPath(outline.path, cropTopLeft)
                            is androidx.compose.ui.graphics.Outline.Rounded -> addRoundRect(outline.roundRect)
                            is androidx.compose.ui.graphics.Outline.Rectangle -> addRect(Rect(cropTopLeft, cropBoxSize))
                        }
                    }
                    drawPath(path = cookiePath, color = Color.Transparent, blendMode = BlendMode.Clear)

                    // 1:1 裁剪外框与三分线
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.28f),
                        topLeft = cropTopLeft,
                        size = cropBoxSize,
                        cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    val third = cropSizePx / 3f
                    for (i in 1..2) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.16f),
                            start = Offset(cropLeft + third * i, cropTop),
                            end = Offset(cropLeft + third * i, cropTop + cropSizePx),
                            strokeWidth = 0.8.dp.toPx(),
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.16f),
                            start = Offset(cropLeft, cropTop + third * i),
                            end = Offset(cropLeft + cropSizePx, cropTop + third * i),
                            strokeWidth = 0.8.dp.toPx(),
                        )
                    }

                    // Cookie8Sided 高亮轮廓线
                    drawPath(
                        path = cookiePath,
                        color = darkPrimary,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }

                Text(
                    text = if (zoom > 1.02f) {
                        stringResource(R.string.avatar_crop_hint_zoomed, zoom)
                    } else {
                        stringResource(R.string.avatar_crop_hint_default)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp),
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = darkOnSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }

        // 底部双按钮操作条
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 12.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(CircleShape)
                    .background(darkSurfaceContainer)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        enabled = !isSaving,
                        onClick = onRepickImage,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.avatar_crop_repick),
                    style = TextStyle(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = darkOnSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }

            Box(
                modifier = Modifier
                    .weight(1.35f)
                    .height(56.dp)
                    .clip(CircleShape)
                    .background(if (loadedBitmap != null && !isSaving) darkPrimary else darkPrimary.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        enabled = loadedBitmap != null && !isSaving,
                        onClick = {
                            val bmp = loadedBitmap ?: return@clickable
                            isSaving = true
                            scope.launch {
                                val savedUri = withContext(Dispatchers.IO) {
                                    cropAndSaveAvatar(
                                        context = context,
                                        bitmap = bmp,
                                        cropSizePx = latestCropSizePx.coerceAtLeast(1f),
                                        baseScale = latestBaseScale.coerceAtLeast(0.0001f),
                                        zoom = zoom,
                                        offsetX = offsetX,
                                        offsetY = offsetY,
                                    )
                                }
                                isSaving = false
                                if (savedUri != null) {
                                    onCropped(savedUri)
                                }
                            }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = darkOnPrimary,
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.4.dp,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.common_confirm),
                        style = TextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = darkOnPrimary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }
        }
    }
}

private fun decodeSampledOrientedBitmap(
    context: Context,
    uri: Uri,
    maxDimension: Int,
): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    val longest = max(bounds.outWidth, bounds.outHeight)
    while (longest / sampleSize > maxDimension) {
        sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
    } ?: return null

    val rotationDegrees = context.contentResolver.openInputStream(uri)?.use { stream ->
        when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    } ?: 0f

    if (rotationDegrees == 0f) {
        rawBitmap
    } else {
        val matrix = Matrix().apply { postRotate(rotationDegrees) }
        val rotated = Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
        if (rotated !== rawBitmap) rawBitmap.recycle()
        rotated
    }
}.getOrNull()

private fun cropAndSaveAvatar(
    context: Context,
    bitmap: Bitmap,
    cropSizePx: Float,
    baseScale: Float,
    zoom: Float,
    offsetX: Float,
    offsetY: Float,
): String? = runCatching {
    val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
    val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)
    val effectiveScale = (baseScale * zoom).coerceAtLeast(0.0001f)

    val srcCropSize = (cropSizePx / effectiveScale)
    val srcCenterX = bmpW / 2f - offsetX / effectiveScale
    val srcCenterY = bmpH / 2f - offsetY / effectiveScale

    val cropIntSize = srcCropSize.roundToInt().coerceIn(1, min(bitmap.width, bitmap.height))
    val left = (srcCenterX - cropIntSize / 2f).roundToInt().coerceIn(0, (bitmap.width - cropIntSize).coerceAtLeast(0))
    val top = (srcCenterY - cropIntSize / 2f).roundToInt().coerceIn(0, (bitmap.height - cropIntSize).coerceAtLeast(0))

    val cropped = Bitmap.createBitmap(bitmap, left, top, cropIntSize, cropIntSize)
    val output = if (cropped.width > 512) {
        Bitmap.createScaledBitmap(cropped, 512, 512, true).also {
            if (it !== cropped) cropped.recycle()
        }
    } else {
        cropped
    }

    val dir = File(context.filesDir, "avatars").apply { mkdirs() }
    val outFile = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
    FileOutputStream(outFile).use { fos ->
        output.compress(Bitmap.CompressFormat.JPEG, 92, fos)
    }
    if (output !== bitmap) output.recycle()
    Uri.fromFile(outFile).toString()
}.getOrNull()

@androidx.compose.ui.tooling.preview.Preview(
    name = "AvatarCrop Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
)
@Composable
private fun AvatarCropScreenPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        AvatarCropScreen(
            sourceUri = Uri.EMPTY,
            onCancel = {},
            onRepickImage = {},
            onCropped = {},
        )
    }
}
