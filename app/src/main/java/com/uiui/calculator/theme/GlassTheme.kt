package com.uiui.calculator.theme

import android.content.res.Configuration
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

object LiquidGlassTheme {
    val colors: GlassColors
        @Composable get() = LocalGlassColors.current

    val typography: GlassTypography
        @Composable get() = LocalGlassTypography.current

    val traits: GlassTraits
        @Composable get() = LocalGlassTraits.current
}

@Composable
fun LiquidGlassTheme(
    appearanceMode: AppearanceMode = AppearanceMode.Dark,
    elevated: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = appearanceMode == AppearanceMode.Dark

    val config = LocalConfiguration.current
    val context = LocalContext.current

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        config.screenWidthDp > config.screenHeightDp
    val isCompactHeight = config.screenHeightDp < 480

    val traits = remember(isDark, elevated, reduceMotion, isLandscape, isCompactHeight) {
        GlassTraits(
            isDark = isDark,
            isElevated = elevated,
            reduceMotion = reduceMotion,
            isLandscape = isLandscape,
            isCompactHeight = isCompactHeight
        )
    }

    val colors = remember(traits) { resolveGlassColors(traits) }
    val typography = remember { defaultGlassTypography() }

    CompositionLocalProvider(
        LocalGlassTraits provides traits,
        LocalGlassColors provides colors,
        LocalGlassTypography provides typography,
        content = content
    )
}
