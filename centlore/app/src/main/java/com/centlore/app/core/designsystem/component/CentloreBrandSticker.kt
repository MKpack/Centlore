package com.centlore.app.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import java.io.File

data class BrandStickerPreset(
    val key: String,
    val label: String,
    val suggestedTone: FlowerSemanticTone,
)

val BuiltInBrandStickers: List<BrandStickerPreset> = listOf(
    BrandStickerPreset("sticker_ksf_iced_tea", "冰红茶", FlowerSemanticTone.DINING),
    BrandStickerPreset("sticker_luckin", "瑞幸", FlowerSemanticTone.TRANSIT),
    BrandStickerPreset("sticker_bubble_tea", "奶茶", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_heytea", "果茶", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_starbucks", "咖啡杯", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_cola", "可乐", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_breakfast", "早餐", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_bento", "便当", FlowerSemanticTone.DINING),
    BrandStickerPreset("sticker_canteen", "食堂", FlowerSemanticTone.TRANSIT),
    BrandStickerPreset("sticker_noodle", "粉面", FlowerSemanticTone.DINING),
    BrandStickerPreset("sticker_hotpot", "火锅", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_bbq", "烧烤", FlowerSemanticTone.DINING),
    BrandStickerPreset("sticker_malatang", "麻辣烫", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_stirfry", "炒菜", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_salad", "轻食", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_sushi", "日料", FlowerSemanticTone.DINING),
    BrandStickerPreset("sticker_mcd", "麦当劳", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_kfc", "肯德基", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_haidilao", "海底捞", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_dumpling", "饺子", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_pizza", "披萨", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_burger", "汉堡", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_fruit_bowl", "鲜果", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_bakery", "甜点", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_subway", "地铁", FlowerSemanticTone.TRANSIT),
    BrandStickerPreset("sticker_taxi", "打车", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_bike", "单车", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_mart", "超市", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_parcel", "快递", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_movie", "电影", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_game", "游戏", FlowerSemanticTone.TRANSIT),
)

// 统一分类与二级贴纸徽章：
// - GLYPH：保持原有 M3E 八瓣花盘 + 单色线稿（一级大类克制统一）
// - BRAND_STICKER：高辨识度彩色扁平矢量贴纸嵌入八瓣花盘
// - EMOJI_TEXT：单字或 Emoji 居中嵌入八瓣花盘
// - LOCAL_IMAGE：本地裁切小图裁入八瓣花盘
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CategoryStickerBadge(
    glyph: GlyphKind,
    tone: FlowerSemanticTone,
    stickerKind: String = "GLYPH",
    stickerValue: String = "",
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    if (stickerKind == "GLYPH" || stickerValue.isBlank()) {
        FlowerDiscIcon(
            glyph = glyph,
            tone = tone,
            modifier = modifier,
            size = size,
            iconSize = iconSize,
            selected = selected,
            onClick = onClick,
        )
        return
    }

    val cs = MaterialTheme.colorScheme
    val resolved = resolveFlowerTone(tone = tone, selectedActive = false)
    val cookieShape = centloreCookie8Shape()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var tapSpinCount by remember { mutableIntStateOf(0) }

    val targetRotation = (tapSpinCount * 18f) + (if (selected) 16f else 0f) + (if (isPressed) 10f else 0f)
    val targetScale = when {
        isPressed -> 0.94f
        selected -> 1.07f
        else -> 1f
    }
    val rotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "sticker_badge_rot",
    )
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "sticker_badge_scale",
    )

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                tapSpinCount = (tapSpinCount + 1) % 20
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
            .then(clickMod),
        contentAlignment = Alignment.Center,
    ) {
        // 底层八瓣花盘（选中态加主题色高亮描边）
        val bgColor = if (selected) cs.primaryContainer else resolved.container
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation }
                .clip(cookieShape)
                .background(bgColor)
                .then(
                    if (selected) Modifier.border(2.dp, cs.primary, cookieShape) else Modifier,
                ),
        )

        when (stickerKind) {
            "BRAND_STICKER" -> {
                CentloreBrandStickerArt(
                    stickerKey = stickerValue,
                    size = size * 0.72f,
                )
            }
            "EMOJI_TEXT" -> {
                val textSizeSp = (size.value * 0.43f).coerceIn(14f, 26f).sp
                Text(
                    text = stickerValue.take(2),
                    style = TextStyle(
                        fontSize = textSizeSp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) cs.primary else resolved.content,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
            "LOCAL_IMAGE" -> {
                val context = LocalContext.current
                val file = remember(stickerValue) { File(context.filesDir, stickerValue) }
                if (file.exists()) {
                    Box(
                        modifier = Modifier
                            .size(size * 0.88f)
                            .clip(cookieShape),
                    ) {
                        LocalMediaThumbnail(
                            file = file,
                            isVideo = false,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else {
                    CentloreGlyph(glyph = glyph, tint = resolved.content, size = iconSize)
                }
            }
            else -> {
                CentloreGlyph(glyph = glyph, tint = resolved.content, size = iconSize)
            }
        }
    }
}

// 高辨识度彩色扁平矢量单品 / 品牌贴纸绘制引擎（Canvas 32x32 归一化坐标系）
@Composable
fun CentloreBrandStickerArt(
    stickerKey: String,
    size: Dp = 30.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 32f
        when (stickerKey) {
            // 康师傅冰红茶：500ml 经典收腰瓶 + 亮黄盖 + 亮黄红棕斜标 + 顶部红标 + 鲜黄柠檬切片
            "sticker_ksf_iced_tea" -> {
                // 亮黄色螺纹瓶盖
                drawRoundRect(
                    color = Color(0xFFFACC15),
                    topLeft = Offset(12.2f * u, 1.5f * u),
                    size = Size(7.6f * u, 3.3f * u),
                    cornerRadius = CornerRadius(1.2f * u, 1.2f * u),
                )
                drawLine(Color(0xFFEAB308), Offset(12.5f * u, 3.2f * u), Offset(19.5f * u, 3.2f * u), 0.7f * u)

                // 500ml 经典收腰瓶身轮廓（深琥珀红茶液）
                val bottle = Path().apply {
                    moveTo(13.2f * u, 4.8f * u)
                    lineTo(18.8f * u, 4.8f * u)
                    cubicTo(20.0f * u, 7.6f * u, 22.8f * u, 8.8f * u, 22.8f * u, 12.2f * u)
                    // 收腰曲线
                    cubicTo(22.8f * u, 15.0f * u, 21.1f * u, 16.4f * u, 21.1f * u, 18.6f * u)
                    cubicTo(21.1f * u, 20.8f * u, 22.6f * u, 22.4f * u, 22.6f * u, 26.2f * u)
                    cubicTo(22.6f * u, 29.0f * u, 21.0f * u, 30.3f * u, 18.2f * u, 30.3f * u)
                    lineTo(13.8f * u, 30.3f * u)
                    cubicTo(11.0f * u, 30.3f * u, 9.4f * u, 29.0f * u, 9.4f * u, 26.2f * u)
                    cubicTo(9.4f * u, 22.4f * u, 10.9f * u, 20.8f * u, 10.9f * u, 18.6f * u)
                    cubicTo(10.9f * u, 16.4f * u, 9.2f * u, 15.0f * u, 9.2f * u, 12.2f * u)
                    cubicTo(9.2f * u, 8.8f * u, 12.0f * u, 7.6f * u, 13.2f * u, 4.8f * u)
                    close()
                }
                drawPath(bottle, color = Color(0xFF7C2D12))

                // 瓶颈透明反光高光
                val neckGlow = Path().apply {
                    moveTo(13.5f * u, 5.4f * u)
                    lineTo(18.5f * u, 5.4f * u)
                    lineTo(20.6f * u, 9.6f * u)
                    lineTo(11.4f * u, 9.6f * u)
                    close()
                }
                drawPath(neckGlow, color = Color(0xFF9A3412))

                // 亮黄底标签带（包裹瓶身中段）
                val labelYellow = Path().apply {
                    moveTo(9.5f * u, 11.4f * u)
                    lineTo(22.5f * u, 11.4f * u)
                    lineTo(21.4f * u, 23.2f * u)
                    lineTo(10.6f * u, 23.2f * u)
                    close()
                }
                drawPath(labelYellow, color = Color(0xFFFDE047))

                // 红棕色斜向经典撞色带
                val diagonalBand = Path().apply {
                    moveTo(9.7f * u, 17.6f * u)
                    lineTo(22.2f * u, 13.4f * u)
                    lineTo(21.6f * u, 21.8f * u)
                    lineTo(10.4f * u, 23.0f * u)
                    close()
                }
                drawPath(diagonalBand, color = Color(0xFFB91C1C))

                // 顶部红标徽记
                drawRoundRect(
                    color = Color(0xFFDC2626),
                    topLeft = Offset(12.2f * u, 11.9f * u),
                    size = Size(7.6f * u, 2.3f * u),
                    cornerRadius = CornerRadius(1.0f * u, 1.0f * u),
                )
                // 白色斜体醒目笔画（模拟“冰红茶”字标视觉重心）
                drawLine(Color.White, Offset(12.2f * u, 18.6f * u), Offset(18.4f * u, 16.5f * u), 1.6f * u, StrokeCap.Round)

                // 鲜黄柠檬切片（右下角点睛）
                val lemonCenter = Offset(20.8f * u, 21.6f * u)
                drawCircle(Color(0xFFFEF08A), radius = 4.6f * u, center = lemonCenter)
                drawCircle(Color(0xFFFACC15), radius = 3.5f * u, center = lemonCenter)
                drawCircle(Color(0xFFFEF9C3), radius = 0.8f * u, center = lemonCenter)
                for (deg in listOf(0, 60, 120, 180, 240, 300)) {
                    val rad = Math.toRadians(deg.toDouble())
                    drawLine(
                        color = Color(0xFFFEF9C3),
                        start = lemonCenter,
                        end = Offset(
                            lemonCenter.x + kotlin.math.cos(rad).toFloat() * 3.4f * u,
                            lemonCenter.y + kotlin.math.sin(rad).toFloat() * 3.4f * u,
                        ),
                        strokeWidth = 0.7f * u,
                    )
                }
                // 瓶身左侧细高光
                drawLine(Color.White.copy(alpha = 0.35f), Offset(11.3f * u, 12.2f * u), Offset(11.3f * u, 26.8f * u), 1.0f * u, StrokeCap.Round)
            }

            // 瑞幸咖啡：深海蓝杯身 + 经典白盖 + 标志白鹿角剪影
            "sticker_luckin" -> {
                // 白色杯盖
                drawRoundRect(Color.White, Offset(8.5f * u, 4.2f * u), Size(15f * u, 3.0f * u), CornerRadius(1.4f * u, 1.4f * u))
                drawRoundRect(Color(0xFFE2E8F0), Offset(7.4f * u, 6.8f * u), Size(17.2f * u, 2.2f * u), CornerRadius(1.1f * u, 1.1f * u))
                // 深蓝杯身
                val cup = Path().apply {
                    moveTo(8.4f * u, 9.0f * u)
                    lineTo(23.6f * u, 9.0f * u)
                    lineTo(21.2f * u, 29.2f * u)
                    lineTo(10.8f * u, 29.2f * u)
                    close()
                }
                drawPath(cup, color = Color(0xFF1E3A8A))
                // 白色标志圆与鹿角剪影
                drawCircle(Color.White, radius = 5.0f * u, center = Offset(16f * u, 18.8f * u))
                val deerStroke = Stroke(width = 1.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val antlers = Path().apply {
                    moveTo(16f * u, 21.8f * u)
                    lineTo(16f * u, 17.8f * u)
                    moveTo(16f * u, 18.5f * u)
                    lineTo(13.2f * u, 16.0f * u)
                    lineTo(13.0f * u, 14.6f * u)
                    moveTo(16f * u, 18.5f * u)
                    lineTo(18.8f * u, 16.0f * u)
                    lineTo(19.0f * u, 14.6f * u)
                }
                drawPath(antlers, color = Color(0xFF1E3A8A), style = deerStroke)
            }

            // 珍珠奶茶：焦糖奶茶杯 + 绵密奶盖 + 黑糖珍珠 + 粗吸管
            "sticker_bubble_tea" -> {
                // 斜插粗吸管
                drawLine(Color(0xFF7C3AED), Offset(18.5f * u, 2.5f * u), Offset(16.2f * u, 11f * u), 2.8f * u, StrokeCap.Round)
                // 杯体（温暖奶茶色）
                val cup = Path().apply {
                    moveTo(8.2f * u, 9.5f * u)
                    lineTo(23.8f * u, 9.5f * u)
                    lineTo(21.4f * u, 29.0f * u)
                    lineTo(10.6f * u, 29.0f * u)
                    close()
                }
                drawPath(cup, color = Color(0xFFD99B66))
                // 顶部奶盖波浪
                val foam = Path().apply {
                    moveTo(8.2f * u, 9.5f * u)
                    lineTo(23.8f * u, 9.5f * u)
                    lineTo(23.2f * u, 14.5f * u)
                    cubicTo(20.5f * u, 16.5f * u, 17.8f * u, 13.0f * u, 15.5f * u, 15.2f * u)
                    cubicTo(13.0f * u, 17.0f * u, 10.5f * u, 13.5f * u, 8.8f * u, 14.5f * u)
                    close()
                }
                drawPath(foam, color = Color(0xFFFFFBEB))
                drawRoundRect(Color(0xFFFDE68A), Offset(7.2f * u, 8.2f * u), Size(17.6f * u, 2.2f * u), CornerRadius(1.1f * u, 1.1f * u))
                // 底部 Q 弹黑糖珍珠
                listOf(
                    Offset(12.6f * u, 26.2f * u),
                    Offset(16.0f * u, 26.8f * u),
                    Offset(19.3f * u, 26.0f * u),
                    Offset(14.3f * u, 23.4f * u),
                    Offset(17.8f * u, 23.6f * u),
                ).forEach { c ->
                    drawCircle(Color(0xFF3E2723), radius = 1.65f * u, center = c)
                }
            }

            // 喜茶 / 多肉果茶：葡萄紫渐变杯 + 厚芝士奶盖 + 鲜果粒
            "sticker_heytea" -> {
                drawLine(Color(0xFF1F2937), Offset(18.0f * u, 2.5f * u), Offset(16.2f * u, 10.2f * u), 2.4f * u, StrokeCap.Round)
                val cup = Path().apply {
                    moveTo(8.4f * u, 9.4f * u)
                    lineTo(23.6f * u, 9.4f * u)
                    lineTo(21.4f * u, 29.0f * u)
                    lineTo(10.6f * u, 29.0f * u)
                    close()
                }
                drawPath(cup, color = Color(0xFF9333EA))
                val lowerFruit = Path().apply {
                    moveTo(9.8f * u, 21.5f * u)
                    lineTo(22.2f * u, 21.5f * u)
                    lineTo(21.4f * u, 29.0f * u)
                    lineTo(10.6f * u, 29.0f * u)
                    close()
                }
                drawPath(lowerFruit, color = Color(0xFF581C87))
                drawRoundRect(Color(0xFFFFFBEB), Offset(8.6f * u, 9.4f * u), Size(14.8f * u, 4.8f * u), CornerRadius(1.0f * u, 1.0f * u))
                drawRoundRect(Color(0xFFE5E7EB), Offset(7.4f * u, 8.2f * u), Size(17.2f * u, 2.0f * u), CornerRadius(1.0f * u, 1.0f * u))
                // 葡萄果肉点缀
                drawCircle(Color(0xFFC084FC), 1.5f * u, Offset(13.5f * u, 25.4f * u))
                drawCircle(Color(0xFFC084FC), 1.5f * u, Offset(17.8f * u, 26.2f * u))
                drawCircle(Color(0xFFE9D5FF), 1.2f * u, Offset(15.6f * u, 23.6f * u))
            }

            // 星巴克：经典白杯 + 牛皮纸防烫套 + 森绿圆徽
            "sticker_starbucks" -> {
                drawRoundRect(Color.White, Offset(8.6f * u, 4.2f * u), Size(14.8f * u, 3.0f * u), CornerRadius(1.3f * u, 1.3f * u))
                drawRoundRect(Color(0xFFE5E7EB), Offset(7.4f * u, 6.8f * u), Size(17.2f * u, 2.2f * u), CornerRadius(1.1f * u, 1.1f * u))
                val cup = Path().apply {
                    moveTo(8.6f * u, 9.0f * u)
                    lineTo(23.4f * u, 9.0f * u)
                    lineTo(21.0f * u, 29.2f * u)
                    lineTo(11.0f * u, 29.2f * u)
                    close()
                }
                drawPath(cup, color = Color(0xFFF8FAFC))
                val sleeve = Path().apply {
                    moveTo(9.3f * u, 13.8f * u)
                    lineTo(22.7f * u, 13.8f * u)
                    lineTo(21.8f * u, 23.8f * u)
                    lineTo(10.2f * u, 23.8f * u)
                    close()
                }
                drawPath(sleeve, color = Color(0xFFD6B58E))
                drawCircle(Color(0xFF00704A), radius = 4.2f * u, center = Offset(16f * u, 18.8f * u))
                drawCircle(Color.White, radius = 1.6f * u, center = Offset(16f * u, 18.8f * u))
            }

            // 可口可乐：经典红罐 + 银顶 + 灵动白丝带
            "sticker_cola" -> {
                drawRoundRect(Color(0xFFCBD5E1), Offset(10.2f * u, 3.6f * u), Size(11.6f * u, 2.6f * u), CornerRadius(1.2f * u, 1.2f * u))
                drawRoundRect(Color(0xFFDC2626), Offset(9.0f * u, 5.8f * u), Size(14.0f * u, 23.2f * u), CornerRadius(3.0f * u, 3.0f * u))
                val wave = Path().apply {
                    moveTo(9.2f * u, 18.8f * u)
                    cubicTo(13.0f * u, 14.5f * u, 19.0f * u, 22.0f * u, 22.8f * u, 16.0f * u)
                }
                drawPath(wave, color = Color.White, style = Stroke(width = 2.2f * u, cap = StrokeCap.Round))
                drawLine(Color.White.copy(alpha = 0.35f), Offset(11.4f * u, 8.2f * u), Offset(11.4f * u, 26.2f * u), 1.2f * u, StrokeCap.Round)
            }

            // 牛肉面：陶土大碗 + 暖汤面条 + 太阳蛋 + 筷子
            "sticker_noodle" -> {
                drawLine(Color(0xFF78350F), Offset(16f * u, 6f * u), Offset(27f * u, 3.2f * u), 1.5f * u, StrokeCap.Round)
                drawLine(Color(0xFF78350F), Offset(16f * u, 8.8f * u), Offset(27.5f * u, 6.8f * u), 1.5f * u, StrokeCap.Round)
                // 碗口热汤与面
                drawOval(Color(0xFFF59E0B), topLeft = Offset(5.2f * u, 11.5f * u), size = Size(21.6f * u, 8.4f * u))
                // 煎蛋
                drawCircle(Color.White, 3.2f * u, Offset(12.2f * u, 15.0f * u))
                drawCircle(Color(0xFFF97316), 1.6f * u, Offset(12.2f * u, 15.0f * u))
                // 葱花
                drawCircle(Color(0xFF22C55E), 1.1f * u, Offset(19.5f * u, 14.4f * u))
                drawCircle(Color(0xFF16A34A), 1.0f * u, Offset(17.2f * u, 16.0f * u))
                // 暖陶碗身
                val bowl = Path().apply {
                    moveTo(4.8f * u, 15.5f * u)
                    lineTo(27.2f * u, 15.5f * u)
                    cubicTo(26.6f * u, 24.8f * u, 22.0f * u, 28.4f * u, 16.0f * u, 28.4f * u)
                    cubicTo(10.0f * u, 28.4f * u, 5.4f * u, 24.8f * u, 4.8f * u, 15.5f * u)
                    close()
                }
                drawPath(bowl, color = Color(0xFFC2410C))
                drawRoundRect(Color(0xFF9A3412), Offset(11.4f * u, 27.2f * u), Size(9.2f * u, 2.2f * u), CornerRadius(1.0f * u, 1.0f * u))
            }

            // 火锅：俯视红白鸳鸯锅
            "sticker_hotpot" -> {
                // 双锅耳
                drawCircle(Color(0xFF475569), 3.0f * u, Offset(4.4f * u, 16f * u))
                drawCircle(Color(0xFF475569), 3.0f * u, Offset(27.6f * u, 16f * u))
                // 金属外圈
                drawCircle(Color(0xFF64748B), 12.2f * u, Offset(16f * u, 16f * u))
                // 左半红油辣锅
                drawArc(Color(0xFFDC2626), 90f, 180f, true, Offset(5.6f * u, 5.6f * u), Size(20.8f * u, 20.8f * u))
                // 右半菌汤清锅
                drawArc(Color(0xFFFEF3C7), -90f, 180f, true, Offset(5.6f * u, 5.6f * u), Size(20.8f * u, 20.8f * u))
                // S 形隔板
                val divider = Path().apply {
                    moveTo(16f * u, 5.6f * u)
                    cubicTo(19.5f * u, 10.5f * u, 12.5f * u, 21.5f * u, 16f * u, 26.4f * u)
                }
                drawPath(divider, color = Color(0xFF94A3B8), style = Stroke(1.6f * u, cap = StrokeCap.Round))
                // 辣椒与枸杞葱段
                drawCircle(Color(0xFFFCA5A5), 1.4f * u, Offset(11.2f * u, 13.5f * u))
                drawCircle(Color(0xFFEF4444), 1.3f * u, Offset(20.5f * u, 17.5f * u))
                drawCircle(Color(0xFF22C55E), 1.3f * u, Offset(20.2f * u, 12.6f * u))
            }

            // 汉堡快餐
            "sticker_burger" -> {
                // 顶部芝麻面包
                drawArc(Color(0xFFF59E0B), 180f, 180f, true, Offset(4.8f * u, 5.4f * u), Size(22.4f * u, 16.5f * u))
                drawCircle(Color(0xFFFEF3C7), 0.8f * u, Offset(12.2f * u, 9.8f * u))
                drawCircle(Color(0xFFFEF3C7), 0.8f * u, Offset(16.0f * u, 8.6f * u))
                drawCircle(Color(0xFFFEF3C7), 0.8f * u, Offset(19.8f * u, 10.0f * u))
                // 生菜
                drawRoundRect(Color(0xFF22C55E), Offset(4.2f * u, 14.0f * u), Size(23.6f * u, 3.0f * u), CornerRadius(1.5f * u, 1.5f * u))
                // 芝士片
                drawRoundRect(Color(0xFFFACC15), Offset(5.2f * u, 16.8f * u), Size(21.6f * u, 2.4f * u), CornerRadius(1.0f * u, 1.0f * u))
                // 肉饼
                drawRoundRect(Color(0xFF78350F), Offset(4.8f * u, 19.0f * u), Size(22.4f * u, 4.0f * u), CornerRadius(2.0f * u, 2.0f * u))
                // 底部面包
                drawRoundRect(Color(0xFFD97706), Offset(5.6f * u, 23.0f * u), Size(20.8f * u, 4.2f * u), CornerRadius(2.0f * u, 2.0f * u))
            }

            // 轻食沙拉
            "sticker_salad" -> {
                drawCircle(Color(0xFF22C55E), 5.0f * u, Offset(11.4f * u, 13.8f * u))
                drawCircle(Color(0xFF16A34A), 5.2f * u, Offset(17.5f * u, 12.6f * u))
                drawCircle(Color(0xFF84CC16), 4.6f * u, Offset(21.4f * u, 14.8f * u))
                drawCircle(Color(0xFFEF4444), 2.1f * u, Offset(13.5f * u, 12.0f * u))
                drawCircle(Color(0xFFFACC15), 1.9f * u, Offset(19.6f * u, 13.0f * u))
                val bowl = Path().apply {
                    moveTo(4.6f * u, 16.2f * u)
                    lineTo(27.4f * u, 16.2f * u)
                    cubicTo(26.5f * u, 25.0f * u, 22.0f * u, 28.4f * u, 16.0f * u, 28.4f * u)
                    cubicTo(10.0f * u, 28.4f * u, 5.5f * u, 25.0f * u, 4.6f * u, 16.2f * u)
                    close()
                }
                drawPath(bowl, color = Color(0xFFF1F5F9))
                drawLine(Color(0xFF0D9488), Offset(7.2f * u, 19.8f * u), Offset(24.8f * u, 19.8f * u), 1.8f * u, StrokeCap.Round)
            }

            // 地铁
            "sticker_subway" -> {
                drawRoundRect(Color(0xFF2563EB), Offset(6.6f * u, 4.2f * u), Size(18.8f * u, 20.6f * u), CornerRadius(4.5f * u, 4.5f * u))
                drawRoundRect(Color(0xFFBAE6FD), Offset(9.0f * u, 7.6f * u), Size(14.0f * u, 8.2f * u), CornerRadius(2.2f * u, 2.2f * u))
                drawCircle(Color(0xFFFEF08A), 1.8f * u, Offset(11.0f * u, 20.4f * u))
                drawCircle(Color(0xFFFEF08A), 1.8f * u, Offset(21.0f * u, 20.4f * u))
                drawLine(Color(0xFF64748B), Offset(10.8f * u, 25.0f * u), Offset(8.4f * u, 29.2f * u), 2.0f * u, StrokeCap.Round)
                drawLine(Color(0xFF64748B), Offset(21.2f * u, 25.0f * u), Offset(23.6f * u, 29.2f * u), 2.0f * u, StrokeCap.Round)
            }

            // 打车
            "sticker_taxi" -> {
                drawRoundRect(Color(0xFF1F2937), Offset(12.4f * u, 5.2f * u), Size(7.2f * u, 3.0f * u), CornerRadius(1.2f * u, 1.2f * u))
                val roof = Path().apply {
                    moveTo(9.2f * u, 8.2f * u)
                    lineTo(22.8f * u, 8.2f * u)
                    lineTo(25.6f * u, 15.2f * u)
                    lineTo(6.4f * u, 15.2f * u)
                    close()
                }
                drawPath(roof, color = Color(0xFFFACC15))
                val glass = Path().apply {
                    moveTo(10.6f * u, 9.8f * u)
                    lineTo(21.4f * u, 9.8f * u)
                    lineTo(23.2f * u, 14.4f * u)
                    lineTo(8.8f * u, 14.4f * u)
                    close()
                }
                drawPath(glass, color = Color(0xFF334155))
                drawRoundRect(Color(0xFFEAB308), Offset(4.4f * u, 14.8f * u), Size(23.2f * u, 8.8f * u), CornerRadius(3.0f * u, 3.0f * u))
                drawCircle(Color.White, 1.8f * u, Offset(8.6f * u, 19.2f * u))
                drawCircle(Color.White, 1.8f * u, Offset(23.4f * u, 19.2f * u))
                drawRoundRect(Color(0xFF1E293B), Offset(6.4f * u, 23.0f * u), Size(4.2f * u, 3.6f * u), CornerRadius(1.2f * u, 1.2f * u))
                drawRoundRect(Color(0xFF1E293B), Offset(21.4f * u, 23.0f * u), Size(4.2f * u, 3.6f * u), CornerRadius(1.2f * u, 1.2f * u))
            }

            // 单车
            "sticker_bike" -> {
                val wheelStroke = Stroke(2.2f * u)
                drawCircle(Color(0xFF0D9488), 4.8f * u, Offset(8.8f * u, 21.8f * u), style = wheelStroke)
                drawCircle(Color(0xFF0D9488), 4.8f * u, Offset(23.2f * u, 21.8f * u), style = wheelStroke)
                val frame = Path().apply {
                    moveTo(8.8f * u, 21.8f * u)
                    lineTo(14.8f * u, 13.6f * u)
                    lineTo(21.4f * u, 13.6f * u)
                    lineTo(16.0f * u, 21.8f * u)
                    close()
                    moveTo(23.2f * u, 21.8f * u)
                    lineTo(20.6f * u, 10.6f * u)
                    lineTo(23.8f * u, 10.6f * u)
                }
                drawPath(frame, color = Color(0xFF0F766E), style = Stroke(2.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            // 超市日用
            "sticker_mart" -> {
                drawRoundRect(Color(0xFF38BDF8), Offset(10.0f * u, 6.2f * u), Size(6.4f * u, 9.6f * u), CornerRadius(1.2f * u, 1.2f * u))
                drawCircle(Color(0xFF22C55E), 3.6f * u, Offset(20.0f * u, 10.8f * u))
                val basket = Path().apply {
                    moveTo(5.0f * u, 13.5f * u)
                    lineTo(27.0f * u, 13.5f * u)
                    lineTo(24.4f * u, 27.6f * u)
                    lineTo(7.6f * u, 27.6f * u)
                    close()
                }
                drawPath(basket, color = Color(0xFFEA580C))
                drawLine(Color.White.copy(alpha = 0.7f), Offset(11.6f * u, 16.5f * u), Offset(12.4f * u, 24.4f * u), 1.6f * u, StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.7f), Offset(16.0f * u, 16.5f * u), Offset(16.0f * u, 24.4f * u), 1.6f * u, StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.7f), Offset(20.4f * u, 16.5f * u), Offset(19.6f * u, 24.4f * u), 1.6f * u, StrokeCap.Round)
            }

            // 网购快递
            "sticker_parcel" -> {
                drawRoundRect(Color(0xFFD97706), Offset(5.4f * u, 7.2f * u), Size(21.2f * u, 19.6f * u), CornerRadius(3.2f * u, 3.2f * u))
                drawRoundRect(Color(0xFFF59E0B), Offset(5.4f * u, 7.2f * u), Size(21.2f * u, 6.8f * u), CornerRadius(3.2f * u, 3.2f * u))
                drawRect(Color(0xFFFEF3C7), topLeft = Offset(13.8f * u, 7.2f * u), size = Size(4.4f * u, 10.6f * u))
            }

            // 电影
            "sticker_movie" -> {
                drawRoundRect(Color(0xFF1E293B), Offset(5.0f * u, 11.4f * u), Size(22.0f * u, 15.8f * u), CornerRadius(2.8f * u, 2.8f * u))
                drawRoundRect(Color(0xFF334155), Offset(5.0f * u, 6.0f * u), Size(22.0f * u, 5.4f * u), CornerRadius(2.0f * u, 2.0f * u))
                for (x in listOf(8.5f, 14.5f, 20.5f)) {
                    drawLine(Color.White, Offset(x * u, 6.4f * u), Offset((x + 2.5f) * u, 11.0f * u), 2.0f * u, StrokeCap.Round)
                }
                val play = Path().apply {
                    moveTo(13.8f * u, 15.6f * u)
                    lineTo(20.2f * u, 19.2f * u)
                    lineTo(13.8f * u, 22.8f * u)
                    close()
                }
                drawPath(play, color = Color(0xFFEF4444))
            }

            // 游戏
            "sticker_game" -> {
                drawRoundRect(Color(0xFF4F46E5), Offset(4.2f * u, 9.6f * u), Size(23.6f * u, 13.8f * u), CornerRadius(6.8f * u, 6.8f * u))
                // 十字方向键
                drawLine(Color.White, Offset(10.6f * u, 13.6f * u), Offset(10.6f * u, 19.4f * u), 2.0f * u, StrokeCap.Round)
                drawLine(Color.White, Offset(7.7f * u, 16.5f * u), Offset(13.5f * u, 16.5f * u), 2.0f * u, StrokeCap.Round)
                // 彩色动作键
                drawCircle(Color(0xFFFACC15), 1.6f * u, Offset(20.2f * u, 14.8f * u))
                drawCircle(Color(0xFF34D399), 1.6f * u, Offset(23.2f * u, 17.8f * u))
            }

            // 鲜果切盘：清甜西瓜瓣 + 阳光橙片 + 蓝莓果粒
            "sticker_fruit_bowl" -> {
                // 翠绿西瓜外皮弧
                drawArc(Color(0xFF16A34A), 15f, 150f, true, Offset(4.6f * u, 6.6f * u), Size(22.8f * u, 21.0f * u))
                // 鲜红西瓜瓤
                drawArc(Color(0xFFEF4444), 18f, 144f, true, Offset(6.4f * u, 8.2f * u), Size(19.2f * u, 17.6f * u))
                // 西瓜籽
                drawCircle(Color(0xFF1E293B), 0.9f * u, Offset(13.0f * u, 18.6f * u))
                drawCircle(Color(0xFF1E293B), 0.9f * u, Offset(16.2f * u, 20.2f * u))
                drawCircle(Color(0xFF1E293B), 0.9f * u, Offset(19.2f * u, 18.4f * u))
                // 橙子瓣与蓝莓点缀
                drawCircle(Color(0xFFF59E0B), 4.2f * u, Offset(11.4f * u, 11.4f * u))
                drawCircle(Color(0xFFFEF3C7), 2.8f * u, Offset(11.4f * u, 11.4f * u))
                drawCircle(Color(0xFF3B82F6), 2.3f * u, Offset(20.6f * u, 12.2f * u))
            }

            // 烘焙甜点：草莓奶油纸杯蛋糕
            "sticker_bakery" -> {
                // 纸托底杯
                val cup = Path().apply {
                    moveTo(7.8f * u, 17.6f * u)
                    lineTo(24.2f * u, 17.6f * u)
                    lineTo(21.8f * u, 27.6f * u)
                    lineTo(10.2f * u, 27.6f * u)
                    close()
                }
                drawPath(cup, color = Color(0xFFD97706))
                drawLine(Color(0xFFFDE68A), Offset(12.2f * u, 19.2f * u), Offset(13.0f * u, 26.2f * u), 1.3f * u, StrokeCap.Round)
                drawLine(Color(0xFFFDE68A), Offset(16.0f * u, 19.2f * u), Offset(16.0f * u, 26.2f * u), 1.3f * u, StrokeCap.Round)
                drawLine(Color(0xFFFDE68A), Offset(19.8f * u, 19.2f * u), Offset(19.0f * u, 26.2f * u), 1.3f * u, StrokeCap.Round)
                // 绵密香草奶油顶
                drawCircle(Color(0xFFFFFBEB), 4.6f * u, Offset(11.4f * u, 15.6f * u))
                drawCircle(Color(0xFFFFFBEB), 4.6f * u, Offset(20.6f * u, 15.6f * u))
                drawCircle(Color(0xFFFEF3C7), 5.6f * u, Offset(16.0f * u, 13.6f * u))
                // 顶部鲜红草莓
                drawCircle(Color(0xFFEF4444), 2.8f * u, Offset(16.0f * u, 7.6f * u))
                drawLine(Color(0xFF16A34A), Offset(14.5f * u, 5.2f * u), Offset(17.5f * u, 5.2f * u), 1.4f * u, StrokeCap.Round)
            }

            // 早餐：元气太阳蛋 + 温热白瓷盘 + 金黄牛角吐司
            "sticker_breakfast" -> {
                // 底部浅蓝白餐盘
                drawCircle(Color(0xFFE2E8F0), 12.2f * u, Offset(16f * u, 16.5f * u))
                drawCircle(Color(0xFFF8FAFC), 10.4f * u, Offset(16f * u, 16.5f * u))
                // 焦香吐司片
                drawRoundRect(Color(0xFFD97706), Offset(7.2f * u, 8.6f * u), Size(11.6f * u, 11.6f * u), CornerRadius(3.0f * u, 3.0f * u))
                drawRoundRect(Color(0xFFFEF3C7), Offset(8.6f * u, 10.0f * u), Size(8.8f * u, 8.8f * u), CornerRadius(2.0f * u, 2.0f * u))
                // 滑嫩蛋白与亮黄蛋黄（右下叠放）
                drawCircle(Color.White, 6.2f * u, Offset(18.6f * u, 19.0f * u))
                drawCircle(Color(0xFFF59E0B), 3.3f * u, Offset(18.8f * u, 19.0f * u))
                drawCircle(Color(0xFFFEF08A), 1.1f * u, Offset(17.8f * u, 18.0f * u))
            }

            // 盖饭 / 便当：双格便当盒（白米饭配梅子 + 蔬菜 + 照烧肉）
            "sticker_bento" -> {
                drawRoundRect(Color(0xFF78350F), Offset(3.8f * u, 6.2f * u), Size(24.4f * u, 19.6f * u), CornerRadius(4.2f * u, 4.2f * u))
                drawRoundRect(Color(0xFF451A03), Offset(5.2f * u, 7.6f * u), Size(21.6f * u, 16.8f * u), CornerRadius(3.0f * u, 3.0f * u))
                // 左格白米饭 + 中心小红梅
                drawRoundRect(Color(0xFFFFFBEB), Offset(6.2f * u, 8.6f * u), Size(9.8f * u, 14.8f * u), CornerRadius(2.2f * u, 2.2f * u))
                drawCircle(Color(0xFFEF4444), 2.0f * u, Offset(11.1f * u, 16.0f * u))
                // 右上格鲜绿西兰花菜
                drawRoundRect(Color(0xFF22C55E), Offset(17.0f * u, 8.6f * u), Size(8.8f * u, 6.8f * u), CornerRadius(2.0f * u, 2.0f * u))
                drawCircle(Color(0xFF15803D), 1.6f * u, Offset(19.6f * u, 11.4f * u))
                drawCircle(Color(0xFF4ADE80), 1.5f * u, Offset(23.0f * u, 12.6f * u))
                // 右下格照烧鸡排/盖码
                drawRoundRect(Color(0xFFEA580C), Offset(17.0f * u, 16.4f * u), Size(8.8f * u, 7.0f * u), CornerRadius(2.0f * u, 2.0f * u))
                drawLine(Color(0xFFFEF08A), Offset(18.6f * u, 18.8f * u), Offset(24.2f * u, 18.8f * u), 1.2f * u, StrokeCap.Round)
                drawLine(Color(0xFFFEF08A), Offset(18.6f * u, 21.2f * u), Offset(24.2f * u, 21.2f * u), 1.2f * u, StrokeCap.Round)
            }

            // 食堂：经典不锈钢四格餐盘
            "sticker_canteen" -> {
                drawRoundRect(Color(0xFF94A3B8), Offset(3.4f * u, 6.4f * u), Size(25.2f * u, 19.2f * u), CornerRadius(4.0f * u, 4.0f * u))
                drawRoundRect(Color(0xFFCBD5E1), Offset(4.4f * u, 7.4f * u), Size(23.2f * u, 17.2f * u), CornerRadius(3.2f * u, 3.2f * u))
                // 上排三小菜格
                drawRoundRect(Color(0xFFF97316), Offset(5.8f * u, 8.8f * u), Size(6.2f * u, 5.6f * u), CornerRadius(1.6f * u, 1.6f * u))
                drawRoundRect(Color(0xFF22C55E), Offset(12.9f * u, 8.8f * u), Size(6.2f * u, 5.6f * u), CornerRadius(1.6f * u, 1.6f * u))
                drawRoundRect(Color(0xFFEAB308), Offset(20.0f * u, 8.8f * u), Size(6.2f * u, 5.6f * u), CornerRadius(1.6f * u, 1.6f * u))
                // 下排主食大格（雪白米饭）+ 右下汤碗格
                drawRoundRect(Color.White, Offset(5.8f * u, 15.6f * u), Size(13.2f * u, 7.6f * u), CornerRadius(2.0f * u, 2.0f * u))
                drawCircle(Color(0xFFF59E0B), 3.4f * u, Offset(23.0f * u, 19.4f * u))
                drawCircle(Color(0xFFFEF3C7), 2.3f * u, Offset(23.0f * u, 19.4f * u))
            }

            // 烧烤：交叉焦香炭火肉串
            "sticker_bbq" -> {
                // 两根交叉竹签
                drawLine(Color(0xFFD97706), Offset(5.4f * u, 26.6f * u), Offset(25.4f * u, 6.6f * u), 1.6f * u, StrokeCap.Round)
                drawLine(Color(0xFFD97706), Offset(26.6f * u, 26.6f * u), Offset(6.6f * u, 6.6f * u), 1.6f * u, StrokeCap.Round)
                // 左串肉块与青椒
                drawCircle(Color(0xFF9A3412), 3.2f * u, Offset(11.4f * u, 11.4f * u))
                drawCircle(Color(0xFF16A34A), 2.4f * u, Offset(16.0f * u, 16.0f * u))
                drawCircle(Color(0xFFB45309), 3.2f * u, Offset(20.6f * u, 20.6f * u))
                // 右串焦香肉块与小番茄
                drawCircle(Color(0xFFB45309), 3.2f * u, Offset(20.6f * u, 11.4f * u))
                drawCircle(Color(0xFFEF4444), 2.4f * u, Offset(11.4f * u, 20.6f * u))
                // 孜然辣椒颗粒点缀
                drawCircle(Color(0xFFFDE047), 0.9f * u, Offset(10.6f * u, 10.6f * u))
                drawCircle(Color(0xFFFDE047), 0.9f * u, Offset(21.2f * u, 10.8f * u))
                drawCircle(Color(0xFFFEF08A), 0.9f * u, Offset(21.0f * u, 20.0f * u))
            }

            // 麻辣烫：红油大碗 + 鱼丸、脆藕与鲜菜
            "sticker_malatang" -> {
                // 红油热汤面
                drawOval(Color(0xFFDC2626), topLeft = Offset(4.8f * u, 9.2f * u), size = Size(22.4f * u, 9.6f * u))
                // 丰富食材（鱼丸、蔬菜、玉米段、辣椒）
                drawCircle(Color(0xFFFEF3C7), 2.6f * u, Offset(11.2f * u, 13.0f * u))
                drawCircle(Color(0xFF22C55E), 2.8f * u, Offset(16.6f * u, 11.6f * u))
                drawCircle(Color(0xFFFACC15), 2.3f * u, Offset(21.2f * u, 13.4f * u))
                drawCircle(Color(0xFFFCA5A5), 1.7f * u, Offset(15.2f * u, 15.0f * u))
                // 深黑釉面大碗
                val bowl = Path().apply {
                    moveTo(4.6f * u, 14.4f * u)
                    lineTo(27.4f * u, 14.4f * u)
                    cubicTo(26.6f * u, 24.4f * u, 22.0f * u, 28.2f * u, 16.0f * u, 28.2f * u)
                    cubicTo(10.0f * u, 28.2f * u, 5.4f * u, 24.4f * u, 4.6f * u, 14.4f * u)
                    close()
                }
                drawPath(bowl, color = Color(0xFF1E293B))
                drawLine(Color(0xFFEF4444), Offset(8.6f * u, 18.8f * u), Offset(23.4f * u, 18.8f * u), 1.8f * u, StrokeCap.Round)
            }

            // 炒菜 / 下馆子：中式铁炒锅 + 鲜蔬肉丁 + 旺火
            "sticker_stirfry" -> {
                // 锅柄
                drawLine(Color(0xFF78350F), Offset(22.8f * u, 14.8f * u), Offset(29.0f * u, 12.2f * u), 2.8f * u, StrokeCap.Round)
                // 跃动翻炒食材
                drawCircle(Color(0xFF22C55E), 2.4f * u, Offset(10.4f * u, 11.8f * u))
                drawCircle(Color(0xFFEF4444), 2.1f * u, Offset(15.2f * u, 9.6f * u))
                drawCircle(Color(0xFFF59E0B), 2.2f * u, Offset(19.0f * u, 12.0f * u))
                // 黑色铁锅身
                val wok = Path().apply {
                    moveTo(4.2f * u, 15.0f * u)
                    lineTo(23.6f * u, 15.0f * u)
                    cubicTo(22.6f * u, 22.2f * u, 18.6f * u, 24.4f * u, 13.9f * u, 24.4f * u)
                    cubicTo(9.2f * u, 24.4f * u, 5.2f * u, 22.2f * u, 4.2f * u, 15.0f * u)
                    close()
                }
                drawPath(wok, color = Color(0xFF334155))
                // 锅底橙红旺火苗
                drawCircle(Color(0xFFEF4444), 2.0f * u, Offset(10.8f * u, 27.0f * u))
                drawCircle(Color(0xFFF97316), 2.4f * u, Offset(13.9f * u, 26.8f * u))
                drawCircle(Color(0xFFFACC15), 1.8f * u, Offset(17.0f * u, 27.0f * u))
            }

            // 日料 / 寿司：三文鱼握寿司 + 紫菜腰带
            "sticker_sushi" -> {
                // 底部洁白醋饭团
                drawRoundRect(Color(0xFFF8FAFC), Offset(5.6f * u, 15.4f * u), Size(20.8f * u, 10.2f * u), CornerRadius(4.6f * u, 4.6f * u))
                // 顶部鲜嫩三文鱼片
                val salmon = Path().apply {
                    moveTo(4.2f * u, 16.4f * u)
                    cubicTo(5.4f * u, 9.2f * u, 11.0f * u, 7.8f * u, 16.0f * u, 7.8f * u)
                    cubicTo(21.0f * u, 7.8f * u, 26.6f * u, 9.2f * u, 27.8f * u, 16.4f * u)
                    cubicTo(25.2f * u, 18.6f * u, 6.8f * u, 18.6f * u, 4.2f * u, 16.4f * u)
                    close()
                }
                drawPath(salmon, color = Color(0xFFFB7185))
                // 三文鱼油脂白纹
                drawLine(Color(0xFFFFE4E6), Offset(8.8f * u, 11.4f * u), Offset(11.6f * u, 15.4f * u), 1.4f * u, StrokeCap.Round)
                drawLine(Color(0xFFFFE4E6), Offset(19.6f * u, 10.6f * u), Offset(22.4f * u, 15.0f * u), 1.4f * u, StrokeCap.Round)
                // 中央墨黑海苔束带
                drawRoundRect(Color(0xFF1E293B), Offset(13.2f * u, 7.6f * u), Size(5.6f * u, 18.2f * u), CornerRadius(1.2f * u, 1.2f * u))
            }

            // 麦当劳：经典红底 + 金色双拱门 M
            "sticker_mcd" -> {
                drawRoundRect(Color(0xFFDA291C), Offset(3.4f * u, 3.4f * u), Size(25.2f * u, 25.2f * u), CornerRadius(6.6f * u, 6.6f * u))
                val arches = Path().apply {
                    moveTo(7.4f * u, 23.0f * u)
                    cubicTo(7.6f * u, 9.2f * u, 15.2f * u, 9.2f * u, 16.0f * u, 20.6f * u)
                    cubicTo(16.8f * u, 9.2f * u, 24.4f * u, 9.2f * u, 24.6f * u, 23.0f * u)
                }
                drawPath(
                    path = arches,
                    color = Color(0xFFFFC72C),
                    style = Stroke(width = 3.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            // 肯德基：经典红白竖条纹炸鸡桶 + 金黄脆鸡腿
            "sticker_kfc" -> {
                // 桶顶露出的金脆炸鸡腿
                drawCircle(Color(0xFFD97706), 4.2f * u, Offset(12.0f * u, 9.6f * u))
                drawCircle(Color(0xFFF59E0B), 4.4f * u, Offset(18.8f * u, 9.2f * u))
                drawCircle(Color(0xFFB45309), 3.4f * u, Offset(15.6f * u, 10.8f * u))
                // 红白条纹桶身
                val bucket = Path().apply {
                    moveTo(6.8f * u, 11.8f * u)
                    lineTo(25.2f * u, 11.8f * u)
                    lineTo(22.6f * u, 28.4f * u)
                    lineTo(9.4f * u, 28.4f * u)
                    close()
                }
                drawPath(bucket, color = Color.White)
                // 两侧红色竖条纹
                val leftStripe = Path().apply {
                    moveTo(6.8f * u, 11.8f * u)
                    lineTo(12.2f * u, 11.8f * u)
                    lineTo(13.2f * u, 28.4f * u)
                    lineTo(9.4f * u, 28.4f * u)
                    close()
                }
                val rightStripe = Path().apply {
                    moveTo(19.8f * u, 11.8f * u)
                    lineTo(25.2f * u, 11.8f * u)
                    lineTo(22.6f * u, 28.4f * u)
                    lineTo(18.8f * u, 28.4f * u)
                    close()
                }
                drawPath(leftStripe, color = Color(0xFFDC2626))
                drawPath(rightStripe, color = Color(0xFFDC2626))
                // 桶口红边与中心黑色徽标点
                drawRoundRect(Color(0xFFB91C1C), Offset(6.0f * u, 10.6f * u), Size(20.0f * u, 2.4f * u), CornerRadius(1.2f * u, 1.2f * u))
                drawCircle(Color(0xFF1F2937), 2.4f * u, Offset(16.0f * u, 20.2f * u))
            }

            // 海底捞：标志正红圆牌 + 白色 Hi 徽标
            "sticker_haidilao" -> {
                drawCircle(Color(0xFFE11D48), 12.8f * u, Offset(16f * u, 16f * u))
                val stroke = Stroke(width = 2.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                // 白色字母 H
                drawLine(Color.White, Offset(9.4f * u, 10.2f * u), Offset(9.4f * u, 22.0f * u), 2.6f * u, StrokeCap.Round)
                drawLine(Color.White, Offset(16.6f * u, 10.2f * u), Offset(16.6f * u, 22.0f * u), 2.6f * u, StrokeCap.Round)
                drawLine(Color.White, Offset(9.4f * u, 16.0f * u), Offset(16.6f * u, 16.0f * u), 2.4f * u, StrokeCap.Round)
                // 白色字母 i + 标志辣椒橙点
                drawLine(Color.White, Offset(21.8f * u, 14.6f * u), Offset(21.8f * u, 22.0f * u), 2.5f * u, StrokeCap.Round)
                drawCircle(Color(0xFFFDE047), 1.8f * u, Offset(21.8f * u, 10.6f * u))
                // 底部微笑弧线
                val smile = Path().apply {
                    moveTo(11.0f * u, 24.4f * u)
                    cubicTo(14.0f * u, 26.6f * u, 18.0f * u, 26.6f * u, 21.0f * u, 24.4f * u)
                }
                drawPath(smile, color = Color.White.copy(alpha = 0.85f), style = Stroke(1.4f * u, cap = StrokeCap.Round))
            }

            // 饺子 / 馄饨：饱满元宝水饺 + 酱醋小碟
            "sticker_dumpling" -> {
                // 暖白饱满月牙水饺
                val dumpling = Path().apply {
                    moveTo(4.6f * u, 19.6f * u)
                    cubicTo(4.8f * u, 9.8f * u, 11.4f * u, 6.8f * u, 16.0f * u, 6.8f * u)
                    cubicTo(20.6f * u, 6.8f * u, 27.2f * u, 9.8f * u, 27.4f * u, 19.6f * u)
                    cubicTo(25.2f * u, 23.8f * u, 6.8f * u, 23.8f * u, 4.6f * u, 19.6f * u)
                    close()
                }
                drawPath(dumpling, color = Color(0xFFFFFBEB))
                drawPath(dumpling, color = Color(0xFFD97706), style = Stroke(1.4f * u, join = StrokeJoin.Round))
                // 顶部经典手捏褶皱
                drawLine(Color(0xFFD97706), Offset(11.6f * u, 8.6f * u), Offset(13.0f * u, 13.0f * u), 1.2f * u, StrokeCap.Round)
                drawLine(Color(0xFFD97706), Offset(16.0f * u, 7.6f * u), Offset(16.0f * u, 12.6f * u), 1.2f * u, StrokeCap.Round)
                drawLine(Color(0xFFD97706), Offset(20.4f * u, 8.6f * u), Offset(19.0f * u, 13.0f * u), 1.2f * u, StrokeCap.Round)
                // 右下酱醋小碟
                drawCircle(Color(0xFFE2E8F0), 4.4f * u, Offset(23.4f * u, 24.4f * u))
                drawCircle(Color(0xFF451A03), 3.0f * u, Offset(23.4f * u, 24.4f * u))
            }

            // 披萨：金黄芝士意式腊肠三角披萨片
            "sticker_pizza" -> {
                // 焦香外圈饼边
                val crust = Path().apply {
                    moveTo(5.6f * u, 8.4f * u)
                    cubicTo(12.2f * u, 4.2f * u, 19.8f * u, 4.2f * u, 26.4f * u, 8.4f * u)
                    lineTo(24.6f * u, 12.0f * u)
                    cubicTo(19.2f * u, 8.8f * u, 12.8f * u, 8.8f * u, 7.4f * u, 12.0f * u)
                    close()
                }
                drawPath(crust, color = Color(0xFFD97706))
                // 金黄芝士三角体
                val slice = Path().apply {
                    moveTo(7.2f * u, 11.4f * u)
                    cubicTo(12.8f * u, 8.4f * u, 19.2f * u, 8.4f * u, 24.8f * u, 11.4f * u)
                    lineTo(16.0f * u, 28.4f * u)
                    close()
                }
                drawPath(slice, color = Color(0xFFFACC15))
                // 意式腊肠切片与罗勒绿叶
                drawCircle(Color(0xFFDC2626), 2.4f * u, Offset(13.2f * u, 14.4f * u))
                drawCircle(Color(0xFFDC2626), 2.3f * u, Offset(19.2f * u, 15.2f * u))
                drawCircle(Color(0xFFDC2626), 2.1f * u, Offset(15.8f * u, 21.4f * u))
                drawCircle(Color(0xFF16A34A), 1.3f * u, Offset(16.2f * u, 12.6f * u))
                drawCircle(Color(0xFF16A34A), 1.2f * u, Offset(13.6f * u, 18.8f * u))
            }

            else -> {
                drawCircle(Color(0xFF0D9488), radius = 10f * u, center = Offset(16f * u, 16f * u))
            }
        }
    }
}
