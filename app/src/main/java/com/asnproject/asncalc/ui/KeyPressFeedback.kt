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
import android.annotation.SuppressLint
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.graphics.ColorUtils
import com.asnproject.asncalc.R

/**
 * Umpan balik sentuh tanpa ripple: tombol mengecil sedikit dan warnanya bergeser
 * lembut saat ditekan, lalu kembali halus saat dilepas.
 */
object KeyPressFeedback : View.OnTouchListener {
    private const val PRESSED_SCALE = 0.96f
    private const val DOWN_MS = 120L
    private const val UP_MS = 220L
    private const val LIGHTEN = 0.10f
    private const val DARKEN = 0.08f

    private val ease = PathInterpolator(0.2f, 0f, 0f, 1f)

    /** Warna dasar, warna tertekan, dan animator warna milik satu tombol. */
    private class KeyState(val background: GradientDrawable, val base: Int, val pressed: Int) {
        var animator: ValueAnimator? = null
        var current: Int = base
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(v: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> animateTo(v, pressed = true)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> animateTo(v, pressed = false)
        }
        return false
    }

    private fun stateOf(v: View): KeyState? {
        (v.getTag(R.id.asn_key_state) as? KeyState)?.let { return it }
        val background = (v.background as? GradientDrawable)?.mutate() as? GradientDrawable ?: return null
        val base = background.color?.defaultColor ?: return null
        val pressed = if (ColorUtils.calculateLuminance(base) > 0.5) {
            ColorUtils.blendARGB(base, 0xFF000000.toInt(), DARKEN)
        } else {
            ColorUtils.blendARGB(base, 0xFFFFFFFF.toInt(), LIGHTEN)
        }
        return KeyState(background, base, pressed).also { v.setTag(R.id.asn_key_state, it) }
    }

    private fun animateTo(v: View, pressed: Boolean) {
        val scale = if (pressed) PRESSED_SCALE else 1f
        val duration = if (pressed) DOWN_MS else UP_MS

        v.animate().cancel()
        v.animate().scaleX(scale).scaleY(scale)
            .setStartDelay(0L).setDuration(duration).setInterpolator(ease).start()

        val state = stateOf(v) ?: return
        state.animator?.cancel()
        val target = if (pressed) state.pressed else state.base
        state.animator = ValueAnimator.ofArgb(state.current, target).apply {
            this.duration = duration
            interpolator = ease
            addUpdateListener {
                state.current = it.animatedValue as Int
                state.background.setColor(state.current)
            }
            start()
        }
    }
}
