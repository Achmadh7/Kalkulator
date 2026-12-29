package com.uiui.calculator.domain

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import kotlin.random.Random

@Immutable
data class RepeatOperation(
    val operator: BinaryOperator,
    val operand: BigDecimal
)

@Immutable
data class CalculatorCoreState(
    val tokens: List<CalculatorToken> = emptyList(),
    val previousExpression: String = "",
    val isEvaluated: Boolean = false,
    val isError: Boolean = false,
    val angleUnit: AngleUnit = AngleUnit.Deg,
    val isSecondFunction: Boolean = false,
    val memoryValue: BigDecimal = BigDecimal.ZERO,
    val hasMemory: Boolean = false,
    val lastRepeat: RepeatOperation? = null,
    val cursor: ExpressionCursor? = null
) {
    val activeFormattedCursorOffset: Int?
        get() = if (cursor != null && !isEvaluated && !isError && tokens.isNotEmpty()) {
            ExpressionFormatter.formattedOffsetForCursor(tokens, cursor)
        } else {
            null
        }

    val currentNumericValue: BigDecimal?
        get() {
            if (isError) return null
            if (tokens.isEmpty()) return BigDecimal.ZERO
            return when (val res = CalculatorMathEngine.evaluate(tokens, angleUnit)) {
                is EvalResult.Success -> res.value
                is EvalResult.Error -> {
                    // Drop trailing binary operators so live conversion still resolves while typing.
                    val trimmed = tokens.dropLastWhile { it is CalculatorToken.BinaryOp }
                    if (trimmed.isNotEmpty() && trimmed.size < tokens.size) {
                        (CalculatorMathEngine.evaluate(trimmed, angleUnit) as? EvalResult.Success)?.value
                    } else {
                        null
                    }
                }
            }
        }
    val showAllClear: Boolean
        get() = tokens.isEmpty() || isEvaluated || isError

    val primaryDisplayText: String
        get() = when {
            isError -> "Error"
            tokens.isEmpty() -> "0"
            isEvaluated && tokens.size == 1 && tokens.first() is CalculatorToken.Number -> {
                val bd = runCatching { BigDecimal((tokens.first() as CalculatorToken.Number).raw) }.getOrNull()
                if (bd != null) ExpressionFormatter.formatResult(bd) else ExpressionFormatter.formatTokens(tokens)
            }
            else -> ExpressionFormatter.formatTokens(tokens)
        }

    val secondaryDisplayText: String
        get() {
            if (isError) return previousExpression
            if (isEvaluated) return previousExpression
            if (tokens.size >= 2 && hasOperatorOrFunction(tokens)) {
                val preview = CalculatorMathEngine.evaluate(tokens, angleUnit)
                if (preview is EvalResult.Success) {
                    return ExpressionFormatter.formatResult(preview.value)
                }
            }
            return ""
        }

    val activeTrailingOperator: BinaryOperator?
        get() = (tokens.lastOrNull() as? CalculatorToken.BinaryOp)?.op

    private fun hasOperatorOrFunction(list: List<CalculatorToken>): Boolean =
        list.any {
            it is CalculatorToken.BinaryOp ||
                it is CalculatorToken.PrefixFn ||
                it is CalculatorToken.PostfixOp ||
                it is CalculatorToken.LeftParen ||
                it is CalculatorToken.Constant
        }
}

data class EvaluationCommit(
    val state: CalculatorCoreState,
    val recordedExpression: String? = null,
    val recordedResult: String? = null
)

object CalculatorReducer {

    fun onMoveCursorToFormattedOffset(state: CalculatorCoreState, formattedOffset: Int): CalculatorCoreState {
        if (state.isEvaluated || state.isError || state.tokens.isEmpty()) return state.copy(cursor = null)
        val resolved = ExpressionFormatter.cursorFromFormattedOffset(state.tokens, formattedOffset)
        return state.copy(cursor = resolved)
    }

    fun onClearCursor(state: CalculatorCoreState): CalculatorCoreState =
        if (state.cursor == null) state else state.copy(cursor = null)

    fun onDigit(state: CalculatorCoreState, digit: Char): CalculatorCoreState {
        require(digit in '0'..'9')
        val base = if (state.isEvaluated || state.isError) {
            state.copy(tokens = emptyList(), previousExpression = "", isEvaluated = false, isError = false, lastRepeat = null, cursor = null)
        } else {
            state
        }

        val cur = base.cursor
        if (cur != null && cur.tokenIndex in 0..base.tokens.size) {
            return insertDigitAtCursor(base, cur, digit)
        }

        val tokens = base.tokens.toMutableList()
        val last = tokens.lastOrNull()
        if (last is CalculatorToken.Number) {
            val raw = last.raw
            val updated = when {
                raw == "0" -> digit.toString()
                raw == "-0" -> "-$digit"
                raw.length >= 20 -> raw
                else -> raw + digit
            }
            tokens[tokens.lastIndex] = CalculatorToken.Number(updated)
        } else {
            tokens.add(CalculatorToken.Number(digit.toString()))
        }
        return base.copy(tokens = tokens)
    }

    private fun insertDigitAtCursor(
        state: CalculatorCoreState,
        cur: ExpressionCursor,
        digit: Char
    ): CalculatorCoreState {
        val tokens = state.tokens.toMutableList()
        val target = tokens.getOrNull(cur.tokenIndex)
        if (target is CalculatorToken.Number) {
            if (target.raw.length >= 20) return state
            val pos = cur.rawCharOffset.coerceIn(0, target.raw.length)
            val updated = target.raw.substring(0, pos) + digit + target.raw.substring(pos)
            tokens[cur.tokenIndex] = CalculatorToken.Number(updated)
            return state.copy(
                tokens = tokens,
                cursor = normalizeCursor(tokens, ExpressionCursor(cur.tokenIndex, pos + 1))
            )
        }
        val prev = tokens.getOrNull(cur.tokenIndex - 1)
        if (cur.rawCharOffset == 0 && prev is CalculatorToken.Number) {
            if (prev.raw.length >= 20) return state
            val updated = prev.raw + digit
            tokens[cur.tokenIndex - 1] = CalculatorToken.Number(updated)
            return state.copy(
                tokens = tokens,
                cursor = normalizeCursor(tokens, ExpressionCursor(cur.tokenIndex - 1, updated.length))
            )
        }
        val insertIdx = cur.tokenIndex.coerceIn(0, tokens.size)
        tokens.add(insertIdx, CalculatorToken.Number(digit.toString()))
        return state.copy(
            tokens = tokens,
            cursor = normalizeCursor(tokens, ExpressionCursor(insertIdx, 1))
        )
    }

    fun onDecimalPoint(state: CalculatorCoreState): CalculatorCoreState {
        val base = if (state.isEvaluated || state.isError) {
            state.copy(tokens = emptyList(), previousExpression = "", isEvaluated = false, isError = false, lastRepeat = null, cursor = null)
        } else {
            state
        }
        val cur = base.cursor
        if (cur != null && cur.tokenIndex in 0..base.tokens.size) {
            val tokens = base.tokens.toMutableList()
            val target = tokens.getOrNull(cur.tokenIndex)
            if (target is CalculatorToken.Number) {
                if (target.raw.contains('.') || target.raw.contains('e', ignoreCase = true)) return base
                val pos = cur.rawCharOffset.coerceIn(0, target.raw.length)
                val updated = target.raw.substring(0, pos) + "." + target.raw.substring(pos)
                tokens[cur.tokenIndex] = CalculatorToken.Number(updated)
                return base.copy(
                    tokens = tokens,
                    cursor = normalizeCursor(tokens, ExpressionCursor(cur.tokenIndex, pos + 1))
                )
            }
            val insertIdx = cur.tokenIndex.coerceIn(0, tokens.size)
            tokens.add(insertIdx, CalculatorToken.Number("0."))
            return base.copy(
                tokens = tokens,
                cursor = normalizeCursor(tokens, ExpressionCursor(insertIdx, 2))
            )
        }

        val tokens = base.tokens.toMutableList()
        val last = tokens.lastOrNull()
        if (last is CalculatorToken.Number) {
            if (last.raw.contains('.') || last.raw.contains('e', ignoreCase = true)) {
                return base
            }
            tokens[tokens.lastIndex] = CalculatorToken.Number(last.raw + ".")
        } else {
            tokens.add(CalculatorToken.Number("0."))
        }
        return base.copy(tokens = tokens)
    }

    fun onBinaryOperator(state: CalculatorCoreState, op: BinaryOperator): CalculatorCoreState {
        if (state.isError) return state
        val base = state.copy(isEvaluated = false, previousExpression = "", lastRepeat = null)
        val cur = base.cursor
        if (cur != null && cur.tokenIndex in 0..base.tokens.size) {
            val tokens = base.tokens.toMutableList()
            val target = tokens.getOrNull(cur.tokenIndex)
            if (target is CalculatorToken.Number && cur.rawCharOffset in 1 until target.raw.length) {
                val left = target.raw.substring(0, cur.rawCharOffset)
                val right = target.raw.substring(cur.rawCharOffset)
                tokens[cur.tokenIndex] = CalculatorToken.Number(left)
                tokens.add(cur.tokenIndex + 1, CalculatorToken.BinaryOp(op))
                tokens.add(cur.tokenIndex + 2, CalculatorToken.Number(right))
                return base.copy(
                    tokens = tokens,
                    cursor = normalizeCursor(tokens, ExpressionCursor(cur.tokenIndex + 2, 0))
                )
            }
            val insertIdx = when {
                target is CalculatorToken.Number && cur.rawCharOffset >= target.raw.length -> cur.tokenIndex + 1
                else -> cur.tokenIndex.coerceIn(0, tokens.size)
            }
            val prev = tokens.getOrNull(insertIdx - 1)
            if (prev is CalculatorToken.BinaryOp) {
                tokens[insertIdx - 1] = CalculatorToken.BinaryOp(op)
                return base.copy(tokens = tokens)
            }
            tokens.add(insertIdx, CalculatorToken.BinaryOp(op))
            return base.copy(
                tokens = tokens,
                cursor = normalizeCursor(tokens, ExpressionCursor(insertIdx + 1, 0))
            )
        }

        val tokens = base.tokens.toMutableList()

        if (tokens.isEmpty()) {
            tokens.add(CalculatorToken.Number("0"))
            tokens.add(CalculatorToken.BinaryOp(op))
            return base.copy(tokens = tokens)
        }

        val last = tokens.last()
        when (last) {
            is CalculatorToken.BinaryOp -> {
                tokens[tokens.lastIndex] = CalculatorToken.BinaryOp(op)
            }
            CalculatorToken.LeftParen, is CalculatorToken.PrefixFn -> {
                if (op == BinaryOperator.SUBTRACT) {
                    tokens.add(CalculatorToken.BinaryOp(op))
                }
            }
            else -> tokens.add(CalculatorToken.BinaryOp(op))
        }
        return base.copy(tokens = tokens)
    }

    fun onPrefixFunction(state: CalculatorCoreState, fn: PrefixFunction): CalculatorCoreState {
        if (state.isError) {
            return state.copy(
                tokens = listOf(CalculatorToken.PrefixFn(fn)),
                previousExpression = "",
                isEvaluated = false,
                isError = false,
                lastRepeat = null
            )
        }
        // Wrap a just-evaluated result in the chosen function (90 -> sin(90)).
        if (state.isEvaluated && state.tokens.isNotEmpty()) {
            val wrapped = buildList {
                add(CalculatorToken.PrefixFn(fn))
                addAll(state.tokens)
                add(CalculatorToken.RightParen)
            }
            return state.copy(
                tokens = wrapped,
                previousExpression = "",
                isEvaluated = false,
                lastRepeat = null
            )
        }
        return state.copy(
            tokens = state.tokens + CalculatorToken.PrefixFn(fn),
            isEvaluated = false,
            lastRepeat = null
        )
    }

    fun onPostfixOperator(state: CalculatorCoreState, op: PostfixOperator): CalculatorCoreState {
        if (state.isError) return state
        val base = state.copy(isEvaluated = false, lastRepeat = null)
        val tokens = base.tokens.toMutableList()
        if (tokens.isEmpty()) {
            tokens.add(CalculatorToken.Number("0"))
        }
        val last = tokens.last()
        if (last is CalculatorToken.BinaryOp || last is CalculatorToken.LeftParen || last is CalculatorToken.PrefixFn) {
            return base
        }
        tokens.add(CalculatorToken.PostfixOp(op))
        return base.copy(tokens = tokens)
    }

    fun onConstant(state: CalculatorCoreState, constant: MathConstant): CalculatorCoreState {
        val base = if (state.isEvaluated || state.isError) {
            state.copy(tokens = emptyList(), previousExpression = "", isEvaluated = false, isError = false, lastRepeat = null)
        } else {
            state
        }
        return base.copy(tokens = base.tokens + CalculatorToken.Constant(constant))
    }

    fun onRandom(state: CalculatorCoreState, random: Random = Random.Default): CalculatorCoreState {
        val value = String.format(java.util.Locale.US, "%.8f", random.nextDouble()).trimEnd('0').trimEnd('.')
        val base = if (state.isEvaluated || state.isError) {
            state.copy(tokens = emptyList(), previousExpression = "", isEvaluated = false, isError = false, lastRepeat = null)
        } else {
            state
        }
        return base.copy(tokens = base.tokens + CalculatorToken.Number(value))
    }

    fun onLeftParen(state: CalculatorCoreState): CalculatorCoreState {
        val base = if (state.isEvaluated || state.isError) {
            state.copy(tokens = emptyList(), previousExpression = "", isEvaluated = false, isError = false, lastRepeat = null)
        } else {
            state
        }
        return base.copy(tokens = base.tokens + CalculatorToken.LeftParen)
    }

    fun onRightParen(state: CalculatorCoreState): CalculatorCoreState {
        if (state.isError || state.tokens.isEmpty()) return state
        val openCount = countUnclosedParens(state.tokens)
        if (openCount <= 0) return state
        val last = state.tokens.last()
        if (last is CalculatorToken.LeftParen || last is CalculatorToken.PrefixFn || last is CalculatorToken.BinaryOp) {
            return state
        }
        return state.copy(tokens = state.tokens + CalculatorToken.RightParen, isEvaluated = false)
    }

    fun onScientificExponent(state: CalculatorCoreState): CalculatorCoreState {
        if (state.isError) return state
        val base = state.copy(isEvaluated = false, lastRepeat = null)
        val tokens = base.tokens.toMutableList()
        val last = tokens.lastOrNull()
        if (last is CalculatorToken.Number) {
            if (!last.raw.contains('e', ignoreCase = true)) {
                val clean = last.raw.removeSuffix(".")
                tokens[tokens.lastIndex] = CalculatorToken.Number("${clean}e")
            }
        } else {
            tokens.add(CalculatorToken.Number("1e"))
        }
        return base.copy(tokens = tokens)
    }

    fun onToggleSign(state: CalculatorCoreState): CalculatorCoreState {
        if (state.isError) return state
        val tokens = state.tokens.toMutableList()
        if (tokens.isEmpty()) {
            return state.copy(tokens = listOf(CalculatorToken.Number("-0")), isEvaluated = false)
        }

        val last = tokens.last()
        if (last is CalculatorToken.Number) {
            val raw = last.raw
            val expIndex = raw.indexOf('e', ignoreCase = true)
            val toggled = if (expIndex >= 0 && expIndex == raw.lastIndex) {
                "${raw}-"
            } else if (expIndex >= 0 && raw.getOrNull(expIndex + 1) == '-') {
                raw.removeRange(expIndex + 1, expIndex + 2)
            } else if (raw.startsWith("-")) {
                raw.substring(1)
            } else {
                "-$raw"
            }
            tokens[tokens.lastIndex] = CalculatorToken.Number(toggled)
            return state.copy(tokens = tokens, isEvaluated = false)
        }

        if (tokens.size >= 2) {
            val before = tokens[tokens.lastIndex - 1]
            if (before is CalculatorToken.BinaryOp) {
                if (before.op == BinaryOperator.ADD) {
                    tokens[tokens.lastIndex - 1] = CalculatorToken.BinaryOp(BinaryOperator.SUBTRACT)
                    return state.copy(tokens = tokens, isEvaluated = false)
                } else if (before.op == BinaryOperator.SUBTRACT) {
                    tokens[tokens.lastIndex - 1] = CalculatorToken.BinaryOp(BinaryOperator.ADD)
                    return state.copy(tokens = tokens, isEvaluated = false)
                }
            }
        }
        return state
    }

    fun onBackspaceOrClear(state: CalculatorCoreState): CalculatorCoreState {
        if (state.showAllClear) {
            return onAllClear(state)
        }
        val cur = state.cursor
        if (cur != null && cur.tokenIndex in 0..state.tokens.size) {
            return deleteAtCursor(state, cur)
        }

        val tokens = state.tokens.toMutableList()
        val last = tokens.lastOrNull() ?: return state
        if (last is CalculatorToken.Number && last.raw.length > 1) {
            val shortened = last.raw.dropLast(1)
            if (shortened == "-" || shortened.isEmpty()) {
                tokens.removeAt(tokens.lastIndex)
            } else {
                tokens[tokens.lastIndex] = CalculatorToken.Number(shortened)
            }
        } else {
            tokens.removeAt(tokens.lastIndex)
        }
        return state.copy(tokens = tokens, isEvaluated = false, isError = false)
    }

    private fun deleteAtCursor(state: CalculatorCoreState, cur: ExpressionCursor): CalculatorCoreState {
        val tokens = state.tokens.toMutableList()
        val target = tokens.getOrNull(cur.tokenIndex)

        if (target is CalculatorToken.Number && cur.rawCharOffset > 0) {
            val delPos = (cur.rawCharOffset - 1).coerceIn(0, target.raw.lastIndex)
            val updated = target.raw.removeRange(delPos, delPos + 1)
            if (updated.isEmpty() || updated == "-") {
                tokens.removeAt(cur.tokenIndex)
                return state.copy(
                    tokens = tokens,
                    cursor = normalizeCursor(tokens, ExpressionCursor(cur.tokenIndex, 0)),
                    isEvaluated = false,
                    isError = false
                )
            } else {
                tokens[cur.tokenIndex] = CalculatorToken.Number(updated)
                return state.copy(
                    tokens = tokens,
                    cursor = normalizeCursor(tokens, ExpressionCursor(cur.tokenIndex, delPos)),
                    isEvaluated = false,
                    isError = false
                )
            }
        }

        val prevIdx = cur.tokenIndex - 1
        if (prevIdx < 0) return state
        val prev = tokens[prevIdx]
        if (prev is CalculatorToken.Number && prev.raw.length > 1) {
            val shortened = prev.raw.dropLast(1)
            if (shortened == "-" || shortened.isEmpty()) {
                tokens.removeAt(prevIdx)
                return state.copy(
                    tokens = tokens,
                    cursor = normalizeCursor(tokens, ExpressionCursor(prevIdx, 0)),
                    isEvaluated = false,
                    isError = false
                )
            }
            tokens[prevIdx] = CalculatorToken.Number(shortened)
            return state.copy(
                tokens = tokens,
                cursor = normalizeCursor(tokens, ExpressionCursor(prevIdx, shortened.length)),
                isEvaluated = false,
                isError = false
            )
        } else {
            tokens.removeAt(prevIdx)
            // Merge adjacent numbers when an operator between them is deleted (12|+34 -> 12|34).
            val left = tokens.getOrNull(prevIdx - 1)
            val right = tokens.getOrNull(prevIdx)
            if (left is CalculatorToken.Number && right is CalculatorToken.Number &&
                !(left.raw.contains('.') && right.raw.contains('.')) &&
                !right.raw.startsWith("-")
            ) {
                val mergedOffset = left.raw.length
                tokens[prevIdx - 1] = CalculatorToken.Number(left.raw + right.raw)
                tokens.removeAt(prevIdx)
                return state.copy(
                    tokens = tokens,
                    cursor = normalizeCursor(tokens, ExpressionCursor(prevIdx - 1, mergedOffset)),
                    isEvaluated = false,
                    isError = false
                )
            }
            return state.copy(
                tokens = tokens,
                cursor = normalizeCursor(tokens, ExpressionCursor(prevIdx, 0)),
                isEvaluated = false,
                isError = false
            )
        }
    }

    private fun normalizeCursor(tokens: List<CalculatorToken>, cursor: ExpressionCursor): ExpressionCursor? {
        if (tokens.isEmpty()) return null
        if (cursor.tokenIndex >= tokens.size) return null
        val t = tokens[cursor.tokenIndex]
        if (cursor.tokenIndex == tokens.lastIndex && t is CalculatorToken.Number && cursor.rawCharOffset >= t.raw.length) {
            return null
        }
        return cursor
    }

    fun onAllClear(state: CalculatorCoreState): CalculatorCoreState =
        state.copy(
            tokens = emptyList(),
            previousExpression = "",
            isEvaluated = false,
            isError = false,
            lastRepeat = null,
            cursor = null
        )

    fun onEquals(state: CalculatorCoreState): EvaluationCommit {
        if (state.isError || state.tokens.isEmpty()) return EvaluationCommit(state)

        // Repeat last binary operation on consecutive '=' presses.
        if (state.isEvaluated && state.lastRepeat != null && state.tokens.size == 1) {
            val currentVal = (state.tokens.first() as? CalculatorToken.Number)?.let {
                runCatching { BigDecimal(it.raw) }.getOrNull()
            }
            if (currentVal != null) {
                val repeat = state.lastRepeat
                val exprDisplay = "${ExpressionFormatter.formatResult(currentVal)}${repeat.operator.symbol}${ExpressionFormatter.formatResult(repeat.operand)}"
                return when (val res = CalculatorMathEngine.applyBinary(currentVal, repeat.operator, repeat.operand)) {
                    is EvalResult.Success -> {
                        val rawRes = ExpressionFormatter.toRawStorageString(res.value)
                        val formattedRes = ExpressionFormatter.formatResult(res.value)
                        EvaluationCommit(
                            state = state.copy(
                                tokens = listOf(CalculatorToken.Number(rawRes)),
                                previousExpression = exprDisplay,
                                isEvaluated = true,
                                isError = false
                            ),
                            recordedExpression = exprDisplay,
                            recordedResult = formattedRes
                        )
                    }
                    is EvalResult.Error -> EvaluationCommit(
                        state = state.copy(
                            previousExpression = exprDisplay,
                            isEvaluated = true,
                            isError = true,
                            lastRepeat = null
                        )
                    )
                }
            }
        }

        val displayExpr = ExpressionFormatter.formatTokens(state.tokens)
        val repeatOp = extractRepeatOperation(state.tokens, state.angleUnit)

        return when (val eval = CalculatorMathEngine.evaluate(state.tokens, state.angleUnit)) {
            is EvalResult.Success -> {
                val rawRes = ExpressionFormatter.toRawStorageString(eval.value)
                val formattedRes = ExpressionFormatter.formatResult(eval.value)
                val shouldRecord = state.tokens.size > 1 || state.tokens.firstOrNull() !is CalculatorToken.Number
                EvaluationCommit(
                    state = state.copy(
                        tokens = listOf(CalculatorToken.Number(rawRes)),
                        previousExpression = if (shouldRecord) displayExpr else "",
                        isEvaluated = true,
                        isError = false,
                        lastRepeat = repeatOp,
                        cursor = null
                    ),
                    recordedExpression = if (shouldRecord) displayExpr else null,
                    recordedResult = if (shouldRecord) formattedRes else null
                )
            }
            is EvalResult.Error -> EvaluationCommit(
                state = state.copy(
                    previousExpression = displayExpr,
                    isEvaluated = true,
                    isError = true,
                    lastRepeat = null,
                    cursor = null
                )
            )
        }
    }

    fun onToggleAngleUnit(state: CalculatorCoreState): CalculatorCoreState =
        state.copy(angleUnit = if (state.angleUnit == AngleUnit.Deg) AngleUnit.Rad else AngleUnit.Deg)

    fun onToggleSecondFunction(state: CalculatorCoreState): CalculatorCoreState =
        state.copy(isSecondFunction = !state.isSecondFunction)

    fun onMemoryClear(state: CalculatorCoreState): CalculatorCoreState =
        state.copy(memoryValue = BigDecimal.ZERO, hasMemory = false)

    fun onMemoryAdd(state: CalculatorCoreState): CalculatorCoreState {
        val current = currentEvaluatedValue(state) ?: return state
        val updated = state.memoryValue.add(current)
        return state.copy(
            memoryValue = updated,
            hasMemory = updated.compareTo(BigDecimal.ZERO) != 0
        )
    }

    fun onMemorySubtract(state: CalculatorCoreState): CalculatorCoreState {
        val current = currentEvaluatedValue(state) ?: return state
        val updated = state.memoryValue.subtract(current)
        return state.copy(
            memoryValue = updated,
            hasMemory = updated.compareTo(BigDecimal.ZERO) != 0
        )
    }

    fun onMemoryRecall(state: CalculatorCoreState): CalculatorCoreState {
        if (!state.hasMemory) return state
        val raw = ExpressionFormatter.toRawStorageString(state.memoryValue)
        val base = if (state.isEvaluated || state.isError) {
            state.copy(tokens = emptyList(), previousExpression = "", isEvaluated = false, isError = false)
        } else {
            state
        }
        val tokens = base.tokens.toMutableList()
        if (tokens.lastOrNull() is CalculatorToken.Number) {
            tokens[tokens.lastIndex] = CalculatorToken.Number(raw)
        } else {
            tokens.add(CalculatorToken.Number(raw))
        }
        return base.copy(tokens = tokens)
    }

    fun onPasteNumber(state: CalculatorCoreState, text: String): CalculatorCoreState {
        val cleaned = text.trim()
            .replace(",", "")
            .replace("−", "-")
            .replace(" ", "")
        val parsed = runCatching { BigDecimal(cleaned) }.getOrNull() ?: return state
        val raw = ExpressionFormatter.toRawStorageString(parsed)
        val base = if (state.isEvaluated || state.isError) {
            state.copy(tokens = emptyList(), previousExpression = "", isEvaluated = false, isError = false)
        } else {
            state
        }
        return base.copy(tokens = base.tokens + CalculatorToken.Number(raw))
    }

    fun onRecallResult(
        state: CalculatorCoreState,
        formattedResult: String,
        expression: String = ""
    ): CalculatorCoreState =
        onPasteNumber(onAllClear(state), formattedResult).copy(
            previousExpression = expression,
            isEvaluated = expression.isNotBlank()
        )

    private fun currentEvaluatedValue(state: CalculatorCoreState): BigDecimal? {
        if (state.isError) return null
        if (state.tokens.isEmpty()) return BigDecimal.ZERO
        return when (val res = CalculatorMathEngine.evaluate(state.tokens, state.angleUnit)) {
            is EvalResult.Success -> res.value
            is EvalResult.Error -> null
        }
    }

    private fun countUnclosedParens(tokens: List<CalculatorToken>): Int {
        var open = 0
        for (t in tokens) {
            when (t) {
                CalculatorToken.LeftParen, is CalculatorToken.PrefixFn -> open++
                CalculatorToken.RightParen -> if (open > 0) open--
                else -> Unit
            }
        }
        return open
    }

    private fun extractRepeatOperation(tokens: List<CalculatorToken>, angleUnit: AngleUnit): RepeatOperation? {
        var depth = 0
        var lastOpIndex = -1
        var lastOp: BinaryOperator? = null
        tokens.forEachIndexed { idx, token ->
            when (token) {
                CalculatorToken.LeftParen, is CalculatorToken.PrefixFn -> depth++
                CalculatorToken.RightParen -> if (depth > 0) depth--
                is CalculatorToken.BinaryOp -> if (depth == 0) {
                    lastOpIndex = idx
                    lastOp = token.op
                }
                else -> Unit
            }
        }
        val op = lastOp ?: return null
        if (lastOpIndex <= 0 || lastOpIndex >= tokens.lastIndex) return null
        val rhsTokens = tokens.subList(lastOpIndex + 1, tokens.size)
        val rhsEval = CalculatorMathEngine.evaluate(rhsTokens, angleUnit)
        return (rhsEval as? EvalResult.Success)?.let { RepeatOperation(op, it.value) }
    }
}
