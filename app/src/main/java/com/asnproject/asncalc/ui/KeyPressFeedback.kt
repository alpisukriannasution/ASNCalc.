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
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.asnproject.asncalc.R

/**
 * Umpan balik sentuh tanpa ripple: warna tombol berganti lembut dan sudutnya sedikit
 * mengencang saat ditekan, lalu kembali perlahan saat dilepas.
 */
object KeyPressFeedback : View.OnTouchListener {
    private const val PRESSED_RADIUS = 0.66f

    /** Latar, warna, sudut, dan animator milik satu tombol. */
    private class KeyState(val background: GradientDrawable, val base: Int, val pressed: Int, val radius: Float) {
        var animator: ValueAnimator? = null
        var progress = 0f

        fun apply(value: Float) {
            progress = value
            background.setColor(ColorUtils.blendARGB(base, pressed, value))
            background.cornerRadius = radius * (1f - (1f - PRESSED_RADIUS) * value)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(v: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> animateTo(v, pressed = true)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> animateTo(v, pressed = false)
        }
        return false
    }

    private fun pressedColor(context: Context, base: Int): Int = ContextCompat.getColor(
        context,
        if (base == ContextCompat.getColor(context, R.color.asn_accent)) R.color.asn_sub else R.color.asn_pressed
    )

    private fun stateOf(v: View): KeyState? {
        (v.getTag(R.id.asn_key_state) as? KeyState)?.let { return it }
        val background = (v.background as? GradientDrawable)?.mutate() as? GradientDrawable ?: return null
        val base = background.color?.defaultColor ?: return null
        val radius = v.resources.getDimension(R.dimen.asn_radius_key)
        return KeyState(background, base, pressedColor(v.context, base), radius)
            .also { v.setTag(R.id.asn_key_state, it) }
    }

    private fun animateTo(v: View, pressed: Boolean) {
        val state = stateOf(v) ?: return
        val target = if (pressed) 1f else 0f
        state.animator?.cancel()
        if (!Motion.enabled(v.context)) {
            state.apply(target)
            return
        }
        state.animator = ValueAnimator.ofFloat(state.progress, target).apply {
            duration = if (pressed) Motion.PRESS_MS else Motion.RELEASE_MS
            interpolator = Motion.gentle
            addUpdateListener { state.apply(it.animatedValue as Float) }
            start()
        }
    }
}
