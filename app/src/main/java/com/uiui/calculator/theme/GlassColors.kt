package com.uiui.calculator.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AdaptiveColor(
    val light: Color,
    val lightElevated: Color = light,
    val dark: Color,
    val darkElevated: Color = dark
) {
    fun resolve(traits: GlassTraits): Color = when {
        traits.isDark && traits.isElevated -> darkElevated
        traits.isDark -> dark
        traits.isElevated -> lightElevated
        else -> light
    }
}

private fun rgba(r: Int, g: Int, b: Int, a: Float = 1f): Color =
    Color(r / 255f, g / 255f, b / 255f, a)

object SystemColorPalette {
    val systemRed = AdaptiveColor(
        light = rgba(255, 56, 60),
        dark = rgba(255, 66, 69)
    )

    val systemOrange = AdaptiveColor(
        light = rgba(255, 141, 40),
        dark = rgba(255, 146, 48)
    )

    val systemBlue = AdaptiveColor(
        light = rgba(0, 136, 255),
        dark = rgba(0, 145, 255)
    )

    val systemGray = AdaptiveColor(
        light = rgba(142, 142, 147),
        dark = rgba(142, 142, 147)
    )

    val systemGray2 = AdaptiveColor(
        light = rgba(174, 174, 178),
        dark = rgba(99, 99, 102)
    )

    val systemGray3 = AdaptiveColor(
        light = rgba(199, 199, 204),
        dark = rgba(72, 72, 74)
    )

    val systemGray4 = AdaptiveColor(
        light = rgba(209, 209, 214),
        dark = rgba(58, 58, 60)
    )

    val systemGray5 = AdaptiveColor(
        light = rgba(229, 229, 234),
        dark = rgba(44, 44, 46)
    )

    val systemGray6 = AdaptiveColor(
        light = rgba(242, 242, 247),
        dark = rgba(28, 28, 30)
    )

    val label = AdaptiveColor(
        light = rgba(0, 0, 0),
        dark = rgba(255, 255, 255)
    )

    val secondaryLabel = AdaptiveColor(
        light = rgba(60, 60, 67, 0.60f),
        dark = rgba(235, 235, 245, 0.60f)
    )

    val tertiaryLabel = AdaptiveColor(
        light = rgba(60, 60, 67, 0.30f),
        dark = rgba(235, 235, 245, 0.30f)
    )

    val systemBackground = AdaptiveColor(
        light = rgba(255, 255, 255),
        dark = rgba(0, 0, 0),
        darkElevated = rgba(28, 28, 30)
    )

    val secondarySystemBackground = AdaptiveColor(
        light = rgba(242, 242, 247),
        dark = rgba(28, 28, 30),
        darkElevated = rgba(44, 44, 46)
    )

    val tertiarySystemBackground = AdaptiveColor(
        light = rgba(255, 255, 255),
        dark = rgba(44, 44, 46),
        darkElevated = rgba(58, 58, 60)
    )

    val systemFill = AdaptiveColor(
        light = rgba(120, 120, 128, 0.20f),
        dark = rgba(120, 120, 128, 0.36f)
    )

    val secondarySystemFill = AdaptiveColor(
        light = rgba(120, 120, 128, 0.16f),
        dark = rgba(120, 120, 128, 0.32f)
    )

    val separator = AdaptiveColor(
        light = rgba(60, 60, 67, 0.22f),
        dark = rgba(84, 84, 88, 0.60f)
    )
}

@Immutable
data class GlassColors(
    val systemBackground: Color,
    val secondarySystemBackground: Color,
    val tertiarySystemBackground: Color,
    val label: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val separator: Color,
    val systemFill: Color,
    val secondarySystemFill: Color,
    val systemOrange: Color,
    val systemRed: Color,
    val systemBlue: Color,
    val systemGray: Color,
    val systemGray2: Color,
    val systemGray3: Color,
    val systemGray4: Color,
    val systemGray5: Color,
    val systemGray6: Color,
    val digitKeySurface: Color,
    val digitKeyContent: Color,
    val utilityKeySurface: Color,
    val utilityKeyContent: Color,
    val scientificKeySurface: Color,
    val scientificKeyContent: Color,
    val scientificKeyActiveSurface: Color,
    val scientificKeyActiveContent: Color,
    val operatorKeySurface: Color,
    val operatorKeyContent: Color,
    val operatorKeyActiveSurface: Color,
    val operatorKeyActiveContent: Color,
    val sheetScrim: Color,
    val sheetSurface: Color
)

fun resolveGlassColors(traits: GlassTraits): GlassColors {
    val orange = SystemColorPalette.systemOrange.resolve(traits)
    val gray = SystemColorPalette.systemGray.resolve(traits)
    val gray2 = SystemColorPalette.systemGray2.resolve(traits)
    val gray3 = SystemColorPalette.systemGray3.resolve(traits)
    val gray4 = SystemColorPalette.systemGray4.resolve(traits)
    val gray5 = SystemColorPalette.systemGray5.resolve(traits)
    val gray6 = SystemColorPalette.systemGray6.resolve(traits)
    val label = SystemColorPalette.label.resolve(traits)
    val bg = SystemColorPalette.systemBackground.resolve(traits)
    val secondaryBg = SystemColorPalette.secondarySystemBackground.resolve(traits)
    val tertiaryBg = SystemColorPalette.tertiarySystemBackground.resolve(traits)

    return if (traits.isDark) {
        GlassColors(
            systemBackground = bg,
            secondarySystemBackground = secondaryBg,
            tertiarySystemBackground = tertiaryBg,
            label = label,
            secondaryLabel = SystemColorPalette.secondaryLabel.resolve(traits),
            tertiaryLabel = SystemColorPalette.tertiaryLabel.resolve(traits),
            separator = SystemColorPalette.separator.resolve(traits),
            systemFill = SystemColorPalette.systemFill.resolve(traits),
            secondarySystemFill = SystemColorPalette.secondarySystemFill.resolve(traits),
            systemOrange = orange,
            systemRed = SystemColorPalette.systemRed.resolve(traits),
            systemBlue = SystemColorPalette.systemBlue.resolve(traits),
            systemGray = gray,
            systemGray2 = gray2,
            systemGray3 = gray3,
            systemGray4 = gray4,
            systemGray5 = gray5,
            systemGray6 = gray6,
            digitKeySurface = gray5.copy(alpha = 0.88f),
            digitKeyContent = Color.White,
            utilityKeySurface = gray2.copy(alpha = 0.86f),
            utilityKeyContent = Color.White,
            scientificKeySurface = gray6.copy(alpha = 0.90f),
            scientificKeyContent = Color.White,
            scientificKeyActiveSurface = gray.copy(alpha = 0.92f),
            scientificKeyActiveContent = Color.Black,
            operatorKeySurface = orange.copy(alpha = 0.94f),
            operatorKeyContent = Color.White,
            operatorKeyActiveSurface = Color.White.copy(alpha = 0.96f),
            operatorKeyActiveContent = orange,
            sheetScrim = Color.Black.copy(alpha = 0.44f),
            sheetSurface = rgba(22, 22, 26, 0.74f)
        )
    } else {
        GlassColors(
            systemBackground = secondaryBg,
            secondarySystemBackground = bg,
            tertiarySystemBackground = tertiaryBg,
            label = label,
            secondaryLabel = SystemColorPalette.secondaryLabel.resolve(traits),
            tertiaryLabel = SystemColorPalette.tertiaryLabel.resolve(traits),
            separator = SystemColorPalette.separator.resolve(traits),
            systemFill = SystemColorPalette.systemFill.resolve(traits),
            secondarySystemFill = SystemColorPalette.secondarySystemFill.resolve(traits),
            systemOrange = orange,
            systemRed = SystemColorPalette.systemRed.resolve(traits),
            systemBlue = SystemColorPalette.systemBlue.resolve(traits),
            systemGray = gray,
            systemGray2 = gray2,
            systemGray3 = gray3,
            systemGray4 = gray4,
            systemGray5 = gray5,
            systemGray6 = gray6,
            digitKeySurface = Color.White.copy(alpha = 0.88f),
            digitKeyContent = Color.Black,
            utilityKeySurface = gray4.copy(alpha = 0.82f),
            utilityKeyContent = Color.Black,
            scientificKeySurface = gray5.copy(alpha = 0.84f),
            scientificKeyContent = Color.Black,
            scientificKeyActiveSurface = gray2.copy(alpha = 0.88f),
            scientificKeyActiveContent = Color.White,
            operatorKeySurface = orange.copy(alpha = 0.94f),
            operatorKeyContent = Color.White,
            operatorKeyActiveSurface = Color.White.copy(alpha = 0.96f),
            operatorKeyActiveContent = orange,
            sheetScrim = Color.Black.copy(alpha = 0.24f),
            sheetSurface = rgba(248, 248, 253, 0.78f)
        )
    }
}

val LocalGlassColors = staticCompositionLocalOf { resolveGlassColors(GlassTraits()) }
