package com.uiui.calculator.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.kyant.shapes.Capsule
import com.uiui.calculator.theme.FlexVariant
import com.uiui.calculator.theme.GlassHighlightTier
import com.uiui.calculator.theme.GlassStyle
import com.uiui.calculator.theme.GlassSpring
import com.uiui.calculator.theme.LiquidGlassTheme
import com.uiui.calculator.theme.rememberFlexState
import com.uiui.calculator.theme.flexInteraction
import com.uiui.calculator.theme.liquidGlassEffect

enum class CalculatorKeyTone {
    Digit,
    Utility,
    Operator,
    Scientific
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalculatorKeyButton(
    modifier: Modifier = Modifier,
    tone: CalculatorKeyTone,
    isActive: Boolean = false,
    shape: Shape = Capsule(),
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable (contentColor: Color) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val traits = LiquidGlassTheme.traits
    val view = LocalView.current
    val flexState = rememberFlexState()
    val interactionSource = remember { MutableInteractionSource() }

    val targetSurface = when (tone) {
        CalculatorKeyTone.Digit -> colors.digitKeySurface
        CalculatorKeyTone.Utility -> colors.utilityKeySurface
        CalculatorKeyTone.Scientific -> if (isActive) colors.scientificKeyActiveSurface else colors.scientificKeySurface
        CalculatorKeyTone.Operator -> if (isActive) colors.operatorKeyActiveSurface else colors.operatorKeySurface
    }

    val targetContent = when (tone) {
        CalculatorKeyTone.Digit -> colors.digitKeyContent
        CalculatorKeyTone.Utility -> colors.utilityKeyContent
        CalculatorKeyTone.Scientific -> if (isActive) colors.scientificKeyActiveContent else colors.scientificKeyContent
        CalculatorKeyTone.Operator -> if (isActive) colors.operatorKeyActiveContent else colors.operatorKeyContent
    }

    val animatedSurface by animateColorAsState(
        targetValue = targetSurface,
        animationSpec = GlassSpring.colorTransition(),
        label = "keySurface"
    )
    val animatedContent by animateColorAsState(
        targetValue = targetContent,
        animationSpec = GlassSpring.colorTransition(),
        label = "keyContent"
    )

    val tintAmount = when {
        tone == CalculatorKeyTone.Operator -> 0.85
        traits.isDark -> 0.65
        else -> 0.55
    }

    val highlightTier = if (tone == CalculatorKeyTone.Scientific) {
        GlassHighlightTier.Subtle
    } else {
        GlassHighlightTier.Key
    }
    val activeRimBoost = if (isActive) 0.55f else 0f

    Box(
        modifier = modifier
            // Elevate pressed key above neighbors so the 1.03x press scale does not clip.
            .zIndex(if (flexState.isPressed) 2f else 0f)
            .semantics { this.contentDescription = contentDescription }
            .flexInteraction(
                state = flexState,
                variant = if (tone == CalculatorKeyTone.Scientific) FlexVariant.UltraSmall else FlexVariant.Small
            )
            .liquidGlassEffect(
                shape = shape,
                tintColor = animatedSurface,
                style = GlassStyle.Regular,
                highlightTier = highlightTier,
                highlightBoost = activeRimBoost,
                tintAmount = tintAmount,
                pressGlow = flexState.pressGlow,
                touchX = flexState.touchX,
                touchY = flexState.touchY,
                dispersion = if (tone == CalculatorKeyTone.Operator) 0.024f else 0.034f,
                borderWidth = 0.9.dp
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onClick()
                },
                onLongClick = onLongClick?.let { longAction ->
                    {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        longAction()
                    }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        content(animatedContent)
    }
}

@Composable
fun CalculatorTextKey(
    label: String,
    tone: CalculatorKeyTone,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = LiquidGlassTheme.typography.keypadDigit,
    isActive: Boolean = false,
    shape: Shape = Capsule(),
    contentDescription: String = label,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    CalculatorKeyButton(
        modifier = modifier,
        tone = tone,
        isActive = isActive,
        shape = shape,
        contentDescription = contentDescription,
        onClick = onClick,
        onLongClick = onLongClick
    ) { contentColor ->
        Text(
            text = label,
            style = textStyle,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}
