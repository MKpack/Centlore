package com.centlore.domain.model

data class ThemeConfigData(
    val appearanceModeKey: String = "LIGHT",
    val presetKey: String = "NORDIC_TEAL",
    val useCustomSeed: Boolean = false,
    val customHue: Float = 186f,
    val useDynamicColor: Boolean = false,
)
