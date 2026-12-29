package com.uiui.calculator.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CalculatorMathEngineTest {

    private fun evalValue(tokens: List<CalculatorToken>, unit: AngleUnit = AngleUnit.Deg): Double {
        val result = CalculatorMathEngine.evaluate(tokens, unit)
        assertTrue("Expected Success but got $result", result is EvalResult.Success)
        return (result as EvalResult.Success).value.toDouble()
    }

    @Test
    fun pemdasPrecedence_addAndMultiply() {
        val tokens = listOf(
            CalculatorToken.Number("125"),
            CalculatorToken.BinaryOp(BinaryOperator.ADD),
            CalculatorToken.Number("25"),
            CalculatorToken.BinaryOp(BinaryOperator.MULTIPLY),
            CalculatorToken.Number("2")
        )
        assertEquals(175.0, evalValue(tokens), 1e-9)
    }

    @Test
    fun parenthesesAndImplicitMultiplication() {
        // 2(3 + 4) = 14
        val tokens = listOf(
            CalculatorToken.Number("2"),
            CalculatorToken.LeftParen,
            CalculatorToken.Number("3"),
            CalculatorToken.BinaryOp(BinaryOperator.ADD),
            CalculatorToken.Number("4"),
            CalculatorToken.RightParen
        )
        assertEquals(14.0, evalValue(tokens), 1e-9)
    }

    @Test
    fun iosPercentSemantics_addSubtractMultiplyStandalone() {
        // 200 + 10% = 220
        val addPct = listOf(
            CalculatorToken.Number("200"),
            CalculatorToken.BinaryOp(BinaryOperator.ADD),
            CalculatorToken.Number("10"),
            CalculatorToken.PostfixOp(PostfixOperator.PERCENT)
        )
        assertEquals(220.0, evalValue(addPct), 1e-9)

        // 200 - 10% = 180
        val subPct = listOf(
            CalculatorToken.Number("200"),
            CalculatorToken.BinaryOp(BinaryOperator.SUBTRACT),
            CalculatorToken.Number("10"),
            CalculatorToken.PostfixOp(PostfixOperator.PERCENT)
        )
        assertEquals(180.0, evalValue(subPct), 1e-9)

        // 200 × 50% = 100
        val mulPct = listOf(
            CalculatorToken.Number("200"),
            CalculatorToken.BinaryOp(BinaryOperator.MULTIPLY),
            CalculatorToken.Number("50"),
            CalculatorToken.PostfixOp(PostfixOperator.PERCENT)
        )
        assertEquals(100.0, evalValue(mulPct), 1e-9)

        // 50% = 0.5
        val soloPct = listOf(
            CalculatorToken.Number("50"),
            CalculatorToken.PostfixOp(PostfixOperator.PERCENT)
        )
        assertEquals(0.5, evalValue(soloPct), 1e-9)
    }

    @Test
    fun scientificTrig_degAndRad() {
        val sin30 = listOf(
            CalculatorToken.PrefixFn(PrefixFunction.SIN),
            CalculatorToken.Number("30"),
            CalculatorToken.RightParen
        )
        assertEquals(0.5, evalValue(sin30, AngleUnit.Deg), 1e-9)

        val cos90 = listOf(
            CalculatorToken.PrefixFn(PrefixFunction.COS),
            CalculatorToken.Number("90"),
            CalculatorToken.RightParen
        )
        assertEquals(0.0, evalValue(cos90, AngleUnit.Deg), 1e-12)

        val sinPiOver2 = listOf(
            CalculatorToken.PrefixFn(PrefixFunction.SIN),
            CalculatorToken.Constant(MathConstant.PI),
            CalculatorToken.BinaryOp(BinaryOperator.DIVIDE),
            CalculatorToken.Number("2"),
            CalculatorToken.RightParen
        )
        assertEquals(1.0, evalValue(sinPiOver2, AngleUnit.Rad), 1e-9)
    }

    @Test
    fun scientificPowersLogsRootsAndFactorial() {
        // 5! = 120
        val fact5 = listOf(
            CalculatorToken.Number("5"),
            CalculatorToken.PostfixOp(PostfixOperator.FACTORIAL)
        )
        assertEquals(120.0, evalValue(fact5), 1e-9)

        // 2^3^2 = 512 (right-associative power)
        val power = listOf(
            CalculatorToken.Number("2"),
            CalculatorToken.BinaryOp(BinaryOperator.POWER),
            CalculatorToken.Number("3"),
            CalculatorToken.BinaryOp(BinaryOperator.POWER),
            CalculatorToken.Number("2")
        )
        assertEquals(512.0, evalValue(power), 1e-9)

        // log10(1000) = 3
        val log10 = listOf(
            CalculatorToken.PrefixFn(PrefixFunction.LOG10),
            CalculatorToken.Number("1000"),
            CalculatorToken.RightParen
        )
        assertEquals(3.0, evalValue(log10), 1e-9)

        // 27 ʸ√ 3 = 3
        val root = listOf(
            CalculatorToken.Number("27"),
            CalculatorToken.BinaryOp(BinaryOperator.Y_ROOT),
            CalculatorToken.Number("3")
        )
        assertEquals(3.0, evalValue(root), 1e-9)
    }

    @Test
    fun invalidDomainReturnsErrorSafely() {
        val divZero = listOf(
            CalculatorToken.Number("1"),
            CalculatorToken.BinaryOp(BinaryOperator.DIVIDE),
            CalculatorToken.Number("0")
        )
        assertTrue(CalculatorMathEngine.evaluate(divZero) is EvalResult.Error)

        val sqrtNeg = listOf(
            CalculatorToken.PrefixFn(PrefixFunction.SQRT),
            CalculatorToken.Number("-9"),
            CalculatorToken.RightParen
        )
        assertTrue(CalculatorMathEngine.evaluate(sqrtNeg) is EvalResult.Error)

        val tan90 = listOf(
            CalculatorToken.PrefixFn(PrefixFunction.TAN),
            CalculatorToken.Number("90"),
            CalculatorToken.RightParen
        )
        assertTrue(CalculatorMathEngine.evaluate(tan90, AngleUnit.Deg) is EvalResult.Error)
    }

    @Test
    fun applyBinaryMatchesPrecision() {
        val res = CalculatorMathEngine.applyBinary(
            BigDecimal("0.1"),
            BinaryOperator.ADD,
            BigDecimal("0.2")
        )
        assertTrue(res is EvalResult.Success)
        assertEquals("0.3", ExpressionFormatter.formatResult((res as EvalResult.Success).value))
    }

    @Test
    fun unaryMinusHasLowerPrecedenceThanExponentiation() {
        // -2^2 = -4
        val negPow = listOf(
            CalculatorToken.BinaryOp(BinaryOperator.SUBTRACT),
            CalculatorToken.Number("2"),
            CalculatorToken.BinaryOp(BinaryOperator.POWER),
            CalculatorToken.Number("2")
        )
        assertEquals(-4.0, evalValue(negPow), 1e-9)

        // (-2)^2 = 4
        val parenPow = listOf(
            CalculatorToken.LeftParen,
            CalculatorToken.BinaryOp(BinaryOperator.SUBTRACT),
            CalculatorToken.Number("2"),
            CalculatorToken.RightParen,
            CalculatorToken.BinaryOp(BinaryOperator.POWER),
            CalculatorToken.Number("2")
        )
        assertEquals(4.0, evalValue(parenPow), 1e-9)

        // 2^-3 = 0.125
        val negExp = listOf(
            CalculatorToken.Number("2"),
            CalculatorToken.BinaryOp(BinaryOperator.POWER),
            CalculatorToken.BinaryOp(BinaryOperator.SUBTRACT),
            CalculatorToken.Number("3")
        )
        assertEquals(0.125, evalValue(negExp), 1e-9)
    }

    @Test
    fun smallScientificNumbersArePreservedWhileTrigZeroesSnapCleanly() {
        // 10^-15 must stay 1e-15, not get zeroed out.
        val tinyPow = listOf(
            CalculatorToken.Number("10"),
            CalculatorToken.BinaryOp(BinaryOperator.POWER),
            CalculatorToken.BinaryOp(BinaryOperator.SUBTRACT),
            CalculatorToken.Number("15")
        )
        val tinyResult = CalculatorMathEngine.evaluate(tinyPow) as EvalResult.Success
        assertEquals(1e-15, tinyResult.value.toDouble(), 1e-24)
        assertEquals("1e−15", ExpressionFormatter.formatResult(tinyResult.value))

        // sin(pi) in radians still snaps to 0.
        val sinPi = listOf(
            CalculatorToken.PrefixFn(PrefixFunction.SIN),
            CalculatorToken.Constant(MathConstant.PI),
            CalculatorToken.RightParen
        )
        assertEquals(0.0, evalValue(sinPi, AngleUnit.Rad), 1e-15)
    }
}
