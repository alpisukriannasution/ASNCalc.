/*
 * ASN Calc. — kalkulator Android, bagian dari ASN Suite (ASN Project).
 *
 * Copyright (C) 2026 Alpi Sukrian Nasution (modifikasi dan pengembangan baru)
 *
 * Berasal dari OpenCalc (https://github.com/clementwzk/OpenCalc),
 * Copyright (C) Darkempire78 dan kontributor OpenCalc, GPL-3.0,
 * dengan modifikasi oleh Alpi Sukrian Nasution.
 *
 * Program ini adalah perangkat lunak bebas: Anda dapat mendistribusikan dan/atau
 * memodifikasinya berdasarkan ketentuan GNU General Public License versi 3
 * sebagaimana diterbitkan oleh Free Software Foundation. Lihat berkas LICENSE.
 */

package com.asnproject.asncalc

import com.asnproject.asncalc.calculator.CalculationFlags
import com.asnproject.asncalc.calculator.Calculator
import com.asnproject.asncalc.calculator.parser.Expression
import java.math.BigDecimal
import java.math.RoundingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressionUnitTest {
    private fun run(expression: String): Pair<BigDecimal, CalculationFlags> {
        val flags = CalculationFlags()
        val clean = Expression(flags).getCleanExpression(expression, ".", ",")
        val value = if (flags.hasError) BigDecimal.ZERO else Calculator(flags).evaluate(clean)
        return value to flags
    }

    private fun calc(expression: String): Double = run(expression).first.toDouble()

    @Test
    fun basicOperations() {
        assertEquals(2.0, calc("1+1"), 0.0)
        assertEquals(3.0, calc("(1+1)+1"), 0.0)
        assertEquals(0.0, calc("1-1"), 0.0)
        assertEquals(-1.0, calc("1-1-1"), 0.0)
        assertEquals(6.0, calc("2×3"), 0.0)
        assertEquals(2.5, calc("5÷2"), 0.0)
        assertEquals(14.0, calc("2+3×4"), 0.0)
        assertEquals(20.0, calc("(2+3)×4"), 0.0)
        assertEquals(-3.0, calc("-3"), 0.0)
        assertEquals(5.0, calc("--5"), 0.0)
        assertEquals(0.3, calc("0.1+0.2"), 0.0)
    }

    @Test
    fun implicitMultiplication() {
        assertEquals(6.0, calc("2(3)"), 0.0)
        assertEquals(6.0, calc("(2)(3)"), 0.0)
        assertEquals(6.0, calc("(2)3"), 0.0)
        assertEquals(6.0, calc("2(1+2)"), 0.0)
    }

    @Test
    fun unclosedParenthesisIsAutoClosed() {
        assertEquals(9.0, calc("(4+5"), 0.0)
        assertEquals(10.0, calc("2×(3+2"), 0.0)
    }

    @Test
    fun divisionIsPreciseAndStable() {
        val (value, flags) = run("1÷3×3")
        assertFalse(flags.hasError)
        assertEquals(0, value.setScale(10, RoundingMode.HALF_EVEN).compareTo(BigDecimal.ONE))
        assertEquals(0.25, calc("1÷4"), 0.0)
    }

    @Test
    fun largeNumbersStayExact() {
        assertEquals("99999999980000000001", run("9999999999×9999999999").first.toPlainString())
    }

    @Test
    fun percentage() {
        assertEquals(95.0, calc("100×95%"), 0.0)
        assertEquals(95.0, calc("(10×10)×95%"), 0.0)
        assertEquals(100.0, calc("100×100%"), 0.0)
        assertEquals(10.0, calc("100%10"), 0.0)
        assertEquals(0.01, calc("10%10%"), 0.0)
        assertEquals(9000.0, calc("900÷10%"), 0.0)
        assertEquals(0.09, calc("(5+4)%"), 0.0)
        assertEquals(5.2, calc("5+4%"), 0.0)
        assertEquals(53.56, calc("(50+2)+3%"), 0.0)
        assertEquals(53.56, calc("52+(1+2)%"), 0.0)
        assertEquals(53.56, calc("(50+2)+(1+2)%"), 0.0)
        assertEquals(376.0, calc("164+(265-20%)"), 0.0)
        assertEquals(376.0, calc("(265-20%)+164"), 0.0)
        assertEquals(511.68, calc("164+(265-20%)%"), 0.0)
        assertEquals(2276.976, calc("(164+(265-20%)%)+345%"), 0.0)
        assertEquals(18.75176, calc("164%+(265-20%)%+345%"), 0.0)
    }

    @Test
    fun divisionByZeroIsFlagged() {
        assertTrue(run("1÷0").second.divisionByZero)
        assertTrue(run("5÷(3-3)").second.divisionByZero)
    }

    @Test
    fun malformedInputIsFlagged() {
        assertTrue(run("5+").second.syntaxError)
        assertTrue(run("5)").second.syntaxError)
        assertTrue(run("1.2.3").second.syntaxError)
        assertTrue(run("×5").second.syntaxError)
        assertTrue(run("5++").second.syntaxError)
    }

    @Test
    fun localeSeparatorsAreCleaned() {
        val flags = CalculationFlags()
        val clean = Expression(flags).getCleanExpression("1.000,5×2", ",", ".")
        assertEquals("1000.5*2", clean)
        assertEquals(2001.0, Calculator(flags).evaluate(clean).toDouble(), 0.0)
    }

    @Test
    fun extremeInputDoesNotCrash() {
        val deep = "(".repeat(240) + "1" + ")".repeat(240)
        assertEquals(1.0, calc(deep), 0.0)
        val big = "9".repeat(240)
        assertFalse(run("$big×$big").second.hasError)
        assertTrue(run("(((").second.syntaxError)
    }

    @Test
    fun emptyAndStrayOperatorsAreSyntaxErrors() {
        assertTrue(run("").second.syntaxError)
        assertTrue(run("()").second.syntaxError)
        assertTrue(run("%").second.syntaxError)
    }
}
