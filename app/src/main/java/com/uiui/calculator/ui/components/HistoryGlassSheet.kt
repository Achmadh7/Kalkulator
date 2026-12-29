package com.uiui.calculator.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import com.kyant.shapes.UnevenRoundedRectangle
import com.uiui.calculator.data.HistoryEntry
import com.uiui.calculator.theme.FlexVariant
import com.uiui.calculator.theme.GlassCard
import com.uiui.calculator.theme.GlassSlideToConfirm
import com.uiui.calculator.theme.GlassStyle
import com.uiui.calculator.theme.GlassSpring
import com.uiui.calculator.theme.LiquidGlassTheme
import com.uiui.calculator.theme.flexInteraction
import com.uiui.calculator.theme.liquidGlassEffect
import com.uiui.calculator.theme.nestedGlassSurface
import com.uiui.calculator.theme.rememberFlexState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class HistorySheetDetent {
    Medium,
    Large
}

enum class SheetDragOutcome {
    SnapMedium,
    SnapLarge,
    Dismiss
}

fun resolveSheetDragOutcome(
    currentDetent: HistorySheetDetent,
    dragDeltaPx: Float,
    stepThresholdPx: Float,
    dismissThresholdPx: Float
): SheetDragOutcome = when (currentDetent) {
    HistorySheetDetent.Medium -> when {
        dragDeltaPx < -stepThresholdPx -> SheetDragOutcome.SnapLarge
        dragDeltaPx > dismissThresholdPx -> SheetDragOutcome.Dismiss
        else -> SheetDragOutcome.SnapMedium
    }
    HistorySheetDetent.Large -> when {
        dragDeltaPx > dismissThresholdPx * 2.1f -> SheetDragOutcome.Dismiss
        dragDeltaPx > stepThresholdPx -> SheetDragOutcome.SnapMedium
        else -> SheetDragOutcome.SnapLarge
    }
}

private enum class HistoryBucket(val title: String) {
    Today("Today"),
    Yesterday("Yesterday"),
    Earlier("Earlier")
}

// Only the outer sheet samples overlayBackdrop; nested pills and cards use nestedGlassSurface.
@Composable
fun HistoryGlassSheet(
    visible: Boolean,
    entries: List<HistoryEntry>,
    onDismiss: () -> Unit,
    onRecall: (HistoryEntry) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit,
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    val traits = LiquidGlassTheme.traits
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var isEditing by remember { mutableStateOf(false) }
    var detent by remember { mutableStateOf(HistorySheetDetent.Medium) }
    var activeDragDeltaPx by remember { mutableFloatStateOf(0f) }
    val dismissOffsetY = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (!visible) {
            isEditing = false
            detent = HistorySheetDetent.Medium
            activeDragDeltaPx = 0f
            dismissOffsetY.snapTo(0f)
        }
    }

    LaunchedEffect(entries.size) {
        if (entries.isEmpty()) {
            isEditing = false
        }
    }

    val stepThresholdPx = with(density) { 56.dp.toPx() }
    val dismissThresholdPx = with(density) { 104.dp.toPx() }
    val listState = rememberLazyListState()

    fun applySheetDragDelta(dragAmount: Float) {
        activeDragDeltaPx += dragAmount
        if (traits.isLandscape) {
            scope.launch {
                dismissOffsetY.snapTo((dismissOffsetY.value + dragAmount).coerceAtLeast(0f))
            }
        } else if (detent == HistorySheetDetent.Medium && activeDragDeltaPx > 0f) {
            scope.launch {
                dismissOffsetY.snapTo(activeDragDeltaPx * 0.85f)
            }
        } else {
            scope.launch {
                dismissOffsetY.snapTo(0f)
            }
        }
    }

    fun settleSheetDrag(velocityY: Float = 0f) {
        val delta = activeDragDeltaPx + (velocityY * 0.08f)
        activeDragDeltaPx = 0f
        if (traits.isLandscape) {
            scope.launch {
                if (dismissOffsetY.value + (velocityY * 0.08f) > dismissThresholdPx) {
                    onDismiss()
                } else {
                    dismissOffsetY.animateTo(0f, GlassSpring.sheet())
                }
            }
        } else {
            val outcome = resolveSheetDragOutcome(
                currentDetent = detent,
                dragDeltaPx = delta,
                stepThresholdPx = stepThresholdPx,
                dismissThresholdPx = dismissThresholdPx
            )
            when (outcome) {
                SheetDragOutcome.SnapLarge -> {
                    detent = HistorySheetDetent.Large
                    scope.launch { dismissOffsetY.animateTo(0f, GlassSpring.sheet()) }
                }
                SheetDragOutcome.SnapMedium -> {
                    detent = HistorySheetDetent.Medium
                    scope.launch { dismissOffsetY.animateTo(0f, GlassSpring.sheet()) }
                }
                SheetDragOutcome.Dismiss -> {
                    onDismiss()
                }
            }
        }
    }

    val sheetNestedScroll = remember(traits.isLandscape, detent) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                val draggingSheet = abs(activeDragDeltaPx) > 0.5f || dismissOffsetY.value > 0.5f
                if (draggingSheet) {
                    if (detent == HistorySheetDetent.Large && activeDragDeltaPx > 0f && activeDragDeltaPx + available.y <= 0f) {
                        val consumed = -activeDragDeltaPx
                        activeDragDeltaPx = 0f
                        scope.launch { dismissOffsetY.snapTo(0f) }
                        return Offset(0f, consumed)
                    }
                    applySheetDragDelta(available.y)
                    return Offset(0f, available.y)
                }
                if (!traits.isLandscape && detent == HistorySheetDetent.Medium && available.y < 0f) {
                    applySheetDragDelta(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y > 0f) {
                    applySheetDragDelta(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (abs(activeDragDeltaPx) > 0.5f || dismissOffsetY.value > 0.5f) {
                    settleSheetDrag(velocityY = available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val baseFraction = if (traits.isLandscape) {
        0.88f
    } else if (detent == HistorySheetDetent.Large) {
        0.92f
    } else {
        0.58f
    }

    val animatedBaseFraction by animateFloatAsState(
        targetValue = baseFraction,
        animationSpec = if (traits.reduceMotion) {
            GlassSpring.fromResponse(0.05, 1.0)
        } else {
            GlassSpring.sheet()
        },
        label = "sheetDetentFraction"
    )

    val pillFill = if (traits.isDark) {
        colors.systemGray5.copy(alpha = 0.78f)
    } else {
        colors.systemFill.copy(alpha = 0.24f)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val liveDragFractionAdjust = if (traits.isLandscape) {
            0f
        } else {
            (-activeDragDeltaPx / containerHeightPx)
        }
        val effectiveHeightFraction = (animatedBaseFraction + liveDragFractionAdjust).coerceIn(0.46f, 0.94f)

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(GlassSpring.sheet()),
            exit = fadeOut(GlassSpring.colorTransition())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.sheetScrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(
                if (traits.isLandscape) Alignment.BottomStart else Alignment.BottomCenter
            ),
            enter = slideInVertically(GlassSpring.sheet()) { it } + fadeIn(GlassSpring.sheet()),
            exit = slideOutVertically(GlassSpring.colorTransition()) { it } + fadeOut(GlassSpring.colorTransition())
        ) {
            val sheetShape = UnevenRoundedRectangle(
                topStart = 28.dp,
                topEnd = 28.dp,
                bottomEnd = 0.dp,
                bottomStart = 0.dp
            )
            Column(
                modifier = Modifier
                    .then(
                        if (traits.isLandscape) {
                            Modifier
                                .padding(start = 16.dp)
                                .widthIn(max = 440.dp)
                                .fillMaxWidth(0.56f)
                                .fillMaxHeight(0.88f)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(effectiveHeightFraction)
                        }
                    )
                    .offset { IntOffset(0, dismissOffsetY.value.roundToInt().coerceAtLeast(0)) }
                    .liquidGlassEffect(
                        shape = sheetShape,
                        tintColor = colors.sheetSurface,
                        style = GlassStyle.Overlay,
                        tintAmount = 0.78,
                        dispersion = 0.022f,
                        borderWidth = 1.dp
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(traits.isLandscape, detent) {
                            detectVerticalDragGestures(
                                onDragStart = { activeDragDeltaPx = 0f },
                                onDragEnd = { settleSheetDrag() },
                                onDragCancel = {
                                    activeDragDeltaPx = 0f
                                    scope.launch { dismissOffsetY.animateTo(0f, GlassSpring.sheet()) }
                                },
                                onVerticalDrag = { _, dragAmount -> applySheetDragDelta(dragAmount) }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                enabled = !traits.isLandscape
                            ) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                detent = if (detent == HistorySheetDetent.Medium) {
                                    HistorySheetDetent.Large
                                } else {
                                    HistorySheetDetent.Medium
                                }
                            }
                            .padding(top = 10.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(colors.tertiaryLabel)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.widthIn(min = 64.dp), contentAlignment = Alignment.CenterStart) {
                            if (entries.isNotEmpty()) {
                                val editFlex = rememberFlexState()
                                Box(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .semantics { contentDescription = if (isEditing) "Done editing" else "Edit history" }
                                        .flexInteraction(editFlex, variant = FlexVariant.Menu)
                                        .nestedGlassSurface(
                                            shape = Capsule(),
                                            tintColor = if (isEditing) colors.systemOrange else pillFill,
                                            pressGlow = editFlex.pressGlow,
                                            touchX = editFlex.touchX,
                                            touchY = editFlex.touchY
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button
                                        ) {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            isEditing = !isEditing
                                        }
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isEditing) "Done" else "Edit",
                                        style = typography.subheadline.copy(fontWeight = FontWeight.Medium),
                                        color = if (isEditing) Color.White else colors.systemOrange
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "History",
                                style = typography.headline,
                                color = colors.label
                            )
                            if (entries.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(pillFill)
                                        .padding(horizontal = 7.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = entries.size.toString(),
                                        style = typography.caption1.copy(fontFeatureSettings = "tnum"),
                                        color = colors.secondaryLabel
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.widthIn(min = 64.dp), contentAlignment = Alignment.CenterEnd) {
                            val closeFlex = rememberFlexState()
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .semantics { contentDescription = "Close history" }
                                    .flexInteraction(closeFlex, variant = FlexVariant.Menu)
                                    .nestedGlassSurface(
                                        shape = Capsule(),
                                        tintColor = pillFill,
                                        pressGlow = closeFlex.pressGlow,
                                        touchX = closeFlex.touchX,
                                        touchY = closeFlex.touchY
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button
                                    ) {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                CloseGlyph(color = colors.label, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isEditing && entries.isNotEmpty(),
                    enter = expandVertically(GlassSpring.glassMorph()) + fadeIn(GlassSpring.glassMorph()),
                    exit = shrinkVertically(GlassSpring.colorTransition()) + fadeOut(GlassSpring.colorTransition())
                ) {
                    GlassSlideToConfirm(
                        label = "Slide to clear all (${entries.size})",
                        accentColor = colors.systemRed,
                        onConfirmed = {
                            onClearAll()
                            isEditing = false
                        },
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.6.dp)
                        .background(colors.separator)
                )

                if (entries.isEmpty()) {
                    HistoryEmptyState(
                        title = "No History",
                        subtitle = "Calculations you complete will appear here.",
                        modifier = Modifier.pointerInput(traits.isLandscape, detent) {
                            detectVerticalDragGestures(
                                onDragStart = { activeDragDeltaPx = 0f },
                                onDragEnd = { settleSheetDrag() },
                                onDragCancel = {
                                    activeDragDeltaPx = 0f
                                    scope.launch { dismissOffsetY.animateTo(0f, GlassSpring.sheet()) }
                                },
                                onVerticalDrag = { _, dragAmount -> applySheetDragDelta(dragAmount) }
                            )
                        }
                    )
                } else {
                    val grouped = remember(entries) { groupHistoryByDate(entries) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .nestedScroll(sheetNestedScroll)
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                        grouped.forEach { (bucket, bucketEntries) ->
                            item(key = "section_${bucket.name}") {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = bucket.title,
                                        style = typography.footnote.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.secondaryLabel,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )

                                    GlassCard(cornerRadius = 20.dp) {
                                        bucketEntries.forEachIndexed { index, entry ->
                                            HistoryEntryRow(
                                                entry = entry,
                                                isEditing = isEditing,
                                                onRecall = {
                                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    onRecall(entry)
                                                },
                                                onCopy = {
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Calculator Result", entry.result))
                                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    onNotify("Copied \"${entry.result}\"")
                                                },
                                                onDelete = {
                                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    onDelete(entry.id)
                                                }
                                            )
                                            if (index < bucketEntries.lastIndex) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = if (isEditing) 50.dp else 16.dp, end = 16.dp)
                                                        .height(0.6.dp)
                                                        .background(colors.separator)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HistoryListGlyph(
                color = colors.tertiaryLabel,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = typography.headline,
                color = colors.label,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = typography.subheadline,
                color = colors.secondaryLabel,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun HistoryEntryRow(
    entry: HistoryEntry,
    isEditing: Boolean,
    onRecall: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    val traits = LiquidGlassTheme.traits
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val formattedTime = remember(entry.timestampMillis) { formatTimestamp(entry.timestampMillis) }

    val swipeOffsetX = remember(entry.id) { Animatable(0f) }
    val revealWidthPx = with(density) { 80.dp.toPx() }
    val fullDeletePx = with(density) { 138.dp.toPx() }

    LaunchedEffect(isEditing) {
        if (isEditing && swipeOffsetX.value != 0f) {
            swipeOffsetX.animateTo(0f, GlassSpring.glassMorph())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
    ) {
        if (!isEditing && swipeOffsetX.value < -2f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.systemRed)
                    .clickable(role = Role.Button) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onDelete()
                    }
                    .padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TrashGlyph(color = Color.White, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Delete",
                        style = typography.footnote.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(swipeOffsetX.value.roundToInt(), 0) }
                .background(
                    if (swipeOffsetX.value < -1f) {
                        if (traits.isDark) colors.systemGray5 else Color.White
                    } else {
                        Color.Transparent
                    }
                )
                .pointerInput(isEditing, entry.id) {
                    if (isEditing) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val current = swipeOffsetX.value
                                when {
                                    current <= -fullDeletePx -> {
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        onDelete()
                                    }
                                    current <= -revealWidthPx * 0.55f -> {
                                        swipeOffsetX.animateTo(-revealWidthPx, GlassSpring.glassMorph())
                                    }
                                    else -> {
                                        swipeOffsetX.animateTo(0f, GlassSpring.glassMorph())
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch { swipeOffsetX.animateTo(0f, GlassSpring.glassMorph()) }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = (swipeOffsetX.value + dragAmount).coerceIn(-fullDeletePx * 1.25f, 0f)
                                swipeOffsetX.snapTo(next)
                            }
                        }
                    )
                }
                .clickable(enabled = !isEditing) {
                    if (swipeOffsetX.value < -8f) {
                        scope.launch { swipeOffsetX.animateTo(0f, GlassSpring.glassMorph()) }
                    } else {
                        onRecall()
                    }
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = isEditing,
                enter = expandHorizontally(GlassSpring.glassMorph()) + fadeIn(GlassSpring.glassMorph()),
                exit = shrinkHorizontally(GlassSpring.colorTransition()) + fadeOut(GlassSpring.colorTransition())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = "Delete calculation" }
                            .clickable(role = Role.Button, onClick = onDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        MinusCircleGlyph(
                            circleColor = colors.systemRed,
                            minusColor = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.expression,
                        style = typography.subheadline.copy(fontFeatureSettings = "tnum"),
                        color = colors.secondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (formattedTime.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formattedTime,
                            style = typography.caption1.copy(fontFeatureSettings = "tnum"),
                            color = colors.tertiaryLabel
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = entry.result,
                    style = typography.title2.copy(
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedVisibility(
                visible = !isEditing,
                enter = fadeIn(GlassSpring.glassMorph()),
                exit = fadeOut(GlassSpring.colorTransition())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.systemFill.copy(alpha = 0.55f))
                            .semantics { contentDescription = "Copy result ${entry.result}" }
                            .clickable(role = Role.Button, onClick = onCopy),
                        contentAlignment = Alignment.Center
                    ) {
                        CopyGlyph(color = colors.secondaryLabel, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

private fun formatTimestamp(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return ""
    return runCatching {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestampMillis))
    }.getOrDefault("")
}

private fun groupHistoryByDate(entries: List<HistoryEntry>): List<Pair<HistoryBucket, List<HistoryEntry>>> {
    val startOfToday = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val startOfYesterday = startOfToday - 24L * 60L * 60L * 1000L

    val map = linkedMapOf<HistoryBucket, MutableList<HistoryEntry>>()
    for (entry in entries) {
        val bucket = when {
            entry.timestampMillis >= startOfToday -> HistoryBucket.Today
            entry.timestampMillis >= startOfYesterday -> HistoryBucket.Yesterday
            else -> HistoryBucket.Earlier
        }
        map.getOrPut(bucket) { mutableListOf() }.add(entry)
    }
    return map.entries.map { it.key to it.value }
}
