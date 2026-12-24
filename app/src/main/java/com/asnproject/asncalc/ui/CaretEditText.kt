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

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.appcompat.R as AppCompatR
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.content.ContextCompat
import com.asnproject.asncalc.R
import kotlin.math.max

/**
 * Kolom ekspresi dengan kursor yang digambar sendiri: kursor "bernapas", yaitu memudar
 * dan menyala kembali dengan lembut.
 *
 * Kursor bawaan sistem dibuat transparan (lihat `drawable/asn_cursor.xml`) sehingga
 * pegangan penyisipan dan penempatan kursor lewat sentuhan tetap berfungsi normal.
 * Bila animasi dimatikan di pengaturan sistem, kursor tampil statis.
 */
class CaretEditText @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = AppCompatR.attr.editTextStyle
) : AppCompatEditText(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val caretWidth = CARET_WIDTH_DP * density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.asn_accent)
    }
    private val rect = RectF()

    private var caretShown = true
    private var breath = 1f
    private var breathAnimator: ValueAnimator? = null

    /** Menampilkan atau menyembunyikan kursor. */
    fun setCaretShown(shown: Boolean) {
        caretShown = shown
        restartBreath()
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        restartBreath()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val handled = super.onTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP) setCaretShown(true)
        return handled
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val textLayout = layout ?: return
        val offset = selectionStart
        if (!caretShown || offset < 0 || offset != selectionEnd || !isFocused) return

        val line = textLayout.getLineForOffset(offset)
        val boxHeight = height - extendedPaddingTop - extendedPaddingBottom
        val offsetY = when (gravity and Gravity.VERTICAL_GRAVITY_MASK) {
            Gravity.CENTER_VERTICAL -> (boxHeight - textLayout.height) / 2
            Gravity.BOTTOM -> boxHeight - textLayout.height
            else -> 0
        }.coerceAtLeast(0)

        val minX = scrollX + paddingLeft.toFloat()
        val maxX = max(minX, scrollX + width - paddingRight - caretWidth)
        val left = (compoundPaddingLeft + textLayout.getPrimaryHorizontal(offset)).coerceIn(minX, maxX)

        val top = extendedPaddingTop + offsetY + textLayout.getLineTop(line)
        val bottom = extendedPaddingTop + offsetY + textLayout.getLineBottom(line)
        val inset = (bottom - top) * CARET_INSET

        rect.set(left, top + inset, left + caretWidth, bottom - inset)
        paint.alpha = (breath * 255f).toInt()
        canvas.drawRoundRect(rect, caretWidth / 2f, caretWidth / 2f, paint)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateBreath()
    }

    override fun onDetachedFromWindow() {
        stopBreath()
        super.onDetachedFromWindow()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        updateBreath()
    }

    override fun onFocusChanged(focused: Boolean, direction: Int, previouslyFocusedRect: Rect?) {
        super.onFocusChanged(focused, direction, previouslyFocusedRect)
        updateBreath()
    }

    /** Kursor kembali terang penuh setiap kali berpindah. */
    private fun restartBreath() {
        breath = 1f
        breathAnimator?.let { if (it.isRunning) it.setCurrentFraction(0f) }
        invalidate()
    }

    private fun updateBreath() {
        val active = isAttachedToWindow && hasWindowFocus() && isFocused && Motion.enabled(context)
        if (!active) {
            stopBreath()
            invalidate()
            return
        }
        if (breathAnimator != null) return
        breathAnimator = ValueAnimator.ofFloat(1f, MIN_ALPHA).apply {
            duration = BREATH_MS
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                breath = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun stopBreath() {
        breathAnimator?.cancel()
        breathAnimator = null
        breath = 1f
    }

    private companion object {
        const val CARET_WIDTH_DP = 2f
        const val CARET_INSET = 0.06f
        const val MIN_ALPHA = 0.15f
        const val BREATH_MS = 700L
    }
}
