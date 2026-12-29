package com.uiui.calculator.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppearanceMode {
    Dark,
    Light
}

@Immutable
data class GlassTraits(
    val isDark: Boolean = true,
    val isElevated: Boolean = false,
    val reduceMotion: Boolean = false,
    val isLandscape: Boolean = false,
    val isCompactHeight: Boolean = false
)

val LocalGlassTraits = staticCompositionLocalOf { GlassTraits() }
