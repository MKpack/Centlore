package com.centlore.app.core.designsystem.component

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centlore.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AvatarFrameKind {
    CIRCLE_TOP_BAR,
    COOKIE_FLOWER,
}

// M3 Expressive 双形态自适应用户头像（严格复刻 02_profile / 05_home / 05b_home_dark / 10_profile_accounts）：
// - CIRCLE_TOP_BAR：主界面右上角 40dp 圆形头像（primaryContainer 底 + primary 圆头 + onPrimaryContainer 肩部 + outlineVariant 1.5dp 外框）
// - COOKIE_FLOWER：02_个人资料 (132dp + 36dp primary 相机徽标) 与 10_个人与账户 (54dp) 的 Cookie8Sided 花盘头像
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CentloreUserAvatar(
    avatarUri: String? = null,
    size: Dp = 40.dp,
    frameKind: AvatarFrameKind = AvatarFrameKind.CIRCLE_TOP_BAR,
    customShapeOverride: Shape? = null,
    showCameraBadge: Boolean = false,
    contentDescriptionText: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val resolvedContentDesc = contentDescriptionText ?: stringResource(R.string.nav_profile_accounts)
    val avatarCacheKey = remember(avatarUri) { avatarUri?.takeIf { it.isNotBlank() }?.let { "avatar:$it" } }
    val cachedAvatar = remember(avatarCacheKey) { avatarCacheKey?.let { CentloreBitmapCache.get(it) } }
    val customBitmap by produceState<ImageBitmap?>(initialValue = cachedAvatar, key1 = avatarCacheKey) {
        if (avatarCacheKey == null || avatarUri.isNullOrBlank()) {
            value = null
            return@produceState
        }
        CentloreBitmapCache.get(avatarCacheKey)?.let { hit ->
            value = hit
            return@produceState
        }
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                val parsed = Uri.parse(avatarUri)
                if (parsed.scheme == "file" && !parsed.path.isNullOrBlank()) {
                    BitmapFactory.decodeFile(parsed.path)?.asImageBitmap()
                } else {
                    context.contentResolver.openInputStream(parsed)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }
            }.getOrNull()
        }
        if (decoded != null) {
            CentloreBitmapCache.put(avatarCacheKey, decoded)
            value = decoded
        }
    }

    val shape = customShapeOverride ?: when (frameKind) {
        AvatarFrameKind.CIRCLE_TOP_BAR -> CircleShape
        AvatarFrameKind.COOKIE_FLOWER -> centloreCookie8Shape()
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(clickModifier)
            .semantics { contentDescription = resolvedContentDesc },
        contentAlignment = Alignment.Center,
    ) {
        val borderMod = if (frameKind == AvatarFrameKind.CIRCLE_TOP_BAR) {
            Modifier.border(1.5.dp, cs.outlineVariant, shape)
        } else {
            Modifier
        }

        val bmp = customBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = resolvedContentDesc,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .then(borderMod),
            )
        } else {
            val headColor = cs.primary
            val shoulderColor = cs.onPrimaryContainer
            val bgColor = cs.primaryContainer
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(bgColor)
                    .then(borderMod),
            ) {
                val w = this.size.width
                val h = this.size.height
                if (frameKind == AvatarFrameKind.CIRCLE_TOP_BAR) {
                    // 40x40 viewBox: cx=20 cy=15.5 r=6; M9.5 34 C10.5 27.2 14.8 24 20 24 C25.2 24 29.5 27.2 30.5 34
                    val u = w / 40f
                    drawCircle(
                        color = headColor,
                        radius = 6f * u,
                        center = Offset(20f * u, 15.5f * u),
                    )
                    val shoulders = Path().apply {
                        moveTo(9.5f * u, 35f * u)
                        cubicTo(10.5f * u, 27.2f * u, 14.8f * u, 24f * u, 20f * u, 24f * u)
                        cubicTo(25.2f * u, 24f * u, 29.5f * u, 27.2f * u, 30.5f * u, 35f * u)
                        close()
                    }
                    drawPath(shoulders, color = shoulderColor)
                } else {
                    // Cookie8Sided centered user glyph (02_profile.html & 10_profile_accounts.html)
                    val u = w / 100f
                    drawCircle(
                        color = headColor,
                        radius = 10.2f * u,
                        center = Offset(50f * u, 41f * u),
                    )
                    val shoulders = Path().apply {
                        moveTo(31.5f * u, 69f * u)
                        cubicTo(33.5f * u, 57.5f * u, 40.5f * u, 52.5f * u, 50f * u, 52.5f * u)
                        cubicTo(59.5f * u, 52.5f * u, 66.5f * u, 57.5f * u, 68.5f * u, 69f * u)
                        close()
                    }
                    drawPath(shoulders, color = shoulderColor)
                }
            }
        }

        if (showCameraBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 2.dp, bottom = 2.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(cs.primary)
                    .border(3.dp, cs.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(18.dp)) {
                    val u = this.size.width / 24f
                    // 饱满圆润实心相机机身 + 梯形顶部取景器（严格对齐 02_profile.html 最新相机图标）
                    drawRoundRect(
                        color = cs.onPrimary,
                        topLeft = Offset(2.5f * u, 6f * u),
                        size = Size(19f * u, 14.4f * u),
                        cornerRadius = CornerRadius(3.2f * u, 3.2f * u),
                    )
                    val topHump = Path().apply {
                        moveTo(7.8f * u, 6.4f * u)
                        lineTo(9.4f * u, 3.6f * u)
                        lineTo(14.6f * u, 3.6f * u)
                        lineTo(16.2f * u, 6.4f * u)
                        close()
                    }
                    drawPath(topHump, color = cs.onPrimary)
                    // 镜头外环镂空 + 内芯实心高光 + 右上闪光灯指示点
                    drawCircle(
                        color = cs.primary,
                        radius = 4.1f * u,
                        center = Offset(12f * u, 13.2f * u),
                    )
                    drawCircle(
                        color = cs.onPrimary,
                        radius = 2.25f * u,
                        center = Offset(12f * u, 13.2f * u),
                    )
                    drawCircle(
                        color = cs.primary,
                        radius = 1.05f * u,
                        center = Offset(17.6f * u, 9.1f * u),
                    )
                }
            }
        }
    }
}
