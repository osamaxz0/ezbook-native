package io.github.osamaxz0.ezbooknative.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CalcEvalTest {

    private fun assertDecimal(expected: String, actual: BigDecimal?) {
        assertTrue("expected $expected but was $actual", actual != null && expected.toBigDecimal().compareTo(actual) == 0)
    }

    @Test
    fun precedenceAndParentheses() {
        assertDecimal("14", CalcEval.evaluate("2+3*4"))
        assertDecimal("20", CalcEval.evaluate("(2+3)*4"))
        assertDecimal("1", CalcEval.evaluate("10/2-4"))
        assertDecimal("7", CalcEval.evaluate("1 + 2 × 3"))
    }

    @Test
    fun decimalsAndKeypadOperators() {
        assertDecimal("37.5", CalcEval.evaluate("12.50*3"))
        assertDecimal("2.5", CalcEval.evaluate("5 ÷ 2"))
        assertDecimal("4.5", CalcEval.evaluate("10 − 5.5"))
        assertDecimal("0.5", CalcEval.evaluate(".5"))
        assertDecimal("5", CalcEval.evaluate("5."))
    }

    @Test
    fun unarySigns() {
        assertDecimal("-3", CalcEval.evaluate("-3"))
        assertDecimal("5", CalcEval.evaluate("2--3"))
        assertDecimal("-6", CalcEval.evaluate("2*-3"))
        assertDecimal("3", CalcEval.evaluate("-(2-5)"))
    }

    @Test
    fun invalidAndDivideByZeroAreNull() {
        assertNull(CalcEval.evaluate(""))
        assertNull(CalcEval.evaluate("12+"))
        assertNull(CalcEval.evaluate("(1+2"))
        assertNull(CalcEval.evaluate("2 3"))
        assertNull(CalcEval.evaluate("5/0"))
        assertNull(CalcEval.evaluate("abc"))
        assertNull(CalcEval.evaluate("9".repeat(CalcEval.MAX_LENGTH + 1)))
    }

    @Test
    fun incompleteDetection() {
        assertTrue(CalcEval.isIncomplete(""))
        assertTrue(CalcEval.isIncomplete("12+"))
        assertTrue(CalcEval.isIncomplete("("))
        assertTrue(CalcEval.isIncomplete("12."))
        assertFalse(CalcEval.isIncomplete("12"))
        assertFalse(CalcEval.isIncomplete("12+3"))
        assertFalse(CalcEval.isIncomplete("(12+3)"))
    }

    @Test
    fun amountFormattingRoundsAndRejectsNonPositive() {
        assertEquals("3.33", CalcEval.evaluateAmount("10/3", 2))
        assertEquals("37.5", CalcEval.evaluateAmount("12.50*3", 2))
        assertEquals("12", CalcEval.evaluateAmount("4*3.00", 2))
        assertNull(CalcEval.evaluateAmount("0.001", 2))
        assertNull(CalcEval.evaluateAmount("0", 2))
        assertNull(CalcEval.evaluateAmount("5-10", 2))
        assertNull(CalcEval.evaluateAmount("1/0", 2))
        assertEquals("5", CalcEval.evaluateAmount("4.5+0.5", 0))
    }

    @Test
    fun formatResultHandlesTrailingZeros() {
        assertEquals("100", CalcEval.formatResult(BigDecimal("100.00"), 2))
        assertEquals("3.3", CalcEval.formatResult(BigDecimal("3.300"), 2))
        assertEquals("3.33", CalcEval.formatResult(BigDecimal("3.333"), 2))
        assertEquals("0", CalcEval.formatResult(BigDecimal("0.004"), 2))
    }
}
