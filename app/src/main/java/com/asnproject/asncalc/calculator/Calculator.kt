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

package com.asnproject.asncalc.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

class Calculator(private val flags: CalculationFlags = CalculationFlags()) {
    fun evaluate(expression: String): BigDecimal {
        return try {
            Parser(expression).parse()
        } catch (e: ArithmeticException) {
            flags.overflow = true
            BigDecimal.ZERO
        } catch (e: NumberFormatException) {
            flags.syntaxError = true
            BigDecimal.ZERO
        } catch (e: StackOverflowError) {
            flags.syntaxError = true
            BigDecimal.ZERO
        }
    }

    private inner class Parser(private val text: String) {
        private var pos = 0

        fun parse(): BigDecimal {
            val value = parseExpression()
            if (pos < text.length) flags.syntaxError = true
            return if (flags.hasError) BigDecimal.ZERO else value
        }

        private fun eat(c: Char): Boolean {
            if (pos < text.length && text[pos] == c) {
                pos++
                return true
            }
            return false
        }

        private fun parseExpression(): BigDecimal {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+') -> x.add(parseTerm())
                    eat('-') -> x.subtract(parseTerm())
                    else -> return x
                }
            }
        }

        private fun parseTerm(): BigDecimal {
            var x = parseFactor()
            while (true) {
                if (eat('*')) {
                    x = x.multiply(parseFactor())
                } else if (eat('/')) {
                    x = divide(x, parseFactor())
                } else {
                    return x
                }
            }
        }

        private fun divide(a: BigDecimal, b: BigDecimal): BigDecimal {
            if (b.signum() == 0) {
                flags.divisionByZero = true
                return BigDecimal.ZERO
            }
            return try {
                a.divide(b)
            } catch (e: ArithmeticException) {
                a.divide(b, DIVISION_CONTEXT)
            }
        }

        private fun parseFactor(): BigDecimal {
            if (eat('+')) return parseFactor()
            if (eat('-')) return parseFactor().negate()

            if (eat('(')) {
                val x = parseExpression()
                if (!eat(')')) flags.syntaxError = true
                return x
            }

            val start = pos
            while (pos < text.length && (text[pos] in '0'..'9' || text[pos] == '.')) pos++
            val number = text.substring(start, pos)
            if (number.isEmpty() || number == "." || number.count { it == '.' } > 1) {
                flags.syntaxError = true
                return BigDecimal.ZERO
            }
            return BigDecimal(number)
        }
    }

    private companion object {
        val DIVISION_CONTEXT = MathContext(40, RoundingMode.HALF_EVEN)
    }
}
