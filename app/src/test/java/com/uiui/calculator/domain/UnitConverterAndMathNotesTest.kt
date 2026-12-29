package com.uiui.calculator.domain

import com.uiui.calculator.ui.components.formatMathNotesSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class UnitConverterAndMathNotesTest {

    @Test
    fun unitConverterHandlesCurrencyLengthTemperatureAndData() {
        val usd = UnitConverter.unitById("usd")!!
        val idr = UnitConverter.unitById("idr")!!
        val idrOut = UnitConverter.convert(BigDecimal("10"), usd, idr)!!
        assertEquals(162000.0, idrOut.toDouble(), 1.0)

        val km = UnitConverter.unitById("km")!!
        val m = UnitConverter.unitById("m")!!
        assertEquals(2500.0, UnitConverter.convert(BigDecimal("2.5"), km, m)!!.toDouble(), 1e-4)

        val c = UnitConverter.unitById("c")!!
        val f = UnitConverter.unitById("f")!!
        val k = UnitConverter.unitById("k")!!
        assertEquals(32.0, UnitConverter.convert(BigDecimal.ZERO, c, f)!!.toDouble(), 1e-4)
        assertEquals(100.0, UnitConverter.convert(BigDecimal("212"), f, c)!!.toDouble(), 1e-4)
        assertEquals(373.15, UnitConverter.convert(BigDecimal("100"), c, k)!!.toDouble(), 1e-4)

        val gb = UnitConverter.unitById("gb")!!
        val mb = UnitConverter.unitById("mb")!!
        assertEquals(1024.0, UnitConverter.convert(BigDecimal.ONE, gb, mb)!!.toDouble(), 1e-4)
    }

    @Test
    fun mathNotesEvaluatesVariablesInlineAndDetects2DGraphs() {
        val doc = """
            harga = 25000
            qty = 4
            diskon = 0.1
            total = harga * qty * (1 - diskon) =
            y = x^2 - 4
        """.trimIndent()

        val result = MathNotesEngine.evaluateDocument(doc)
        assertEquals(25000.0, result.variables["harga"]!!, 1e-6)
        assertEquals(90000.0, result.variables["total"]!!, 1e-6)
        assertEquals("90,000", result.lines[3].inlineResult)

        assertEquals(1, result.graphs.size)
        val graph = result.graphs.first()
        assertEquals("x^2 - 4", graph.expression)

        val atTwo = MathNotesEngine.sampleFunctionAt(graph.expression, 2.0, graph.variablesSnapshot)
        val atZero = MathNotesEngine.sampleFunctionAt(graph.expression, 0.0, graph.variablesSnapshot)
        assertNotNull(atTwo)
        assertNotNull(atZero)
        assertEquals(0.0, atTwo!!, 1e-6)
        assertEquals(-4.0, atZero!!, 1e-6)
    }

    @Test
    fun mathNotesSupportsImplicitMultiplicationAndTrig() {
        val yVal = MathNotesEngine.sampleFunctionAt("2x + 3", 5.0, emptyMap())
        assertEquals(13.0, yVal!!, 1e-6)

        val sinDeg = MathNotesEngine.sampleFunctionAt("sin(x)", 30.0, emptyMap(), AngleUnit.Deg)
        assertTrue(sinDeg != null && kotlin.math.abs(sinDeg - 0.5) < 1e-6)
    }

    @Test
    fun formatMathNotesSummaryIncludesEvaluatedLinesAndGraphs() {
        val doc = """
            x0 = 10
            total = x0 * 3 =
            y = x^2
        """.trimIndent()

        val evaluation = MathNotesEngine.evaluateDocument(doc)
        assertEquals("total = x0 * 3 = 30\ny = x^2", formatMathNotesSummary(evaluation))
        assertEquals("", formatMathNotesSummary(MathNotesEngine.evaluateDocument("just a note")))
    }

    @Test
    fun mathNotesHandlesUnaryPowerPrecedenceTinyNumbersAndUndefinedTan() {
        assertEquals(-9.0, MathNotesEngine.sampleFunctionAt("-x^2", 3.0, emptyMap())!!, 1e-9)
        assertEquals(-18.0, MathNotesEngine.sampleFunctionAt("-2x^2", 3.0, emptyMap())!!, 1e-9)
        assertEquals(0.125, MathNotesEngine.evaluateExpression("2^-3")!!, 1e-9)
        assertEquals(512.0, MathNotesEngine.evaluateExpression("2^3^2")!!, 1e-9)

        assertNull(MathNotesEngine.evaluateExpression("tan(90)", angleUnit = AngleUnit.Deg))
        assertEquals(0.0, MathNotesEngine.evaluateExpression("sin(180)", angleUnit = AngleUnit.Deg)!!, 1e-15)

        val tinyEval = MathNotesEngine.evaluateDocument("10^-15 =")
        assertEquals("1e−15", tinyEval.lines.first().inlineResult)
    }
}
