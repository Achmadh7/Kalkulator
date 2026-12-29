package com.uiui.calculator.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow

enum class GlassStyle {
    Regular,
    Clear,
    Overlay
}

enum class GlassHighlightTier {
    Prominent,
    Key,
    Subtle
}

@Immutable
data class GlassHighlightSpec(
    val widthDp: Dp,
    val blurRadiusDp: Dp,
    val alpha: Float
)

fun resolveGlassHighlightSpec(
    tier: GlassHighlightTier,
    isDark: Boolean,
    intensity: Float = 0f
): GlassHighlightSpec {
    val t = intensity.coerceIn(0f, 1f)
    return when (tier) {
        GlassHighlightTier.Prominent -> {
            val rest = if (isDark) 0.72f else 0.78f
            val peak = if (isDark) 0.94f else 0.96f
            GlassHighlightSpec(
                widthDp = 0.85.dp,
                blurRadiusDp = 1.2.dp,
                alpha = rest + (peak - rest) * t
            )
        }
        GlassHighlightTier.Key -> {
            val rest = if (isDark) 0.24f else 0.42f
            val peak = if (isDark) 0.76f else 0.84f
            GlassHighlightSpec(
                widthDp = (0.55f + 0.25f * t).dp,
                blurRadiusDp = 1.6.dp,
                alpha = rest + (peak - rest) * t
            )
        }
        GlassHighlightTier.Subtle -> {
            val rest = if (isDark) 0.12f else 0.26f
            val peak = if (isDark) 0.68f else 0.76f
            GlassHighlightSpec(
                widthDp = (0.45f + 0.25f * t).dp,
                blurRadiusDp = 1.4.dp,
                alpha = rest + (peak - rest) * t
            )
        }
    }
}

val LocalGlassBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }

fun resolveChromaticDispersion(
    requestedDispersion: Float,
    isDark: Boolean
): Float {
    val cap = if (isDark) 0.045f else 0.030f
    return requestedDispersion.coerceIn(0f, cap)
}

@Immutable
data class KyantGlassPreset(
    val blurDp: Dp,
    val refractionHeightDp: Dp,
    val refractionAmountDp: Dp,
    val depthEffect: Boolean,
    val useShadow: Boolean
)

fun resolveKyantGlassPreset(style: GlassStyle): KyantGlassPreset =
    when (style) {
        GlassStyle.Regular -> KyantGlassPreset(
            blurDp = 4.dp,
            refractionHeightDp = 12.dp,
            refractionAmountDp = 24.dp,
            depthEffect = true,
            useShadow = true
        )
        GlassStyle.Clear -> KyantGlassPreset(
            blurDp = 3.dp,
            refractionHeightDp = 9.dp,
            refractionAmountDp = 16.dp,
            depthEffect = false,
            useShadow = false
        )
        GlassStyle.Overlay -> KyantGlassPreset(
            blurDp = 22.dp,
            refractionHeightDp = 18.dp,
            refractionAmountDp = 30.dp,
            depthEffect = true,
            useShadow = true
        )
    }

// Use only on top-level controls and overlay containers; nested children must use nestedGlassSurface.
fun Modifier.liquidGlassEffect(
    shape: Shape,
    tintColor: Color,
    style: GlassStyle = GlassStyle.Regular,
    highlightTier: GlassHighlightTier = GlassHighlightTier.Prominent,
    highlightBoost: Float = 0f,
    tintAmount: Double = 0.5,
    pressGlow: Float = 0f,
    touchX: Float = 0.5f,
    touchY: Float = 0.5f,
    dispersion: Float = 0.032f,
    borderWidth: Dp = 1.dp,
    backdropOverride: Backdrop? = null
): Modifier = composed {
    val traits = LocalGlassTraits.current
    val backdrop = backdropOverride ?: LocalGlassBackdrop.current
    val preset = resolveKyantGlassPreset(style = style)
    val effectiveDispersion = resolveChromaticDispersion(
        requestedDispersion = dispersion,
        isDark = traits.isDark
    )
    val highlightIntensity = maxOf(pressGlow, highlightBoost).coerceIn(0f, 1f)
    val highlightSpec = resolveGlassHighlightSpec(
        tier = highlightTier,
        isDark = traits.isDark,
        intensity = highlightIntensity
    )

    this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(radius = preset.blurDp.toPx())
            lens(
                refractionHeight = preset.refractionHeightDp.toPx(),
                refractionAmount = preset.refractionAmountDp.toPx(),
                depthEffect = preset.depthEffect,
                chromaticAberration = effectiveDispersion > 0f
            )
        },
        highlight = {
            val base = if (style == GlassStyle.Clear) Highlight.Ambient else Highlight.Default
            base.copy(
                width = highlightSpec.widthDp,
                blurRadius = highlightSpec.blurRadiusDp,
                alpha = highlightSpec.alpha
            )
        },
        shadow = {
            if (preset.useShadow) Shadow.Default else null
        },
        onDrawSurface = {
            drawRect(tintColor)

            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(
                            alpha = if (style == GlassStyle.Clear) {
                                if (traits.isDark) 0.16f else 0.36f
                            } else {
                                if (traits.isDark) 0.10f else 0.24f
                            }
                        ),
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = if (traits.isDark) 0.10f else 0.03f)
                    )
                )
            )

            if (style == GlassStyle.Clear) {
                val outline = shape.createOutline(size, layoutDirection, this)
                val outlinePath = Path().apply { addOutline(outline) }
                val rimBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = if (traits.isDark) 0.42f else 0.88f),
                        0.48f to Color.White.copy(alpha = if (traits.isDark) 0.10f else 0.30f),
                        1.0f to Color.White.copy(alpha = if (traits.isDark) 0.24f else 0.56f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
                drawPath(
                    path = outlinePath,
                    brush = rimBrush,
                    style = Stroke(width = borderWidth.toPx().coerceAtLeast(1f))
                )
            }

            if (pressGlow > 0.001f) {
                val cx = touchX.coerceIn(0f, 1f) * size.width
                val cy = touchY.coerceIn(0f, 1f) * size.height
                val radius = maxOf(size.width, size.height).coerceAtLeast(1f) * 0.72f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(
                                alpha = (pressGlow * if (traits.isDark) 0.34f else 0.22f).coerceIn(0f, 0.48f)
                            ),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = radius
                    )
                )
            }
        }
    )
}

// Tonal glass for controls inside an already-blurred overlay so they do not re-sample the raw backdrop behind it.
fun Modifier.nestedGlassSurface(
    shape: Shape,
    tintColor: Color,
    pressGlow: Float = 0f,
    touchX: Float = 0.5f,
    touchY: Float = 0.5f,
    borderWidth: Dp = 0.8.dp
): Modifier = composed {
    val traits = LocalGlassTraits.current

    this
        .clip(shape)
        .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val outlinePath = Path().apply { addOutline(outline) }
            val strokePx = borderWidth.toPx()

            val sheen = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = if (traits.isDark) 0.09f else 0.28f),
                    0.50f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = if (traits.isDark) 0.08f else 0.02f)
                )
            )
            val rimBrush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = if (traits.isDark) 0.24f else 0.75f),
                    0.5f to Color.White.copy(alpha = if (traits.isDark) 0.06f else 0.22f),
                    1.0f to Color.White.copy(alpha = if (traits.isDark) 0.14f else 0.45f)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            val caustic = if (pressGlow > 0.001f) {
                Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (pressGlow * if (traits.isDark) 0.30f else 0.18f).coerceIn(0f, 0.42f)),
                        Color.Transparent
                    ),
                    center = Offset(touchX.coerceIn(0f, 1f) * size.width, touchY.coerceIn(0f, 1f) * size.height),
                    radius = maxOf(size.width, size.height).coerceAtLeast(1f) * 0.72f
                )
            } else {
                null
            }

            onDrawBehind {
                drawPath(path = outlinePath, color = tintColor)
                drawPath(path = outlinePath, brush = sheen)
                if (caustic != null) {
                    drawPath(path = outlinePath, brush = caustic)
                }
                if (strokePx > 0f) {
                    drawPath(path = outlinePath, brush = rimBrush, style = Stroke(width = strokePx))
                }
            }
        }
}

@Composable
fun GlassContainer(
    modifier: Modifier = Modifier,
    spacing: Dp = 10.dp,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = verticalAlignment,
        content = content
    )
}
