package com.uiui.calculator.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uiui.calculator.theme.GlassButtonGroup
import com.uiui.calculator.theme.GlassGroupDivider
import com.uiui.calculator.theme.GlassSpring
import com.uiui.calculator.theme.LiquidGlassTheme
import kotlin.math.abs

private data class SecondaryLineState(
    val text: String,
    val isEvaluated: Boolean
)

private data class PrimaryEvalTransitionKey(
    val isEvaluated: Boolean,
    val expressionKey: String
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalculatorDisplay(
    primaryText: String,
    secondaryText: String,
    isEvaluated: Boolean,
    isCompact: Boolean,
    activeCursorOffset: Int? = null,
    onTapCursorOffset: (Int) -> Unit = {},
    onSwipeBackspace: () -> Unit,
    onPaste: (String) -> Unit,
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    val traits = LiquidGlassTheme.traits
    val context = LocalContext.current
    val view = LocalView.current

    var showClipboardPill by remember { mutableStateOf(false) }
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(primaryText) {
        if (showClipboardPill) showClipboardPill = false
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(isEvaluated) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulated += dragAmount
                    },
                    onDragEnd = {
                        if (abs(dragAccumulated) > 56f && !isEvaluated) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onSwipeBackspace()
                        }
                        dragAccumulated = 0f
                    }
                )
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { showClipboardPill = false },
                onLongClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    showClipboardPill = !showClipboardPill
                }
            ),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Bottom
    ) {
        AnimatedVisibility(
            visible = showClipboardPill,
            enter = fadeIn(GlassSpring.glassMorph()) + scaleIn(GlassSpring.glassMorph(), initialScale = 0.88f),
            exit = fadeOut(GlassSpring.colorTransition()) + scaleOut(GlassSpring.colorTransition(), targetScale = 0.92f)
        ) {
            ClipboardGlassPill(
                onCopy = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Calculator Result", primaryText))
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    showClipboardPill = false
                    onNotify("Copied \"$primaryText\"")
                },
                onPaste = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    val pasted = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                    if (!pasted.isNullOrBlank()) {
                        onPaste(pasted)
                        onNotify("Pasted value")
                    }
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    showClipboardPill = false
                },
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        val secondaryTarget = remember(secondaryText, isEvaluated) {
            SecondaryLineState(text = secondaryText, isEvaluated = isEvaluated)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompact) 26.dp else 36.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            AnimatedContent(
                targetState = secondaryTarget,
                transitionSpec = {
                    if (traits.reduceMotion) {
                        fadeIn(GlassSpring.fromResponse(0.08, 1.0)) togetherWith
                            fadeOut(GlassSpring.fromResponse(0.08, 1.0))
                    } else if (targetState.isEvaluated && targetState.text.isNotEmpty()) {
                        (slideInVertically(GlassSpring.fromDurationBounce(0.32, 0.0)) { it } +
                            scaleIn(
                                animationSpec = GlassSpring.fromDurationBounce(0.32, 0.0),
                                initialScale = 1.24f,
                                transformOrigin = TransformOrigin(1f, 1f)
                            ) +
                            fadeIn(GlassSpring.fromDurationBounce(0.24, 0.0))) togetherWith
                            fadeOut(GlassSpring.fromDurationBounce(0.16, 0.0))
                    } else {
                        fadeIn(GlassSpring.fromDurationBounce(0.20, 0.0)) togetherWith
                            fadeOut(GlassSpring.fromDurationBounce(0.16, 0.0))
                    }
                },
                label = "secondaryExpressionRise"
            ) { state ->
                if (state.text.isNotEmpty()) {
                    val secScroll = rememberScrollState()
                    LaunchedEffect(state.text) {
                        secScroll.scrollTo(secScroll.maxValue)
                    }
                    Text(
                        text = state.text,
                        style = typography.displayExpression.copy(
                            fontSize = if (isCompact) 18.sp else 24.sp,
                            lineHeight = if (isCompact) 22.sp else 30.sp
                        ),
                        color = colors.secondaryLabel,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        textAlign = TextAlign.End,
                        modifier = Modifier.horizontalScroll(secScroll)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isCompact) 2.dp else 4.dp))

        val maxFont = if (isCompact) 44.sp else if (traits.isLandscape) 48.sp else 76.sp
        val minFont = if (isCompact) 24.sp else 32.sp

        val evalKey = remember(isEvaluated, secondaryText) {
            PrimaryEvalTransitionKey(
                isEvaluated = isEvaluated,
                expressionKey = if (isEvaluated) secondaryText else ""
            )
        }

        AnimatedContent(
            targetState = evalKey,
            transitionSpec = {
                if (traits.reduceMotion || !targetState.isEvaluated) {
                    fadeIn(GlassSpring.fromResponse(0.05, 1.0)) togetherWith
                        fadeOut(GlassSpring.fromResponse(0.05, 1.0))
                } else {
                    (slideInVertically(GlassSpring.fromDurationBounce(0.30, 0.0)) { it / 3 } +
                        scaleIn(
                            animationSpec = GlassSpring.fromDurationBounce(0.30, 0.0),
                            initialScale = 0.90f,
                            transformOrigin = TransformOrigin(1f, 0.85f)
                        ) +
                        fadeIn(GlassSpring.fromDurationBounce(0.22, 0.0))) togetherWith
                        (slideOutVertically(GlassSpring.fromDurationBounce(0.22, 0.0)) { -it / 4 } +
                            fadeOut(GlassSpring.fromDurationBounce(0.16, 0.0)))
                }
            },
            label = "primaryNumericTransition",
            modifier = Modifier.fillMaxWidth()
        ) {
            AutoSizingDisplayText(
                text = primaryText,
                baseStyle = typography.displayPrimary,
                maxFontSize = maxFont,
                minFontSize = minFont,
                reduceMotion = traits.reduceMotion,
                color = colors.label,
                caretColor = colors.systemOrange,
                activeCursorOffset = activeCursorOffset,
                enableCursorTap = !isEvaluated,
                onTapCursorOffset = { offset ->
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    showClipboardPill = false
                    onTapCursorOffset(offset)
                },
                onLongPress = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    showClipboardPill = !showClipboardPill
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}

@Composable
private fun AutoSizingDisplayText(
    text: String,
    baseStyle: TextStyle,
    maxFontSize: TextUnit,
    minFontSize: TextUnit,
    reduceMotion: Boolean,
    color: Color,
    caretColor: Color,
    activeCursorOffset: Int?,
    enableCursorTap: Boolean,
    onTapCursorOffset: (Int) -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val scrollState = rememberScrollState()
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    // Only run the blink transition while a mid-expression cursor is active.
    val caretAlpha = if (activeCursorOffset != null) {
        val infiniteTransition = rememberInfiniteTransition(label = "caretBlink")
        val alpha by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520),
                repeatMode = RepeatMode.Reverse
            ),
            label = "caretAlpha"
        )
        alpha
    } else {
        0f
    }

    LaunchedEffect(text, activeCursorOffset) {
        if (activeCursorOffset == null) {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.CenterEnd
    ) {
        val availableWidthPx = constraints.maxWidth
        val targetFontSizeSp = remember(text, availableWidthPx, maxFontSize, minFontSize) {
            var candidate = maxFontSize.value
            val floor = minFontSize.value
            while (candidate > floor) {
                val measured = textMeasurer.measure(
                    text = text,
                    style = baseStyle.copy(fontSize = candidate.sp, lineHeight = (candidate * 1.08f).sp),
                    maxLines = 1,
                    softWrap = false
                )
                if (measured.size.width <= availableWidthPx) break
                candidate = (candidate - 4f).coerceAtLeast(floor)
            }
            candidate
        }

        val animatedFontSizeSp by animateFloatAsState(
            targetValue = targetFontSizeSp,
            animationSpec = if (reduceMotion) {
                GlassSpring.fromResponse(0.05, 1.0)
            } else {
                GlassSpring.fromDurationBounce(0.24, 0.0)
            },
            label = "displayFontScale"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = text,
                style = baseStyle.copy(
                    fontSize = animatedFontSizeSp.sp,
                    lineHeight = (animatedFontSizeSp * 1.08f).sp
                ),
                color = color,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End,
                onTextLayout = { textLayoutResult = it },
                modifier = Modifier
                    .pointerInput(text, enableCursorTap) {
                        detectTapGestures(
                            onTap = { tapPos ->
                                if (enableCursorTap) {
                                    val layout = textLayoutResult ?: return@detectTapGestures
                                    val idx = layout.getOffsetForPosition(tapPos)
                                    onTapCursorOffset(idx)
                                }
                            },
                            onLongPress = { onLongPress() }
                        )
                    }
                    .drawWithContent {
                        drawContent()
                        val offset = activeCursorOffset
                        val layout = textLayoutResult
                        if (offset != null && layout != null && caretAlpha > 0.01f) {
                            val safeOffset = offset.coerceIn(0, text.length)
                            val rect = layout.getCursorRect(safeOffset)
                            val caretWidth = 2.6.dp.toPx()
                            val verticalPad = rect.height * 0.10f
                            drawRoundRect(
                                color = caretColor.copy(alpha = caretAlpha),
                                topLeft = Offset(
                                    x = (rect.left - caretWidth / 2f).coerceIn(0f, size.width - caretWidth),
                                    y = rect.top + verticalPad
                                ),
                                size = Size(caretWidth, (rect.height - verticalPad * 2f).coerceAtLeast(8f)),
                                cornerRadius = CornerRadius(caretWidth / 2f, caretWidth / 2f)
                            )
                        }
                    }
            )
        }
    }
}

@Composable
private fun ClipboardGlassPill(
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    val view = LocalView.current

    GlassButtonGroup(
        modifier = modifier
            .height(40.dp)
            .padding(horizontal = 2.dp),
        tintColor = colors.sheetSurface,
        tintAmount = 0.68
    ) {
        Box(
            modifier = Modifier
                .height(40.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button
                ) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onCopy()
                }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Copy",
                style = typography.subheadline.copy(fontWeight = FontWeight.Medium),
                color = colors.label
            )
        }
        GlassGroupDivider(height = 18.dp)
        Box(
            modifier = Modifier
                .height(40.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button
                ) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onPaste()
                }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Paste",
                style = typography.subheadline.copy(fontWeight = FontWeight.Medium),
                color = colors.label
            )
        }
    }
}
