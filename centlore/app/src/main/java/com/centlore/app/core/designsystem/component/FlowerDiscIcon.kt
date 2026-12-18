package com.centlore.app.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centlore.app.core.designsystem.theme.FlowerTonePair
import com.centlore.app.core.designsystem.theme.LocalCentloreSemanticPalettes
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind

@Composable
fun resolveFlowerTone(
    tone: FlowerSemanticTone,
    selectedActive: Boolean = false,
): FlowerTonePair {
    val cs = MaterialTheme.colorScheme
    val palettes = LocalCentloreSemanticPalettes.current
    if (selectedActive) {
        return FlowerTonePair(cs.primary, cs.onPrimary)
    }
    return when (tone) {
        FlowerSemanticTone.DINING -> palettes.dining
        FlowerSemanticTone.TRANSIT -> palettes.transit
        FlowerSemanticTone.SALAD_WECHAT -> palettes.saladWechat
        FlowerSemanticTone.SHOPPING_AMBER -> palettes.shoppingAmber
        FlowerSemanticTone.FITNESS_BANK -> palettes.fitnessBank
        FlowerSemanticTone.PRIMARY_CONTAINER -> FlowerTonePair(cs.primaryContainer, cs.primary)
        FlowerSemanticTone.NEUTRAL -> FlowerTonePair(cs.surfaceContainer, cs.onSurfaceVariant)
        FlowerSemanticTone.WHITE_TRANSLUCENT -> if (palettes.isDark) {
            FlowerTonePair(cs.surface.copy(alpha = 0.55f), palettes.transit.content)
        } else {
            FlowerTonePair(Color.White.copy(alpha = 0.84f), palettes.transit.content)
        }
    }
}

// 统一八瓣花盘图标容器（MaterialShapes.Cookie8Sided + MotionScheme.expressive 弹簧轻转 24° 与微缩放）：
// 点击或切换选中时底盘弹簧轻转，内部图标始终保持水平正立
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FlowerDiscIcon(
    glyph: GlyphKind,
    tone: FlowerSemanticTone,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 18.dp,
    selected: Boolean = false,
    overrideContainerColor: Color? = null,
    overrideContentColor: Color? = null,
    onClick: (() -> Unit)? = null,
) {
    val resolved = resolveFlowerTone(
        tone = tone,
        selectedActive = selected,
    )
    val containerColor = overrideContainerColor ?: resolved.container
    val iconColor = overrideContentColor ?: resolved.content
    val actualIconSize = if (glyph.isOfficialBrandLogo) iconSize + 1.5.dp else iconSize

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var tapSpinCount by remember { mutableIntStateOf(0) }

    val targetRotation = (tapSpinCount * 24f) + (if (selected) 24f else 0f) + (if (isPressed) 14f else 0f)
    val targetScale = when {
        isPressed -> 0.94f
        selected -> 1.06f
        else -> 1f
    }

    val rotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "flower_disc_rotation",
    )
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "flower_disc_scale",
    )

    val cookieShape = centloreCookie8Shape()
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                tapSpinCount = (tapSpinCount + 1) % 15
                onClick()
            },
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(clickModifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation }
                .clip(cookieShape)
                .background(containerColor),
        )
        CentloreGlyph(
            glyph = glyph,
            tint = iconColor,
            size = actualIconSize,
        )
    }
}
