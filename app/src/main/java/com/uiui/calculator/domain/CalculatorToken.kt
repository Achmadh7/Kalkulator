package com.uiui.calculator.domain

import androidx.compose.runtime.Immutable

enum class MathConstant(val symbol: String) {
    PI("π"),
    E("e")
}

enum class BinaryOperator(
    val symbol: String,
    val precedence: Int,
    val rightAssociative: Boolean = false
) {
    ADD("+", 1),
    SUBTRACT("−", 1),
    MULTIPLY("×", 2),
    DIVIDE("÷", 2),
    POWER("^", 3, rightAssociative = true),
    Y_ROOT("ʸ√", 3, rightAssociative = false),
    LOG_BASE("log_y", 3, rightAssociative = false)
}

enum class PrefixFunction(val displayPrefix: String) {
    SIN("sin("),
    COS("cos("),
    TAN("tan("),
    ASIN("sin⁻¹("),
    ACOS("cos⁻¹("),
    ATAN("tan⁻¹("),
    SINH("sinh("),
    COSH("cosh("),
    TANH("tanh("),
    ASINH("sinh⁻¹("),
    ACOSH("cosh⁻¹("),
    ATANH("tanh⁻¹("),
    LN("ln("),
    LOG10("log₁₀("),
    LOG2("log₂("),
    SQRT("√("),
    CBRT("∛("),
    EXP("e^("),
    TEN_POW("10^("),
    TWO_POW("2^("),
    RECIPROCAL("1÷(")
}

enum class PostfixOperator(val symbol: String) {
    PERCENT("%"),
    FACTORIAL("!"),
    SQUARE("²"),
    CUBE("³")
}

@Immutable
sealed interface CalculatorToken {
    @Immutable
    data class Number(val raw: String) : CalculatorToken

    @Immutable
    data class Constant(val kind: MathConstant) : CalculatorToken

    @Immutable
    data class BinaryOp(val op: BinaryOperator) : CalculatorToken

    @Immutable
    data class PrefixFn(val fn: PrefixFunction) : CalculatorToken

    @Immutable
    data class PostfixOp(val op: PostfixOperator) : CalculatorToken

    @Immutable
    data object LeftParen : CalculatorToken

    @Immutable
    data object RightParen : CalculatorToken
}
