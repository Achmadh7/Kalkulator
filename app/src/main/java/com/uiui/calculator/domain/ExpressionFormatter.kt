package com.uiui.calculator.domain

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

// tokenIndex == tokens.size (or a null cursor) represents appending at the end.
@Immutable
data class ExpressionCursor(
    val tokenIndex: Int,
    val rawCharOffset: Int = 0
)

object ExpressionFormatter {
    private val usSymbols = DecimalFormatSymbols(Locale.US)

    fun formatResult(value: BigDecimal, maxSignificantDigits: Int = 10): String {
        val cleaned = cleanNumericNoise(value)
        if (cleaned.compareTo(BigDecimal.ZERO) == 0) return "0"

        val absVal = cleaned.abs()
        val upperBound = BigDecimal.TEN.pow(maxSignificantDigits)
        val lowerBound = BigDecimal("1E-7")

        return if (absVal >= upperBound || (absVal > BigDecimal.ZERO && absVal < lowerBound)) {
            formatScientific(cleaned, (maxSignificantDigits - 4).coerceIn(4, 8))
        } else {
            val rounded = cleaned.round(MathContext(maxSignificantDigits, RoundingMode.HALF_UP))
                .stripTrailingZeros()
            val plain = if (rounded.scale() <= 0) {
                rounded.toBigInteger().toString()
            } else {
                rounded.toPlainString()
            }
            addGroupingSeparators(plain)
        }
    }

    // Preserves trailing decimals and unfinished scientific exponents while typing.
    fun formatRawNumber(raw: String): String {
        if (raw.isEmpty()) return "0"
        val isNegative = raw.startsWith("-")
        val body = if (isNegative) raw.substring(1) else raw
        val signPrefix = if (isNegative) "−" else ""

        val expIndex = body.indexOfFirst { it == 'e' || it == 'E' }
        if (expIndex >= 0) {
            val mantissa = body.substring(0, expIndex)
            val exponent = body.substring(expIndex + 1).replace('-', '−')
            return "$signPrefix${addGroupingSeparators(mantissa)}e$exponent"
        }
        return "$signPrefix${addGroupingSeparators(body)}"
    }

    fun formatTokens(tokens: List<CalculatorToken>): String {
        if (tokens.isEmpty()) return "0"
        val sb = StringBuilder()
        tokens.forEachIndexed { index, token ->
            when (token) {
                is CalculatorToken.Number -> sb.append(formatRawNumber(token.raw))
                is CalculatorToken.Constant -> sb.append(token.kind.symbol)
                is CalculatorToken.BinaryOp -> {
                    when (token.op) {
                        BinaryOperator.POWER -> sb.append("^")
                        BinaryOperator.Y_ROOT -> sb.append(" ʸ√ ")
                        BinaryOperator.LOG_BASE -> sb.append(" log_y ")
                        else -> {
                            val prev = tokens.getOrNull(index - 1)
                            if (prev != null && prev !is CalculatorToken.LeftParen && prev !is CalculatorToken.PrefixFn) {
                                sb.append(token.op.symbol)
                            } else {
                                sb.append(token.op.symbol)
                            }
                        }
                    }
                }
                is CalculatorToken.PrefixFn -> sb.append(token.fn.displayPrefix)
                is CalculatorToken.PostfixOp -> sb.append(token.op.symbol)
                CalculatorToken.LeftParen -> sb.append("(")
                CalculatorToken.RightParen -> sb.append(")")
            }
        }
        return sb.toString()
    }

    fun formatSingleToken(token: CalculatorToken): String = when (token) {
        is CalculatorToken.Number -> formatRawNumber(token.raw)
        is CalculatorToken.Constant -> token.kind.symbol
        is CalculatorToken.BinaryOp -> when (token.op) {
            BinaryOperator.POWER -> "^"
            BinaryOperator.Y_ROOT -> " ʸ√ "
            BinaryOperator.LOG_BASE -> " log_y "
            else -> token.op.symbol
        }
        is CalculatorToken.PrefixFn -> token.fn.displayPrefix
        is CalculatorToken.PostfixOp -> token.op.symbol
        CalculatorToken.LeftParen -> "("
        CalculatorToken.RightParen -> ")"
    }

    // Maps a display character offset to a token cursor, skipping grouping commas.
    fun cursorFromFormattedOffset(tokens: List<CalculatorToken>, formattedOffset: Int): ExpressionCursor? {
        if (tokens.isEmpty()) return null
        val clamped = formattedOffset.coerceAtLeast(0)
        var running = 0

        tokens.forEachIndexed { idx, token ->
            val piece = formatSingleToken(token)
            val start = running
            val end = running + piece.length

            if (clamped <= end) {
                if (token is CalculatorToken.Number) {
                    val localFormatted = (clamped - start).coerceIn(0, piece.length)
                    var rawPos = 0
                    for (i in 0 until localFormatted) {
                        if (piece[i] != ',') rawPos++
                    }
                    rawPos = rawPos.coerceIn(0, token.raw.length)
                    if (idx == tokens.lastIndex && rawPos == token.raw.length) return null
                    return ExpressionCursor(tokenIndex = idx, rawCharOffset = rawPos)
                } else {
                    val midpoint = start + piece.length / 2
                    return if (clamped <= midpoint) {
                        ExpressionCursor(tokenIndex = idx, rawCharOffset = 0)
                    } else if (idx == tokens.lastIndex) {
                        null
                    } else {
                        ExpressionCursor(tokenIndex = idx + 1, rawCharOffset = 0)
                    }
                }
            }
            running = end
        }
        return null
    }

    fun formattedOffsetForCursor(tokens: List<CalculatorToken>, cursor: ExpressionCursor): Int {
        if (tokens.isEmpty()) return 0
        var running = 0
        tokens.forEachIndexed { idx, token ->
            val piece = formatSingleToken(token)
            if (idx == cursor.tokenIndex) {
                if (token is CalculatorToken.Number) {
                    val targetRaw = cursor.rawCharOffset.coerceIn(0, token.raw.length)
                    var rawSeen = 0
                    for (i in piece.indices) {
                        if (rawSeen == targetRaw) return running + i
                        if (piece[i] != ',') rawSeen++
                    }
                    return running + piece.length
                }
                return running
            }
            running += piece.length
        }
        return running
    }

    fun toRawStorageString(value: BigDecimal): String {
        val cleaned = cleanNumericNoise(value).stripTrailingZeros()
        if (cleaned.compareTo(BigDecimal.ZERO) == 0) return "0"
        val absVal = cleaned.abs()
        return if (absVal >= BigDecimal("1E15") || (absVal > BigDecimal.ZERO && absVal < BigDecimal("1E-10"))) {
            cleaned.round(MathContext(15, RoundingMode.HALF_UP)).stripTrailingZeros().toString()
        } else {
            cleaned.toPlainString()
        }
    }

    internal fun cleanNumericNoise(value: BigDecimal): BigDecimal {
        if (value.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
        // Snap trig residuals like sin(180°) ≈ 1.22e-16 to zero.
        if (value.abs() < BigDecimal("1E-13")) {
            val d = value.toDouble()
            if (abs(d) < 1e-13 && abs(d) > 0.0 && value.scale() > 13) {
                return BigDecimal.ZERO
            }
        }
        val rounded = value.round(MathContext(14, RoundingMode.HALF_UP)).stripTrailingZeros()
        return if (rounded.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else rounded
    }

    private fun formatScientific(value: BigDecimal, fractionDigits: Int): String {
        val pattern = buildString {
            append("0.")
            repeat(fractionDigits) { append('#') }
            append("E0")
        }
        val df = DecimalFormat(pattern, usSymbols)
        df.roundingMode = RoundingMode.HALF_UP
        return df.format(value)
            .replace("E", "e")
            .replace("-", "−")
    }

    private fun addGroupingSeparators(plain: String): String {
        val negative = plain.startsWith("-")
        val unsigned = if (negative) plain.substring(1) else plain
        val dotIndex = unsigned.indexOf('.')
        val intPart = if (dotIndex >= 0) unsigned.substring(0, dotIndex) else unsigned
        val fracPart = if (dotIndex >= 0) unsigned.substring(dotIndex) else ""

        if (intPart.length <= 3 || !intPart.all { it.isDigit() }) {
            return (if (negative) "−" else "") + unsigned
        }

        val grouped = buildString {
            val firstGroup = intPart.length % 3
            var i = 0
            if (firstGroup > 0) {
                append(intPart.substring(0, firstGroup))
                i = firstGroup
                if (i < intPart.length) append(',')
            }
            while (i < intPart.length) {
                append(intPart.substring(i, i + 3))
                i += 3
                if (i < intPart.length) append(',')
            }
        }
        return (if (negative) "−" else "") + grouped + fracPart
    }
}
