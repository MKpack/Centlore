package com.centlore.domain.model

// 主题配置数据
data class ThemeConfigData(
    val appearanceModeKey: String = "LIGHT",    // 明暗模式
    val presetKey: String = "NORDIC_TEAL",      // 预设色板
    val useCustomSeed: Boolean = false,         // 是否使用自定义色
    val customHue: Float = 186f,                // 自定义色的颜色
    val useDynamicColor: Boolean = false,       // 是否启动系统壁纸动态取色
)
