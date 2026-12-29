package com.uiui.calculator.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.Capsule
import com.uiui.calculator.domain.BinaryOperator
import com.uiui.calculator.domain.CalculatorCoreState
import com.uiui.calculator.domain.PostfixOperator
import com.uiui.calculator.ui.CalculatorAction
import com.uiui.calculator.theme.GlassSpring
import com.uiui.calculator.theme.LiquidGlassTheme

@Composable
fun BasicKeypad(
    core: CalculatorCoreState,
    isCapsuleMode: Boolean,
    spacing: Dp,
    onAction: (CalculatorAction) -> Unit,
    onToggleModeMenu: () -> Unit,
    fillVertical: Boolean = false,
    modifier: Modifier = Modifier
) {
    val typography = LiquidGlassTheme.typography
    val traits = LiquidGlassTheme.traits
    val morphSpringDp = if (traits.reduceMotion) GlassSpring.fromResponse<Dp>(0.05, 1.0) else GlassSpring.glassMorph()
    val morphSpringFloat = if (traits.reduceMotion) GlassSpring.fromResponse<Float>(0.05, 1.0) else GlassSpring.glassMorph()

    // Capsule() renders as a circle when width == height and morphs into a pill as row height shrinks.
    val keyShape = Capsule()

    val animatedSpacing by animateDpAsState(
        targetValue = spacing,
        animationSpec = morphSpringDp,
        label = "keypadSpacing"
    )
    val animatedDigitSp by animateFloatAsState(
        targetValue = if (isCapsuleMode) 23f else 33f,
        animationSpec = morphSpringFloat,
        label = "digitFontSize"
    )
    val animatedOpSp by animateFloatAsState(
        targetValue = if (isCapsuleMode) 25f else 36f,
        animationSpec = morphSpringFloat,
        label = "opFontSize"
    )
    val animatedUtilSp by animateFloatAsState(
        targetValue = if (isCapsuleMode) 20f else 28f,
        animationSpec = morphSpringFloat,
        label = "utilFontSize"
    )
    val animatedGlyphSize by animateDpAsState(
        targetValue = if (isCapsuleMode) 20.dp else 28.dp,
        animationSpec = morphSpringDp,
        label = "glyphSize"
    )

    val digitStyle = typography.keypadDigit.copy(
        fontSize = animatedDigitSp.sp,
        lineHeight = (animatedDigitSp + 3f).sp
    )
    val operatorStyle = typography.keypadDigit.copy(
        fontSize = animatedOpSp.sp,
        lineHeight = (animatedOpSp + 2f).sp,
        fontWeight = if (isCapsuleMode) FontWeight.Medium else FontWeight.Normal
    )
    val utilityStyle = typography.keypadDigit.copy(
        fontSize = animatedUtilSp.sp,
        lineHeight = (animatedUtilSp + 4f).sp,
        fontWeight = if (isCapsuleMode) FontWeight.Medium else FontWeight.Normal
    )

    BoxWithConstraints(modifier = modifier) {
        val circleSize = ((maxWidth - animatedSpacing * 3) / 4f).coerceAtLeast(44.dp)
        val capsuleHeight = (circleSize * 0.64f).coerceIn(44.dp, 58.dp)
        val morphedRowHeight by animateDpAsState(
            targetValue = if (isCapsuleMode) capsuleHeight else circleSize,
            animationSpec = morphSpringDp,
            label = "circleToCapsuleHeight"
        )

        @Composable
        fun ColumnScope.KeypadRow(content: @Composable RowScope.() -> Unit) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (fillVertical) Modifier.weight(1f)
                        else Modifier.height(morphedRowHeight)
                    ),
                horizontalArrangement = Arrangement.spacedBy(animatedSpacing),
                content = content
            )
        }

        fun RowScope.keyModifier(): Modifier =
            Modifier
                .weight(1f)
                .fillMaxHeight()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillVertical) Modifier.fillMaxHeight() else Modifier),
            verticalArrangement = Arrangement.spacedBy(animatedSpacing)
        ) {
            KeypadRow {
                CalculatorKeyButton(
                    modifier = keyModifier(),
                    tone = CalculatorKeyTone.Utility,
                    shape = keyShape,
                    contentDescription = if (core.showAllClear) "All Clear" else "Backspace (hold for All Clear)",
                    onClick = { onAction(CalculatorAction.BackspaceOrClear) },
                    onLongClick = { onAction(CalculatorAction.AllClear) }
                ) { contentColor ->
                    AnimatedContent(
                        targetState = core.showAllClear,
                        transitionSpec = {
                            if (traits.reduceMotion) {
                                fadeIn(GlassSpring.fromResponse(0.08, 1.0)) togetherWith
                                    fadeOut(GlassSpring.fromResponse(0.08, 1.0))
                            } else {
                                (fadeIn(GlassSpring.fromResponse(0.20, 0.92)) +
                                    scaleIn(GlassSpring.fromResponse(0.22, 0.85), initialScale = 0.72f)) togetherWith
                                    (fadeOut(GlassSpring.fromResponse(0.15, 1.0)) +
                                        scaleOut(GlassSpring.fromResponse(0.16, 1.0), targetScale = 0.72f))
                            }
                        },
                        label = "clearSymbolReplace"
                    ) { showAllClear ->
                        if (showAllClear) {
                            Text(
                                text = "AC",
                                style = utilityStyle,
                                color = contentColor,
                                maxLines = 1
                            )
                        } else {
                            BackspaceGlyph(
                                color = contentColor,
                                modifier = Modifier.size(animatedGlyphSize)
                            )
                        }
                    }
                }

                CalculatorKeyButton(
                    modifier = keyModifier(),
                    tone = CalculatorKeyTone.Utility,
                    shape = keyShape,
                    contentDescription = "Toggle Sign",
                    onClick = { onAction(CalculatorAction.ToggleSign) }
                ) { contentColor ->
                    PlusMinusGlyph(color = contentColor, modifier = Modifier.size(animatedGlyphSize))
                }

                CalculatorTextKey(
                    label = "%",
                    tone = CalculatorKeyTone.Utility,
                    textStyle = utilityStyle,
                    shape = keyShape,
                    contentDescription = "Percent",
                    modifier = keyModifier(),
                    onClick = { onAction(CalculatorAction.PostfixOp(PostfixOperator.PERCENT)) }
                )

                CalculatorTextKey(
                    label = "÷",
                    tone = CalculatorKeyTone.Operator,
                    textStyle = operatorStyle,
                    isActive = core.activeTrailingOperator == BinaryOperator.DIVIDE,
                    shape = keyShape,
                    contentDescription = "Divide",
                    modifier = keyModifier(),
                    onClick = { onAction(CalculatorAction.BinaryOp(BinaryOperator.DIVIDE)) }
                )
            }

            KeypadRow {
                for (d in listOf('7', '8', '9')) {
                    CalculatorTextKey(
                        label = d.toString(),
                        tone = CalculatorKeyTone.Digit,
                        textStyle = digitStyle,
                        shape = keyShape,
                        modifier = keyModifier(),
                        onClick = { onAction(CalculatorAction.Digit(d)) }
                    )
                }
                CalculatorTextKey(
                    label = "×",
                    tone = CalculatorKeyTone.Operator,
                    textStyle = operatorStyle,
                    isActive = core.activeTrailingOperator == BinaryOperator.MULTIPLY,
                    shape = keyShape,
                    contentDescription = "Multiply",
                    modifier = keyModifier(),
                    onClick = { onAction(CalculatorAction.BinaryOp(BinaryOperator.MULTIPLY)) }
                )
            }

            KeypadRow {
                for (d in listOf('4', '5', '6')) {
                    CalculatorTextKey(
                        label = d.toString(),
                        tone = CalculatorKeyTone.Digit,
                        textStyle = digitStyle,
                        shape = keyShape,
                        modifier = keyModifier(),
                        onClick = { onAction(CalculatorAction.Digit(d)) }
                    )
                }
                CalculatorTextKey(
                    label = "−",
                    tone = CalculatorKeyTone.Operator,
                    textStyle = operatorStyle,
                    isActive = core.activeTrailingOperator == BinaryOperator.SUBTRACT,
                    shape = keyShape,
                    contentDescription = "Subtract",
                    modifier = keyModifier(),
                    onClick = { onAction(CalculatorAction.BinaryOp(BinaryOperator.SUBTRACT)) }
                )
            }

            KeypadRow {
                for (d in listOf('1', '2', '3')) {
                    CalculatorTextKey(
                        label = d.toString(),
                        tone = CalculatorKeyTone.Digit,
                        textStyle = digitStyle,
                        shape = keyShape,
                        modifier = keyModifier(),
                        onClick = { onAction(CalculatorAction.Digit(d)) }
                    )
                }
                CalculatorTextKey(
                    label = "+",
                    tone = CalculatorKeyTone.Operator,
                    textStyle = operatorStyle,
                    isActive = core.activeTrailingOperator == BinaryOperator.ADD,
                    shape = keyShape,
                    contentDescription = "Add",
                    modifier = keyModifier(),
                    onClick = { onAction(CalculatorAction.BinaryOp(BinaryOperator.ADD)) }
                )
            }

            KeypadRow {
                CalculatorKeyButton(
                    modifier = keyModifier(),
                    tone = CalculatorKeyTone.Digit,
                    shape = keyShape,
                    contentDescription = "Calculator Mode Menu",
                    onClick = onToggleModeMenu
                ) { contentColor ->
                    CalculatorModeGlyph(
                        color = contentColor,
                        modifier = Modifier.size(animatedGlyphSize)
                    )
                }

                CalculatorTextKey(
                    label = "0",
                    tone = CalculatorKeyTone.Digit,
                    textStyle = digitStyle,
                    shape = keyShape,
                    modifier = keyModifier(),
                    onClick = { onAction(CalculatorAction.Digit('0')) }
                )

                CalculatorTextKey(
                    label = ".",
                    tone = CalculatorKeyTone.Digit,
                    textStyle = digitStyle,
                    shape = keyShape,
                    contentDescription = "Decimal point",
                    modifier = keyModifier(),
                    onClick = { onAction(CalculatorAction.Decimal) }
                )

                CalculatorTextKey(
                    label = "=",
                    tone = CalculatorKeyTone.Operator,
                    textStyle = operatorStyle,
                    shape = keyShape,
                    contentDescription = "Equals",
                    modifier = keyModifier(),
                    onClick = { onAction(CalculatorAction.Equals) }
                )
            }
        }
    }
}
