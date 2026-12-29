package com.uiui.calculator.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.E
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

sealed interface EvalResult {
    data class Success(val value: BigDecimal) : EvalResult
    data class Error(val message: String = "Error") : EvalResult
}

object CalculatorMathEngine {
    private val mc = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal(100)
    private val PI_BD = BigDecimal("3.141592653589793238462643383279503")
    private val E_BD = BigDecimal("2.718281828459045235360287471352662")

    fun evaluate(tokens: List<CalculatorToken>, angleUnit: AngleUnit = AngleUnit.Deg): EvalResult {
        if (tokens.isEmpty()) return EvalResult.Success(BigDecimal.ZERO)
        return try {
            val normalized = prepareTokens(tokens)
            if (normalized.isEmpty()) return EvalResult.Success(BigDecimal.ZERO)
            val parser = RecursiveParser(normalized, angleUnit)
            val value = parser.parseExpression()
            if (!parser.isAtEnd()) return EvalResult.Error()
            if (value.abs() > BigDecimal("1E300")) return EvalResult.Error()
            EvalResult.Success(cleanValue(value))
        } catch (_: ArithmeticException) {
            EvalResult.Error()
        } catch (_: IllegalArgumentException) {
            EvalResult.Error()
        } catch (_: NumberFormatException) {
            EvalResult.Error()
        }
    }

    fun applyBinary(
        left: BigDecimal,
        op: BinaryOperator,
        right: BigDecimal
    ): EvalResult = try {
        val result = computeBinary(left, op, right)
        if (result.abs() > BigDecimal("1E300")) EvalResult.Error()
        else EvalResult.Success(cleanValue(result))
    } catch (_: Exception) {
        EvalResult.Error()
    }

    private fun prepareTokens(rawTokens: List<CalculatorToken>): List<CalculatorToken> {
        val trimmed = rawTokens.toMutableList()
        while (trimmed.isNotEmpty() && trimmed.last() is CalculatorToken.BinaryOp) {
            trimmed.removeAt(trimmed.lastIndex)
        }
        if (trimmed.isEmpty()) return emptyList()

        val withImplicitMul = mutableListOf<CalculatorToken>()
        for (token in trimmed) {
            val prev = withImplicitMul.lastOrNull()
            if (prev != null && needsImplicitMultiplication(prev, token)) {
                withImplicitMul.add(CalculatorToken.BinaryOp(BinaryOperator.MULTIPLY))
            }
            withImplicitMul.add(token)
        }

        var openCount = 0
        for (token in withImplicitMul) {
            when (token) {
                CalculatorToken.LeftParen, is CalculatorToken.PrefixFn -> openCount++
                CalculatorToken.RightParen -> if (openCount > 0) openCount--
                else -> Unit
            }
        }
        repeat(openCount) {
            withImplicitMul.add(CalculatorToken.RightParen)
        }
        return withImplicitMul
    }

    private fun needsImplicitMultiplication(prev: CalculatorToken, next: CalculatorToken): Boolean {
        val prevEndsValue = prev is CalculatorToken.Number ||
            prev is CalculatorToken.Constant ||
            prev is CalculatorToken.RightParen ||
            prev is CalculatorToken.PostfixOp

        val nextStartsValue = next is CalculatorToken.LeftParen ||
            next is CalculatorToken.Constant ||
            next is CalculatorToken.PrefixFn ||
            (next is CalculatorToken.Number && (prev is CalculatorToken.Constant || prev is CalculatorToken.RightParen || prev is CalculatorToken.PostfixOp))

        return prevEndsValue && nextStartsValue
    }

    private fun computeBinary(left: BigDecimal, op: BinaryOperator, right: BigDecimal): BigDecimal {
        return when (op) {
            BinaryOperator.ADD -> left.add(right, mc)
            BinaryOperator.SUBTRACT -> left.subtract(right, mc)
            BinaryOperator.MULTIPLY -> left.multiply(right, mc)
            BinaryOperator.DIVIDE -> {
                if (right.compareTo(BigDecimal.ZERO) == 0) throw ArithmeticException("Division by zero")
                left.divide(right, mc)
            }
            BinaryOperator.POWER -> safePower(left, right)
            BinaryOperator.Y_ROOT -> {
                // Evaluates x ʸ√ y as x^(1/y).
                if (right.compareTo(BigDecimal.ZERO) == 0) throw ArithmeticException("Zeroth root")
                val inv = BigDecimal.ONE.divide(right, mc)
                if (left < BigDecimal.ZERO) {
                    val intRoot = right.toDouble()
                    if (abs(intRoot - intRoot.roundToLong()) < 1e-12 && abs(intRoot.roundToLong()) % 2L == 1L) {
                        safePower(left.abs(), inv).negate()
                    } else {
                        throw ArithmeticException("Even root of negative number")
                    }
                } else {
                    safePower(left, inv)
                }
            }
            BinaryOperator.LOG_BASE -> {
                val x = left.toDouble()
                val base = right.toDouble()
                if (x <= 0.0 || base <= 0.0 || base == 1.0) throw ArithmeticException("Invalid log domain")
                toBigDecimal(ln(x) / ln(base))
            }
        }
    }

    private fun safePower(base: BigDecimal, expVal: BigDecimal): BigDecimal {
        val expDouble = expVal.toDouble()
        if (abs(expDouble - expDouble.roundToLong()) < 1e-12 && abs(expDouble) <= 500.0) {
            val n = expDouble.roundToLong().toInt()
            if (n == 0) return BigDecimal.ONE
            return if (n > 0) {
                base.pow(n, mc)
            } else {
                if (base.compareTo(BigDecimal.ZERO) == 0) throw ArithmeticException("0 to negative power")
                BigDecimal.ONE.divide(base.pow(-n, mc), mc)
            }
        }
        val b = base.toDouble()
        if (b < 0.0) throw ArithmeticException("Fractional power of negative number")
        val r = b.pow(expDouble)
        return toBigDecimal(r)
    }

    private fun computePrefix(fn: PrefixFunction, arg: BigDecimal, angleUnit: AngleUnit): BigDecimal {
        val x = arg.toDouble()
        val toRad: (Double) -> Double = { v -> if (angleUnit == AngleUnit.Deg) v * PI / 180.0 else v }
        val fromRad: (Double) -> Double = { v -> if (angleUnit == AngleUnit.Deg) v * 180.0 / PI else v }

        val result: Double = when (fn) {
            PrefixFunction.SIN -> {
                if (angleUnit == AngleUnit.Deg && abs(x % 180.0) < 1e-12) {
                    0.0
                } else {
                    val v = sin(toRad(x))
                    if (abs(x) > 1e-9 && abs(v) < 1e-14) 0.0 else v
                }
            }
            PrefixFunction.COS -> {
                if (angleUnit == AngleUnit.Deg && abs((x - 90.0) % 180.0) < 1e-12) {
                    0.0
                } else {
                    val v = cos(toRad(x))
                    if (abs(v) < 1e-14) 0.0 else v
                }
            }
            PrefixFunction.TAN -> {
                val rad = toRad(x)
                if ((angleUnit == AngleUnit.Deg && abs((x - 90.0) % 180.0) < 1e-12) || abs(cos(rad)) < 1e-14) {
                    throw ArithmeticException("Undefined tangent")
                }
                if (angleUnit == AngleUnit.Deg && abs(x % 180.0) < 1e-12) {
                    0.0
                } else {
                    val v = tan(rad)
                    if (abs(x) > 1e-9 && abs(v) < 1e-14) 0.0 else v
                }
            }
            PrefixFunction.ASIN -> {
                if (x < -1.0 || x > 1.0) throw ArithmeticException("asin domain")
                fromRad(asin(x))
            }
            PrefixFunction.ACOS -> {
                if (x < -1.0 || x > 1.0) throw ArithmeticException("acos domain")
                fromRad(acos(x))
            }
            PrefixFunction.ATAN -> fromRad(atan(x))
            PrefixFunction.SINH -> sinh(x)
            PrefixFunction.COSH -> cosh(x)
            PrefixFunction.TANH -> tanh(x)
            PrefixFunction.ASINH -> ln(x + sqrt(x * x + 1.0))
            PrefixFunction.ACOSH -> {
                if (x < 1.0) throw ArithmeticException("acosh domain")
                ln(x + sqrt(x * x - 1.0))
            }
            PrefixFunction.ATANH -> {
                if (x <= -1.0 || x >= 1.0) throw ArithmeticException("atanh domain")
                0.5 * ln((1.0 + x) / (1.0 - x))
            }
            PrefixFunction.LN -> {
                if (x <= 0.0) throw ArithmeticException("ln domain")
                ln(x)
            }
            PrefixFunction.LOG10 -> {
                if (x <= 0.0) throw ArithmeticException("log10 domain")
                log10(x)
            }
            PrefixFunction.LOG2 -> {
                if (x <= 0.0) throw ArithmeticException("log2 domain")
                log2(x)
            }
            PrefixFunction.SQRT -> {
                if (x < 0.0) throw ArithmeticException("sqrt domain")
                sqrt(x)
            }
            PrefixFunction.CBRT -> cbrt(x)
            PrefixFunction.EXP -> exp(x)
            PrefixFunction.TEN_POW -> return safePower(BigDecimal.TEN, arg)
            PrefixFunction.TWO_POW -> return safePower(BigDecimal(2), arg)
            PrefixFunction.RECIPROCAL -> {
                if (arg.compareTo(BigDecimal.ZERO) == 0) throw ArithmeticException("Division by zero")
                return BigDecimal.ONE.divide(arg, mc)
            }
        }
        return toBigDecimal(result)
    }

    private fun computeFactorial(value: BigDecimal): BigDecimal {
        val d = value.toDouble()
        if (d < 0.0 || d > 170.0 || abs(d - d.roundToLong()) > 1e-12) {
            throw ArithmeticException("Invalid factorial domain")
        }
        val n = d.roundToLong().toInt()
        var acc = BigDecimal.ONE
        for (i in 2..n) {
            acc = acc.multiply(BigDecimal(i), mc)
        }
        return acc
    }

    private fun toBigDecimal(d: Double): BigDecimal {
        if (d.isNaN() || d.isInfinite()) throw ArithmeticException("Non-finite result")
        return BigDecimal.valueOf(d)
    }

    private fun cleanValue(value: BigDecimal): BigDecimal {
        val cleaned = ExpressionFormatter.cleanNumericNoise(value)
        return if (cleaned.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else cleaned
    }

    private class RecursiveParser(
        private val tokens: List<CalculatorToken>,
        private val angleUnit: AngleUnit
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        private fun peek(): CalculatorToken? = tokens.getOrNull(pos)

        private fun consume(): CalculatorToken = tokens[pos++]

        fun parseExpression(): BigDecimal {
            var left = parseTerm().value
            while (!isAtEnd()) {
                val op = (peek() as? CalculatorToken.BinaryOp)?.op
                if (op == BinaryOperator.ADD || op == BinaryOperator.SUBTRACT) {
                    consume()
                    val rightTerm = parseTerm()
                    val adjustedRight = if (rightTerm.endedWithPercent) {
                        // A + B% evaluates as A + (A * B / 100).
                        left.multiply(rightTerm.value, mc)
                    } else {
                        rightTerm.value
                    }
                    left = computeBinary(left, op, adjustedRight)
                } else {
                    break
                }
            }
            return left
        }

        private data class TermResult(val value: BigDecimal, val endedWithPercent: Boolean)

        private fun parseTerm(): TermResult {
            var first = parseUnary()
            var acc = first.value
            var isPurePercent = first.endedWithPercent
            while (!isAtEnd()) {
                val op = (peek() as? CalculatorToken.BinaryOp)?.op
                if (op == BinaryOperator.MULTIPLY || op == BinaryOperator.DIVIDE) {
                    consume()
                    val right = parseUnary()
                    acc = computeBinary(acc, op, right.value)
                    isPurePercent = false
                } else {
                    break
                }
            }
            return TermResult(acc, isPurePercent)
        }

        private fun parseUnary(): TermResult {
            val op = (peek() as? CalculatorToken.BinaryOp)?.op
            if (op == BinaryOperator.SUBTRACT) {
                consume()
                val inner = parseUnary()
                return TermResult(inner.value.negate(), inner.endedWithPercent)
            }
            if (op == BinaryOperator.ADD) {
                consume()
                return parseUnary()
            }
            return parsePower()
        }

        private fun parsePower(): TermResult {
            val base = parsePostfix()
            val op = (peek() as? CalculatorToken.BinaryOp)?.op
            if (op == BinaryOperator.POWER || op == BinaryOperator.Y_ROOT || op == BinaryOperator.LOG_BASE) {
                consume()
                val exponent = parseUnary()
                return TermResult(computeBinary(base.value, op, exponent.value), false)
            }
            return base
        }

        private fun parsePostfix(): TermResult {
            var value = parsePrimary()
            var endedWithPercent = false
            while (!isAtEnd()) {
                val post = (peek() as? CalculatorToken.PostfixOp)?.op ?: break
                consume()
                when (post) {
                    PostfixOperator.PERCENT -> {
                        value = value.divide(HUNDRED, mc)
                        endedWithPercent = true
                    }
                    PostfixOperator.FACTORIAL -> {
                        value = computeFactorial(value)
                        endedWithPercent = false
                    }
                    PostfixOperator.SQUARE -> {
                        value = value.multiply(value, mc)
                        endedWithPercent = false
                    }
                    PostfixOperator.CUBE -> {
                        value = value.multiply(value, mc).multiply(value, mc)
                        endedWithPercent = false
                    }
                }
            }
            return TermResult(value, endedWithPercent)
        }

        private fun parsePrimary(): BigDecimal {
            val token = peek() ?: throw IllegalArgumentException("Unexpected end of expression")
            return when (token) {
                is CalculatorToken.Number -> {
                    consume()
                    val clean = token.raw
                        .removeSuffix(".")
                        .let { if (it.endsWith("e") || it.endsWith("E") || it.endsWith("e-") || it.endsWith("e+")) it.substringBefore('e').substringBefore('E') else it }
                        .ifEmpty { "0" }
                    BigDecimal(clean, mc)
                }
                is CalculatorToken.Constant -> {
                    consume()
                    when (token.kind) {
                        MathConstant.PI -> PI_BD
                        MathConstant.E -> E_BD
                    }
                }
                CalculatorToken.LeftParen -> {
                    consume()
                    val inner = parseExpression()
                    if (peek() == CalculatorToken.RightParen) consume()
                    inner
                }
                is CalculatorToken.PrefixFn -> {
                    consume()
                    val inner = parseExpression()
                    if (peek() == CalculatorToken.RightParen) consume()
                    computePrefix(token.fn, inner, angleUnit)
                }
                else -> throw IllegalArgumentException("Unexpected token: $token")
            }
        }
    }
}
