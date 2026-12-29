package com.uiui.calculator.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorReducerTest {

    @Test
    fun dynamicBackspaceAndAllClearBehavior() {
        var state = CalculatorCoreState()
        assertTrue(state.showAllClear)

        state = CalculatorReducer.onDigit(state, '4')
        state = CalculatorReducer.onDigit(state, '2')
        assertFalse(state.showAllClear)
        assertEquals("42", state.primaryDisplayText)

        state = CalculatorReducer.onBackspaceOrClear(state)
        assertEquals("4", state.primaryDisplayText)

        state = CalculatorReducer.onBinaryOperator(state, BinaryOperator.ADD)
        state = CalculatorReducer.onDigit(state, '6')
        assertEquals("10", state.secondaryDisplayText) // Live preview

        val commit = CalculatorReducer.onEquals(state)
        assertEquals("10", commit.state.primaryDisplayText)
        assertEquals("4+6", commit.state.secondaryDisplayText)
        assertTrue(commit.state.showAllClear)
        assertEquals("4+6", commit.recordedExpression)
        assertEquals("10", commit.recordedResult)
    }

    @Test
    fun repeatEqualsReappliesLastOperation() {
        var state = CalculatorCoreState()
        state = CalculatorReducer.onDigit(state, '5')
        state = CalculatorReducer.onBinaryOperator(state, BinaryOperator.ADD)
        state = CalculatorReducer.onDigit(state, '3')

        val first = CalculatorReducer.onEquals(state)
        assertEquals("8", first.state.primaryDisplayText)

        val second = CalculatorReducer.onEquals(first.state)
        assertEquals("11", second.state.primaryDisplayText)

        val third = CalculatorReducer.onEquals(second.state)
        assertEquals("14", third.state.primaryDisplayText)
    }

    @Test
    fun memoryRegistersWorkCorrectly() {
        var state = CalculatorCoreState()
        state = CalculatorReducer.onDigit(state, '1')
        state = CalculatorReducer.onDigit(state, '5')
        state = CalculatorReducer.onMemoryAdd(state)
        assertTrue(state.hasMemory)

        state = CalculatorReducer.onAllClear(state)
        state = CalculatorReducer.onDigit(state, '5')
        state = CalculatorReducer.onMemorySubtract(state)
        assertTrue(state.hasMemory)

        state = CalculatorReducer.onAllClear(state)
        state = CalculatorReducer.onMemoryRecall(state)
        assertEquals("10", state.primaryDisplayText)

        state = CalculatorReducer.onMemoryClear(state)
        assertFalse(state.hasMemory)
    }

    @Test
    fun toggleSignAndScientificExponent() {
        var state = CalculatorCoreState()
        state = CalculatorReducer.onDigit(state, '5')
        state = CalculatorReducer.onToggleSign(state)
        assertEquals("−5", state.primaryDisplayText)

        state = CalculatorReducer.onScientificExponent(state)
        state = CalculatorReducer.onDigit(state, '2')
        val commit = CalculatorReducer.onEquals(state)
        assertEquals("−500", commit.state.primaryDisplayText)
    }

    @Test
    fun pasteFormattedNumberWorks() {
        val state = CalculatorReducer.onPasteNumber(CalculatorCoreState(), "1,234.56")
        assertEquals("1,234.56", state.primaryDisplayText)
    }

    @Test
    fun recallHistoryPreservesExpressionContext() {
        val recalled = CalculatorReducer.onRecallResult(
            state = CalculatorCoreState(),
            formattedResult = "6,000",
            expression = "125×48"
        )
        assertEquals("6,000", recalled.primaryDisplayText)
        assertEquals("125×48", recalled.secondaryDisplayText)
        assertTrue(recalled.isEvaluated)
    }

    @Test
    fun midExpressionCursorInsertSplitAndDeleteWorks() {
        var state = CalculatorCoreState()
        for (c in "1250") state = CalculatorReducer.onDigit(state, c)
        assertEquals("1,250", state.primaryDisplayText)

        // Offset 3 sits between '2' and '5' in formatted "1,250".
        state = CalculatorReducer.onMoveCursorToFormattedOffset(state, 3)
        assertEquals(3, state.activeFormattedCursorOffset)

        state = CalculatorReducer.onDigit(state, '9')
        assertEquals("12,950", state.primaryDisplayText)

        state = CalculatorReducer.onBinaryOperator(state, BinaryOperator.ADD)
        assertEquals("129+50", state.primaryDisplayText)

        state = CalculatorReducer.onBackspaceOrClear(state)
        assertEquals("12,950", state.primaryDisplayText)

        state = CalculatorReducer.onBackspaceOrClear(state)
        assertEquals("1,250", state.primaryDisplayText)
    }
}
