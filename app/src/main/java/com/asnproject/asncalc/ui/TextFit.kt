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

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.text.TextPaint
import android.util.TypedValue
import android.view.animation.DecelerateInterpolator
import android.widget.TextView
import kotlin.math.abs

class TextFit(private val view: TextView, private val minPx: Float, private val maxPx: Float) {
    private val probe = TextPaint()
    private var growAnimator: ValueAnimator? = null
    private var growTarget = Float.NaN

    init {
        view.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft) fit()
        }
    }

    fun fit() {
        val text = view.text

        if (text.isEmpty()) {
            resetNow()
            return
        }

        val available = view.width - view.paddingLeft - view.paddingRight
        if (available <= 0) return

        probe.set(view.paint)
        probe.textSize = maxPx
        val textWidth = probe.measureText(text, 0, text.length)
        val target = if (textWidth <= available) maxPx
        else (maxPx * available / textWidth).coerceIn(minPx, maxPx)

        val current = view.textSize
        when {
            growAnimator?.isRunning == true && abs(target - growTarget) < 0.5f -> Unit
            abs(target - current) < 0.5f -> cancelAnimator()

            target < current || target - current < GROW_ANIMATION_THRESHOLD_PX -> {
                cancelAnimator()
                setSize(target)
            }
            else -> animateGrow(current, target)
        }
    }

    fun resetNow() {
        cancelAnimator()
        if (abs(view.textSize - maxPx) >= 0.5f) setSize(maxPx)
    }

    private fun animateGrow(from: Float, to: Float) {
        cancelAnimator()
        growTarget = to
        growAnimator = ValueAnimator.ofFloat(from, to).apply {
            duration = GROW_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { setSize(it.animatedValue as Float) }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (growAnimator === animation) growAnimator = null
                }
            })
            start()
        }
    }

    private fun cancelAnimator() {
        growAnimator?.let {
            growAnimator = null
            it.cancel()
        }
        growTarget = Float.NaN
    }

    private fun setSize(px: Float) {
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, px)
    }

    private companion object {
        const val GROW_MS = 140L
        const val GROW_ANIMATION_THRESHOLD_PX = 4f
    }
}
