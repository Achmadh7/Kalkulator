package com.uiui.calculator.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class ExpressionFormatterTest {

    @Test
    fun formatsGroupingAndDecimalsCleanly() {
        assertEquals("1,234,567", ExpressionFormatter.formatResult(BigDecimal("1234567.000")))
        assertEquals("−42.5", ExpressionFormatter.formatResult(BigDecimal("-42.50")))
        assertEquals("0", ExpressionFormatter.formatResult(BigDecimal("-0.0000")))
    }

    @Test
    fun switchesToScientificNotationForLargeNumbers() {
        val formatted = ExpressionFormatter.formatResult(BigDecimal("1234567890123"), maxSignificantDigits = 10)
        assertEquals("1.234568e12", formatted)
    }

    @Test
    fun preservesTrailingDecimalWhileTyping() {
        assertEquals("1,234.", ExpressionFormatter.formatRawNumber("1234."))
        assertEquals("0.00", ExpressionFormatter.formatRawNumber("0.00"))
    }
}
