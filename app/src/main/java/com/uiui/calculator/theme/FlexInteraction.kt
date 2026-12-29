package com.uiui.calculator.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.tanh

enum class FlexVariant {
    Automatic,
    UltraSmall,
    Small,
    Large,
    LiquidLens,
    Menu
}

@Immutable
data class FlexSpec(
    val pressedScale: Float,
    val maxMovementPx: Float,
    val pressResponse: Double,
    val pressDamping: Double,
    val releaseResponse: Double,
    val releaseDamping: Double,
    val glowIntensity: Float
) {
    companion object {
        fun forVariant(variant: FlexVariant): FlexSpec = when (variant) {
            FlexVariant.UltraSmall -> FlexSpec(
                pressedScale = 1.03f,
                maxMovementPx = 4.5f,
                pressResponse = 0.24,
                pressDamping = 0.64,
                releaseResponse = 0.38,
                releaseDamping = 0.44,
                glowIntensity = 0.95f
            )
            FlexVariant.Small, FlexVariant.Automatic -> FlexSpec(
                pressedScale = 1.03f,
                maxMovementPx = 6f,
                pressResponse = 0.24,
                pressDamping = 0.64,
                releaseResponse = 0.40,
                releaseDamping = 0.45,
                glowIntensity = 0.90f
            )
            FlexVariant.LiquidLens -> FlexSpec(
                pressedScale = 1.05f,
                maxMovementPx = 8f,
                pressResponse = 0.28,
                pressDamping = 0.62,
                releaseResponse = 0.44,
                releaseDamping = 0.54,
                glowIntensity = 0.78f
            )
            FlexVariant.Menu -> FlexSpec(
                pressedScale = 1.02f,
                maxMovementPx = 4f,
                pressResponse = 0.18,
                pressDamping = 0.60,
                releaseResponse = 0.42,
                releaseDamping = 0.55,
                glowIntensity = 0.55f
            )
            FlexVariant.Large -> FlexSpec(
                pressedScale = 1.015f,
                maxMovementPx = 4f,
                pressResponse = 0.30,
                pressDamping = 0.68,
                releaseResponse = 0.36,
                releaseDamping = 0.60,
                glowIntensity = 0.35f
            )
        }
    }
}

internal fun softLimitDisplacement(value: Float, limit: Float): Float {
    if (limit <= 0f) return 0f
    return (tanh((value / limit).toDouble()) * limit).toFloat()
}

@Stable
class FlexState {
    var pressGlow by mutableFloatStateOf(0f)
        internal set
    var isPressed by mutableStateOf(false)
        internal set
    var touchX by mutableFloatStateOf(0.5f)
        internal set
    var touchY by mutableFloatStateOf(0.5f)
        internal set
}

@androidx.compose.runtime.Composable
fun rememberFlexState(): FlexState = remember { FlexState() }

// Tracks fingertip position for press glow and springs scale/translation on release; disabled under reduceMotion.
fun Modifier.flexInteraction(
    state: FlexState,
    variant: FlexVariant = FlexVariant.Automatic,
    enabled: Boolean = true
): Modifier = composed {
    val traits = LocalGlassTraits.current
    val spec = remember(variant) { FlexSpec.forVariant(variant) }
    val scope = rememberCoroutineScope()

    val scaleAnim = remember { Animatable(1f) }
    val txAnim = remember { Animatable(0f) }
    val tyAnim = remember { Animatable(0f) }
    val glowAnim = remember { Animatable(0f) }

    this
        .pointerInput(enabled, traits.reduceMotion, spec) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val startPos = down.position
                val widthF = size.width.toFloat().coerceAtLeast(1f)
                val heightF = size.height.toFloat().coerceAtLeast(1f)

                state.isPressed = true
                state.touchX = (startPos.x / widthF).coerceIn(0f, 1f)
                state.touchY = (startPos.y / heightF).coerceIn(0f, 1f)

                scope.launch {
                    glowAnim.animateTo(
                        targetValue = spec.glowIntensity,
                        animationSpec = GlassSpring.fromResponse(0.15, 0.92)
                    ) { state.pressGlow = value }
                }
                if (!traits.reduceMotion) {
                    scope.launch {
                        scaleAnim.animateTo(
                            targetValue = spec.pressedScale,
                            animationSpec = GlassSpring.fromResponse(spec.pressResponse, spec.pressDamping)
                        )
                    }
                }

                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) break

                    state.touchX = (change.position.x / widthF).coerceIn(0f, 1f)
                    state.touchY = (change.position.y / heightF).coerceIn(0f, 1f)

                    if (!traits.reduceMotion) {
                        val dx = softLimitDisplacement((change.position.x - startPos.x) * 0.16f, spec.maxMovementPx)
                        val dy = softLimitDisplacement((change.position.y - startPos.y) * 0.16f, spec.maxMovementPx)
                        if (abs(dx - txAnim.targetValue) > 0.25f) {
                            scope.launch { txAnim.snapTo(dx) }
                        }
                        if (abs(dy - tyAnim.targetValue) > 0.25f) {
                            scope.launch { tyAnim.snapTo(dy) }
                        }
                    }
                }

                state.isPressed = false

                scope.launch {
                    glowAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = GlassSpring.fromResponse(0.30, 0.90)
                    ) { state.pressGlow = value }
                }
                if (!traits.reduceMotion) {
                    scope.launch {
                        scaleAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = GlassSpring.fromResponse(spec.releaseResponse, spec.releaseDamping)
                        )
                    }
                    scope.launch {
                        txAnim.animateTo(
                            targetValue = 0f,
                            animationSpec = GlassSpring.fromResponse(spec.releaseResponse, spec.releaseDamping)
                        )
                    }
                    scope.launch {
                        tyAnim.animateTo(
                            targetValue = 0f,
                            animationSpec = GlassSpring.fromResponse(spec.releaseResponse, spec.releaseDamping)
                        )
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = scaleAnim.value
            scaleY = scaleAnim.value
            translationX = txAnim.value
            translationY = tyAnim.value
        }
}
