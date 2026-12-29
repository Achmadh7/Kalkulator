package com.uiui.calculator.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

enum class GlassActionPhase {
    Idle,
    Pending,
    Success,
    Error
}

fun canTriggerGlassAction(phase: GlassActionPhase, enabled: Boolean): Boolean =
    enabled && (phase == GlassActionPhase.Idle || phase == GlassActionPhase.Error)

// Peaks at 0.5 during droplet travel and collapses to 0 when fully detached or merged.
fun computeGooeyBridgeFactor(mergeProgress: Float): Float {
    val clamped = mergeProgress.coerceIn(0f, 1f)
    if (clamped <= 0.02f || clamped >= 0.98f) return 0f
    return sin(clamped * PI).toFloat().coerceIn(0f, 1f)
}

@Composable
fun GlassActionButton(
    label: String,
    pendingLabel: String,
    successLabel: String,
    onAction: suspend () -> Unit,
    modifier: Modifier = Modifier,
    errorLabel: String = "Retry",
    enabled: Boolean = true,
    tinted: Boolean = false,
    tintColor: Color? = null,
    contentColor: Color? = null,
    height: Dp = 44.dp,
    resetAfterMs: Long = 0L,
    resetKey: Any? = Unit,
    onActionError: (Throwable) -> Unit = {}
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    val traits = LiquidGlassTheme.traits
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var phase by remember { mutableStateOf(GlassActionPhase.Idle) }
    var runToken by remember { mutableIntStateOf(0) }
    var pillWidthPx by remember { mutableIntStateOf(0) }

    val mergeAnim = remember { Animatable(0f) }
    val checkProgress = remember { Animatable(0f) }
    val successSwell = remember { Animatable(1f) }
    val successGlow = remember { Animatable(0f) }
    val flexState = rememberFlexState()

    val resolvedTint = tintColor ?: if (tinted) {
        colors.systemOrange.copy(alpha = 0.92f)
    } else if (traits.isDark) {
        colors.systemGray5.copy(alpha = 0.34f)
    } else {
        Color.White.copy(alpha = 0.42f)
    }
    val resolvedContent = contentColor ?: if (tinted) Color.White else colors.label
    val glassStyle = if (tinted) GlassStyle.Regular else GlassStyle.Clear

    LaunchedEffect(resetKey) {
        runToken += 1
        phase = GlassActionPhase.Idle
        checkProgress.snapTo(0f)
        successGlow.snapTo(0f)
        successSwell.snapTo(1f)
        if (traits.reduceMotion) {
            mergeAnim.snapTo(0f)
        } else {
            mergeAnim.animateTo(0f, GlassSpring.glassMorph())
        }
    }

    LaunchedEffect(phase, resetAfterMs, runToken) {
        if (phase == GlassActionPhase.Success && resetAfterMs > 0L) {
            val expectedToken = runToken
            delay(resetAfterMs)
            if (runToken == expectedToken && phase == GlassActionPhase.Success) {
                phase = GlassActionPhase.Idle
                checkProgress.snapTo(0f)
                if (traits.reduceMotion) {
                    mergeAnim.snapTo(0f)
                } else {
                    mergeAnim.animateTo(0f, GlassSpring.glassMorph())
                }
            }
        }
    }

    val activeLabel = when (phase) {
        GlassActionPhase.Idle -> label
        GlassActionPhase.Pending -> pendingLabel
        GlassActionPhase.Success -> successLabel
        GlassActionPhase.Error -> errorLabel
    }

    val dropletGapDp = 10.dp
    val dropletGapPx = with(density) { dropletGapDp.toPx() }
    val heightPx = with(density) { height.toPx() }
    val mergeProgress = mergeAnim.value.coerceIn(0f, 1f)
    val bridgeFactor = computeGooeyBridgeFactor(mergeProgress)
    val dropletVisibleAlpha = (1f - ((mergeProgress - 0.72f) / 0.28f).coerceIn(0f, 1f))
    val dropletOffsetPx = ((1f - mergeProgress) * dropletGapPx).roundToInt()

    val isActionable = canTriggerGlassAction(phase, enabled)
    val combinedGlow = maxOf(flexState.pressGlow, successGlow.value)

    val triggerAction = {
        if (canTriggerGlassAction(phase, enabled)) {
            val myToken = runToken + 1
            runToken = myToken
            phase = GlassActionPhase.Pending
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)

            scope.launch {
                if (traits.reduceMotion) {
                    mergeAnim.snapTo(1f)
                } else {
                    launch { mergeAnim.animateTo(1f, GlassSpring.glassMorph()) }
                }

                val result = runCatching { onAction() }
                if (runToken != myToken) return@launch

                if (result.isSuccess) {
                    phase = GlassActionPhase.Success
                    val confirmHaptic = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.KEYBOARD_TAP
                    }
                    view.performHapticFeedback(confirmHaptic)
                    if (traits.reduceMotion) {
                        mergeAnim.snapTo(1f)
                        checkProgress.snapTo(1f)
                    } else {
                        launch { mergeAnim.animateTo(1f, GlassSpring.glassMorph()) }
                        launch {
                            checkProgress.snapTo(0f)
                            checkProgress.animateTo(1f, tween(durationMillis = 320, easing = LinearEasing))
                        }
                        launch {
                            successSwell.animateTo(1.045f, GlassSpring.fromResponse(0.18, 0.72))
                            successSwell.animateTo(1f, GlassSpring.flexRelease())
                        }
                        launch {
                            successGlow.animateTo(0.92f, GlassSpring.fromResponse(0.16, 0.90))
                            successGlow.animateTo(0f, GlassSpring.fromResponse(0.42, 0.92))
                        }
                    }
                } else {
                    phase = GlassActionPhase.Error
                    val err = result.exceptionOrNull() ?: IllegalStateException("Action failed")
                    onActionError(err)
                    checkProgress.snapTo(0f)
                    if (traits.reduceMotion) {
                        mergeAnim.snapTo(0f)
                    } else {
                        mergeAnim.animateTo(0f, GlassSpring.flexRelease())
                    }
                }
            }
        }
    }

    val effectiveAlpha = if (enabled || phase != GlassActionPhase.Idle) 1f else 0.45f
    val extraTrailingSpaceDp = with(density) { ((1f - mergeProgress) * (heightPx + dropletGapPx)).toDp() }

    Box(
        modifier = modifier
            .height(height)
            .alpha(effectiveAlpha)
            .graphicsLayer {
                scaleX = successSwell.value
                scaleY = successSwell.value
            }
            .flexInteraction(flexState, variant = FlexVariant.Menu, enabled = isActionable)
            .semantics {
                role = Role.Button
                contentDescription = activeLabel
                stateDescription = when (phase) {
                    GlassActionPhase.Idle -> "Ready"
                    GlassActionPhase.Pending -> "Busy"
                    GlassActionPhase.Success -> "Done"
                    GlassActionPhase.Error -> "Error"
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = isActionable,
                onClick = triggerAction
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        if (bridgeFactor > 0.01f && pillWidthPx > 0) {
            val bridgeSpanPx = (dropletOffsetPx + heightPx * 0.55f).coerceAtLeast(1f)
            val rimAlpha = if (traits.isDark) 0.24f else 0.60f
            Canvas(
                modifier = Modifier
                    .offset { IntOffset((pillWidthPx - heightPx * 0.28f).roundToInt(), 0) }
                    .width(with(density) { bridgeSpanPx.toDp() })
                    .fillMaxHeight()
            ) {
                val w = size.width
                val h = size.height
                val pinch = h * (0.28f * (1f - bridgeFactor * 0.62f))
                val neckPath = Path().apply {
                    moveTo(0f, h * 0.14f)
                    quadraticTo(w * 0.5f, pinch, w, h * 0.14f)
                    lineTo(w, h * 0.86f)
                    quadraticTo(w * 0.5f, h - pinch, 0f, h * 0.86f)
                    close()
                }
                drawPath(
                    path = neckPath,
                    color = resolvedTint.copy(alpha = (resolvedTint.alpha * bridgeFactor * 0.92f).coerceIn(0f, 1f))
                )
                val topRim = Path().apply {
                    moveTo(0f, h * 0.14f)
                    quadraticTo(w * 0.5f, pinch, w, h * 0.14f)
                }
                drawPath(
                    path = topRim,
                    color = Color.White.copy(alpha = rimAlpha * bridgeFactor),
                    style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Row(
            modifier = Modifier.padding(end = extraTrailingSpaceDp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .height(height)
                    .onSizeChanged { pillWidthPx = it.width }
                    .liquidGlassEffect(
                        shape = Capsule(),
                        tintColor = resolvedTint,
                        style = glassStyle,
                        pressGlow = combinedGlow,
                        touchX = if (successGlow.value > flexState.pressGlow) 0.5f else flexState.touchX,
                        touchY = if (successGlow.value > flexState.pressGlow) 0.5f else flexState.touchY,
                        dispersion = 0.030f
                    )
                    .animateContentSize(animationSpec = GlassSpring.glassMorph())
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = activeLabel,
                    transitionSpec = {
                        fadeIn(GlassSpring.colorTransition()) togetherWith fadeOut(GlassSpring.colorTransition())
                    },
                    label = "actionLabel"
                ) { text ->
                    Text(
                        text = text,
                        style = typography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                        color = resolvedContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (phase == GlassActionPhase.Pending || phase == GlassActionPhase.Success) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.size(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (phase == GlassActionPhase.Pending) {
                            GlassActionSpinner(
                                color = resolvedContent,
                                reduceMotion = traits.reduceMotion
                            )
                        } else {
                            GlassActionCheckmark(
                                progress = checkProgress.value,
                                color = resolvedContent
                            )
                        }
                    }
                }
            }
        }

        if (dropletVisibleAlpha > 0.01f && pillWidthPx > 0) {
            val dropletX = (pillWidthPx + dropletOffsetPx - (mergeProgress * heightPx * 0.65f)).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(dropletX, 0) }
                    .size(height)
                    .alpha(dropletVisibleAlpha)
                    .liquidGlassEffect(
                        shape = Capsule(),
                        tintColor = resolvedTint,
                        style = glassStyle,
                        pressGlow = flexState.pressGlow,
                        touchX = 0.5f,
                        touchY = 0.5f,
                        dispersion = 0.032f
                    ),
                contentAlignment = Alignment.Center
            ) {
                GlassActionArrow(color = resolvedContent)
            }
        }
    }
}

@Composable
private fun GlassActionArrow(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(16.dp)) {
        val stroke = Stroke(
            width = 1.9.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val y = size.height * 0.5f
        drawLine(
            color = color,
            start = Offset(size.width * 0.20f, y),
            end = Offset(size.width * 0.78f, y),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
        val head = Path().apply {
            moveTo(size.width * 0.52f, size.height * 0.24f)
            lineTo(size.width * 0.80f, y)
            lineTo(size.width * 0.52f, size.height * 0.76f)
        }
        drawPath(path = head, color = color, style = stroke)
    }
}

@Composable
private fun GlassActionSpinner(
    color: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val angle = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "actionSpinner")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 780, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spinnerSweep"
        )
        animated
    }

    Canvas(modifier = modifier.size(15.dp)) {
        val strokePx = 1.9.dp.toPx()
        val inset = strokePx / 2f
        val arcSize = Size(size.width - strokePx, size.height - strokePx)
        drawArc(
            color = color.copy(alpha = 0.25f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun GlassActionCheckmark(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier.size(16.dp)) {
        val stroke = Stroke(
            width = 2.0.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val p0 = Offset(size.width * 0.16f, size.height * 0.54f)
        val p1 = Offset(size.width * 0.40f, size.height * 0.78f)
        val p2 = Offset(size.width * 0.86f, size.height * 0.24f)

        val split = 0.38f
        val path = Path().apply {
            moveTo(p0.x, p0.y)
            if (clamped <= split) {
                val t = (clamped / split).coerceIn(0f, 1f)
                lineTo(p0.x + (p1.x - p0.x) * t, p0.y + (p1.y - p0.y) * t)
            } else {
                lineTo(p1.x, p1.y)
                val t = ((clamped - split) / (1f - split)).coerceIn(0f, 1f)
                lineTo(p1.x + (p2.x - p1.x) * t, p1.y + (p2.y - p1.y) * t)
            }
        }
        drawPath(path = path, color = color, style = stroke)
    }
}
