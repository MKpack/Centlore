package com.centlore.app.core.designsystem.component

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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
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
import androidx.core.content.FileProvider
import com.centlore.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class CropAspectPreset(val labelRes: Int, val ratio: Float?) {
    FREE(R.string.photo_editor_ratio_free, null),
    SQUARE(R.string.photo_editor_ratio_1_1, 1f),
    FOUR_THREE(R.string.photo_editor_ratio_4_3, 4f / 3f),
    THREE_FOUR(R.string.photo_editor_ratio_3_4, 3f / 4f),
    SIXTEEN_NINE(R.string.photo_editor_ratio_16_9, 16f / 9f),
}

private enum class DragHandle {
    NONE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    MOVE,
}

// 通用暗房图片编辑器：支持自由/定比例拖拽裁剪、左右 90° 旋转、水平翻转与一键复位
// 保存结果直接写入应用私有缓存目录（FileProvider URI），不污染系统相册
@Composable
fun CentlorePhotoEditorDialog(
    sourceUri: Uri,
    onDismiss: () -> Unit,
    onEdited: (Uri) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        CentlorePhotoEditorContent(
            sourceUri = sourceUri,
            onCancel = onDismiss,
            onEdited = onEdited,
        )
    }
}

@Composable
private fun CentlorePhotoEditorContent(
    sourceUri: Uri,
    onCancel: () -> Unit,
    onEdited: (Uri) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var baseBitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(sourceUri) { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var rotationSteps by remember(sourceUri) { mutableIntStateOf(0) } // 0, 1, 2, 3 (×90°)
    var flipHorizontal by remember(sourceUri) { mutableStateOf(false) }
    var aspectPreset by remember(sourceUri) { mutableStateOf(CropAspectPreset.FREE) }

    // 归一化裁剪框坐标（相对于旋转/翻转后的当前画面，范围 0f..1f）
    var cropLeft by remember(sourceUri) { mutableFloatStateOf(0f) }
    var cropTop by remember(sourceUri) { mutableFloatStateOf(0f) }
    var cropRight by remember(sourceUri) { mutableFloatStateOf(1f) }
    var cropBottom by remember(sourceUri) { mutableFloatStateOf(1f) }

    BackHandler(enabled = !isSaving, onBack = onCancel)

    LaunchedEffect(sourceUri) {
        isLoading = true
        baseBitmap = withContext(Dispatchers.IO) {
            decodeOrientedBitmapForEditor(context, sourceUri, maxSidePx = 2048)
        }
        isLoading = false
    }

    val transformedBitmap = remember(baseBitmap, rotationSteps, flipHorizontal) {
        val src = baseBitmap ?: return@remember null
        if (rotationSteps == 0 && !flipHorizontal) return@remember src
        val matrix = Matrix().apply {
            if (rotationSteps != 0) postRotate((rotationSteps * 90).toFloat())
            if (flipHorizontal) postScale(-1f, 1f)
        }
        runCatching {
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        }.getOrDefault(src)
    }

    fun applyAspectRatio(preset: CropAspectPreset, bmp: Bitmap?) {
        aspectPreset = preset
        val ratio = preset.ratio ?: return
        val w = bmp?.width?.toFloat() ?: return
        val h = bmp.height.toFloat()
        if (w <= 0f || h <= 0f) return
        val imgAspect = w / h
        val normW: Float
        val normH: Float
        if (imgAspect > ratio) {
            normH = 0.88f
            normW = (normH * ratio / imgAspect).coerceIn(0.18f, 1f)
        } else {
            normW = 0.88f
            normH = (normW * imgAspect / ratio).coerceIn(0.18f, 1f)
        }
        cropLeft = ((1f - normW) / 2f).coerceIn(0f, 1f - normW)
        cropTop = ((1f - normH) / 2f).coerceIn(0f, 1f - normH)
        cropRight = (cropLeft + normW).coerceAtMost(1f)
        cropBottom = (cropTop + normH).coerceAtMost(1f)
    }

    fun resetAll() {
        rotationSteps = 0
        flipHorizontal = false
        aspectPreset = CropAspectPreset.FREE
        cropLeft = 0f
        cropTop = 0f
        cropRight = 1f
        cropBottom = 1f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1312))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // 顶栏：取消 / 编辑图片 / 复位
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable(
                        enabled = !isSaving,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onCancel,
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.common_cancel),
                    style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White),
                )
            }

            Text(
                text = stringResource(R.string.photo_editor_title),
                style = TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable(
                        enabled = !isSaving,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = ::resetAll,
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.photo_editor_reset),
                    style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White),
                )
            }
        }

        // 中央可交互裁剪画布
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = transformedBitmap
            if (isLoading || bmp == null) {
                CircularProgressIndicator(color = cs.primary)
            } else {
                val stageW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val stageH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                val imgAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                val stageAspect = stageW / stageH
                val displayW = if (imgAspect > stageAspect) stageW else stageH * imgAspect
                val displayH = if (imgAspect > stageAspect) stageW / imgAspect else stageH
                val imgLeft = (stageW - displayW) / 2f
                val imgTop = (stageH - displayH) / 2f
                val handleTouchRadiusPx = with(density) { 30.dp.toPx() }
                val minCropNorm = 0.14f

                val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                var activeHandle by remember { mutableStateOf(DragHandle.NONE) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(bmp, aspectPreset, displayW, displayH) {
                            detectDragGestures(
                                onDragStart = { pos ->
                                    val cL = imgLeft + cropLeft * displayW
                                    val cT = imgTop + cropTop * displayH
                                    val cR = imgLeft + cropRight * displayW
                                    val cB = imgTop + cropBottom * displayH
                                    val dTL = hypot(pos.x - cL, pos.y - cT)
                                    val dTR = hypot(pos.x - cR, pos.y - cT)
                                    val dBL = hypot(pos.x - cL, pos.y - cB)
                                    val dBR = hypot(pos.x - cR, pos.y - cB)
                                    val minCorner = minOf(dTL, dTR, dBL, dBR)
                                    activeHandle = when {
                                        minCorner <= handleTouchRadiusPx && minCorner == dTL -> DragHandle.TOP_LEFT
                                        minCorner <= handleTouchRadiusPx && minCorner == dTR -> DragHandle.TOP_RIGHT
                                        minCorner <= handleTouchRadiusPx && minCorner == dBL -> DragHandle.BOTTOM_LEFT
                                        minCorner <= handleTouchRadiusPx && minCorner == dBR -> DragHandle.BOTTOM_RIGHT
                                        pos.x in cL..cR && pos.y in cT..cB -> DragHandle.MOVE
                                        else -> DragHandle.NONE
                                    }
                                },
                                onDragEnd = { activeHandle = DragHandle.NONE },
                                onDragCancel = { activeHandle = DragHandle.NONE },
                                onDrag = { change, drag ->
                                    change.consume()
                                    val dx = drag.x / displayW
                                    val dy = drag.y / displayH
                                    val fixedRatio = aspectPreset.ratio
                                    when (activeHandle) {
                                        DragHandle.MOVE -> {
                                            val w = cropRight - cropLeft
                                            val h = cropBottom - cropTop
                                            val nextL = (cropLeft + dx).coerceIn(0f, 1f - w)
                                            val nextT = (cropTop + dy).coerceIn(0f, 1f - h)
                                            cropLeft = nextL
                                            cropTop = nextT
                                            cropRight = nextL + w
                                            cropBottom = nextT + h
                                        }
                                        DragHandle.TOP_LEFT -> {
                                            if (fixedRatio == null) {
                                                cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - minCropNorm)
                                                cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minCropNorm)
                                            } else {
                                                val maxW = min(cropRight, cropBottom * fixedRatio / imgAspect)
                                                val targetW = ((cropRight - cropLeft) - dx).coerceIn(minCropNorm, maxW)
                                                val targetH = targetW * imgAspect / fixedRatio
                                                if (targetH >= minCropNorm && cropBottom - targetH >= 0f) {
                                                    cropLeft = cropRight - targetW
                                                    cropTop = cropBottom - targetH
                                                }
                                            }
                                        }
                                        DragHandle.TOP_RIGHT -> {
                                            if (fixedRatio == null) {
                                                cropRight = (cropRight + dx).coerceIn(cropLeft + minCropNorm, 1f)
                                                cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minCropNorm)
                                            } else {
                                                val maxW = min(1f - cropLeft, cropBottom * fixedRatio / imgAspect)
                                                val targetW = ((cropRight - cropLeft) + dx).coerceIn(minCropNorm, maxW)
                                                val targetH = targetW * imgAspect / fixedRatio
                                                if (targetH >= minCropNorm && cropBottom - targetH >= 0f) {
                                                    cropRight = cropLeft + targetW
                                                    cropTop = cropBottom - targetH
                                                }
                                            }
                                        }
                                        DragHandle.BOTTOM_LEFT -> {
                                            if (fixedRatio == null) {
                                                cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - minCropNorm)
                                                cropBottom = (cropBottom + dy).coerceIn(cropTop + minCropNorm, 1f)
                                            } else {
                                                val maxW = min(cropRight, (1f - cropTop) * fixedRatio / imgAspect)
                                                val targetW = ((cropRight - cropLeft) - dx).coerceIn(minCropNorm, maxW)
                                                val targetH = targetW * imgAspect / fixedRatio
                                                if (targetH >= minCropNorm && cropTop + targetH <= 1f) {
                                                    cropLeft = cropRight - targetW
                                                    cropBottom = cropTop + targetH
                                                }
                                            }
                                        }
                                        DragHandle.BOTTOM_RIGHT -> {
                                            if (fixedRatio == null) {
                                                cropRight = (cropRight + dx).coerceIn(cropLeft + minCropNorm, 1f)
                                                cropBottom = (cropBottom + dy).coerceIn(cropTop + minCropNorm, 1f)
                                            } else {
                                                val maxW = min(1f - cropLeft, (1f - cropTop) * fixedRatio / imgAspect)
                                                val targetW = ((cropRight - cropLeft) + dx).coerceIn(minCropNorm, maxW)
                                                val targetH = targetW * imgAspect / fixedRatio
                                                if (targetH >= minCropNorm && cropTop + targetH <= 1f) {
                                                    cropRight = cropLeft + targetW
                                                    cropBottom = cropTop + targetH
                                                }
                                            }
                                        }
                                        DragHandle.NONE -> Unit
                                    }
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // 裁剪暗罩 + 三分线 + 四角拖拽把手
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
                    ) {
                        val rect = Rect(
                            left = imgLeft + cropLeft * displayW,
                            top = imgTop + cropTop * displayH,
                            right = imgLeft + cropRight * displayW,
                            bottom = imgTop + cropBottom * displayH,
                        )
                        // 外部半透明遮罩
                        drawRect(color = Color.Black.copy(alpha = 0.56f))
                        drawRect(
                            color = Color.Transparent,
                            topLeft = rect.topLeft,
                            size = rect.size,
                            blendMode = BlendMode.Clear,
                        )
                        // 外框白线
                        drawRect(
                            color = Color.White,
                            topLeft = rect.topLeft,
                            size = rect.size,
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                        // 三分网格线
                        val gridColor = Color.White.copy(alpha = 0.38f)
                        val gridW = 0.9.dp.toPx()
                        for (i in 1..2) {
                            val x = rect.left + rect.width * (i / 3f)
                            val y = rect.top + rect.height * (i / 3f)
                            drawLine(gridColor, Offset(x, rect.top), Offset(x, rect.bottom), gridW)
                            drawLine(gridColor, Offset(rect.left, y), Offset(rect.right, y), gridW)
                        }
                        // 四角加粗 L 型手柄
                        val arm = 20.dp.toPx()
                        val cornerStroke = 3.8.dp.toPx()
                        val accent = cs.primaryContainer
                        // TL
                        drawLine(accent, rect.topLeft, Offset(rect.left + arm, rect.top), cornerStroke, StrokeCap.Round)
                        drawLine(accent, rect.topLeft, Offset(rect.left, rect.top + arm), cornerStroke, StrokeCap.Round)
                        // TR
                        drawLine(accent, rect.topRight, Offset(rect.right - arm, rect.top), cornerStroke, StrokeCap.Round)
                        drawLine(accent, rect.topRight, Offset(rect.right, rect.top + arm), cornerStroke, StrokeCap.Round)
                        // BL
                        drawLine(accent, rect.bottomLeft, Offset(rect.left + arm, rect.bottom), cornerStroke, StrokeCap.Round)
                        drawLine(accent, rect.bottomLeft, Offset(rect.left, rect.bottom - arm), cornerStroke, StrokeCap.Round)
                        // BR
                        drawLine(accent, rect.bottomRight, Offset(rect.right - arm, rect.bottom), cornerStroke, StrokeCap.Round)
                        drawLine(accent, rect.bottomRight, Offset(rect.right, rect.bottom - arm), cornerStroke, StrokeCap.Round)
                    }
                }
            }
        }

        // 底部工具栏：比例胶囊 + 旋转/翻转 + 确认应用按钮
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF151C1B))
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 比例预设
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CropAspectPreset.entries.forEach { preset ->
                    val active = aspectPreset == preset
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) cs.primary else Color.White.copy(alpha = 0.1f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.RadioButton,
                                onClick = { applyAspectRatio(preset, transformedBitmap) },
                            )
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = stringResource(preset.labelRes),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) cs.onPrimary else Color.White.copy(alpha = 0.85f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
            }

            // 旋转 / 翻转工具行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EditorActionPill(
                    label = stringResource(R.string.photo_editor_rotate_left),
                    onClick = {
                        rotationSteps = (rotationSteps + 3) % 4
                        cropLeft = 0f; cropTop = 0f; cropRight = 1f; cropBottom = 1f
                        aspectPreset = CropAspectPreset.FREE
                    },
                    modifier = Modifier.weight(1f),
                )
                EditorActionPill(
                    label = stringResource(R.string.photo_editor_rotate_right),
                    onClick = {
                        rotationSteps = (rotationSteps + 1) % 4
                        cropLeft = 0f; cropTop = 0f; cropRight = 1f; cropBottom = 1f
                        aspectPreset = CropAspectPreset.FREE
                    },
                    modifier = Modifier.weight(1f),
                )
                EditorActionPill(
                    label = stringResource(R.string.photo_editor_flip_h),
                    onClick = {
                        flipHorizontal = !flipHorizontal
                        val oldL = cropLeft
                        val oldR = cropRight
                        cropLeft = 1f - oldR
                        cropRight = 1f - oldL
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            ExpressivePrimaryPillButton(
                text = stringResource(if (isSaving) R.string.photo_editor_saving else R.string.photo_editor_apply),
                enabled = !isLoading && !isSaving && transformedBitmap != null,
                heightDp = 52,
                onClick = {
                    val bmp = transformedBitmap ?: return@ExpressivePrimaryPillButton
                    isSaving = true
                    scope.launch {
                        val outUri = withContext(Dispatchers.IO) {
                            exportCroppedPhotoToPrivateUri(
                                context = context,
                                source = bmp,
                                leftNorm = cropLeft,
                                topNorm = cropTop,
                                rightNorm = cropRight,
                                bottomNorm = cropBottom,
                            )
                        }
                        isSaving = false
                        if (outUri != null) {
                            onEdited(outUri)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun EditorActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

private fun decodeOrientedBitmapForEditor(
    context: Context,
    uri: Uri,
    maxSidePx: Int,
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    val longSide = max(bounds.outWidth, bounds.outHeight)
    while ((longSide / (sample * 2)) >= maxSidePx) {
        sample *= 2
    }
    val decoded = context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: return null

    val orientation = runCatching {
        context.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }
    }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
        else -> return decoded
    }
    return runCatching {
        Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    }.getOrDefault(decoded)
}

private fun exportCroppedPhotoToPrivateUri(
    context: Context,
    source: Bitmap,
    leftNorm: Float,
    topNorm: Float,
    rightNorm: Float,
    bottomNorm: Float,
): Uri? = runCatching {
    val l = (leftNorm.coerceIn(0f, 0.99f) * source.width).roundToInt().coerceIn(0, source.width - 1)
    val t = (topNorm.coerceIn(0f, 0.99f) * source.height).roundToInt().coerceIn(0, source.height - 1)
    val r = (rightNorm.coerceIn(0.01f, 1f) * source.width).roundToInt().coerceIn(l + 1, source.width)
    val b = (bottomNorm.coerceIn(0.01f, 1f) * source.height).roundToInt().coerceIn(t + 1, source.height)
    val cropW = (r - l).coerceAtLeast(1)
    val cropH = (b - t).coerceAtLeast(1)
    val cropped = if (abs(leftNorm) < 0.005f && abs(topNorm) < 0.005f && abs(rightNorm - 1f) < 0.005f && abs(bottomNorm - 1f) < 0.005f) {
        source
    } else {
        Bitmap.createBitmap(source, l, t, cropW, cropH)
    }
    val dir = File(context.cacheDir, "edited_media").apply { mkdirs() }
    val outFile = File(dir, "edit_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg")
    FileOutputStream(outFile).use { fos ->
        cropped.compress(Bitmap.CompressFormat.JPEG, 92, fos)
    }
    if (cropped !== source) cropped.recycle()
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
}.getOrNull()
