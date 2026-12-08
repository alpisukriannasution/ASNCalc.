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

import com.asnproject.asncalc.calculator.parser.NumberFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class NumberFormatterTest {
    private fun f(text: String) = NumberFormatter.format(text, ".", ",")

    @Test fun groupsIntegers() {
        assertEquals("1", f("1"))
        assertEquals("12", f("12"))
        assertEquals("123", f("123"))
        assertEquals("1,234", f("1234"))
        assertEquals("12,345", f("12345"))
        assertEquals("123,456", f("123456"))
        assertEquals("1,234,567", f("1234567"))
    }

    @Test fun keepsDecimalsUntouched() {
        assertEquals("1,234.56789", f("1234.56789"))
        assertEquals("0.12345", f("0.12345"))
        assertEquals(".5", f(".5"))
        assertEquals("1,000.", f("1000."))
    }

    @Test fun formatsEachNumberInExpression() {
        assertEquals("1,000+2,000.5×3", f("1000+2000.5×3"))
        assertEquals("-1,234", f("-1234"))
        assertEquals("(1,000+2)%", f("(1000+2)%"))
    }

    @Test fun isIdempotent() {
        assertEquals("1,234,567.89", f("1,234,567.89"))
        assertEquals("1,234,567.89", f(f("1234567.89")))
    }

    @Test fun handlesEmptyAndZero() {
        assertEquals("", f(""))
        assertEquals("0", f("0"))
        assertEquals("0.", f("0."))
        assertEquals("007", f("007"))
    }

    @Test fun supportsCommaDecimalLocale() {
        assertEquals("1.234,5", NumberFormatter.format("1234,5", ",", "."))
        assertEquals("1.234.567", NumberFormatter.format("1.234.567", ",", "."))
    }
}
