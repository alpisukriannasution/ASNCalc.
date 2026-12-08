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
import android.graphics.RectF
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.animation.DecelerateInterpolator
import androidx.appcompat.R as AppCompatR
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.content.ContextCompat
import com.asnproject.asncalc.R
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/**
 * Kolom ekspresi dengan kursor yang digambar sendiri agar dapat beranimasi ringan:
 * berkedip lembut, bergeser dan meregang saat angka bertambah atau berkurang, berdenyut
 * saat hasil muncul, serta menutup dengan halus ketika tombol sama dengan ditekan.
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

    /** Jenis gerakan kursor; menentukan arah geser, regangan vertikal, dan lama animasi. */
    enum class Kick(val nudgeDp: Float, val stretch: Float, val boostDp: Float, val durationMs: Long) {
        ADD(-1.5f, 0.05f, 0f, 120L),
        DELETE(1.5f, -0.05f, 0f, 120L),
        RESULT(0f, 0.10f, 1f, 220L),
        COMMIT(0f, 0.35f, 1.5f, 260L),
        REJECT(6f, 0f, 0f, 280L)
    }

    private val density = resources.displayMetrics.density
    private val baseWidth = CARET_WIDTH_DP * density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.asn_text_primary)
    }
    private val rect = RectF()

    private var presence = 1f
    private var presenceAnimator: ValueAnimator? = null
    private var blinkAlpha = 1f
    private var blinkAnimator: ValueAnimator? = null
    private var kick = Kick.RESULT
    private var kickLeft = 0f
    private var kickAnimator: ValueAnimator? = null

    /** Menampilkan atau menyembunyikan kursor dengan transisi halus. */
    fun setCaretShown(shown: Boolean) {
        val target = if (shown) 1f else 0f
        if (presence == target && presenceAnimator?.isRunning != true) return
        presenceAnimator?.cancel()
        if (!ValueAnimator.areAnimatorsEnabled()) {
            presence = target
            invalidate()
            return
        }
        presenceAnimator = ValueAnimator.ofFloat(presence, target).apply {
            duration = PRESENCE_MS
            addUpdateListener {
                presence = it.animatedValue as Float
                invalidate()
            }
            start()
        }
        if (shown) restartBlink()
    }

    /** Menjalankan satu gerakan kursor lalu mengembalikannya ke posisi diam. */
    fun kick(type: Kick) {
        if (!ValueAnimator.areAnimatorsEnabled() || !isLaidOut) return
        kickAnimator?.cancel()
        kick = type
        kickAnimator = ValueAnimator.ofFloat(1f, 0f).apply {
            duration = type.durationMs
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                kickLeft = it.animatedValue as Float
                invalidate()
            }
            start()
        }
        restartBlink()
    }

    override fun onTextChanged(text: CharSequence?, start: Int, lengthBefore: Int, lengthAfter: Int) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter)
        when {
            lengthAfter > lengthBefore -> kick(Kick.ADD)
            lengthAfter < lengthBefore -> kick(Kick.DELETE)
        }
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        restartBlink()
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
        if (offset < 0 || offset != selectionEnd || !isFocused) return
        val alpha = presence * (if (kickLeft > 0f) 1f else blinkAlpha)
        if (alpha <= 0.01f) return

        val line = textLayout.getLineForOffset(offset)
        val boxHeight = height - extendedPaddingTop - extendedPaddingBottom
        val offsetY = when (gravity and Gravity.VERTICAL_GRAVITY_MASK) {
            Gravity.CENTER_VERTICAL -> (boxHeight - textLayout.height) / 2
            Gravity.BOTTOM -> boxHeight - textLayout.height
            else -> 0
        }.coerceAtLeast(0)

        val width = baseWidth + kick.boostDp * density * kickLeft
        val nudge = if (kick == Kick.REJECT) {
            kick.nudgeDp * density * sin((1f - kickLeft) * 3f * PI.toFloat()) * kickLeft
        } else {
            kick.nudgeDp * density * kickLeft
        }
        val minX = scrollX + paddingLeft.toFloat()
        val maxX = max(minX, scrollX + this.width - paddingRight - width)
        val x = (compoundPaddingLeft + textLayout.getPrimaryHorizontal(offset)).coerceIn(minX, maxX)
        val left = (x + nudge).coerceIn(minX, maxX)

        val top = extendedPaddingTop + offsetY + textLayout.getLineTop(line)
        val bottom = extendedPaddingTop + offsetY + textLayout.getLineBottom(line)
        val inset = (bottom - top) * CARET_INSET
        val centerY = (top + bottom) / 2f
        val halfHeight = ((bottom - top) / 2f - inset) * (1f + kick.stretch * kickLeft)

        rect.set(left, centerY - halfHeight, left + width, centerY + halfHeight)
        paint.alpha = (alpha * 255f).toInt()
        canvas.drawRoundRect(rect, width / 2f, width / 2f, paint)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateBlink()
    }

    override fun onDetachedFromWindow() {
        stopAll()
        super.onDetachedFromWindow()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        updateBlink()
    }

    override fun onFocusChanged(focused: Boolean, direction: Int, previouslyFocusedRect: android.graphics.Rect?) {
        super.onFocusChanged(focused, direction, previouslyFocusedRect)
        updateBlink()
    }

    private fun restartBlink() {
        blinkAlpha = 1f
        blinkAnimator?.let { if (it.isRunning) it.setCurrentFraction(0f) }
        invalidate()
    }

    private fun updateBlink() {
        val active = isAttachedToWindow && hasWindowFocus() && isFocused && ValueAnimator.areAnimatorsEnabled()
        if (!active) {
            blinkAnimator?.cancel()
            blinkAnimator = null
            blinkAlpha = 1f
            invalidate()
            return
        }
        if (blinkAnimator != null) return
        blinkAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = BLINK_MS
            repeatCount = ValueAnimator.INFINITE
            interpolator = null
            addUpdateListener {
                blinkAlpha = blinkCurve(it.animatedValue as Float)
                invalidate()
            }
            start()
        }
    }

    private fun stopAll() {
        blinkAnimator?.cancel()
        blinkAnimator = null
        kickAnimator?.cancel()
        kickAnimator = null
        presenceAnimator?.cancel()
        presenceAnimator = null
        kickLeft = 0f
    }

    /** Kedip lembut: terang penuh, memudar, redup, lalu menyala kembali. */
    private fun blinkCurve(p: Float): Float = when {
        p < 0.50f -> 1f
        p < 0.68f -> 1f - (p - 0.50f) / 0.18f
        p < 0.88f -> 0f
        else -> (p - 0.88f) / 0.12f
    }

    private companion object {
        const val CARET_WIDTH_DP = 2f
        const val CARET_INSET = 0.06f
        const val BLINK_MS = 1060L
        const val PRESENCE_MS = 180L
    }
}
