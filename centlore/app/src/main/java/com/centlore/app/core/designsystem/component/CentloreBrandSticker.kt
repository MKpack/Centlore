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
    // 餐饮（饮食内容在前，品牌在后）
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
    BrandStickerPreset("sticker_dumpling", "饺子", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_flatbread", "饼", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_pizza", "披萨", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_mcd", "麦当劳", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_kfc", "肯德基", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_burgerking", "汉堡王", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_wallace", "华莱士", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_tastien", "塔斯汀", FlowerSemanticTone.DINING),
    BrandStickerPreset("sticker_haidilao", "海底捞", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_burger", "汉堡", FlowerSemanticTone.SHOPPING_AMBER),
    // 饮品（饮品内容在前，品牌在后）
    BrandStickerPreset("sticker_coffee_generic", "咖啡", FlowerSemanticTone.DINING),
    BrandStickerPreset("sticker_bubble_tea", "奶茶", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_sparkling_water", "气泡水", FlowerSemanticTone.TRANSIT),
    BrandStickerPreset("sticker_electrolyte", "电解质", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_cola", "可口可乐", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_pepsi", "百事可乐", FlowerSemanticTone.TRANSIT),
    BrandStickerPreset("sticker_ksf_iced_tea", "冰红茶", FlowerSemanticTone.DINING),
    BrandStickerPreset("sticker_luckin", "瑞幸", FlowerSemanticTone.TRANSIT),
    BrandStickerPreset("sticker_starbucks", "星巴克", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_cotti", "库迪", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_heytea", "喜茶", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_alittle", "一点点", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_mixue", "蜜雪", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_guming", "古茗", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_chabaidao", "茶百道", FlowerSemanticTone.TRANSIT),
    // 零食（品类在前，超市在后）
    BrandStickerPreset("sticker_fruit_bowl", "鲜果", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_bakery", "甜点", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_chips", "薯片", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_nuts", "坚果", FlowerSemanticTone.DINING),
    BrandStickerPreset("sticker_candy", "糖果", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_spicy_snack", "辣条", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_icecream", "冰淇淋", FlowerSemanticTone.TRANSIT),
    BrandStickerPreset("sticker_cookie", "饼干", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_haoxianglai", "好想来", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_zhaoyiming", "赵一鸣", FlowerSemanticTone.FITNESS_BANK),
    // 交通
    BrandStickerPreset("sticker_subway", "地铁", FlowerSemanticTone.TRANSIT),
    BrandStickerPreset("sticker_bus", "公交", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_taxi", "打车", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_bike", "单车", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_hsr", "高铁", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_train", "火车", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_flight", "飞机", FlowerSemanticTone.TRANSIT),
    BrandStickerPreset("sticker_ship", "船舶", FlowerSemanticTone.TRANSIT),
    // 购物
    BrandStickerPreset("sticker_mart", "超市", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_parcel", "快递", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_jd", "京东", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_taobao", "淘宝", FlowerSemanticTone.DINING),
    BrandStickerPreset("sticker_pdd", "拼多多", FlowerSemanticTone.FITNESS_BANK),
    // 运动
    BrandStickerPreset("sticker_football", "足球", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_basketball", "篮球", FlowerSemanticTone.DINING),
    BrandStickerPreset("sticker_badminton", "羽毛球", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_pingpong", "乒乓球", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_swimming", "游泳", FlowerSemanticTone.TRANSIT),
    BrandStickerPreset("sticker_running", "跑步", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_gym", "健身房", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_cycling", "骑行", FlowerSemanticTone.SHOPPING_AMBER),
    // 娱乐
    BrandStickerPreset("sticker_movie", "电影", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_game", "游戏", FlowerSemanticTone.TRANSIT),
    // 厨房物品
    BrandStickerPreset("sticker_pantry_staples", "柴米油盐", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_fresh_produce", "生鲜蔬果", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_meat_egg", "肉蛋奶", FlowerSemanticTone.DINING),
    BrandStickerPreset("sticker_seasoning", "调味干货", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_cookware", "厨具餐具", FlowerSemanticTone.PRIMARY_CONTAINER),
    // 生活用品
    BrandStickerPreset("sticker_skincare", "护肤用品", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_toiletries", "洗护清洁", FlowerSemanticTone.TRANSIT),
    BrandStickerPreset("sticker_tissue_clean", "纸巾家清", FlowerSemanticTone.SALAD_WECHAT),
    BrandStickerPreset("sticker_cosmetics", "个护美妆", FlowerSemanticTone.FITNESS_BANK),
    BrandStickerPreset("sticker_storage", "收纳日杂", FlowerSemanticTone.SHOPPING_AMBER),
    // 生活缴费
    BrandStickerPreset("sticker_rent", "房租", FlowerSemanticTone.DINING),
    BrandStickerPreset("sticker_water_elec_gas", "水电燃气", FlowerSemanticTone.SHOPPING_AMBER),
    BrandStickerPreset("sticker_property_fee", "物业停车", FlowerSemanticTone.PRIMARY_CONTAINER),
    BrandStickerPreset("sticker_telecom", "话费宽带", FlowerSemanticTone.TRANSIT),
    BrandStickerPreset("sticker_subscription", "会员订阅", FlowerSemanticTone.SALAD_WECHAT),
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

            // 肯德基（重新设计）：经典红白竖条徽章 + 极简上校黑框眼镜、胡须与经典黑蝴蝶结剪影
            "sticker_kfc" -> {
                // 经典红白三竖条圆角徽章
                drawRoundRect(Color(0xFFE4002B), Offset(3.4f * u, 3.4f * u), Size(25.2f * u, 25.2f * u), CornerRadius(6.4f * u, 6.4f * u))
                // 中央洁白竖面板
                drawRect(Color.White, topLeft = Offset(9.2f * u, 3.4f * u), size = Size(13.6f * u, 25.2f * u))
                // 顶部银白发丝轮廓
                drawArc(Color(0xFF1F2937), 195f, 150f, false, Offset(10.6f * u, 5.4f * u), Size(10.8f * u, 7.0f * u), style = Stroke(1.6f * u, cap = StrokeCap.Round))
                // 标志黑框眼镜（双框 + 鼻梁）
                drawRoundRect(Color(0xFF111827), Offset(10.6f * u, 10.6f * u), Size(4.6f * u, 3.2f * u), CornerRadius(1.2f * u, 1.2f * u), style = Stroke(1.3f * u))
                drawRoundRect(Color(0xFF111827), Offset(16.8f * u, 10.6f * u), Size(4.6f * u, 3.2f * u), CornerRadius(1.2f * u, 1.2f * u), style = Stroke(1.3f * u))
                drawLine(Color(0xFF111827), Offset(15.2f * u, 12.1f * u), Offset(16.8f * u, 12.1f * u), 1.3f * u)
                // 微笑胡须与山羊胡
                val mustache = Path().apply {
                    moveTo(12.2f * u, 16.4f * u)
                    cubicTo(14.0f * u, 15.2f * u, 18.0f * u, 15.2f * u, 19.8f * u, 16.4f * u)
                }
                drawPath(mustache, color = Color(0xFF111827), style = Stroke(1.4f * u, cap = StrokeCap.Round))
                drawCircle(Color(0xFF111827), 1.35f * u, Offset(16.0f * u, 18.4f * u))
                // 经典黑色斜丝带蝴蝶结
                val bow = Path().apply {
                    moveTo(16.0f * u, 21.8f * u)
                    lineTo(11.6f * u, 20.2f * u)
                    lineTo(12.2f * u, 24.4f * u)
                    close()
                    moveTo(16.0f * u, 21.8f * u)
                    lineTo(20.4f * u, 20.2f * u)
                    lineTo(19.8f * u, 24.4f * u)
                    close()
                }
                drawPath(bow, color = Color(0xFF111827))
                drawLine(Color(0xFF111827), Offset(15.0f * u, 22.8f * u), Offset(13.6f * u, 26.8f * u), 1.3f * u, StrokeCap.Round)
                drawLine(Color(0xFF111827), Offset(17.0f * u, 22.8f * u), Offset(18.4f * u, 26.8f * u), 1.3f * u, StrokeCap.Round)
            }

            // 汉堡王：标志暖橙双层汉堡包 + 鲜红核心夹层 + 皇家蓝弧形标带
            "sticker_burgerking" -> {
                // 标志皇家蓝外弧
                drawArc(
                    color = Color(0xFF0033A0),
                    startAngle = 115f,
                    sweepAngle = 225f,
                    useCenter = false,
                    topLeft = Offset(3.4f * u, 3.4f * u),
                    size = Size(25.2f * u, 25.2f * u),
                    style = Stroke(2.4f * u, cap = StrokeCap.Round),
                )
                // 顶部暖橙圆润汉堡面包
                drawArc(Color(0xFFF58220), 180f, 180f, true, Offset(6.8f * u, 6.8f * u), Size(18.4f * u, 12.0f * u))
                // 鲜红厚实中心标带（品牌红）
                drawRoundRect(Color(0xFFD62300), Offset(6.6f * u, 13.8f * u), Size(18.8f * u, 5.2f * u), CornerRadius(2.0f * u, 2.0f * u))
                // 内部明黄皇冠点缀
                val miniCrown = Path().apply {
                    moveTo(11.6f * u, 17.6f * u)
                    lineTo(12.2f * u, 15.0f * u)
                    lineTo(14.4f * u, 16.4f * u)
                    lineTo(16.0f * u, 14.6f * u)
                    lineTo(17.6f * u, 16.4f * u)
                    lineTo(19.8f * u, 15.0f * u)
                    lineTo(20.4f * u, 17.6f * u)
                    close()
                }
                drawPath(miniCrown, color = Color(0xFFFFD100))
                // 底部暖橙面包底
                drawRoundRect(Color(0xFFF58220), Offset(7.4f * u, 20.0f * u), Size(17.2f * u, 4.6f * u), CornerRadius(2.3f * u, 2.3f * u))
            }

            // 华莱士：标志鲜红圆牌 + 金色皇冠 + 醒目白色 W 徽记
            "sticker_wallace" -> {
                drawCircle(Color(0xFFDC2626), 12.8f * u, Offset(16f * u, 16f * u))
                drawCircle(Color(0xFFFDE047), 11.4f * u, Offset(16f * u, 16f * u), style = Stroke(1.3f * u))
                // 顶部金色小皇冠
                val crown = Path().apply {
                    moveTo(11.2f * u, 11.8f * u)
                    lineTo(12.0f * u, 7.8f * u)
                    lineTo(14.5f * u, 9.8f * u)
                    lineTo(16.0f * u, 7.2f * u)
                    lineTo(17.5f * u, 9.8f * u)
                    lineTo(20.0f * u, 7.8f * u)
                    lineTo(20.8f * u, 11.8f * u)
                    close()
                }
                drawPath(crown, color = Color(0xFFFACC15))
                // 醒目白色 W 字母徽记
                val wPath = Path().apply {
                    moveTo(9.2f * u, 14.2f * u)
                    lineTo(12.2f * u, 22.8f * u)
                    lineTo(16.0f * u, 16.4f * u)
                    lineTo(19.8f * u, 22.8f * u)
                    lineTo(22.8f * u, 14.2f * u)
                }
                drawPath(wPath, color = Color.White, style = Stroke(2.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            // 塔斯汀：中国汉堡标志正红国潮圆牌 + 金框 + 手擀醒狮汉堡剪影
            "sticker_tastien" -> {
                drawRoundRect(Color(0xFFC8102E), Offset(3.4f * u, 3.4f * u), Size(25.2f * u, 25.2f * u), CornerRadius(7.0f * u, 7.0f * u))
                drawRoundRect(Color(0xFFFDE047), Offset(5.4f * u, 5.4f * u), Size(21.2f * u, 21.2f * u), CornerRadius(5.2f * u, 5.2f * u), style = Stroke(1.2f * u))
                // 顶部暖金现烤面皮（带国潮芝麻点）
                drawArc(Color(0xFFFBBF24), 180f, 180f, true, Offset(8.0f * u, 8.2f * u), Size(16.0f * u, 11.2f * u))
                drawCircle(Color.White, 0.8f * u, Offset(13.2f * u, 11.2f * u))
                drawCircle(Color.White, 0.8f * u, Offset(16.0f * u, 10.2f * u))
                drawCircle(Color.White, 0.8f * u, Offset(18.8f * u, 11.2f * u))
                // 翠绿生菜波浪 + 鲜香烤肉夹心 + 金底饼
                drawRoundRect(Color(0xFF4ADE80), Offset(7.8f * u, 14.8f * u), Size(16.4f * u, 2.4f * u), CornerRadius(1.2f * u, 1.2f * u))
                drawRoundRect(Color(0xFF7C2D12), Offset(8.4f * u, 17.6f * u), Size(15.2f * u, 2.6f * u), CornerRadius(1.2f * u, 1.2f * u))
                drawRoundRect(Color(0xFFF59E0B), Offset(8.4f * u, 20.6f * u), Size(15.2f * u, 3.2f * u), CornerRadius(1.6f * u, 1.6f * u))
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

            // 饼：金黄酥脆葱油饼 / 煎饼（焦香饼边 + 切块纹路 + 翠绿葱花）
            "sticker_flatbread" -> {
                // 焦香外圈饼底
                drawCircle(Color(0xFFB45309), 12.2f * u, Offset(16.0f * u, 16.0f * u))
                // 酥脆金黄饼面
                drawCircle(Color(0xFFF59E0B), 10.6f * u, Offset(16.0f * u, 16.0f * u))
                drawCircle(Color(0xFFFCD34D), 8.2f * u, Offset(15.6f * u, 15.6f * u))
                // 烙烤焦糖纹与切分十字线
                drawLine(Color(0xFF92400E), Offset(7.2f * u, 16.0f * u), Offset(24.8f * u, 16.0f * u), 1.1f * u, StrokeCap.Round)
                drawLine(Color(0xFF92400E), Offset(16.0f * u, 7.2f * u), Offset(16.0f * u, 24.8f * u), 1.1f * u, StrokeCap.Round)
                // 烤焦斑点
                drawCircle(Color(0xFF9A3412), 1.6f * u, Offset(11.6f * u, 11.4f * u))
                drawCircle(Color(0xFF9A3412), 1.5f * u, Offset(20.6f * u, 19.8f * u))
                drawCircle(Color(0xFFB45309), 1.3f * u, Offset(19.8f * u, 11.2f * u))
                // 翠绿葱花与白芝麻点缀
                drawCircle(Color(0xFF16A34A), 1.4f * u, Offset(12.2f * u, 20.2f * u))
                drawCircle(Color(0xFF15803D), 1.2f * u, Offset(18.6f * u, 13.4f * u))
                drawCircle(Color(0xFF22C55E), 1.1f * u, Offset(13.8f * u, 13.8f * u))
                drawCircle(Color(0xFFFFFBEB), 0.8f * u, Offset(18.0f * u, 21.4f * u))
                drawCircle(Color(0xFFFFFBEB), 0.8f * u, Offset(10.6f * u, 18.2f * u))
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

            // 通用咖啡：暖白陶瓷杯 + 浓香拿铁 + 袅袅热气
            "sticker_coffee_generic" -> {
                // 袅袅热气
                drawLine(Color(0xFFB45309), Offset(11.5f * u, 5.0f * u), Offset(11.5f * u, 8.8f * u), 1.5f * u, StrokeCap.Round)
                drawLine(Color(0xFFB45309), Offset(15.5f * u, 4.0f * u), Offset(15.5f * u, 8.6f * u), 1.5f * u, StrokeCap.Round)
                // 右侧杯柄
                drawArc(Color(0xFF78350F), -75f, 150f, false, Offset(19.8f * u, 12.8f * u), Size(7.2f * u, 9.2f * u), style = Stroke(2.4f * u, cap = StrokeCap.Round))
                // 棕色陶瓷杯身
                drawRoundRect(Color(0xFF92400E), Offset(6.2f * u, 11.2f * u), Size(16.4f * u, 14.8f * u), CornerRadius(4.2f * u, 4.2f * u))
                // 顶部奶泡圈与爱心点缀
                drawOval(Color(0xFFFDE68A), Offset(7.4f * u, 11.8f * u), Size(14.0f * u, 3.6f * u))
                drawCircle(Color(0xFFFFFBEB), 2.4f * u, Offset(14.4f * u, 19.6f * u))
                drawLine(Color(0xFF78350F), Offset(5.2f * u, 27.6f * u), Offset(24.0f * u, 27.6f * u), 2.0f * u, StrokeCap.Round)
            }

            // 气泡水：冰蓝透明气泡瓶 + 跳跃气泡 + 青柠片
            "sticker_sparkling_water" -> {
                drawRoundRect(Color(0xFF0284C7), Offset(12.2f * u, 2.2f * u), Size(7.6f * u, 3.2f * u), CornerRadius(1.2f * u, 1.2f * u))
                drawRoundRect(Color(0xFF38BDF8), Offset(9.2f * u, 6.2f * u), Size(13.6f * u, 23.0f * u), CornerRadius(4.5f * u, 4.5f * u))
                drawRoundRect(Color(0xFFBAE6FD), Offset(10.8f * u, 10.6f * u), Size(10.4f * u, 14.8f * u), CornerRadius(2.4f * u, 2.4f * u))
                // 跳跃碳酸气泡
                drawCircle(Color.White, 1.9f * u, Offset(13.8f * u, 21.8f * u))
                drawCircle(Color.White, 1.5f * u, Offset(17.8f * u, 18.2f * u))
                drawCircle(Color.White, 1.3f * u, Offset(14.6f * u, 14.6f * u))
                drawCircle(Color.White, 1.0f * u, Offset(18.2f * u, 12.6f * u))
                // 右下青柠片
                drawCircle(Color(0xFF22C55E), 3.6f * u, Offset(21.2f * u, 23.8f * u))
                drawCircle(Color(0xFFBBF7D0), 2.3f * u, Offset(21.2f * u, 23.8f * u))
            }

            // 电解质水：活力青蓝运动瓶 + 醒目黄色闪电标志
            "sticker_electrolyte" -> {
                drawRoundRect(Color(0xFF2563EB), Offset(12.0f * u, 2.0f * u), Size(8.0f * u, 3.6f * u), CornerRadius(1.4f * u, 1.4f * u))
                drawRoundRect(Color(0xFF06B6D4), Offset(8.6f * u, 6.2f * u), Size(14.8f * u, 23.2f * u), CornerRadius(4.2f * u, 4.2f * u))
                drawRect(Color(0xFF0E7490), topLeft = Offset(8.6f * u, 12.2f * u), size = Size(14.8f * u, 10.6f * u))
                // 亮黄闪电能量符号
                val bolt = Path().apply {
                    moveTo(17.4f * u, 12.8f * u)
                    lineTo(12.4f * u, 18.2f * u)
                    lineTo(15.8f * u, 18.2f * u)
                    lineTo(14.4f * u, 22.4f * u)
                    lineTo(19.6f * u, 16.8f * u)
                    lineTo(16.2f * u, 16.8f * u)
                    close()
                }
                drawPath(bolt, color = Color(0xFFFDE047))
            }

            // 百事可乐：经典红白蓝波浪圆标
            "sticker_pepsi" -> {
                drawCircle(Color.White, 12.6f * u, Offset(16f * u, 16f * u))
                drawArc(Color(0xFFE32934), 192f, 162f, true, Offset(4.4f * u, 4.4f * u), Size(23.2f * u, 23.2f * u))
                drawArc(Color(0xFF004B93), 12f, 162f, true, Offset(4.4f * u, 4.4f * u), Size(23.2f * u, 23.2f * u))
                val wave = Path().apply {
                    moveTo(4.6f * u, 17.6f * u)
                    cubicTo(11.0f * u, 19.8f * u, 20.6f * u, 12.0f * u, 27.4f * u, 14.8f * u)
                }
                drawPath(wave, color = Color.White, style = Stroke(3.6f * u, cap = StrokeCap.Round))
            }

            // 库迪咖啡：标志红白咖啡杯 + 经典红领与双环结
            "sticker_cotti" -> {
                drawRoundRect(Color(0xFFD92027), Offset(8.4f * u, 4.2f * u), Size(15.2f * u, 3.0f * u), CornerRadius(1.3f * u, 1.3f * u))
                drawRoundRect(Color(0xFFB91C1C), Offset(7.2f * u, 6.8f * u), Size(17.6f * u, 2.2f * u), CornerRadius(1.1f * u, 1.1f * u))
                val cup = Path().apply {
                    moveTo(8.4f * u, 9.0f * u)
                    lineTo(23.6f * u, 9.0f * u)
                    lineTo(21.2f * u, 29.2f * u)
                    lineTo(10.8f * u, 29.2f * u)
                    close()
                }
                drawPath(cup, color = Color(0xFFFDF2F2))
                val band = Path().apply {
                    moveTo(9.2f * u, 13.4f * u)
                    lineTo(22.8f * u, 13.4f * u)
                    lineTo(21.8f * u, 23.6f * u)
                    lineTo(10.2f * u, 23.6f * u)
                    close()
                }
                drawPath(band, color = Color(0xFFD92027))
                drawCircle(Color.White, 2.8f * u, Offset(13.8f * u, 18.5f * u), style = Stroke(1.6f * u))
                drawCircle(Color.White, 2.8f * u, Offset(18.2f * u, 18.5f * u), style = Stroke(1.6f * u))
            }

            // 一点点：标志森林绿封口与吸管 + 暖奶茶杯 + 绿圈波点
            "sticker_alittle" -> {
                drawLine(Color(0xFF007B43), Offset(18.0f * u, 2.6f * u), Offset(16.2f * u, 9.8f * u), 2.4f * u, StrokeCap.Round)
                drawRoundRect(Color(0xFF007B43), Offset(7.4f * u, 8.4f * u), Size(17.2f * u, 2.8f * u), CornerRadius(1.3f * u, 1.3f * u))
                val cup = Path().apply {
                    moveTo(8.4f * u, 11.2f * u)
                    lineTo(23.6f * u, 11.2f * u)
                    lineTo(21.4f * u, 29.0f * u)
                    lineTo(10.6f * u, 29.0f * u)
                    close()
                }
                drawPath(cup, color = Color(0xFFFDE68A))
                drawCircle(Color(0xFF007B43), 4.2f * u, Offset(16.0f * u, 19.6f * u))
                drawCircle(Color.White, 1.4f * u, Offset(14.5f * u, 19.6f * u))
                drawCircle(Color.White, 1.0f * u, Offset(17.8f * u, 18.4f * u))
                drawCircle(Color.White, 1.0f * u, Offset(17.8f * u, 21.0f * u))
            }

            // 蜜雪冰城：标志雪王红圆牌 + 金皇冠可爱白雪人
            "sticker_mixue" -> {
                drawCircle(Color(0xFFE60012), 12.8f * u, Offset(16f * u, 16f * u))
                // 金色小皇冠
                val crown = Path().apply {
                    moveTo(12.2f * u, 10.6f * u)
                    lineTo(12.8f * u, 7.0f * u)
                    lineTo(14.8f * u, 8.8f * u)
                    lineTo(16.0f * u, 6.4f * u)
                    lineTo(17.2f * u, 8.8f * u)
                    lineTo(19.2f * u, 7.0f * u)
                    lineTo(19.8f * u, 10.6f * u)
                    close()
                }
                drawPath(crown, color = Color(0xFFFACC15))
                // 白雪人头部与圆肚
                drawCircle(Color.White, 5.2f * u, Offset(16.0f * u, 15.6f * u))
                drawOval(Color.White, Offset(9.8f * u, 19.8f * u), Size(12.4f * u, 7.4f * u))
                // 豆豆眼 + 红色围巾领
                drawCircle(Color(0xFF1F2937), 0.9f * u, Offset(14.2f * u, 14.8f * u))
                drawCircle(Color(0xFF1F2937), 0.9f * u, Offset(17.8f * u, 14.8f * u))
                drawCircle(Color(0xFFF97316), 1.0f * u, Offset(16.0f * u, 16.4f * u))
                drawRoundRect(Color(0xFFB91C1C), Offset(11.6f * u, 19.6f * u), Size(8.8f * u, 2.2f * u), CornerRadius(1.1f * u, 1.1f * u))
            }

            // 古茗：清新奶白茶杯 + 墨绿新中式徽标与茶叶片
            "sticker_guming" -> {
                drawLine(Color(0xFF14532D), Offset(18.0f * u, 2.6f * u), Offset(16.2f * u, 9.6f * u), 2.2f * u, StrokeCap.Round)
                drawRoundRect(Color(0xFFE5E7EB), Offset(7.4f * u, 8.4f * u), Size(17.2f * u, 2.4f * u), CornerRadius(1.1f * u, 1.1f * u))
                val cup = Path().apply {
                    moveTo(8.4f * u, 10.8f * u)
                    lineTo(23.6f * u, 10.8f * u)
                    lineTo(21.4f * u, 29.0f * u)
                    lineTo(10.6f * u, 29.0f * u)
                    close()
                }
                drawPath(cup, color = Color(0xFFFAF7F0))
                drawRoundRect(Color(0xFF14532D), Offset(11.2f * u, 14.6f * u), Size(9.6f * u, 9.6f * u), CornerRadius(2.6f * u, 2.6f * u))
                // 茶叶剪影
                val leaf = Path().apply {
                    moveTo(13.2f * u, 21.8f * u)
                    cubicTo(13.2f * u, 17.6f * u, 16.2f * u, 16.4f * u, 19.0f * u, 16.6f * u)
                    cubicTo(18.8f * u, 19.8f * u, 17.0f * u, 22.0f * u, 13.2f * u, 21.8f * u)
                    close()
                }
                drawPath(leaf, color = Color(0xFF86EFAC))
            }

            // 茶百道：招牌海盐蓝杯 + 可爱黑白大熊猫头像
            "sticker_chabaidao" -> {
                drawRoundRect(Color(0xFF2563EB), Offset(4.0f * u, 4.0f * u), Size(24.0f * u, 24.0f * u), CornerRadius(7.0f * u, 7.0f * u))
                // 熊猫双黑耳
                drawCircle(Color(0xFF111827), 2.8f * u, Offset(10.2f * u, 10.4f * u))
                drawCircle(Color(0xFF111827), 2.8f * u, Offset(21.8f * u, 10.4f * u))
                // 洁白圆脸
                drawCircle(Color.White, 7.4f * u, Offset(16.0f * u, 16.8f * u))
                // 黑眼圈与亮点
                drawOval(Color(0xFF111827), Offset(10.8f * u, 13.8f * u), Size(3.6f * u, 4.2f * u))
                drawOval(Color(0xFF111827), Offset(17.6f * u, 13.8f * u), Size(3.6f * u, 4.2f * u))
                drawCircle(Color.White, 0.8f * u, Offset(12.8f * u, 15.2f * u))
                drawCircle(Color.White, 0.8f * u, Offset(19.2f * u, 15.2f * u))
                // 鼻头与微笑
                drawOval(Color(0xFF111827), Offset(14.8f * u, 18.2f * u), Size(2.4f * u, 1.6f * u))
            }

            // 薯片膨化：鲜黄膨化零食袋 + 金黄波浪薯片
            "sticker_chips" -> {
                drawRoundRect(Color(0xFFEF4444), Offset(6.8f * u, 4.4f * u), Size(18.4f * u, 23.2f * u), CornerRadius(3.4f * u, 3.4f * u))
                drawRect(Color(0xFFFACC15), topLeft = Offset(6.8f * u, 9.6f * u), size = Size(18.4f * u, 12.6f * u))
                drawCircle(Color(0xFFFEF08A), 4.6f * u, Offset(16.0f * u, 16.0f * u))
                drawCircle(Color(0xFFD97706), 4.6f * u, Offset(16.0f * u, 16.0f * u), style = Stroke(1.2f * u))
                drawLine(Color(0xFFB45309), Offset(13.2f * u, 15.2f * u), Offset(18.8f * u, 15.2f * u), 1.0f * u, StrokeCap.Round)
                drawLine(Color(0xFFB45309), Offset(13.6f * u, 17.6f * u), Offset(18.4f * u, 17.6f * u), 1.0f * u, StrokeCap.Round)
            }

            // 坚果炒货：饱满开心果 + 烘烤扁桃仁
            "sticker_nuts" -> {
                drawOval(Color(0xFF92400E), Offset(5.2f * u, 7.6f * u), Size(12.4f * u, 16.8f * u))
                drawLine(Color(0xFFFDE68A), Offset(11.4f * u, 10.0f * u), Offset(11.4f * u, 22.0f * u), 1.2f * u, StrokeCap.Round)
                // 开口开心果
                drawCircle(Color(0xFFFEF3C7), 6.8f * u, Offset(20.0f * u, 18.6f * u))
                drawOval(Color(0xFF4ADE80), Offset(16.8f * u, 14.0f * u), Size(6.4f * u, 9.0f * u))
                drawArc(Color(0xFFD97706), -60f, 120f, false, Offset(13.6f * u, 12.2f * u), Size(12.8f * u, 12.8f * u), style = Stroke(1.8f * u, cap = StrokeCap.Round))
            }

            // 糖果巧克力：彩纸包裹糖果
            "sticker_candy" -> {
                val leftWrap = Path().apply {
                    moveTo(9.4f * u, 16.0f * u)
                    lineTo(4.0f * u, 11.4f * u)
                    lineTo(4.0f * u, 20.6f * u)
                    close()
                }
                val rightWrap = Path().apply {
                    moveTo(22.6f * u, 16.0f * u)
                    lineTo(28.0f * u, 11.4f * u)
                    lineTo(28.0f * u, 20.6f * u)
                    close()
                }
                drawPath(leftWrap, color = Color(0xFFEC4899))
                drawPath(rightWrap, color = Color(0xFFEC4899))
                drawCircle(Color(0xFFF472B6), 7.4f * u, Offset(16.0f * u, 16.0f * u))
                drawArc(Color.White, 205f, 110f, false, Offset(10.8f * u, 10.8f * u), Size(10.4f * u, 10.4f * u), style = Stroke(2.0f * u, cap = StrokeCap.Round))
            }

            // 辣条卤味：火红辣油卷条 + 红辣椒
            "sticker_spicy_snack" -> {
                drawRoundRect(Color(0xFFEA580C), Offset(5.6f * u, 8.2f * u), Size(16.4f * u, 4.4f * u), CornerRadius(2.2f * u, 2.2f * u))
                drawRoundRect(Color(0xFFDC2626), Offset(7.2f * u, 14.0f * u), Size(16.8f * u, 4.4f * u), CornerRadius(2.2f * u, 2.2f * u))
                drawRoundRect(Color(0xFFC2410C), Offset(5.8f * u, 19.8f * u), Size(16.4f * u, 4.4f * u), CornerRadius(2.2f * u, 2.2f * u))
                // 白芝麻粒与红椒点缀
                drawCircle(Color(0xFFFEF08A), 0.9f * u, Offset(11.0f * u, 10.4f * u))
                drawCircle(Color(0xFFFEF08A), 0.9f * u, Offset(16.4f * u, 16.2f * u))
                drawCircle(Color(0xFFFEF08A), 0.9f * u, Offset(12.2f * u, 22.0f * u))
                drawCircle(Color(0xFF16A34A), 2.2f * u, Offset(24.6f * u, 11.2f * u))
            }

            // 冰淇淋：华夫脆筒 + 粉白旋风雪糕
            "sticker_icecream" -> {
                val cone = Path().apply {
                    moveTo(10.4f * u, 15.8f * u)
                    lineTo(21.6f * u, 15.8f * u)
                    lineTo(16.0f * u, 29.0f * u)
                    close()
                }
                drawPath(cone, color = Color(0xFFD97706))
                drawLine(Color(0xFFFDE68A), Offset(12.6f * u, 18.6f * u), Offset(18.4f * u, 22.8f * u), 1.1f * u)
                drawLine(Color(0xFFFDE68A), Offset(19.4f * u, 18.6f * u), Offset(13.6f * u, 22.8f * u), 1.1f * u)
                drawCircle(Color(0xFFF9A8D4), 5.6f * u, Offset(13.2f * u, 13.0f * u))
                drawCircle(Color(0xFFFFFBEB), 5.6f * u, Offset(18.8f * u, 13.0f * u))
                drawCircle(Color(0xFFFBCFE8), 5.4f * u, Offset(16.0f * u, 9.2f * u))
                drawCircle(Color(0xFFEF4444), 2.0f * u, Offset(16.0f * u, 4.6f * u))
            }

            // 饼干糕点：金黄巧克力豆曲奇
            "sticker_cookie" -> {
                drawCircle(Color(0xFFD97706), 11.6f * u, Offset(16.0f * u, 16.0f * u))
                drawCircle(Color(0xFFF59E0B), 10.0f * u, Offset(16.0f * u, 16.0f * u))
                // 巧克力豆
                drawCircle(Color(0xFF451A03), 1.9f * u, Offset(12.4f * u, 12.2f * u))
                drawCircle(Color(0xFF451A03), 1.8f * u, Offset(20.2f * u, 13.4f * u))
                drawCircle(Color(0xFF451A03), 2.0f * u, Offset(14.0f * u, 19.6f * u))
                drawCircle(Color(0xFF451A03), 1.7f * u, Offset(19.6f * u, 20.0f * u))
                drawCircle(Color(0xFF451A03), 1.4f * u, Offset(16.4f * u, 15.6f * u))
            }

            // 好想来：亮红招牌圆角牌 + 亮黄欢快零食袋/笑脸标识
            "sticker_haoxianglai" -> {
                drawRoundRect(Color(0xFFE11D48), Offset(3.4f * u, 3.4f * u), Size(25.2f * u, 25.2f * u), CornerRadius(6.6f * u, 6.6f * u))
                drawRoundRect(Color(0xFFFACC15), Offset(6.2f * u, 6.2f * u), Size(19.6f * u, 19.6f * u), CornerRadius(4.6f * u, 4.6f * u))
                // 红色提手笑脸购物袋意象
                drawArc(Color(0xFFE11D48), 180f, 180f, false, Offset(12.2f * u, 8.4f * u), Size(7.6f * u, 5.4f * u), style = Stroke(2.0f * u, cap = StrokeCap.Round))
                drawRoundRect(Color(0xFFE11D48), Offset(9.2f * u, 12.2f * u), Size(13.6f * u, 11.2f * u), CornerRadius(2.8f * u, 2.8f * u))
                // 招牌白色笑脸
                val smile = Path().apply {
                    moveTo(12.2f * u, 17.6f * u)
                    cubicTo(14.2f * u, 20.6f * u, 17.8f * u, 20.6f * u, 19.8f * u, 17.6f * u)
                }
                drawPath(smile, color = Color.White, style = Stroke(2.0f * u, cap = StrokeCap.Round))
            }

            // 赵一鸣零食：鲜红圆徽 + 明黄内框 + 招牌白色菱形零食包
            "sticker_zhaoyiming" -> {
                drawCircle(Color(0xFFDC2626), 12.8f * u, Offset(16.0f * u, 16.0f * u))
                drawCircle(Color(0xFFFDE047), 10.6f * u, Offset(16.0f * u, 16.0f * u), style = Stroke(2.0f * u))
                // 中央明黄大字意象（Z 闪电/折线）
                val zPath = Path().apply {
                    moveTo(10.6f * u, 11.2f * u)
                    lineTo(21.4f * u, 11.2f * u)
                    lineTo(10.6f * u, 20.8f * u)
                    lineTo(21.4f * u, 20.8f * u)
                }
                drawPath(zPath, color = Color.White, style = Stroke(2.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            // 公交：翠绿城市巴士车头 + 宽景蓝窗 + 双大灯
            "sticker_bus" -> {
                drawRoundRect(Color(0xFF16A34A), Offset(5.8f * u, 4.4f * u), Size(20.4f * u, 21.0f * u), CornerRadius(4.2f * u, 4.2f * u))
                drawRoundRect(Color(0xFFFEF08A), Offset(10.0f * u, 6.2f * u), Size(12.0f * u, 2.2f * u), CornerRadius(1.0f * u, 1.0f * u))
                drawRoundRect(Color(0xFFBAE6FD), Offset(8.2f * u, 9.8f * u), Size(15.6f * u, 7.6f * u), CornerRadius(2.0f * u, 2.0f * u))
                drawCircle(Color(0xFFFEF08A), 1.8f * u, Offset(9.8f * u, 21.2f * u))
                drawCircle(Color(0xFFFEF08A), 1.8f * u, Offset(22.2f * u, 21.2f * u))
                drawRoundRect(Color(0xFF1E293B), Offset(7.4f * u, 25.0f * u), Size(4.0f * u, 3.4f * u), CornerRadius(1.2f * u, 1.2f * u))
                drawRoundRect(Color(0xFF1E293B), Offset(20.6f * u, 25.0f * u), Size(4.0f * u, 3.4f * u), CornerRadius(1.2f * u, 1.2f * u))
            }

            // 高铁：复兴号白色流线型子弹头 + 炫黑驾驶舱 + 红金腰线
            "sticker_hsr" -> {
                val nose = Path().apply {
                    moveTo(5.0f * u, 23.0f * u)
                    lineTo(27.0f * u, 23.0f * u)
                    cubicTo(27.0f * u, 15.0f * u, 21.4f * u, 8.2f * u, 12.6f * u, 8.2f * u)
                    lineTo(5.0f * u, 8.2f * u)
                    close()
                }
                drawPath(nose, color = Color(0xFFF8FAFC))
                drawPath(nose, color = Color(0xFFCBD5E1), style = Stroke(1.1f * u))
                // 驾驶舱前风挡
                val cockpit = Path().apply {
                    moveTo(13.6f * u, 10.2f * u)
                    cubicTo(18.8f * u, 10.6f * u, 22.8f * u, 13.6f * u, 24.4f * u, 16.8f * u)
                    lineTo(13.6f * u, 16.8f * u)
                    close()
                }
                drawPath(cockpit, color = Color(0xFF1E293B))
                // 标志复兴号红金腰线
                drawLine(Color(0xFFDC2626), Offset(5.2f * u, 19.6f * u), Offset(25.8f * u, 19.6f * u), 2.4f * u, StrokeCap.Round)
                drawLine(Color(0xFF64748B), Offset(4.4f * u, 25.6f * u), Offset(27.6f * u, 25.6f * u), 1.8f * u, StrokeCap.Round)
            }

            // 火车：经典绿皮火车车头 + 亮黄腰线 + 双车灯
            "sticker_train" -> {
                drawRoundRect(Color(0xFF15803D), Offset(6.8f * u, 4.4f * u), Size(18.4f * u, 20.6f * u), CornerRadius(3.4f * u, 3.4f * u))
                drawRoundRect(Color(0xFFCBD5E1), Offset(9.2f * u, 7.6f * u), Size(6.0f * u, 6.2f * u), CornerRadius(1.4f * u, 1.4f * u))
                drawRoundRect(Color(0xFFCBD5E1), Offset(16.8f * u, 7.6f * u), Size(6.0f * u, 6.2f * u), CornerRadius(1.4f * u, 1.4f * u))
                drawRect(Color(0xFFFACC15), topLeft = Offset(6.8f * u, 16.0f * u), size = Size(18.4f * u, 2.8f * u))
                drawCircle(Color(0xFFFEF08A), 1.7f * u, Offset(11.0f * u, 21.4f * u))
                drawCircle(Color(0xFFFEF08A), 1.7f * u, Offset(21.0f * u, 21.4f * u))
                drawLine(Color(0xFF475569), Offset(10.0f * u, 25.4f * u), Offset(7.4f * u, 29.0f * u), 2.0f * u, StrokeCap.Round)
                drawLine(Color(0xFF475569), Offset(22.0f * u, 25.4f * u), Offset(24.6f * u, 29.0f * u), 2.0f * u, StrokeCap.Round)
            }

            // 飞机：晴空蓝圆底 + 洁白斜飞客机
            "sticker_flight" -> {
                drawCircle(Color(0xFF0EA5E9), 12.6f * u, Offset(16.0f * u, 16.0f * u))
                val plane = Path().apply {
                    moveTo(23.8f * u, 8.2f * u)
                    lineTo(18.4f * u, 15.8f * u)
                    lineTo(21.8f * u, 22.8f * u)
                    lineTo(19.6f * u, 23.8f * u)
                    lineTo(15.2f * u, 18.2f * u)
                    lineTo(11.6f * u, 20.6f * u)
                    lineTo(12.2f * u, 23.4f * u)
                    lineTo(10.6f * u, 24.4f * u)
                    lineTo(9.2f * u, 21.6f * u)
                    lineTo(6.6f * u, 20.2f * u)
                    lineTo(7.6f * u, 18.6f * u)
                    lineTo(10.4f * u, 19.2f * u)
                    lineTo(12.8f * u, 15.6f * u)
                    lineTo(7.2f * u, 11.4f * u)
                    lineTo(8.2f * u, 9.2f * u)
                    lineTo(15.2f * u, 12.6f * u)
                    close()
                }
                drawPath(plane, color = Color.White)
            }

            // 船舶：蔚蓝海浪 + 白红客轮 + 烟囱
            "sticker_ship" -> {
                drawRoundRect(Color(0xFFEF4444), Offset(13.6f * u, 6.2f * u), Size(4.8f * u, 5.2f * u), CornerRadius(1.0f * u, 1.0f * u))
                drawRoundRect(Color.White, Offset(9.2f * u, 10.8f * u), Size(13.6f * u, 6.4f * u), CornerRadius(2.0f * u, 2.0f * u))
                drawCircle(Color(0xFF38BDF8), 1.3f * u, Offset(12.6f * u, 14.0f * u))
                drawCircle(Color(0xFF38BDF8), 1.3f * u, Offset(16.0f * u, 14.0f * u))
                drawCircle(Color(0xFF38BDF8), 1.3f * u, Offset(19.4f * u, 14.0f * u))
                val hull = Path().apply {
                    moveTo(5.0f * u, 17.2f * u)
                    lineTo(27.0f * u, 17.2f * u)
                    lineTo(23.6f * u, 24.0f * u)
                    lineTo(8.4f * u, 24.0f * u)
                    close()
                }
                drawPath(hull, color = Color(0xFF1E3A8A))
                val wave = Path().apply {
                    moveTo(4.2f * u, 26.2f * u)
                    cubicTo(8.4f * u, 23.8f * u, 12.2f * u, 28.4f * u, 16.0f * u, 26.2f * u)
                    cubicTo(19.8f * u, 23.8f * u, 23.6f * u, 28.4f * u, 27.8f * u, 26.2f * u)
                }
                drawPath(wave, color = Color(0xFF0284C7), style = Stroke(2.2f * u, cap = StrokeCap.Round))
            }

            // 京东：标志京东红底 + 经典白色 Joy 小狗剪影
            "sticker_jd" -> {
                drawRoundRect(Color(0xFFE1251B), Offset(3.4f * u, 3.4f * u), Size(25.2f * u, 25.2f * u), CornerRadius(6.6f * u, 6.6f * u))
                // 竖起的萌犬双耳
                val leftEar = Path().apply {
                    moveTo(10.0f * u, 13.4f * u)
                    lineTo(9.2f * u, 7.6f * u)
                    lineTo(14.0f * u, 10.6f * u)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(22.0f * u, 13.4f * u)
                    lineTo(22.8f * u, 7.6f * u)
                    lineTo(18.0f * u, 10.6f * u)
                    close()
                }
                drawPath(leftEar, color = Color.White)
                drawPath(rightEar, color = Color.White)
                // 圆润白色犬头
                drawOval(Color.White, Offset(8.6f * u, 10.2f * u), Size(14.8f * u, 13.8f * u))
                // 眼睛与红鼻头
                drawCircle(Color(0xFFE1251B), 1.3f * u, Offset(13.2f * u, 15.8f * u))
                drawCircle(Color(0xFFE1251B), 1.3f * u, Offset(18.8f * u, 15.8f * u))
                drawOval(Color(0xFFE1251B), Offset(14.6f * u, 18.6f * u), Size(2.8f * u, 1.9f * u))
            }

            // 淘宝：标志淘宝橙 + 白色提手购物袋与微笑弧
            "sticker_taobao" -> {
                drawRoundRect(Color(0xFFFF5000), Offset(3.4f * u, 3.4f * u), Size(25.2f * u, 25.2f * u), CornerRadius(6.6f * u, 6.6f * u))
                drawArc(Color.White, 180f, 180f, false, Offset(11.6f * u, 7.2f * u), Size(8.8f * u, 6.8f * u), style = Stroke(2.2f * u, cap = StrokeCap.Round))
                drawRoundRect(Color.White, Offset(8.0f * u, 12.0f * u), Size(16.0f * u, 12.8f * u), CornerRadius(3.2f * u, 3.2f * u))
                val smile = Path().apply {
                    moveTo(11.6f * u, 17.6f * u)
                    cubicTo(13.8f * u, 21.0f * u, 18.2f * u, 21.0f * u, 20.4f * u, 17.6f * u)
                }
                drawPath(smile, color = Color(0xFFFF5000), style = Stroke(2.2f * u, cap = StrokeCap.Round))
            }

            // 拼多多：标志拼多多红 + 经典白色拼图爱心
            "sticker_pdd" -> {
                drawRoundRect(Color(0xFFE02E24), Offset(3.4f * u, 3.4f * u), Size(25.2f * u, 25.2f * u), CornerRadius(6.6f * u, 6.6f * u))
                val heart = Path().apply {
                    moveTo(16.0f * u, 24.4f * u)
                    cubicTo(8.2f * u, 19.4f * u, 7.2f * u, 12.8f * u, 10.6f * u, 9.8f * u)
                    cubicTo(13.0f * u, 7.8f * u, 15.4f * u, 9.4f * u, 16.0f * u, 11.4f * u)
                    cubicTo(16.6f * u, 9.4f * u, 19.0f * u, 7.8f * u, 21.4f * u, 9.8f * u)
                    cubicTo(24.8f * u, 12.8f * u, 23.8f * u, 19.4f * u, 16.0f * u, 24.4f * u)
                    close()
                }
                drawPath(heart, color = Color.White)
                // 拼图十字切分线
                drawLine(Color(0xFFE02E24), Offset(16.0f * u, 11.0f * u), Offset(16.0f * u, 23.2f * u), 1.4f * u)
                drawLine(Color(0xFFE02E24), Offset(9.2f * u, 16.4f * u), Offset(22.8f * u, 16.4f * u), 1.4f * u)
            }

            // 足球：经典黑白五边形足球
            "sticker_football" -> {
                drawCircle(Color.White, 12.0f * u, Offset(16.0f * u, 16.0f * u))
                drawCircle(Color(0xFF1E293B), 12.0f * u, Offset(16.0f * u, 16.0f * u), style = Stroke(1.6f * u))
                val pent = Path().apply {
                    moveTo(16.0f * u, 11.2f * u)
                    lineTo(20.6f * u, 14.5f * u)
                    lineTo(18.8f * u, 19.8f * u)
                    lineTo(13.2f * u, 19.8f * u)
                    lineTo(11.4f * u, 14.5f * u)
                    close()
                }
                drawPath(pent, color = Color(0xFF1E293B))
                drawLine(Color(0xFF1E293B), Offset(16.0f * u, 11.2f * u), Offset(16.0f * u, 4.4f * u), 1.3f * u)
                drawLine(Color(0xFF1E293B), Offset(20.6f * u, 14.5f * u), Offset(27.2f * u, 12.4f * u), 1.3f * u)
                drawLine(Color(0xFF1E293B), Offset(18.8f * u, 19.8f * u), Offset(23.0f * u, 25.4f * u), 1.3f * u)
                drawLine(Color(0xFF1E293B), Offset(13.2f * u, 19.8f * u), Offset(9.0f * u, 25.4f * u), 1.3f * u)
                drawLine(Color(0xFF1E293B), Offset(11.4f * u, 14.5f * u), Offset(4.8f * u, 12.4f * u), 1.3f * u)
            }

            // 篮球：标志橙色篮球 + 清晰黑色球缝
            "sticker_basketball" -> {
                drawCircle(Color(0xFFEA580C), 12.0f * u, Offset(16.0f * u, 16.0f * u))
                drawCircle(Color(0xFF1E293B), 12.0f * u, Offset(16.0f * u, 16.0f * u), style = Stroke(1.4f * u))
                drawLine(Color(0xFF1E293B), Offset(4.2f * u, 16.0f * u), Offset(27.8f * u, 16.0f * u), 1.4f * u)
                drawLine(Color(0xFF1E293B), Offset(16.0f * u, 4.2f * u), Offset(16.0f * u, 27.8f * u), 1.4f * u)
                drawArc(Color(0xFF1E293B), -55f, 110f, false, Offset(2.0f * u, 6.4f * u), Size(11.2f * u, 19.2f * u), style = Stroke(1.3f * u))
                drawArc(Color(0xFF1E293B), 125f, 110f, false, Offset(18.8f * u, 6.4f * u), Size(11.2f * u, 19.2f * u), style = Stroke(1.3f * u))
            }

            // 羽毛球：白羽球裙 + 红环软木球托
            "sticker_badminton" -> {
                val skirt = Path().apply {
                    moveTo(11.4f * u, 20.0f * u)
                    lineTo(7.4f * u, 6.4f * u)
                    lineTo(24.6f * u, 6.4f * u)
                    lineTo(20.6f * u, 20.0f * u)
                    close()
                }
                drawPath(skirt, color = Color.White)
                drawPath(skirt, color = Color(0xFF94A3B8), style = Stroke(1.2f * u, join = StrokeJoin.Round))
                drawLine(Color(0xFFCBD5E1), Offset(13.0f * u, 6.6f * u), Offset(14.2f * u, 19.8f * u), 1.1f * u)
                drawLine(Color(0xFFCBD5E1), Offset(19.0f * u, 6.6f * u), Offset(17.8f * u, 19.8f * u), 1.1f * u)
                drawLine(Color(0xFFEF4444), Offset(11.2f * u, 20.2f * u), Offset(20.8f * u, 20.2f * u), 2.2f * u, StrokeCap.Round)
                drawArc(Color(0xFFF59E0B), 0f, 180f, true, Offset(11.0f * u, 16.4f * u), Size(10.0f * u, 10.6f * u))
            }

            // 乒乓球：红面球拍 + 白色乒乓球
            "sticker_pingpong" -> {
                drawLine(Color(0xFFD97706), Offset(18.8f * u, 19.2f * u), Offset(25.4f * u, 25.8f * u), 4.0f * u, StrokeCap.Round)
                drawCircle(Color(0xFFDC2626), 8.6f * u, Offset(13.6f * u, 13.8f * u))
                drawCircle(Color(0xFFF59E0B), 3.4f * u, Offset(23.2f * u, 9.6f * u))
                drawCircle(Color(0xFFFEF08A), 1.1f * u, Offset(22.2f * u, 8.6f * u))
            }

            // 游泳：碧蓝泳池水波 + 泳镜
            "sticker_swimming" -> {
                drawRoundRect(Color(0xFF0284C7), Offset(6.2f * u, 8.8f * u), Size(8.4f * u, 6.4f * u), CornerRadius(3.0f * u, 3.0f * u))
                drawRoundRect(Color(0xFF0284C7), Offset(17.4f * u, 8.8f * u), Size(8.4f * u, 6.4f * u), CornerRadius(3.0f * u, 3.0f * u))
                drawRoundRect(Color(0xFF7DD3FC), Offset(7.6f * u, 10.2f * u), Size(5.6f * u, 3.6f * u), CornerRadius(1.8f * u, 1.8f * u))
                drawRoundRect(Color(0xFF7DD3FC), Offset(18.8f * u, 10.2f * u), Size(5.6f * u, 3.6f * u), CornerRadius(1.8f * u, 1.8f * u))
                drawLine(Color(0xFF0369A1), Offset(14.6f * u, 12.0f * u), Offset(17.4f * u, 12.0f * u), 2.0f * u)
                val wave1 = Path().apply {
                    moveTo(4.4f * u, 20.6f * u)
                    cubicTo(8.8f * u, 18.2f * u, 12.6f * u, 22.8f * u, 16.0f * u, 20.6f * u)
                    cubicTo(19.4f * u, 18.2f * u, 23.2f * u, 22.8f * u, 27.6f * u, 20.6f * u)
                }
                val wave2 = Path().apply {
                    moveTo(4.4f * u, 25.4f * u)
                    cubicTo(8.8f * u, 23.0f * u, 12.6f * u, 27.6f * u, 16.0f * u, 25.4f * u)
                    cubicTo(19.4f * u, 23.0f * u, 23.2f * u, 27.6f * u, 27.6f * u, 25.4f * u)
                }
                drawPath(wave1, color = Color(0xFF38BDF8), style = Stroke(2.2f * u, cap = StrokeCap.Round))
                drawPath(wave2, color = Color(0xFF0EA5E9), style = Stroke(2.2f * u, cap = StrokeCap.Round))
            }

            // 跑步：动感橙红跑鞋 + 速度线
            "sticker_running" -> {
                val shoe = Path().apply {
                    moveTo(5.6f * u, 21.8f * u)
                    lineTo(26.4f * u, 21.8f * u)
                    cubicTo(27.2f * u, 18.6f * u, 24.4f * u, 17.2f * u, 20.4f * u, 16.4f * u)
                    lineTo(15.2f * u, 10.6f * u)
                    lineTo(9.4f * u, 13.8f * u)
                    lineTo(6.4f * u, 14.8f * u)
                    close()
                }
                drawPath(shoe, color = Color(0xFFF97316))
                drawRoundRect(Color.White, Offset(5.2f * u, 21.4f * u), Size(21.8f * u, 3.2f * u), CornerRadius(1.6f * u, 1.6f * u))
                drawLine(Color.White, Offset(14.2f * u, 14.4f * u), Offset(18.6f * u, 17.8f * u), 1.5f * u, StrokeCap.Round)
                drawLine(Color(0xFFFB923C), Offset(4.4f * u, 8.6f * u), Offset(10.6f * u, 8.6f * u), 1.6f * u, StrokeCap.Round)
                drawLine(Color(0xFFFB923C), Offset(3.6f * u, 11.4f * u), Offset(8.2f * u, 11.4f * u), 1.6f * u, StrokeCap.Round)
            }

            // 健身房：双片杠铃哑铃
            "sticker_gym" -> {
                drawLine(Color(0xFF64748B), Offset(6.2f * u, 16.0f * u), Offset(25.8f * u, 16.0f * u), 3.4f * u, StrokeCap.Round)
                drawRoundRect(Color(0xFF0F766E), Offset(4.4f * u, 10.6f * u), Size(3.6f * u, 10.8f * u), CornerRadius(1.6f * u, 1.6f * u))
                drawRoundRect(Color(0xFF14B8A6), Offset(8.4f * u, 8.4f * u), Size(3.6f * u, 15.2f * u), CornerRadius(1.6f * u, 1.6f * u))
                drawRoundRect(Color(0xFF14B8A6), Offset(20.0f * u, 8.4f * u), Size(3.6f * u, 15.2f * u), CornerRadius(1.6f * u, 1.6f * u))
                drawRoundRect(Color(0xFF0F766E), Offset(24.0f * u, 10.6f * u), Size(3.6f * u, 10.8f * u), CornerRadius(1.6f * u, 1.6f * u))
            }

            // 骑行：公路竞速自行车
            "sticker_cycling" -> {
                val wheelStroke = Stroke(2.2f * u)
                drawCircle(Color(0xFF1E293B), 5.0f * u, Offset(8.4f * u, 21.2f * u), style = wheelStroke)
                drawCircle(Color(0xFF1E293B), 5.0f * u, Offset(23.6f * u, 21.2f * u), style = wheelStroke)
                val frame = Path().apply {
                    moveTo(8.4f * u, 21.2f * u)
                    lineTo(14.4f * u, 12.6f * u)
                    lineTo(21.4f * u, 12.6f * u)
                    lineTo(15.8f * u, 21.2f * u)
                    close()
                    moveTo(23.6f * u, 21.2f * u)
                    lineTo(20.6f * u, 10.0f * u)
                    lineTo(24.2f * u, 10.4f * u)
                    lineTo(23.6f * u, 12.8f * u)
                }
                drawPath(frame, color = Color(0xFFEAB308), style = Stroke(2.1f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            // 柴米油盐：金黄食用油瓶 + 麻袋米袋
            "sticker_pantry_staples" -> {
                // 米袋
                drawRoundRect(Color(0xFFFDE68A), Offset(4.8f * u, 11.4f * u), Size(11.6f * u, 15.2f * u), CornerRadius(4.2f * u, 4.2f * u))
                drawRoundRect(Color(0xFFD97706), Offset(7.2f * u, 9.0f * u), Size(6.8f * u, 3.2f * u), CornerRadius(1.4f * u, 1.4f * u))
                drawCircle(Color(0xFFFFFBEB), 2.4f * u, Offset(10.6f * u, 19.0f * u))
                // 金黄食用油桶
                drawRoundRect(Color(0xFFF59E0B), Offset(17.6f * u, 10.6f * u), Size(9.4f * u, 16.0f * u), CornerRadius(3.2f * u, 3.2f * u))
                drawRoundRect(Color(0xFFDC2626), Offset(20.2f * u, 6.2f * u), Size(4.2f * u, 4.6f * u), CornerRadius(1.2f * u, 1.2f * u))
                drawRoundRect(Color(0xFFFFFBEB), Offset(19.4f * u, 15.0f * u), Size(5.8f * u, 5.2f * u), CornerRadius(1.4f * u, 1.4f * u))
            }

            // 生鲜蔬果：嫩绿西兰花/青菜 + 红番茄
            "sticker_fresh_produce" -> {
                drawCircle(Color(0xFF16A34A), 5.6f * u, Offset(11.2f * u, 11.6f * u))
                drawCircle(Color(0xFF22C55E), 5.2f * u, Offset(17.2f * u, 11.2f * u))
                drawCircle(Color(0xFF15803D), 4.6f * u, Offset(14.2f * u, 14.8f * u))
                drawRoundRect(Color(0xFF86EFAC), Offset(12.4f * u, 16.4f * u), Size(3.6f * u, 9.6f * u), CornerRadius(1.8f * u, 1.8f * u))
                drawCircle(Color(0xFFEF4444), 5.8f * u, Offset(21.4f * u, 21.2f * u))
                drawCircle(Color(0xFF16A34A), 1.8f * u, Offset(21.4f * u, 15.2f * u))
            }

            // 肉蛋奶：鲜奶盒 + 煎蛋/鸡蛋
            "sticker_meat_egg" -> {
                drawRoundRect(Color(0xFF38BDF8), Offset(5.6f * u, 10.2f * u), Size(11.4f * u, 16.4f * u), CornerRadius(2.4f * u, 2.4f * u))
                val roof = Path().apply {
                    moveTo(5.6f * u, 10.2f * u)
                    lineTo(11.3f * u, 5.6f * u)
                    lineTo(17.0f * u, 10.2f * u)
                    close()
                }
                drawPath(roof, color = Color(0xFF0284C7))
                drawRoundRect(Color.White, Offset(7.4f * u, 14.2f * u), Size(7.8f * u, 7.0f * u), CornerRadius(1.6f * u, 1.6f * u))
                drawOval(Color(0xFFFFF7ED), Offset(17.6f * u, 14.2f * u), Size(9.8f * u, 12.2f * u))
                drawCircle(Color(0xFFF59E0B), 3.0f * u, Offset(22.5f * u, 20.6f * u))
            }

            // 调味干货：酱油醋调味瓶 + 红辣椒点缀
            "sticker_seasoning" -> {
                drawRoundRect(Color(0xFF78350F), Offset(7.0f * u, 11.4f * u), Size(10.0f * u, 15.2f * u), CornerRadius(3.2f * u, 3.2f * u))
                drawRoundRect(Color(0xFFDC2626), Offset(9.4f * u, 6.2f * u), Size(5.2f * u, 5.4f * u), CornerRadius(1.4f * u, 1.4f * u))
                drawRoundRect(Color(0xFFFEF3C7), Offset(8.8f * u, 15.8f * u), Size(6.4f * u, 6.0f * u), CornerRadius(1.4f * u, 1.4f * u))
                drawRoundRect(Color(0xFFEF4444), Offset(18.6f * u, 14.4f * u), Size(7.2f * u, 12.2f * u), CornerRadius(2.8f * u, 2.8f * u))
                drawRoundRect(Color(0xFFCBD5E1), Offset(19.4f * u, 11.0f * u), Size(5.6f * u, 3.6f * u), CornerRadius(1.2f * u, 1.2f * u))
            }

            // 厨具餐具：平底煎锅 + 锅铲
            "sticker_cookware" -> {
                drawLine(Color(0xFF94A3B8), Offset(19.6f * u, 16.0f * u), Offset(28.0f * u, 16.0f * u), 3.2f * u, StrokeCap.Round)
                drawCircle(Color(0xFF334155), 8.6f * u, Offset(12.6f * u, 16.0f * u))
                drawCircle(Color(0xFF64748B), 6.0f * u, Offset(12.6f * u, 16.0f * u))
                drawCircle(Color(0xFFFDE047), 2.4f * u, Offset(12.6f * u, 16.0f * u))
            }

            // 护肤用品：薄荷绿精华按压瓶 + 面霜罐
            "sticker_skincare" -> {
                drawRoundRect(Color(0xFF14B8A6), Offset(6.2f * u, 11.0f * u), Size(9.4f * u, 15.6f * u), CornerRadius(3.2f * u, 3.2f * u))
                drawRoundRect(Color.White, Offset(8.8f * u, 6.2f * u), Size(4.2f * u, 4.8f * u), CornerRadius(1.2f * u, 1.2f * u))
                drawRoundRect(Color(0xFFCCFBF1), Offset(8.0f * u, 15.2f * u), Size(5.8f * u, 6.2f * u), CornerRadius(1.4f * u, 1.4f * u))
                drawRoundRect(Color(0xFFF472B6), Offset(17.2f * u, 18.2f * u), Size(9.6f * u, 8.4f * u), CornerRadius(3.0f * u, 3.0f * u))
                drawRoundRect(Color(0xFFFCE7F3), Offset(18.0f * u, 15.6f * u), Size(8.0f * u, 3.2f * u), CornerRadius(1.4f * u, 1.4f * u))
            }

            // 洗护清洁：湛蓝按压洗发水瓶 + 洁白泡泡
            "sticker_toiletries" -> {
                drawLine(Color(0xFF0284C7), Offset(13.6f * u, 6.4f * u), Offset(19.6f * u, 6.4f * u), 2.4f * u, StrokeCap.Round)
                drawLine(Color(0xFF0284C7), Offset(13.6f * u, 6.4f * u), Offset(13.6f * u, 10.2f * u), 2.4f * u, StrokeCap.Round)
                drawRoundRect(Color(0xFF0EA5E9), Offset(7.4f * u, 10.2f * u), Size(12.4f * u, 16.4f * u), CornerRadius(4.2f * u, 4.2f * u))
                drawCircle(Color(0xFFE0F2FE), 3.2f * u, Offset(23.4f * u, 13.6f * u))
                drawCircle(Color(0xFFBAE6FD), 2.0f * u, Offset(25.0f * u, 19.6f * u))
            }

            // 纸巾家清：卷纸/抽纸盒
            "sticker_tissue_clean" -> {
                drawRoundRect(Color(0xFF34D399), Offset(5.0f * u, 14.4f * u), Size(22.0f * u, 12.2f * u), CornerRadius(3.6f * u, 3.6f * u))
                drawRoundRect(Color(0xFF059669), Offset(10.0f * u, 16.6f * u), Size(12.0f * u, 2.2f * u), CornerRadius(1.1f * u, 1.1f * u))
                val sheet = Path().apply {
                    moveTo(11.6f * u, 16.6f * u)
                    cubicTo(11.4f * u, 9.0f * u, 15.8f * u, 6.2f * u, 20.6f * u, 9.2f * u)
                    lineTo(19.6f * u, 16.6f * u)
                    close()
                }
                drawPath(sheet, color = Color.White)
            }

            // 个护美妆：玫红口红 + 粉饼盒
            "sticker_cosmetics" -> {
                drawRoundRect(Color(0xFF1E293B), Offset(7.4f * u, 16.2f * u), Size(7.4f * u, 10.4f * u), CornerRadius(1.8f * u, 1.8f * u))
                drawRoundRect(Color(0xFFF59E0B), Offset(8.4f * u, 13.4f * u), Size(5.4f * u, 3.2f * u), CornerRadius(0.8f * u, 0.8f * u))
                val tip = Path().apply {
                    moveTo(8.8f * u, 13.4f * u)
                    lineTo(8.8f * u, 7.6f * u)
                    lineTo(13.4f * u, 9.6f * u)
                    lineTo(13.4f * u, 13.4f * u)
                    close()
                }
                drawPath(tip, color = Color(0xFFE11D48))
                drawCircle(Color(0xFFFDA4AF), 5.6f * u, Offset(21.6f * u, 20.8f * u))
                drawCircle(Color(0xFFFFF1F2), 3.6f * u, Offset(21.6f * u, 20.8f * u))
            }

            // 收纳日杂：暖木色手提收纳箱
            "sticker_storage" -> {
                drawRoundRect(Color(0xFFF59E0B), Offset(5.2f * u, 12.2f * u), Size(21.6f * u, 14.4f * u), CornerRadius(3.8f * u, 3.8f * u))
                drawRoundRect(Color(0xFFD97706), Offset(4.4f * u, 9.4f * u), Size(23.2f * u, 4.2f * u), CornerRadius(2.0f * u, 2.0f * u))
                drawRoundRect(Color(0xFFFFFBEB), Offset(11.6f * u, 16.4f * u), Size(8.8f * u, 3.0f * u), CornerRadius(1.5f * u, 1.5f * u))
            }

            // 房租：暖橙小屋 + 钥匙圆点
            "sticker_rent" -> {
                val roof = Path().apply {
                    moveTo(4.8f * u, 15.0f * u)
                    lineTo(16.0f * u, 5.8f * u)
                    lineTo(27.2f * u, 15.0f * u)
                    close()
                }
                drawPath(roof, color = Color(0xFFEA580C))
                drawRoundRect(Color(0xFFFED7AA), Offset(7.4f * u, 14.2f * u), Size(17.2f * u, 12.4f * u), CornerRadius(2.6f * u, 2.6f * u))
                drawRoundRect(Color(0xFF9A3412), Offset(13.2f * u, 18.4f * u), Size(5.6f * u, 8.2f * u), CornerRadius(2.4f * u, 2.4f * u))
            }

            // 水电燃气：水滴 + 金色闪电双徽章
            "sticker_water_elec_gas" -> {
                // 蓝水滴
                val drop = Path().apply {
                    moveTo(10.8f * u, 6.4f * u)
                    cubicTo(15.2f * u, 12.6f * u, 16.2f * u, 16.4f * u, 15.6f * u, 20.2f * u)
                    cubicTo(15.0f * u, 23.8f * u, 13.0f * u, 25.4f * u, 10.8f * u, 25.4f * u)
                    cubicTo(8.6f * u, 25.4f * u, 6.6f * u, 23.8f * u, 6.0f * u, 20.2f * u)
                    cubicTo(5.4f * u, 16.4f * u, 6.4f * u, 12.6f * u, 10.8f * u, 6.4f * u)
                    close()
                }
                drawPath(drop, color = Color(0xFF0EA5E9))
                // 琥珀闪电
                val bolt = Path().apply {
                    moveTo(22.6f * u, 6.6f * u)
                    lineTo(16.8f * u, 16.4f * u)
                    lineTo(21.4f * u, 16.4f * u)
                    lineTo(19.6f * u, 25.6f * u)
                    lineTo(26.4f * u, 14.4f * u)
                    lineTo(21.8f * u, 14.4f * u)
                    close()
                }
                drawPath(bolt, color = Color(0xFFF59E0B))
            }

            // 物业停车：蓝色 P 停车/小区大楼标牌
            "sticker_property_fee" -> {
                drawRoundRect(Color(0xFF0D9488), Offset(5.8f * u, 5.8f * u), Size(20.4f * u, 20.4f * u), CornerRadius(5.6f * u, 5.6f * u))
                drawRoundRect(Color.White, Offset(9.8f * u, 9.8f * u), Size(3.0f * u, 12.4f * u), CornerRadius(1.2f * u, 1.2f * u))
                drawArc(Color.White, -90f, 180f, false, Offset(9.2f * u, 10.4f * u), Size(10.8f * u, 7.6f * u), style = Stroke(3.0f * u, cap = StrokeCap.Round))
            }

            // 话费宽带：Wi-Fi 信号弧线
            "sticker_telecom" -> {
                drawArc(Color(0xFF2563EB), 225f, 90f, false, Offset(5.2f * u, 8.2f * u), Size(21.6f * u, 21.6f * u), style = Stroke(2.8f * u, cap = StrokeCap.Round))
                drawArc(Color(0xFF3B82F6), 225f, 90f, false, Offset(9.2f * u, 12.4f * u), Size(13.6f * u, 13.6f * u), style = Stroke(2.6f * u, cap = StrokeCap.Round))
                drawCircle(Color(0xFF1D4ED8), 2.8f * u, Offset(16.0f * u, 23.0f * u))
            }

            // 会员订阅：金冠会员卡
            "sticker_subscription" -> {
                drawRoundRect(Color(0xFF1E293B), Offset(4.8f * u, 8.6f * u), Size(22.4f * u, 14.8f * u), CornerRadius(3.8f * u, 3.8f * u))
                val crown = Path().apply {
                    moveTo(9.4f * u, 19.6f * u)
                    lineTo(10.4f * u, 12.6f * u)
                    lineTo(13.8f * u, 15.8f * u)
                    lineTo(16.0f * u, 11.8f * u)
                    lineTo(18.2f * u, 15.8f * u)
                    lineTo(21.6f * u, 12.6f * u)
                    lineTo(22.6f * u, 19.6f * u)
                    close()
                }
                drawPath(crown, color = Color(0xFFFACC15))
            }

            else -> {
                drawCircle(Color(0xFF0D9488), radius = 10f * u, center = Offset(16f * u, 16f * u))
            }
        }
    }
}
