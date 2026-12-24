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
import android.graphics.Rect
import android.provider.Settings
import android.view.View
import android.view.animation.Interpolator
import android.view.animation.PathInterpolator
import androidx.core.view.doOnPreDraw
import kotlin.math.roundToInt

/**
 * Token gerak aplikasi: satu kurva lembut, beberapa durasi pendek, pudar masuk, dan
 * pengungkapan bertopeng (masked reveal). Bila pengguna mematikan animasi di pengaturan
 * sistem (skala durasi animator 0), seluruh gerakan dibuat seketika.
 */
object Motion {
    /** Kurva utama: berangkat halus dan berhenti sangat lembut. */
    val gentle: Interpolator = PathInterpolator(0.22f, 1f, 0.36f, 1f)

    const val PRESS_MS = 90L
    const val RELEASE_MS = 240L
    const val FADE_MS = 220L
    private const val REVEAL_MS = 720L
    private const val REVEAL_DELAY_MS = 80L
    private const val REVEAL_STAGGER_MS = 90L

    /** False bila pengguna meminta animasi dihapus. */
    fun enabled(context: Context): Boolean =
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f

    /** Memunculkan elemen dengan pudar yang lembut. */
    fun fadeIn(view: View) {
        view.animate().cancel()
        if (!enabled(view.context)) {
            view.alpha = 1f
            return
        }
        view.alpha = 0f
        view.animate().alpha(1f).setDuration(FADE_MS).setInterpolator(gentle).start()
    }

    /**
     * Masked reveal saat aplikasi dibuka: tiap elemen naik dari balik topeng yang diam di
     * tepi bawahnya, berurutan dari atas ke bawah.
     */
    fun reveal(root: View, views: List<View>) {
        if (!enabled(root.context)) return
        root.doOnPreDraw {
            views.forEachIndexed { index, view -> revealOne(view, REVEAL_DELAY_MS + index * REVEAL_STAGGER_MS) }
        }
    }

    private fun revealOne(view: View, delayMs: Long) {
        fun apply(progress: Float) {
            val shown = (view.height * progress).roundToInt()
            view.translationY = (view.height - shown).toFloat()
            view.clipBounds = Rect(0, 0, view.width, shown)
        }
        apply(0f)
        ValueAnimator.ofFloat(0f, 1f).apply {
            startDelay = delayMs
            duration = REVEAL_MS
            interpolator = gentle
            addUpdateListener {
                val progress = it.animatedValue as Float
                if (progress < 1f) {
                    apply(progress)
                } else {
                    view.translationY = 0f
                    view.clipBounds = null
                }
            }
            start()
        }
    }
}
