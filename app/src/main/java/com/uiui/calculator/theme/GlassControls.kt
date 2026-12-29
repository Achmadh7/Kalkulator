package com.uiui.calculator.theme

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

const val SLIDE_CONFIRM_THRESHOLD = 0.82f

fun computeSlideProgress(offsetPx: Float, maxTravelPx: Float): Float {
    if (maxTravelPx <= 0f) return 0f
    return (offsetPx / maxTravelPx).coerceIn(0f, 1f)
}

fun shouldCommitSlideConfirm(progress: Float, threshold: Float = SLIDE_CONFIRM_THRESHOLD): Boolean =
    progress >= threshold

// Bell curve peaking at 1.0 mid-travel so the switch knob swells into a glass lens while crossing the track.
fun computeSwitchLensExpansion(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    return (4f * p * (1f - p)).coerceIn(0f, 1f)
}

@Composable
fun GlassButtonGroup(
    modifier: Modifier = Modifier,
    tintColor: Color? = null,
    style: GlassStyle = GlassStyle.Regular,
    tintAmount: Double = 0.58,
    shape: Shape = Capsule(),
    content: @Composable RowScope.() -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val traits = LiquidGlassTheme.traits
    val flexState = rememberFlexState()
    val resolvedTint = tintColor ?: if (traits.isDark) {
        colors.systemGray5.copy(alpha = 0.58f)
    } else {
        Color.White.copy(alpha = 0.68f)
    }

    Row(
        modifier = modifier
            .flexInteraction(flexState, variant = FlexVariant.Menu)
            .liquidGlassEffect(
                shape = shape,
                tintColor = resolvedTint,
                style = style,
                tintAmount = tintAmount,
                pressGlow = flexState.pressGlow,
                touchX = flexState.touchX,
                touchY = flexState.touchY,
                dispersion = 0.032f
            )
            .animateContentSize(animationSpec = GlassSpring.glassMorph()),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun GlassGroupDivider(
    height: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(0.8.dp)
            .height(height)
            .background(LiquidGlassTheme.colors.separator)
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    tintColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val traits = LiquidGlassTheme.traits
    val surface = tintColor ?: if (traits.isDark) {
        colors.systemGray5.copy(alpha = 0.62f)
    } else {
        Color.White.copy(alpha = 0.82f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .nestedGlassSurface(
                shape = RoundedRectangle(cornerRadius),
                tintColor = surface,
                borderWidth = 0.75.dp
            ),
        content = content
    )
}

@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp
) {
    if (options.isEmpty()) return
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    val traits = LiquidGlassTheme.traits
    val view = LocalView.current
    val density = LocalDensity.current

    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val animatedIndex by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = if (traits.reduceMotion) {
            GlassSpring.fromResponse(0.05, 1.0)
        } else {
            GlassSpring.glassMorph()
        },
        label = "glassLensIndex"
    )

    val trackTint = if (traits.isDark) {
        colors.systemFill.copy(alpha = 0.40f)
    } else {
        colors.systemFill.copy(alpha = 0.22f)
    }
    val lensTint = if (traits.isDark) {
        colors.systemGray4.copy(alpha = 0.76f)
    } else {
        Color.White.copy(alpha = 0.88f)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(Capsule())
            .background(trackTint)
            .padding(3.dp)
    ) {
        val innerWidthPx = with(density) { maxWidth.toPx() }
        val segmentWidthDp = maxWidth / options.size
        val segmentWidthPx = innerWidthPx / options.size
        val lensOffsetX = (animatedIndex * segmentWidthPx).roundToInt()

        Box(
            modifier = Modifier
                .offset { IntOffset(lensOffsetX, 0) }
                .width(segmentWidthDp)
                .fillMaxHeight()
                .nestedGlassSurface(
                    shape = Capsule(),
                    tintColor = lensTint,
                    borderWidth = 0.9.dp
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, title ->
                val isSelected = index == safeIndex
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) colors.label else colors.secondaryLabel,
                    animationSpec = GlassSpring.colorTransition(),
                    label = "segLabel"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                            contentDescription = title
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!isSelected) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onSelect(index)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = typography.footnote.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val traits = LiquidGlassTheme.traits
    val view = LocalView.current
    val density = LocalDensity.current

    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (traits.reduceMotion) {
            GlassSpring.fromResponse(0.05, 1.0)
        } else {
            GlassSpring.glassMorph()
        },
        label = "switchProgress"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.systemOrange else colors.systemFill,
        animationSpec = GlassSpring.colorTransition(),
        label = "switchTrack"
    )

    val trackWidth = 50.dp
    val trackHeight = 30.dp
    val thumbSize = 24.dp
    val padding = 3.dp
    val flexState = rememberFlexState()
    val lensExpansion = maxOf(
        computeSwitchLensExpansion(progress),
        if (flexState.isPressed) 0.85f else 0f
    )
    val thumbWidth = thumbSize + (6.dp * lensExpansion)
    val maxTravelPx = with(density) { (trackWidth - thumbWidth - padding * 2).toPx().coerceAtLeast(0f) }
    val thumbScale = 1f + (0.10f * lensExpansion)
    val thumbAlpha = 0.96f - (0.34f * lensExpansion)

    Box(
        modifier = modifier
            .width(trackWidth)
            .height(trackHeight)
            .clip(Capsule())
            .background(trackColor)
            .flexInteraction(flexState, variant = FlexVariant.Menu)
            .semantics {
                role = Role.Switch
                this.contentDescription = contentDescription
                stateDescription = if (checked) "On" else "Off"
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onCheckedChange(!checked)
            }
            .padding(padding),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset((progress * maxTravelPx).roundToInt(), 0) }
                .width(thumbWidth)
                .height(thumbSize)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .nestedGlassSurface(
                    shape = Capsule(),
                    tintColor = Color.White.copy(alpha = thumbAlpha),
                    pressGlow = lensExpansion * 0.65f,
                    borderWidth = (0.85f + 0.45f * lensExpansion).dp
                )
        )
    }
}

@Composable
fun GlassSlideToConfirm(
    label: String,
    accentColor: Color,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val typography = LiquidGlassTheme.typography
    val traits = LiquidGlassTheme.traits
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val thumbOffsetPx = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val trackHeight = 48.dp
    val thumbSize = 40.dp
    val trackPadding = 4.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeight)
            .semantics { contentDescription = label }
            .nestedGlassSurface(
                shape = Capsule(),
                tintColor = accentColor.copy(alpha = if (traits.isDark) 0.18f else 0.13f),
                borderWidth = 0.9.dp
            )
            .padding(trackPadding)
    ) {
        val maxTravelPx = with(density) { (maxWidth - thumbSize).toPx().coerceAtLeast(1f) }
        val progress = computeSlideProgress(thumbOffsetPx.value, maxTravelPx)

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(thumbSize + with(density) { thumbOffsetPx.value.coerceAtLeast(0f).toDp() })
                .clip(Capsule())
                .background(accentColor.copy(alpha = 0.22f + 0.36f * progress))
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = thumbSize + 6.dp, end = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (shouldCommitSlideConfirm(progress)) "Release to clear" else label,
                style = typography.footnote.copy(fontWeight = FontWeight.SemiBold),
                color = if (shouldCommitSlideConfirm(progress)) Color.White else accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.alpha((1f - progress * 0.7f).coerceAtLeast(0.35f))
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffsetPx.value.roundToInt(), 0) }
                .size(thumbSize)
                .nestedGlassSurface(
                    shape = Capsule(),
                    tintColor = accentColor.copy(alpha = 0.94f),
                    pressGlow = if (isDragging) 0.9f else 0f,
                    borderWidth = 1.dp
                )
                .pointerInput(maxTravelPx) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isDragging = true
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        },
                        onDragEnd = {
                            isDragging = false
                            val finalProgress = computeSlideProgress(thumbOffsetPx.value, maxTravelPx)
                            scope.launch {
                                if (shouldCommitSlideConfirm(finalProgress)) {
                                    thumbOffsetPx.animateTo(maxTravelPx, GlassSpring.glassMorph())
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    onConfirmed()
                                    thumbOffsetPx.snapTo(0f)
                                } else {
                                    thumbOffsetPx.animateTo(
                                        0f,
                                        if (traits.reduceMotion) GlassSpring.fromResponse(0.05, 1.0)
                                        else GlassSpring.flexRelease()
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            scope.launch {
                                thumbOffsetPx.animateTo(0f, GlassSpring.flexRelease())
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = (thumbOffsetPx.value + dragAmount).coerceIn(0f, maxTravelPx)
                                thumbOffsetPx.snapTo(next)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "››",
                style = typography.headline,
                color = Color.White
            )
        }
    }
}

@Composable
fun GlassToast(
    message: String?,
    onAutoDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    val traits = LiquidGlassTheme.traits

    LaunchedEffect(message) {
        if (message != null) {
            kotlinx.coroutines.delay(1600L)
            onAutoDismiss()
        }
    }

    AnimatedVisibility(
        visible = message != null,
        modifier = modifier,
        enter = slideInVertically(GlassSpring.glassMorph()) { -it / 2 } +
            fadeIn(GlassSpring.glassMorph()) +
            scaleIn(GlassSpring.glassMorph(), initialScale = 0.90f),
        exit = slideOutVertically(GlassSpring.colorTransition()) { -it / 2 } +
            fadeOut(GlassSpring.colorTransition()) +
            scaleOut(GlassSpring.colorTransition(), targetScale = 0.94f)
    ) {
        val text = message ?: return@AnimatedVisibility
        Row(
            modifier = Modifier
                .liquidGlassEffect(
                    shape = Capsule(),
                    tintColor = if (traits.isDark) {
                        colors.sheetSurface.copy(alpha = 0.74f)
                    } else {
                        Color.White.copy(alpha = 0.80f)
                    },
                    style = GlassStyle.Overlay,
                    tintAmount = 0.72,
                    dispersion = 0.032f,
                    borderWidth = 1.dp
                )
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(colors.systemOrange)
            )
            Text(
                text = text,
                style = typography.footnote.copy(
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
