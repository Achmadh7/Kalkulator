package com.uiui.calculator.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.uiui.calculator.ui.components.BasicKeypad
import com.uiui.calculator.ui.components.CalculatorDisplay
import com.uiui.calculator.ui.components.HistoryGlassSheet
import com.uiui.calculator.ui.components.MathNotesScreen
import com.uiui.calculator.ui.components.ModeMenuPopover
import com.uiui.calculator.ui.components.ScientificKeypad
import com.uiui.calculator.ui.components.TopGlassToolbar
import com.uiui.calculator.ui.components.UnitConverterDisplay
import com.uiui.calculator.ui.components.UnitPickerSheet
import com.uiui.calculator.theme.LocalGlassBackdrop
import com.uiui.calculator.theme.GlassToast
import com.uiui.calculator.theme.GlassSpring
import com.uiui.calculator.theme.LiquidGlassTheme

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CalculatorScreen(
    state: CalculatorUiState,
    onAction: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val traits = LiquidGlassTheme.traits
    val isMathNotes = state.mode == CalculatorMode.MathNotes
    val isLandscapeScientific = !isMathNotes && traits.isLandscape
    val isPortraitScientific = !isMathNotes && !isLandscapeScientific && state.mode == CalculatorMode.Scientific

    // Two-tier backdrop: baseBackdrop for controls, overlayBackdrop so sheets blur live keypad content.
    val baseBackdrop = rememberLayerBackdrop {
        drawRect(colors.systemBackground)
        drawContent()
    }

    val overlayBackdrop = rememberLayerBackdrop {
        drawRect(colors.systemBackground)
        drawContent()
    }

    val morphBoundsTransform = remember(traits.reduceMotion) {
        BoundsTransform { _, _ ->
            if (traits.reduceMotion) {
                GlassSpring.fromResponse<Rect>(0.05, 1.0)
            } else {
                GlassSpring.glassMorph<Rect>()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.systemBackground)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(overlayBackdrop)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.systemBackground)
                    .layerBackdrop(baseBackdrop)
            )

            CompositionLocalProvider(LocalGlassBackdrop provides baseBackdrop) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(
                            horizontal = if (isLandscapeScientific) 14.dp else 16.dp,
                            vertical = if (isLandscapeScientific) 6.dp else 10.dp
                        )
                ) {
                    TopGlassToolbar(
                        angleUnit = state.core.angleUnit,
                        showAngleBadge = isLandscapeScientific || isPortraitScientific || isMathNotes,
                        appearanceMode = state.appearanceMode,
                        historyCount = state.history.size,
                        onHistoryClick = { onAction(CalculatorAction.SetHistorySheetVisible(true)) },
                        onToggleAngleUnit = { onAction(CalculatorAction.ToggleAngleUnit) },
                        onCycleAppearance = { onAction(CalculatorAction.CycleAppearanceMode) }
                    )

                    if (isMathNotes) {
                        MathNotesScreen(
                            notesText = state.mathNotesText,
                            evaluation = state.mathNotesEval,
                            angleUnit = state.core.angleUnit,
                            onUpdateNotes = { onAction(CalculatorAction.UpdateMathNotes(it)) },
                            onInsertTemplate = { onAction(CalculatorAction.InsertMathNoteTemplate(it)) },
                            onClearNotes = { onAction(CalculatorAction.ClearMathNotes) },
                            onOpenModeMenu = {
                                onAction(CalculatorAction.SetModeMenuVisible(!state.isModeMenuVisible))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    } else {
                        SharedTransitionLayout(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            AnimatedContent(
                                targetState = isLandscapeScientific,
                                transitionSpec = {
                                    fadeIn(GlassSpring.glassMorph()) togetherWith
                                        fadeOut(GlassSpring.colorTransition())
                                },
                                label = "orientationMorph",
                                modifier = Modifier.fillMaxSize()
                            ) { landscape ->
                                Column(modifier = Modifier.fillMaxSize()) {
                                    val displayModifier = Modifier
                                        .fillMaxWidth()
                                        .weight(if (landscape) 0.28f else 1f)
                                        .sharedBounds(
                                            sharedContentState = rememberSharedContentState(key = "calc_display"),
                                            animatedVisibilityScope = this@AnimatedContent,
                                            boundsTransform = morphBoundsTransform
                                        )
                                        .padding(
                                            horizontal = 6.dp,
                                            vertical = if (landscape) 4.dp else 10.dp
                                        )

                                    if (state.isConvertEnabled) {
                                        UnitConverterDisplay(
                                            primaryText = state.core.primaryDisplayText,
                                            convertedText = state.convertedDisplayText,
                                            fromUnit = state.convertFromUnit,
                                            toUnit = state.convertToUnit,
                                            isCompact = landscape || isPortraitScientific,
                                            onSwapUnits = { onAction(CalculatorAction.SwapConvertUnits) },
                                            onPickFromUnit = { onAction(CalculatorAction.OpenUnitPicker(UnitPickerTarget.From)) },
                                            onPickToUnit = { onAction(CalculatorAction.OpenUnitPicker(UnitPickerTarget.To)) },
                                            onNotify = { onAction(CalculatorAction.ShowToast(it)) },
                                            modifier = displayModifier
                                        )
                                    } else {
                                        CalculatorDisplay(
                                            primaryText = state.core.primaryDisplayText,
                                            secondaryText = state.core.secondaryDisplayText,
                                            isEvaluated = state.core.isEvaluated,
                                            isCompact = landscape || isPortraitScientific,
                                            activeCursorOffset = state.core.activeFormattedCursorOffset,
                                            onTapCursorOffset = { onAction(CalculatorAction.MoveCursor(it)) },
                                            onSwipeBackspace = { onAction(CalculatorAction.BackspaceOrClear) },
                                            onPaste = { onAction(CalculatorAction.PasteText(it)) },
                                            onNotify = { onAction(CalculatorAction.ShowToast(it)) },
                                            modifier = displayModifier
                                        )
                                    }

                                    if (landscape) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(0.72f),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ScientificKeypad(
                                                core = state.core,
                                                spacing = 8.dp,
                                                fillVertical = true,
                                                onAction = onAction,
                                                modifier = Modifier
                                                    .weight(6f)
                                                    .fillMaxHeight()
                                                    .sharedBounds(
                                                        sharedContentState = rememberSharedContentState(key = "sci_keypad"),
                                                        animatedVisibilityScope = this@AnimatedContent,
                                                        boundsTransform = morphBoundsTransform
                                                    )
                                            )
                                            BasicKeypad(
                                                core = state.core,
                                                isCapsuleMode = true,
                                                spacing = 8.dp,
                                                fillVertical = true,
                                                onAction = onAction,
                                                onToggleModeMenu = {
                                                    onAction(CalculatorAction.SetModeMenuVisible(!state.isModeMenuVisible))
                                                },
                                                modifier = Modifier
                                                    .weight(4f)
                                                    .fillMaxHeight()
                                                    .sharedBounds(
                                                        sharedContentState = rememberSharedContentState(key = "basic_keypad"),
                                                        animatedVisibilityScope = this@AnimatedContent,
                                                        boundsTransform = morphBoundsTransform
                                                    )
                                            )
                                        }
                                    } else {
                                        AnimatedVisibility(
                                            visible = isPortraitScientific,
                                            enter = expandVertically(GlassSpring.glassMorph()) + fadeIn(GlassSpring.glassMorph()),
                                            exit = shrinkVertically(GlassSpring.colorTransition()) + fadeOut(GlassSpring.colorTransition())
                                        ) {
                                            Column {
                                                ScientificKeypad(
                                                    core = state.core,
                                                    spacing = 8.dp,
                                                    fillVertical = false,
                                                    onAction = onAction,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .sharedBounds(
                                                            sharedContentState = rememberSharedContentState(key = "sci_keypad"),
                                                            animatedVisibilityScope = this@AnimatedContent,
                                                            boundsTransform = morphBoundsTransform
                                                        )
                                                )
                                                Spacer(modifier = Modifier.height(10.dp))
                                            }
                                        }

                                        BasicKeypad(
                                            core = state.core,
                                            isCapsuleMode = isPortraitScientific,
                                            spacing = if (isPortraitScientific) 9.dp else 12.dp,
                                            fillVertical = false,
                                            onAction = onAction,
                                            onToggleModeMenu = {
                                                onAction(CalculatorAction.SetModeMenuVisible(!state.isModeMenuVisible))
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .sharedBounds(
                                                    sharedContentState = rememberSharedContentState(key = "basic_keypad"),
                                                    animatedVisibilityScope = this@AnimatedContent,
                                                    boundsTransform = morphBoundsTransform
                                                )
                                                .padding(bottom = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.isModeMenuVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onAction(CalculatorAction.SetModeMenuVisible(false)) }
                    )
            )
        }

        CompositionLocalProvider(LocalGlassBackdrop provides overlayBackdrop) {
            ModeMenuPopover(
                visible = state.isModeMenuVisible,
                currentMode = state.mode,
                angleUnit = state.core.angleUnit,
                isConvertEnabled = state.isConvertEnabled,
                onSelectMode = { onAction(CalculatorAction.SelectMode(it)) },
                onToggleAngleUnit = { onAction(CalculatorAction.ToggleAngleUnit) },
                onToggleConvert = { onAction(CalculatorAction.ToggleConvertMode) },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .safeDrawingPadding()
                    .padding(start = 18.dp, bottom = 92.dp)
            )

            HistoryGlassSheet(
                visible = state.isHistorySheetVisible,
                entries = state.history,
                onDismiss = { onAction(CalculatorAction.SetHistorySheetVisible(false)) },
                onRecall = { onAction(CalculatorAction.RecallHistory(it)) },
                onDelete = { onAction(CalculatorAction.DeleteHistory(it)) },
                onClearAll = { onAction(CalculatorAction.ClearAllHistory) },
                onNotify = { onAction(CalculatorAction.ShowToast(it)) }
            )

            UnitPickerSheet(
                target = state.unitPickerTarget,
                selectedCategory = state.convertCategory,
                currentUnit = if (state.unitPickerTarget == UnitPickerTarget.To) {
                    state.convertToUnit
                } else {
                    state.convertFromUnit
                },
                onSelectCategory = { onAction(CalculatorAction.SelectConvertCategory(it)) },
                onSelectUnit = { onAction(CalculatorAction.SelectConvertUnit(it)) },
                onDismiss = { onAction(CalculatorAction.CloseUnitPicker) }
            )

            GlassToast(
                message = state.toastMessage,
                onAutoDismiss = { onAction(CalculatorAction.DismissToast) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 56.dp, start = 20.dp, end = 20.dp)
            )
        }
    }
}
