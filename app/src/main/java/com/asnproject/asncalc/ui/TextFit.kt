/*
 * ASN Calc. — kalkulator Android, bagian dari ASN Suite (ASN Project).
 *
 * Copyright (C) 2026 Alpi Sukrian Nasution
 *
 * Program ini adalah perangkat lunak bebas: Anda dapat mendistribusikan dan/atau
 * memodifikasinya berdasarkan ketentuan GNU General Public License versi 3
 * sebagaimana diterbitkan oleh Free Software Foundation. Lihat berkas LICENSE.
 */

package com.asnproject.asncalc.ui

import android.text.TextPaint
import android.util.TypedValue
import android.widget.TextView
import kotlin.math.abs

/** Menyesuaikan ukuran teks agar muat dalam satu baris. */
class TextFit(private val view: TextView, private val minPx: Float, private val maxPx: Float) {
    private val probe = TextPaint()

    init {
        view.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft) fit()
        }
    }

    fun fit() {
        val text = view.text

        if (text.isEmpty()) {
            reset()
            return
        }

        val available = view.width - view.paddingLeft - view.paddingRight
        if (available <= 0) return

        probe.set(view.paint)
        probe.textSize = maxPx
        val textWidth = probe.measureText(text, 0, text.length)
        setSize(
            if (textWidth <= available) maxPx
            else (maxPx * available / textWidth).coerceIn(minPx, maxPx)
        )
    }

    fun reset() = setSize(maxPx)

    private fun setSize(px: Float) {
        if (abs(view.textSize - px) >= 0.5f) view.setTextSize(TypedValue.COMPLEX_UNIT_PX, px)
    }
}
