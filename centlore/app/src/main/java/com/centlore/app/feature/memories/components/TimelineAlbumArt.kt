package com.centlore.app.feature.memories.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

data class TimelinePhotoTile(
    val id: String,
    val caption: String,
    val eventId: String,
    val eventName: String,
    val transactionId: String? = null,
    val localFile: File? = null,
    val isVideo: Boolean = false,
    val capturedAtEpochMs: Long = 0L,
    val sampleArtKey: String? = null,
)

data class TimelineDateMilestone(
    val id: String,
    val dateTitle: String,      // 如：12月20日
    val dateSubtitle: String,   // 如：2026 · 周日
    val eventName: String,
    val photos: List<TimelinePhotoTile>,
)

fun buildPreviewSampleTimelineMilestones(defaultEventName: String): List<TimelineDateMilestone> = listOf(
    TimelineDateMilestone(
        id = "ms_1220",
        dateTitle = "12月20日",
        dateSubtitle = "2026 · 周日",
        eventName = defaultEventName,
        photos = listOf(
            TimelinePhotoTile("sp_1", "手冲拿铁", "ev_default", defaultEventName, sampleArtKey = "art_latte"),
            TimelinePhotoTile("sp_2", "冬日暖阳", "ev_default", defaultEventName, sampleArtKey = "art_sunset_lake"),
            TimelinePhotoTile("sp_3", "夜宵火锅", "ev_default", defaultEventName, sampleArtKey = "art_hotpot_night"),
        ),
    ),
    TimelineDateMilestone(
        id = "ms_1214",
        dateTitle = "12月14日",
        dateSubtitle = "2026 · 周一",
        eventName = "周末短途",
        photos = listOf(
            TimelinePhotoTile("sp_4", "晴雪远山", "ev_default", "周末短途", sampleArtKey = "art_snow_peak"),
            TimelinePhotoTile("sp_5", "林间步道", "ev_default", "周末短途", sampleArtKey = "art_forest_trail"),
            TimelinePhotoTile("sp_6", "海边木栈", "ev_default", "周末短途", sampleArtKey = "art_sea_pier"),
            TimelinePhotoTile("sp_7", "抹茶千层", "ev_default", "周末短途", sampleArtKey = "art_matcha_cake"),
        ),
    ),
    TimelineDateMilestone(
        id = "ms_1203",
        dateTitle = "12月03日",
        dateSubtitle = "2026 · 周四",
        eventName = defaultEventName,
        photos = listOf(
            TimelinePhotoTile("sp_8", "巷口霓虹", "ev_default", defaultEventName, sampleArtKey = "art_neon_street"),
            TimelinePhotoTile("sp_9", "晚场电影", "ev_default", defaultEventName, sampleArtKey = "art_cinema_night"),
        ),
    ),
    TimelineDateMilestone(
        id = "ms_1122",
        dateTitle = "11月22日",
        dateSubtitle = "2026 · 周日",
        eventName = "秋日漫步",
        photos = listOf(
            TimelinePhotoTile("sp_10", "银杏大道", "ev_default", "秋日漫步", sampleArtKey = "art_autumn_leaves"),
            TimelinePhotoTile("sp_11", "独立书店", "ev_default", "秋日漫步", sampleArtKey = "art_bookstore"),
            TimelinePhotoTile("sp_12", "窗边小猫", "ev_default", "秋日漫步", sampleArtKey = "art_cozy_cat"),
        ),
    ),
    TimelineDateMilestone(
        id = "ms_1108",
        dateTitle = "11月08日",
        dateSubtitle = "2026 · 周日",
        eventName = "山野露营",
        photos = listOf(
            TimelinePhotoTile("sp_13", "星空帐篷", "ev_default", "山野露营", sampleArtKey = "art_starry_camp"),
            TimelinePhotoTile("sp_14", "雨后咖啡馆", "ev_default", "山野露营", sampleArtKey = "art_rainy_cafe"),
        ),
    ),
)

// 精致的胶片感扁平插画示例相片（仅在用户尚未上传真实照片时的时间线示例预览使用）
@Composable
fun SampleTimelinePhotoArt(
    artKey: String,
    caption: String,
    modifier: Modifier = Modifier,
    showCaptionOverlay: Boolean = true,
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (artKey) {
                "art_latte" -> {
                    drawRect(Brush.linearGradient(listOf(Color(0xFF4A3222), Color(0xFF8C6245))))
                    drawCircle(Color(0xFFF5EFE6), w * 0.34f, Offset(w * 0.5f, h * 0.46f))
                    drawCircle(Color(0xFFA6744C), w * 0.27f, Offset(w * 0.5f, h * 0.46f))
                    // 拿铁拉花心
                    drawCircle(Color(0xFFFFFBF2), w * 0.08f, Offset(w * 0.44f, h * 0.44f))
                    drawCircle(Color(0xFFFFFBF2), w * 0.08f, Offset(w * 0.56f, h * 0.44f))
                    val heart = Path().apply {
                        moveTo(w * 0.365f, h * 0.46f)
                        lineTo(w * 0.50f, h * 0.60f)
                        lineTo(w * 0.635f, h * 0.46f)
                        close()
                    }
                    drawPath(heart, color = Color(0xFFFFFBF2))
                }

                "art_sunset_lake" -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF1F4D5A), Color(0xFFD98A54), Color(0xFFF3C784))))
                    drawCircle(Color(0xFFFFF3C4), w * 0.16f, Offset(w * 0.66f, h * 0.36f))
                    val hill = Path().apply {
                        moveTo(0f, h * 0.60f)
                        cubicTo(w * 0.30f, h * 0.46f, w * 0.65f, h * 0.64f, w, h * 0.52f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(hill, color = Color(0xFF1E3A40))
                    drawRect(Color(0xFF2B5B63), topLeft = Offset(0f, h * 0.66f), size = Size(w, h * 0.34f))
                    drawLine(Color(0x88FFE4A1), Offset(w * 0.52f, h * 0.74f), Offset(w * 0.80f, h * 0.74f), w * 0.03f, StrokeCap.Round)
                    drawLine(Color(0x66FFE4A1), Offset(w * 0.58f, h * 0.82f), Offset(w * 0.74f, h * 0.82f), w * 0.025f, StrokeCap.Round)
                }

                "art_hotpot_night" -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF3A1A16), Color(0xFF7C2D12))))
                    drawCircle(Color(0xFF94A3B8), w * 0.34f, Offset(w * 0.5f, h * 0.48f))
                    drawArc(Color(0xFFDC2626), 90f, 180f, true, Offset(w * 0.20f, h * 0.18f), Size(w * 0.60f, h * 0.60f))
                    drawArc(Color(0xFFFEF3C7), -90f, 180f, true, Offset(w * 0.20f, h * 0.18f), Size(w * 0.60f, h * 0.60f))
                    drawCircle(Color(0xFF22C55E), w * 0.04f, Offset(w * 0.62f, h * 0.42f))
                    drawCircle(Color(0xFFFCA5A5), w * 0.045f, Offset(w * 0.36f, h * 0.52f))
                }

                "art_snow_peak" -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF2C4A68), Color(0xFF7FA6C4), Color(0xFFD6E4F0))))
                    drawCircle(Color(0x88FFFFFF), w * 0.13f, Offset(w * 0.25f, h * 0.24f))
                    val peak = Path().apply {
                        moveTo(0f, h)
                        lineTo(w * 0.46f, h * 0.30f)
                        lineTo(w * 0.74f, h * 0.56f)
                        lineTo(w * 0.88f, h * 0.42f)
                        lineTo(w, h)
                        close()
                    }
                    drawPath(peak, color = Color(0xFF3B5773))
                    val snowCap = Path().apply {
                        moveTo(w * 0.46f, h * 0.30f)
                        lineTo(w * 0.32f, h * 0.50f)
                        lineTo(w * 0.44f, h * 0.46f)
                        lineTo(w * 0.52f, h * 0.52f)
                        lineTo(w * 0.61f, h * 0.44f)
                        close()
                    }
                    drawPath(snowCap, color = Color(0xFFF8FAFC))
                }

                "art_forest_trail" -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF1F4438), Color(0xFF4F7B64), Color(0xFFA2C2A8))))
                    drawCircle(Color(0x55FEF08A), w * 0.22f, Offset(w * 0.70f, h * 0.24f))
                    listOf(0.22f to 0.36f, 0.78f to 0.40f, 0.48f to 0.30f).forEach { (cx, topY) ->
                        val tree = Path().apply {
                            moveTo(w * cx, h * topY)
                            lineTo(w * (cx - 0.18f), h * 0.82f)
                            lineTo(w * (cx + 0.18f), h * 0.82f)
                            close()
                        }
                        drawPath(tree, color = Color(0xFF1A3A2E))
                    }
                    val trail = Path().apply {
                        moveTo(w * 0.44f, h)
                        lineTo(w * 0.50f, h * 0.58f)
                        lineTo(w * 0.56f, h)
                        close()
                    }
                    drawPath(trail, color = Color(0xFFD6C4A8))
                }

                "art_sea_pier" -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFFBAE6FD), Color(0xFF0284C7))))
                    drawRect(Color(0xFF0369A1), topLeft = Offset(0f, h * 0.56f), size = Size(w, h * 0.44f))
                    val pier = Path().apply {
                        moveTo(w * 0.38f, h)
                        lineTo(w * 0.46f, h * 0.58f)
                        lineTo(w * 0.54f, h * 0.58f)
                        lineTo(w * 0.62f, h)
                        close()
                    }
                    drawPath(pier, color = Color(0xFF92400E))
                    drawCircle(Color(0xFFFFFBEB), w * 0.11f, Offset(w * 0.74f, h * 0.28f))
                }

                "art_matcha_cake" -> {
                    drawRect(Brush.linearGradient(listOf(Color(0xFFECFCCB), Color(0xFFBBF7D0))))
                    drawOval(Color.White, Offset(w * 0.16f, h * 0.54f), Size(w * 0.68f, h * 0.26f))
                    val cake = Path().apply {
                        moveTo(w * 0.26f, h * 0.62f)
                        lineTo(w * 0.74f, h * 0.62f)
                        lineTo(w * 0.74f, h * 0.34f)
                        lineTo(w * 0.26f, h * 0.44f)
                        close()
                    }
                    drawPath(cake, color = Color(0xFF4D7C0F))
                    drawLine(Color(0xFFFFFBEB), Offset(w * 0.27f, h * 0.52f), Offset(w * 0.73f, h * 0.46f), w * 0.045f)
                    drawCircle(Color(0xFFEF4444), w * 0.07f, Offset(w * 0.62f, h * 0.30f))
                }

                "art_neon_street" -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF312E81))))
                    drawRoundRect(Color(0xFF1E293B), Offset(w * 0.10f, h * 0.28f), Size(w * 0.30f, h * 0.72f), CornerRadius(6f, 6f))
                    drawRoundRect(Color(0xFF1E293B), Offset(w * 0.56f, h * 0.22f), Size(w * 0.34f, h * 0.78f), CornerRadius(6f, 6f))
                    drawRoundRect(Color(0xFFEC4899), Offset(w * 0.18f, h * 0.38f), Size(w * 0.16f, h * 0.08f), CornerRadius(4f, 4f))
                    drawRoundRect(Color(0xFF38BDF8), Offset(w * 0.62f, h * 0.32f), Size(w * 0.20f, h * 0.08f), CornerRadius(4f, 4f))
                    drawRoundRect(Color(0xFFFACC15), Offset(w * 0.64f, h * 0.48f), Size(w * 0.14f, h * 0.07f), CornerRadius(4f, 4f))
                }

                "art_cinema_night" -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF18181B), Color(0xFF3F1D2E))))
                    drawRoundRect(Color(0xFFFEF3C7), Offset(w * 0.16f, h * 0.28f), Size(w * 0.68f, h * 0.38f), CornerRadius(w * 0.08f, w * 0.08f))
                    drawLine(Color(0xFFD97706), Offset(w * 0.36f, h * 0.28f), Offset(w * 0.36f, h * 0.66f), w * 0.02f)
                    drawCircle(Color(0xFFDC2626), w * 0.09f, Offset(w * 0.60f, h * 0.47f))
                }

                "art_autumn_leaves" -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF78350F), Color(0xFFD97706), Color(0xFFFDE68A))))
                    listOf(
                        Triple(0.28f, 0.30f, Color(0xFFFACC15)),
                        Triple(0.64f, 0.26f, Color(0xFFF59E0B)),
                        Triple(0.48f, 0.46f, Color(0xFFEA580C)),
                        Triple(0.74f, 0.56f, Color(0xFFFDE047)),
                        Triple(0.26f, 0.62f, Color(0xFFF59E0B)),
                    ).forEach { (cx, cy, col) ->
                        drawCircle(col, w * 0.12f, Offset(w * cx, h * cy))
                    }
                }

                "art_bookstore" -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF3E2723), Color(0xFF6D4C41))))
                    drawLine(Color(0xFFD7CCC8), Offset(w * 0.12f, h * 0.58f), Offset(w * 0.88f, h * 0.58f), w * 0.03f)
                    drawRoundRect(Color(0xFF0D9488), Offset(w * 0.18f, h * 0.30f), Size(w * 0.13f, h * 0.27f), CornerRadius(4f, 4f))
                    drawRoundRect(Color(0xFFD97706), Offset(w * 0.34f, h * 0.26f), Size(w * 0.14f, h * 0.31f), CornerRadius(4f, 4f))
                    drawRoundRect(Color(0xFFDC2626), Offset(w * 0.52f, h * 0.34f), Size(w * 0.12f, h * 0.23f), CornerRadius(4f, 4f))
                    drawRoundRect(Color(0xFF2563EB), Offset(w * 0.68f, h * 0.28f), Size(w * 0.13f, h * 0.29f), CornerRadius(4f, 4f))
                }

                "art_cozy_cat" -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFFDE68A), Color(0xFFF59E0B))))
                    val leftEar = Path().apply {
                        moveTo(w * 0.30f, h * 0.42f)
                        lineTo(w * 0.28f, h * 0.22f)
                        lineTo(w * 0.44f, h * 0.32f)
                        close()
                    }
                    val rightEar = Path().apply {
                        moveTo(w * 0.70f, h * 0.42f)
                        lineTo(w * 0.72f, h * 0.22f)
                        lineTo(w * 0.56f, h * 0.32f)
                        close()
                    }
                    drawPath(leftEar, color = Color(0xFF92400E))
                    drawPath(rightEar, color = Color(0xFF92400E))
                    drawCircle(Color(0xFFB45309), w * 0.24f, Offset(w * 0.50f, h * 0.50f))
                    drawCircle(Color(0xFFFFFBEB), w * 0.04f, Offset(w * 0.42f, h * 0.47f))
                    drawCircle(Color(0xFFFFFBEB), w * 0.04f, Offset(w * 0.58f, h * 0.47f))
                    drawCircle(Color(0xFFFB7185), w * 0.035f, Offset(w * 0.50f, h * 0.55f))
                }

                "art_starry_camp" -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF0B132B), Color(0xFF1C2541), Color(0xFF3A506B))))
                    listOf(0.22f to 0.20f, 0.46f to 0.16f, 0.74f to 0.24f, 0.82f to 0.38f, 0.30f to 0.36f).forEach { (x, y) ->
                        drawCircle(Color(0xFFFEF08A), w * 0.022f, Offset(w * x, h * y))
                    }
                    val tent = Path().apply {
                        moveTo(w * 0.50f, h * 0.38f)
                        lineTo(w * 0.18f, h * 0.82f)
                        lineTo(w * 0.82f, h * 0.82f)
                        close()
                    }
                    drawPath(tent, color = Color(0xFFE07A5F))
                    val door = Path().apply {
                        moveTo(w * 0.50f, h * 0.54f)
                        lineTo(w * 0.38f, h * 0.82f)
                        lineTo(w * 0.62f, h * 0.82f)
                        close()
                    }
                    drawPath(door, color = Color(0xFFFDE68A))
                }

                else -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF64748B))))
                    drawRoundRect(Color(0xFFFEF3C7), Offset(w * 0.26f, h * 0.32f), Size(w * 0.48f, h * 0.36f), CornerRadius(w * 0.08f, w * 0.08f))
                    drawLine(Color(0x99BAE6FD), Offset(w * 0.20f, h * 0.16f), Offset(w * 0.14f, h * 0.30f), w * 0.025f, StrokeCap.Round)
                    drawLine(Color(0x99BAE6FD), Offset(w * 0.78f, h * 0.18f), Offset(w * 0.72f, h * 0.32f), w * 0.025f, StrokeCap.Round)
                    drawCircle(Color(0xFFF59E0B), w * 0.12f, Offset(w * 0.50f, h * 0.50f), style = Stroke(w * 0.03f))
                }
            }
        }

        // 底部柔和渐变与胶片感短标签（全屏看图器中自动隐藏，避免与底部文字重叠）
        if (showCaptionOverlay && caption.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.58f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.56f),
                        ),
                    )
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                Text(
                    text = caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}
