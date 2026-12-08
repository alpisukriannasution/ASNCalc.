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

package com.asnproject.asncalc.calculator.parser

import com.asnproject.asncalc.calculator.CalculationFlags

class Expression(private val flags: CalculationFlags = CalculationFlags()) {
    fun getCleanExpression(
        calculation: String,
        decimalSeparatorSymbol: String,
        groupingSeparatorSymbol: String
    ): String {
        return try {
            var clean = calculation
                .replace('×', '*')
                .replace('÷', '/')
                .replace(groupingSeparatorSymbol, "")
                .replace(decimalSeparatorSymbol, ".")
            clean = addMultiply(clean)
            if (clean.contains('%')) {
                clean = getPercentString(clean).replace("%", "/100")
            }
            addParenthesis(clean)
        } catch (e: IndexOutOfBoundsException) {
            flags.syntaxError = true
            "0"
        }
    }

    private fun getPercentString(calculation: String): String {
        var result = calculation
        var i = 0
        var parenthesisLevel = 0
        var subexpressionStart = -1
        val processedIndices = mutableSetOf<Int>()
        val operators = charArrayOf('+', '-', '*', '/')
        loop@ while (i < result.length) {
            when (result[i]) {
                '(' -> {
                    if (parenthesisLevel == 0) subexpressionStart = i
                    parenthesisLevel += 1
                }
                ')' -> {
                    parenthesisLevel -= 1
                    if (parenthesisLevel == 0 && subexpressionStart >= 0) {
                        val subexpression = result.substring(subexpressionStart + 1, i)
                        if (subexpression.contains('%')) {
                            val processed = getPercentString(subexpression)
                            if (processed == subexpression) {
                                flags.syntaxError = true
                                return result
                            }
                            result = result.substring(0, subexpressionStart + 1) + processed + result.substring(i)
                            i = 0
                            processedIndices.clear()
                            continue@loop
                        }
                        subexpressionStart = -1
                    } else if (parenthesisLevel < 0) {
                        flags.syntaxError = true
                        return result
                    }
                }
                '%' -> {
                    if (parenthesisLevel == 0 && processedIndices.add(i)) {
                        if (i > 0 && result[i - 1] == ')') {
                            var j = i - 2
                            var level = 1
                            while (j >= 0) {
                                if (result[j] == ')') level += 1
                                else if (result[j] == '(') level -= 1
                                if (level == 0) break
                                j -= 1
                            }
                            if (level != 0 || j < 0) {
                                flags.syntaxError = true
                                return result
                            }
                            val subexpression = result.substring(j + 1, i - 1)
                            val operatorPos = result.substring(0, j).lastIndexOfAny(operators)
                            result = applyPercent(result, i, j, operatorPos, "($subexpression)") ?: return fail(result)
                        } else {
                            var start = i - 1
                            while (start >= 0 && (result[start].isDigit() || result[start] == '.')) start -= 1
                            val operatorPos = result.substring(0, start + 1).lastIndexOfAny(operators)
                            val number = result.substring(start + 1, i)
                            if (number.isEmpty()) return fail(result)
                            result = applyPercent(result, i, start + 1, operatorPos, number) ?: return fail(result)
                        }
                        i = 0
                        continue@loop
                    }
                }
            }
            i += 1
        }

        if (parenthesisLevel != 0) flags.syntaxError = true
        return result
    }

    private fun applyPercent(
        text: String,
        percentIndex: Int,
        operandStart: Int,
        operatorPos: Int,
        operand: String
    ): String? {
        val tail = text.substring(percentIndex + 1)
        return when {
            operatorPos < 0 -> text.substring(0, operandStart) + "($operand/100)" + tail
            text[operatorPos] == '*' || text[operatorPos] == '/' ->
                text.substring(0, operatorPos + 1) + "($operand/100)" + tail
            else -> {
                val base = text.substring(0, operatorPos).trim()
                if (base.isEmpty()) null
                else "$base${text[operatorPos]}$base*($operand/100)" + tail
            }
        }
    }

    private fun fail(result: String): String {
        flags.syntaxError = true
        return result
    }

    private fun addParenthesis(calculation: String): String {
        val open = calculation.count { it == '(' }
        val close = calculation.count { it == ')' }
        if (close > open) flags.syntaxError = true
        return if (close < open) calculation + ")".repeat(open - close) else calculation
    }

    private fun addMultiply(calculation: String): String {
        val sb = StringBuilder(calculation.length + 8)
        for (i in calculation.indices) {
            val c = calculation[i]
            if (i > 0) {
                val prev = calculation[i - 1]
                val implicit = when {
                    c == '(' && (prev.isDigit() || prev == '.' || prev == ')' || prev == '%') -> true
                    prev == ')' && (c.isDigit() || c == '.') -> true
                    prev == '%' && (c.isDigit() || c == '.') -> true
                    else -> false
                }
                if (implicit) sb.append('*')
            }
            sb.append(c)
        }
        return sb.toString()
    }
}
