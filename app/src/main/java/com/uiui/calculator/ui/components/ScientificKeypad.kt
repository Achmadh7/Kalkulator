package com.uiui.calculator.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.Capsule
import com.uiui.calculator.domain.AngleUnit
import com.uiui.calculator.domain.BinaryOperator
import com.uiui.calculator.domain.CalculatorCoreState
import com.uiui.calculator.domain.MathConstant
import com.uiui.calculator.domain.PostfixOperator
import com.uiui.calculator.domain.PrefixFunction
import com.uiui.calculator.ui.CalculatorAction
import com.uiui.calculator.theme.LiquidGlassTheme

private data class SciKeySpec(
    val label: String,
    val contentDescription: String = label,
    val isActive: Boolean = false,
    val action: CalculatorAction
)

@Composable
fun ScientificKeypad(
    core: CalculatorCoreState,
    spacing: Dp,
    fillVertical: Boolean,
    onAction: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val is2nd = core.isSecondFunction
    val pillShape = Capsule()
    val sciStyle = LiquidGlassTheme.typography.keypadScientific.copy(
        fontSize = if (fillVertical) 15.sp else 14.sp,
        lineHeight = 18.sp
    )

    val rows: List<List<SciKeySpec>> = listOf(
        listOf(
            SciKeySpec("(", "Left parenthesis", action = CalculatorAction.LeftParen),
            SciKeySpec(")", "Right parenthesis", action = CalculatorAction.RightParen),
            SciKeySpec("mc", "Memory clear", action = CalculatorAction.MemoryClear),
            SciKeySpec("m+", "Memory add", action = CalculatorAction.MemoryAdd),
            SciKeySpec("m−", "Memory subtract", action = CalculatorAction.MemorySubtract),
            SciKeySpec("mr", "Memory recall", isActive = core.hasMemory, action = CalculatorAction.MemoryRecall)
        ),
        listOf(
            SciKeySpec("2ⁿᵈ", "Second functions", isActive = is2nd, action = CalculatorAction.ToggleSecondFunction),
            SciKeySpec("x²", "Square", action = CalculatorAction.PostfixOp(PostfixOperator.SQUARE)),
            SciKeySpec("x³", "Cube", action = CalculatorAction.PostfixOp(PostfixOperator.CUBE)),
            SciKeySpec("xʸ", "Power", action = CalculatorAction.BinaryOp(BinaryOperator.POWER)),
            if (!is2nd) {
                SciKeySpec("eˣ", "Exponential", action = CalculatorAction.PrefixFn(PrefixFunction.EXP))
            } else {
                SciKeySpec("yˣ", "y to the power of x", action = CalculatorAction.BinaryOp(BinaryOperator.POWER))
            },
            if (!is2nd) {
                SciKeySpec("10ˣ", "Ten to the x", action = CalculatorAction.PrefixFn(PrefixFunction.TEN_POW))
            } else {
                SciKeySpec("2ˣ", "Two to the x", action = CalculatorAction.PrefixFn(PrefixFunction.TWO_POW))
            }
        ),
        listOf(
            SciKeySpec("¹/ₓ", "Reciprocal", action = CalculatorAction.PrefixFn(PrefixFunction.RECIPROCAL)),
            SciKeySpec("²√x", "Square root", action = CalculatorAction.PrefixFn(PrefixFunction.SQRT)),
            SciKeySpec("³√x", "Cube root", action = CalculatorAction.PrefixFn(PrefixFunction.CBRT)),
            SciKeySpec("ʸ√x", "yth root", action = CalculatorAction.BinaryOp(BinaryOperator.Y_ROOT)),
            if (!is2nd) {
                SciKeySpec("ln", "Natural log", action = CalculatorAction.PrefixFn(PrefixFunction.LN))
            } else {
                SciKeySpec("logᵧ", "Log base y", action = CalculatorAction.BinaryOp(BinaryOperator.LOG_BASE))
            },
            if (!is2nd) {
                SciKeySpec("log₁₀", "Log base 10", action = CalculatorAction.PrefixFn(PrefixFunction.LOG10))
            } else {
                SciKeySpec("log₂", "Log base 2", action = CalculatorAction.PrefixFn(PrefixFunction.LOG2))
            }
        ),
        listOf(
            SciKeySpec("x!", "Factorial", action = CalculatorAction.PostfixOp(PostfixOperator.FACTORIAL)),
            if (!is2nd) {
                SciKeySpec("sin", "Sine", action = CalculatorAction.PrefixFn(PrefixFunction.SIN))
            } else {
                SciKeySpec("sin⁻¹", "Arc sine", action = CalculatorAction.PrefixFn(PrefixFunction.ASIN))
            },
            if (!is2nd) {
                SciKeySpec("cos", "Cosine", action = CalculatorAction.PrefixFn(PrefixFunction.COS))
            } else {
                SciKeySpec("cos⁻¹", "Arc cosine", action = CalculatorAction.PrefixFn(PrefixFunction.ACOS))
            },
            if (!is2nd) {
                SciKeySpec("tan", "Tangent", action = CalculatorAction.PrefixFn(PrefixFunction.TAN))
            } else {
                SciKeySpec("tan⁻¹", "Arc tangent", action = CalculatorAction.PrefixFn(PrefixFunction.ATAN))
            },
            SciKeySpec("e", "Euler number", action = CalculatorAction.Constant(MathConstant.E)),
            SciKeySpec("EE", "Scientific exponent", action = CalculatorAction.ScientificExponent)
        ),
        listOf(
            SciKeySpec("Rand", "Random number", action = CalculatorAction.Random),
            if (!is2nd) {
                SciKeySpec("sinh", "Hyperbolic sine", action = CalculatorAction.PrefixFn(PrefixFunction.SINH))
            } else {
                SciKeySpec("sinh⁻¹", "Inverse hyperbolic sine", action = CalculatorAction.PrefixFn(PrefixFunction.ASINH))
            },
            if (!is2nd) {
                SciKeySpec("cosh", "Hyperbolic cosine", action = CalculatorAction.PrefixFn(PrefixFunction.COSH))
            } else {
                SciKeySpec("cosh⁻¹", "Inverse hyperbolic cosine", action = CalculatorAction.PrefixFn(PrefixFunction.ACOSH))
            },
            if (!is2nd) {
                SciKeySpec("tanh", "Hyperbolic tangent", action = CalculatorAction.PrefixFn(PrefixFunction.TANH))
            } else {
                SciKeySpec("tanh⁻¹", "Inverse hyperbolic tangent", action = CalculatorAction.PrefixFn(PrefixFunction.ATANH))
            },
            SciKeySpec("π", "Pi", action = CalculatorAction.Constant(MathConstant.PI)),
            SciKeySpec(
                label = if (core.angleUnit == AngleUnit.Deg) "Rad" else "Deg",
                contentDescription = "Switch angle unit",
                isActive = core.angleUnit == AngleUnit.Rad,
                action = CalculatorAction.ToggleAngleUnit
            )
        )
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillVertical) Modifier.weight(1f) else Modifier.height(42.dp)),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                rowItems.forEach { item ->
                    CalculatorTextKey(
                        label = item.label,
                        tone = CalculatorKeyTone.Scientific,
                        textStyle = sciStyle,
                        isActive = item.isActive,
                        shape = pillShape,
                        contentDescription = item.contentDescription,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onAction(item.action) }
                    )
                }
            }
        }
    }
}
