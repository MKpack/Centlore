package com.centlore.app.core.designsystem.theme

import android.annotation.SuppressLint
import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.centlore.app.R
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.SchemeTonalSpot

enum class AppearanceMode(@StringRes val labelRes: Int) {
    LIGHT(R.string.theme_mode_light),
    DARK(R.string.theme_mode_dark),
    SYSTEM(R.string.theme_mode_system),
}

// 6 套精选 HCT 70/20/10 主题色板（严格对齐 v3.2 README.md 与 11_theme_settings.html）
enum class CentlorePalettePreset(
    @StringRes val titleRes: Int,
    @StringRes val tagRes: Int,
    val swatchContainer: Color,
    val swatchPrimary: Color,
    val lightScheme: ColorScheme,
    val darkScheme: ColorScheme,
) {
    NORDIC_TEAL(
        titleRes = R.string.theme_preset_teal,
        tagRes = R.string.theme_preset_teal_sub,
        swatchContainer = Color(0xFFCBEBE6),
        swatchPrimary = Color(0xFF0E6E67),
        lightScheme = lightColorScheme(
            surface = Color(0xFFF4F8F7),
            background = Color(0xFFF4F8F7),
            surfaceContainerLow = Color(0xFFEBF1EF),
            surfaceContainer = Color(0xFFE1EAE7),
            surfaceContainerHigh = Color(0xFFD6E2DF),
            onSurface = Color(0xFF141E1D),
            onBackground = Color(0xFF141E1D),
            onSurfaceVariant = Color(0xFF586664),
            outlineVariant = Color(0xFFCBD8D5),
            primary = Color(0xFF0E6E67),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFCBEBE6),
            onPrimaryContainer = Color(0xFF052E2B),
        ),
        darkScheme = darkColorScheme(
            surface = Color(0xFF101716), // 严禁 #000000 纯黑
            background = Color(0xFF101716),
            surfaceContainerLow = Color(0xFF17201F),
            surfaceContainer = Color(0xFF1E2928),
            surfaceContainerHigh = Color(0xFF263332),
            onSurface = Color(0xFFE7F0EE),
            onBackground = Color(0xFFE7F0EE),
            onSurfaceVariant = Color(0xFF9EB0AD),
            outlineVariant = Color(0xFF31403E),
            primary = Color(0xFF8AD5CE),
            onPrimary = Color(0xFF003733),
            primaryContainer = Color(0xFF1B423F),
            onPrimaryContainer = Color(0xFFCBEBE6),
        ),
    ),

    WARM_TERRACOTTA(
        titleRes = R.string.theme_preset_terracotta,
        tagRes = R.string.theme_preset_terracotta_sub,
        swatchContainer = Color(0xFFFFE0CE),
        swatchPrimary = Color(0xFFD64B27),
        lightScheme = lightColorScheme(
            surface = Color(0xFFFAF6F1),
            background = Color(0xFFFAF6F1),
            surfaceContainerLow = Color(0xFFF3EDE6),
            surfaceContainer = Color(0xFFECE4DC),
            surfaceContainerHigh = Color(0xFFE4DBD1),
            onSurface = Color(0xFF1F1916),
            onBackground = Color(0xFF1F1916),
            onSurfaceVariant = Color(0xFF6F645D),
            outlineVariant = Color(0xFFD8CEC5),
            primary = Color(0xFFD64B27),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFE0CE),
            onPrimaryContainer = Color(0xFF3D1406),
        ),
        darkScheme = darkColorScheme(
            surface = Color(0xFF171311),
            background = Color(0xFF171311),
            surfaceContainerLow = Color(0xFF201B18),
            surfaceContainer = Color(0xFF29221E),
            surfaceContainerHigh = Color(0xFF332B26),
            onSurface = Color(0xFFF3ECE7),
            onBackground = Color(0xFFF3ECE7),
            onSurfaceVariant = Color(0xFFB1A49B),
            outlineVariant = Color(0xFF433934),
            primary = Color(0xFFFFB499),
            onPrimary = Color(0xFF4B1504),
            primaryContainer = Color(0xFF492318),
            onPrimaryContainer = Color(0xFFFFDFD0),
        ),
    ),

    COBALT_SALT(
        titleRes = R.string.theme_preset_cobalt,
        tagRes = R.string.theme_preset_cobalt_sub,
        swatchContainer = Color(0xFFD6E4FF),
        swatchPrimary = Color(0xFF1D5BD6),
        lightScheme = lightColorScheme(
            surface = Color(0xFFF5F8FC),
            background = Color(0xFFF5F8FC),
            surfaceContainerLow = Color(0xFFECF1F8),
            surfaceContainer = Color(0xFFE2E9F3),
            surfaceContainerHigh = Color(0xFFD7E0ED),
            onSurface = Color(0xFF151B24),
            onBackground = Color(0xFF151B24),
            onSurfaceVariant = Color(0xFF586374),
            outlineVariant = Color(0xFFCBD4E2),
            primary = Color(0xFF1D5BD6),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD6E4FF),
            onPrimaryContainer = Color(0xFF001A43),
        ),
        darkScheme = darkColorScheme(
            surface = Color(0xFF10141B),
            background = Color(0xFF10141B),
            surfaceContainerLow = Color(0xFF181D26),
            surfaceContainer = Color(0xFF1F2631),
            surfaceContainerHigh = Color(0xFF28303D),
            onSurface = Color(0xFFE6ECF6),
            onBackground = Color(0xFFE6ECF6),
            onSurfaceVariant = Color(0xFF9EABC0),
            outlineVariant = Color(0xFF323C4B),
            primary = Color(0xFFA8C8FF),
            onPrimary = Color(0xFF002E6C),
            primaryContainer = Color(0xFF1C345E),
            onPrimaryContainer = Color(0xFFD6E4FF),
        ),
    ),

    POMELO_GROVE(
        titleRes = R.string.theme_preset_olive,
        tagRes = R.string.theme_preset_olive_sub,
        swatchContainer = Color(0xFFC9F0B6),
        swatchPrimary = Color(0xFF3A6B2C),
        lightScheme = lightColorScheme(
            surface = Color(0xFFF6F8F3),
            background = Color(0xFFF6F8F3),
            surfaceContainerLow = Color(0xFFEDF2E8),
            surfaceContainer = Color(0xFFE4EBDE),
            surfaceContainerHigh = Color(0xFFDAE3D3),
            onSurface = Color(0xFF191E16),
            onBackground = Color(0xFF191E16),
            onSurfaceVariant = Color(0xFF5E6859),
            outlineVariant = Color(0xFFCDD6C6),
            primary = Color(0xFF3A6B2C),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFC9F0B6),
            onPrimaryContainer = Color(0xFF0D2907),
        ),
        darkScheme = darkColorScheme(
            surface = Color(0xFF121611),
            background = Color(0xFF121611),
            surfaceContainerLow = Color(0xFF1A2018),
            surfaceContainer = Color(0xFF222920),
            surfaceContainerHigh = Color(0xFF2C3429),
            onSurface = Color(0xFFEAF0E6),
            onBackground = Color(0xFFEAF0E6),
            onSurfaceVariant = Color(0xFFA3B09E),
            outlineVariant = Color(0xFF354032),
            primary = Color(0xFFA6D993),
            onPrimary = Color(0xFF14380A),
            primaryContainer = Color(0xFF254B1B),
            onPrimaryContainer = Color(0xFFC9F0B6),
        ),
    ),

    FIG_PLUM(
        titleRes = R.string.theme_preset_plum,
        tagRes = R.string.theme_preset_plum_sub,
        swatchContainer = Color(0xFFFFD9E7),
        swatchPrimary = Color(0xFFA62B66),
        lightScheme = lightColorScheme(
            surface = Color(0xFFFCF7F9),
            background = Color(0xFFFCF7F9),
            surfaceContainerLow = Color(0xFFF5ECF0),
            surfaceContainer = Color(0xFFEEE2E8),
            surfaceContainerHigh = Color(0xFFE6D7DF),
            onSurface = Color(0xFF21181C),
            onBackground = Color(0xFF21181C),
            onSurfaceVariant = Color(0xFF6E5F66),
            outlineVariant = Color(0xFFDECED6),
            primary = Color(0xFFA62B66),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFD9E7),
            onPrimaryContainer = Color(0xFF3E0021),
        ),
        darkScheme = darkColorScheme(
            surface = Color(0xFF181215),
            background = Color(0xFF181215),
            surfaceContainerLow = Color(0xFF211A1E),
            surfaceContainer = Color(0xFF2B2227),
            surfaceContainerHigh = Color(0xFF362B31),
            onSurface = Color(0xFFF4EAF0),
            onBackground = Color(0xFFF4EAF0),
            onSurfaceVariant = Color(0xFFB4A3AC),
            outlineVariant = Color(0xFF45363E),
            primary = Color(0xFFFFB0D0),
            onPrimary = Color(0xFF5E0A36),
            primaryContainer = Color(0xFF571C3B),
            onPrimaryContainer = Color(0xFFFFD9E7),
        ),
    ),

    AMBER_GOLD(
        titleRes = R.string.theme_preset_amber,
        tagRes = R.string.theme_preset_amber_sub,
        swatchContainer = Color(0xFFFFE6BA),
        swatchPrimary = Color(0xFFB36B00),
        lightScheme = lightColorScheme(
            surface = Color(0xFFFBF8F1),
            background = Color(0xFFFBF8F1),
            surfaceContainerLow = Color(0xFFF4EFE4),
            surfaceContainer = Color(0xFFEDE6D7),
            surfaceContainerHigh = Color(0xFFE4DCCB),
            onSurface = Color(0xFF201B12),
            onBackground = Color(0xFF201B12),
            onSurfaceVariant = Color(0xFF6D6455),
            outlineVariant = Color(0xFFDBD0BF),
            primary = Color(0xFFB36B00),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFE6BA),
            onPrimaryContainer = Color(0xFF361F00),
        ),
        darkScheme = darkColorScheme(
            surface = Color(0xFF17140E),
            background = Color(0xFF17140E),
            surfaceContainerLow = Color(0xFF201C14),
            surfaceContainer = Color(0xFF2A251B),
            surfaceContainerHigh = Color(0xFF342E23),
            onSurface = Color(0xFFF2ECE0),
            onBackground = Color(0xFFF2ECE0),
            onSurfaceVariant = Color(0xFFB1A794),
            outlineVariant = Color(0xFF423B2F),
            primary = Color(0xFFFFCC7A),
            onPrimary = Color(0xFF4A2800),
            primaryContainer = Color(0xFF4B3510),
            onPrimaryContainer = Color(0xFFFFE6BA),
        ),
    ),
}

// 语义粉彩花盘配色对（深浅双模式自适应，对齐 v3.2 README.md 第 71-80 行）
@Immutable
data class FlowerTonePair(
    val container: Color,
    val content: Color,
)

@Immutable
data class CentloreSemanticPalettes(
    val isDark: Boolean,
    val dining: FlowerTonePair,
    val transit: FlowerTonePair,
    val saladWechat: FlowerTonePair,
    val shoppingAmber: FlowerTonePair,
    val fitnessBank: FlowerTonePair,
    val chartCoral: Color,
    val chartAmber: Color,
    val chartBlue: Color,
)

val LightSemanticPalettes = CentloreSemanticPalettes(
    isDark = false,
    dining = FlowerTonePair(Color(0xFFFFE2CF), Color(0xFFC44D25)),
    transit = FlowerTonePair(Color(0xFFD8EAFF), Color(0xFF1E5EB5)),
    saladWechat = FlowerTonePair(Color(0xFFDAF2D6), Color(0xFF2F6E2A)),
    shoppingAmber = FlowerTonePair(Color(0xFFFDEBC8), Color(0xFF9A5B06)),
    fitnessBank = FlowerTonePair(Color(0xFFFFE0D4), Color(0xFFC44B27)),
    chartCoral = Color(0xFFE0683E),
    chartAmber = Color(0xFFE6A93E),
    chartBlue = Color(0xFF3C82DC),
)

val DarkSemanticPalettes = CentloreSemanticPalettes(
    isDark = true,
    dining = FlowerTonePair(Color(0xFF46281E), Color(0xFFFFB499)),
    transit = FlowerTonePair(Color(0xFF1E344D), Color(0xFFA6CBFF)),
    saladWechat = FlowerTonePair(Color(0xFF223B22), Color(0xFFA8DC9E)),
    shoppingAmber = FlowerTonePair(Color(0xFF42341A), Color(0xFFF5CC7A)),
    fitnessBank = FlowerTonePair(Color(0xFF46281E), Color(0xFFFFB499)),
    chartCoral = Color(0xFFFFB499),
    chartAmber = Color(0xFFF5CC7A),
    chartBlue = Color(0xFFA6CBFF),
)

val LocalCentloreSemanticPalettes = staticCompositionLocalOf { LightSemanticPalettes }

data class CentloreThemeSettings(
    val appearanceMode: AppearanceMode = AppearanceMode.LIGHT,
    val preset: CentlorePalettePreset = CentlorePalettePreset.NORDIC_TEAL,
    val useCustomSeed: Boolean = false,
    val customHue: Float = 186f, // 约对应 #0E6E67 青瓷色相
    val useDynamicColor: Boolean = false,   // 系统壁纸动态取色
) {
    // 种子色 (HCT)
    val seedColor: Color
        get() = if (useCustomSeed) {
            seedColorFromHue(customHue)
        } else {
            preset.swatchPrimary
        }

    val hexLabel: String
        get() = "#%06X".format(0xFFFFFF and seedColor.toArgb())
}

@SuppressLint("RestrictedApi")
fun seedColorFromHue(hueDegrees: Float): Color {
    val hct = Hct.from(hueDegrees.toDouble().coerceIn(0.0, 360.0), 48.0, 42.0)
    return Color(hct.toInt())
}

// 使用 Google Material Color Utilities (SchemeTonalSpot + Hct) 为任意自定义种子色派生 70/20/10 双模式色阶
@SuppressLint("RestrictedApi")
fun buildTonalSpotScheme(seed: Color, isDark: Boolean): ColorScheme {
    val hct = Hct.fromInt(seed.toArgb())
    val scheme = SchemeTonalSpot(hct, isDark, 0.0)
    val n = scheme.neutralPalette
    val nv = scheme.neutralVariantPalette
    val p = scheme.primaryPalette
    return if (!isDark) {
        val surface = Color(n.tone(97))
        lightColorScheme(
            surface = surface,
            background = surface,
            surfaceContainerLow = Color(n.tone(94)),
            surfaceContainer = Color(n.tone(91)),
            surfaceContainerHigh = Color(n.tone(88)),
            onSurface = Color(n.tone(11)),
            onBackground = Color(n.tone(11)),
            onSurfaceVariant = Color(nv.tone(40)),
            outlineVariant = Color(nv.tone(83)),
            primary = Color(p.tone(40)),
            onPrimary = Color(p.tone(100)),
            primaryContainer = Color(p.tone(90)),
            onPrimaryContainer = Color(p.tone(12)),
        )
    } else {
        // 严禁纯黑 #000000，采用 tone(8) 深色微色相底面
        val surface = Color(n.tone(8))
        darkColorScheme(
            surface = surface,
            background = surface,
            surfaceContainerLow = Color(n.tone(12)),
            surfaceContainer = Color(n.tone(16)),
            surfaceContainerHigh = Color(n.tone(20)),
            onSurface = Color(n.tone(92)),
            onBackground = Color(n.tone(92)),
            onSurfaceVariant = Color(nv.tone(70)),
            outlineVariant = Color(nv.tone(25)),
            primary = Color(p.tone(80)),
            onPrimary = Color(p.tone(20)),
            primaryContainer = Color(p.tone(28)),
            onPrimaryContainer = Color(p.tone(90)),
        )
    }
}
