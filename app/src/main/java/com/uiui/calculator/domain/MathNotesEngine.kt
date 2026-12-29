package com.uiui.calculator.domain

import androidx.compose.runtime.Immutable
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
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

@Immutable
data class MathNoteLineEvaluation(
    val lineIndex: Int,
    val rawLine: String,
    val inlineResult: String? = null,
    val definedVariable: String? = null,
    val graphExpression: String? = null,
    val graphLabel: String? = null
)

@Immutable
data class MathNotesEvaluationResult(
    val lines: List<MathNoteLineEvaluation> = emptyList(),
    val variables: Map<String, Double> = emptyMap(),
    val graphs: List<MathGraphSpec> = emptyList()
)

@Immutable
data class MathGraphSpec(
    val lineIndex: Int,
    val label: String,
    val expression: String,
    val variablesSnapshot: Map<String, Double>
)

object MathNotesEngine {
    private val mc = MathContext(10, RoundingMode.HALF_UP)
    private val assignRegex = Regex("""^\s*([a-zA-Z_][a-zA-Z0-9_]*)\s*=\s*(.+?)\s*$""")
    private val graphFnRegex = Regex("""^\s*(?:y|f\s*\(\s*x\s*\))\s*=\s*(.+?)\s*$""", RegexOption.IGNORE_CASE)

    fun evaluateDocument(text: String, angleUnit: AngleUnit = AngleUnit.Rad): MathNotesEvaluationResult {
        val rawLines = text.split("\n")
        val env = linkedMapOf<String, Double>()
        val evaluatedLines = mutableListOf<MathNoteLineEvaluation>()
        val graphs = mutableListOf<MathGraphSpec>()

        rawLines.forEachIndexed { idx, line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) {
                evaluatedLines.add(MathNoteLineEvaluation(lineIndex = idx, rawLine = line))
                return@forEachIndexed
            }

            val graphMatch = graphFnRegex.matchEntire(trimmed.removeSuffix("=").trim())
            if (graphMatch != null) {
                val rhs = graphMatch.groupValues[1].trim()
                if (containsIdentifierX(rhs) && sampleFunctionAt(rhs, 0.5, env, angleUnit) != null) {
                    val label = trimmed.removeSuffix("=").trim()
                    val spec = MathGraphSpec(
                        lineIndex = idx,
                        label = label,
                        expression = rhs,
                        variablesSnapshot = env.toMap()
                    )
                    graphs.add(spec)
                    evaluatedLines.add(
                        MathNoteLineEvaluation(
                            lineIndex = idx,
                            rawLine = line,
                            graphExpression = rhs,
                            graphLabel = label
                        )
                    )
                    return@forEachIndexed
                }
            }

            if (trimmed.endsWith("=")) {
                val body = trimmed.dropLast(1).trim()
                if (body.isEmpty()) {
                    evaluatedLines.add(MathNoteLineEvaluation(lineIndex = idx, rawLine = line))
                    return@forEachIndexed
                }
                val assign = assignRegex.matchEntire(body)
                if (assign != null) {
                    val varName = assign.groupValues[1]
                    val expr = assign.groupValues[2]
                    val value = evaluateExpression(expr, env, angleUnit)
                    if (value != null && value.isFinite()) {
                        env[varName] = value
                        evaluatedLines.add(
                            MathNoteLineEvaluation(
                                lineIndex = idx,
                                rawLine = line,
                                inlineResult = formatDouble(value),
                                definedVariable = varName
                            )
                        )
                        return@forEachIndexed
                    }
                } else {
                    val value = evaluateExpression(body, env, angleUnit)
                    if (value != null && value.isFinite()) {
                        evaluatedLines.add(
                            MathNoteLineEvaluation(
                                lineIndex = idx,
                                rawLine = line,
                                inlineResult = formatDouble(value)
                            )
                        )
                        return@forEachIndexed
                    }
                }
                evaluatedLines.add(MathNoteLineEvaluation(lineIndex = idx, rawLine = line))
                return@forEachIndexed
            }

            val assign = assignRegex.matchEntire(trimmed)
            if (assign != null) {
                val varName = assign.groupValues[1]
                val expr = assign.groupValues[2]
                val value = evaluateExpression(expr, env, angleUnit)
                if (value != null && value.isFinite()) {
                    env[varName] = value
                    val showInline = expr.any { it in "+-*/^×÷()" } || expr.any { it.isLetter() }
                    evaluatedLines.add(
                        MathNoteLineEvaluation(
                            lineIndex = idx,
                            rawLine = line,
                            inlineResult = if (showInline) formatDouble(value) else null,
                            definedVariable = varName
                        )
                    )
                    return@forEachIndexed
                }
            }

            evaluatedLines.add(MathNoteLineEvaluation(lineIndex = idx, rawLine = line))
        }

        return MathNotesEvaluationResult(
            lines = evaluatedLines,
            variables = env.toMap(),
            graphs = graphs
        )
    }

    fun sampleFunctionAt(
        expression: String,
        x: Double,
        variables: Map<String, Double>,
        angleUnit: AngleUnit = AngleUnit.Rad
    ): Double? {
        val localEnv = HashMap<String, Double>(variables.size + 1)
        localEnv.putAll(variables)
        localEnv["x"] = x
        return evaluateExpression(expression, localEnv, angleUnit)
    }

    fun evaluateExpression(
        rawExpr: String,
        variables: Map<String, Double> = emptyMap(),
        angleUnit: AngleUnit = AngleUnit.Rad
    ): Double? {
        val normalized = rawExpr
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace("²", "^2")
            .replace("³", "^3")
            .replace(",", "")
        if (normalized.isBlank()) return null
        return runCatching {
            val parser = ExprParser(normalized, variables, angleUnit)
            val result = parser.parseExpression()
            parser.skipWhitespace()
            if (!parser.isAtEnd()) null else result.takeIf { it.isFinite() }
        }.getOrNull()
    }

    private fun containsIdentifierX(expr: String): Boolean =
        Regex("""(?<![a-zA-Z0-9_])x(?![a-zA-Z0-9_])""", RegexOption.IGNORE_CASE).containsMatchIn(expr)

    private fun formatDouble(value: Double): String {
        val clean = if (value == 0.0) 0.0 else value
        return runCatching {
            ExpressionFormatter.formatResult(BigDecimal(clean, mc))
        }.getOrDefault(clean.toString())
    }

    private class ExprParser(
        private val input: String,
        private val variables: Map<String, Double>,
        private val angleUnit: AngleUnit
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= input.length

        fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        fun parseExpression(): Double {
            var left = parseTerm()
            while (true) {
                skipWhitespace()
                when {
                    match('+') -> left += parseTerm()
                    match('-') -> left -= parseTerm()
                    else -> return left
                }
            }
        }

        private fun parseTerm(): Double {
            var left = parseUnary()
            while (true) {
                skipWhitespace()
                when {
                    match('*') -> left *= parseUnary()
                    match('/') -> {
                        val right = parseUnary()
                        if (right == 0.0) return Double.NaN
                        left /= right
                    }
                    // Handle implicit multiplication such as 2x or 2(x+1).
                    !isAtEnd() && (peek() == '(' || peek().isLetter()) -> {
                        left *= parseUnary()
                    }
                    else -> return left
                }
            }
        }

        private fun parseUnary(): Double {
            skipWhitespace()
            return when {
                match('+') -> parseUnary()
                match('-') -> -parseUnary()
                else -> parsePower()
            }
        }

        private fun parsePower(): Double {
            val base = parsePostfix()
            skipWhitespace()
            return if (match('^')) {
                val exponent = parseUnary()
                base.pow(exponent)
            } else {
                base
            }
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (true) {
                skipWhitespace()
                if (match('%')) {
                    value /= 100.0
                } else {
                    break
                }
            }
            return value
        }

        private fun parsePrimary(): Double {
            skipWhitespace()
            if (match('(')) {
                val inner = parseExpression()
                skipWhitespace()
                if (!match(')')) error("Missing )")
                return inner
            }

            if (!isAtEnd() && (peek().isDigit() || peek() == '.')) {
                return parseNumber()
            }

            if (!isAtEnd() && (peek().isLetter() || peek() == '_')) {
                val ident = parseIdentifier()
                skipWhitespace()
                if (match('(')) {
                    val arg = parseExpression()
                    skipWhitespace()
                    if (!match(')')) error("Missing )")
                    return applyFunction(ident.lowercase(), arg)
                }
                return resolveIdentifier(ident)
            }

            error("Unexpected char at $pos")
        }

        private fun parseNumber(): Double {
            val start = pos
            while (!isAtEnd() && (peek().isDigit() || peek() == '.')) pos++
            if (!isAtEnd() && (peek() == 'e' || peek() == 'E')) {
                val expStart = pos
                pos++
                if (!isAtEnd() && (peek() == '+' || peek() == '-')) pos++
                val digitsStart = pos
                while (!isAtEnd() && peek().isDigit()) pos++
                if (pos == digitsStart) pos = expStart
            }
            return input.substring(start, pos).toDouble()
        }

        private fun parseIdentifier(): String {
            val start = pos
            while (!isAtEnd() && (peek().isLetterOrDigit() || peek() == '_')) pos++
            return input.substring(start, pos)
        }

        private fun resolveIdentifier(name: String): Double {
            variables[name]?.let { return it }
            val lower = name.lowercase()
            variables.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.let { return it.value }
            return when (lower) {
                "pi" -> PI
                "e" -> E
                else -> error("Unknown variable: $name")
            }
        }

        private fun applyFunction(fn: String, arg: Double): Double {
            val toRad = { v: Double -> if (angleUnit == AngleUnit.Deg) v * PI / 180.0 else v }
            val fromRad = { v: Double -> if (angleUnit == AngleUnit.Deg) v * 180.0 / PI else v }
            return when (fn) {
                "sin" -> if (angleUnit == AngleUnit.Deg && abs(arg % 180.0) < 1e-12) {
                    0.0
                } else {
                    val v = sin(toRad(arg))
                    if (abs(arg) > 1e-9 && abs(v) < 1e-14) 0.0 else v
                }
                "cos" -> if (angleUnit == AngleUnit.Deg && abs((arg - 90.0) % 180.0) < 1e-12) {
                    0.0
                } else {
                    val v = cos(toRad(arg))
                    if (abs(v) < 1e-14) 0.0 else v
                }
                "tan" -> {
                    val rad = toRad(arg)
                    if ((angleUnit == AngleUnit.Deg && abs((arg - 90.0) % 180.0) < 1e-12) || abs(cos(rad)) < 1e-14) {
                        Double.NaN
                    } else if (angleUnit == AngleUnit.Deg && abs(arg % 180.0) < 1e-12) {
                        0.0
                    } else {
                        val v = tan(rad)
                        if (abs(arg) > 1e-9 && abs(v) < 1e-14) 0.0 else v
                    }
                }
                "asin" -> fromRad(asin(arg))
                "acos" -> fromRad(acos(arg))
                "atan" -> fromRad(atan(arg))
                "sqrt" -> sqrt(arg)
                "cbrt" -> cbrt(arg)
                "ln" -> ln(arg)
                "log", "log10" -> log10(arg)
                "exp" -> exp(arg)
                "abs" -> abs(arg)
                else -> error("Unknown function: $fn")
            }
        }

        private fun peek(): Char = input[pos]

        private fun match(expected: Char): Boolean {
            if (!isAtEnd() && input[pos] == expected) {
                pos++
                return true
            }
            return false
        }
    }
}
