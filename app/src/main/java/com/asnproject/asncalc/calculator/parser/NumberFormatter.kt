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

object NumberFormatter {
    fun format(
        text: String,
        decimalSeparatorSymbol: String,
        groupingSeparatorSymbol: String
    ): String {
        val decimal = decimalSeparatorSymbol[0]
        val source = text.replace(groupingSeparatorSymbol, "")
        val out = StringBuilder(source.length + source.length / 3)

        var i = 0
        while (i < source.length) {
            val c = source[i]
            if (!c.isDigit() && c != decimal) {
                out.append(c)
                i++
                continue
            }
            var end = i
            while (end < source.length && (source[end].isDigit() || source[end] == decimal)) end++
            appendNumber(out, source.substring(i, end), decimalSeparatorSymbol, groupingSeparatorSymbol)
            i = end
        }
        return out.toString()
    }

    private fun appendNumber(
        out: StringBuilder,
        token: String,
        decimalSeparatorSymbol: String,
        groupingSeparatorSymbol: String
    ) {
        val decimalIndex = token.indexOf(decimalSeparatorSymbol)
        if (decimalIndex == 0) {
            out.append(token)
            return
        }
        val integers = if (decimalIndex > 0) token.substring(0, decimalIndex) else token
        val first = integers.length % 3
        for (k in integers.indices) {
            if (k > 0 && (k - first) % 3 == 0) out.append(groupingSeparatorSymbol)
            out.append(integers[k])
        }
        if (decimalIndex > 0) out.append(token, decimalIndex, token.length)
    }
}
