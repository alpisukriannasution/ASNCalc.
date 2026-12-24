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

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import com.asnproject.asncalc.R

class KeypadLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {
    private val columns: Int
    private val gap: Int

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.KeypadLayout)
        columns = a.getInt(R.styleable.KeypadLayout_columns, 4).coerceAtLeast(1)
        gap = a.getDimensionPixelSize(R.styleable.KeypadLayout_gap, 0)
        a.recycle()
    }

    private fun visibleCount(): Int {
        var n = 0
        for (i in 0 until childCount) if (getChildAt(i).visibility != GONE) n++
        return n
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)

        val rows = (visibleCount() + columns - 1) / columns
        if (rows == 0) return

        val cellW = (width - paddingLeft - paddingRight - gap * (columns - 1)) / columns
        val cellH = (height - paddingTop - paddingBottom - gap * (rows - 1)) / rows
        val wSpec = MeasureSpec.makeMeasureSpec(cellW.coerceAtLeast(0), MeasureSpec.EXACTLY)
        val hSpec = MeasureSpec.makeMeasureSpec(cellH.coerceAtLeast(0), MeasureSpec.EXACTLY)
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility != GONE) child.measure(wSpec, hSpec)
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        var index = 0
        for (i in 0 until childCount) {
            val child: View = getChildAt(i)
            if (child.visibility == GONE) continue
            val col = index % columns
            val row = index / columns
            val left = paddingLeft + col * (child.measuredWidth + gap)
            val top = paddingTop + row * (child.measuredHeight + gap)
            child.layout(left, top, left + child.measuredWidth, top + child.measuredHeight)
            index++
        }
    }
}
