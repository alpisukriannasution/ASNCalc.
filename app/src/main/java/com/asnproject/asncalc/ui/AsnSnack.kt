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

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.asnproject.asncalc.R
import kotlin.math.max
import kotlin.math.roundToInt

/** Snackbar ringan untuk konfirmasi singkat; menggantikan satu snackbar dengan yang baru. */
object AsnSnack {
    private const val TAG = "asn_snack"
    private const val DURATION_MS = 4000L

    fun show(activity: Activity, @StringRes message: Int) {
        if (activity.isFinishing) return
        val content = activity.findViewById<ViewGroup>(android.R.id.content) as? FrameLayout ?: return
        content.findViewWithTag<View>(TAG)?.let { content.removeView(it) }

        val density = activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).roundToInt()

        val bar = LinearLayout(activity).apply {
            tag = TAG
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.asn_snackbar_bg)
            minimumHeight = dp(48)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            isClickable = true
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        bar.addView(
            TextView(activity).apply {
                setText(message)
                textSize = 14f
                includeFontPadding = false
                setLineSpacing(4 * density, 1f)
                setTextColor(ContextCompat.getColor(activity, R.color.asn_panel))
                typeface = ResourcesCompat.getFont(activity, R.font.poppins_regular)
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )

        val margin = dp(16)
        val params = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
        ).apply { setMargins(margin, 0, margin, margin + bottomInset(activity, content)) }
        content.addView(bar, params)

        Motion.fadeIn(bar)
        bar.postDelayed({ dismiss(content, bar) }, DURATION_MS)
    }

    /** Menutup dengan pudar lembut; sentuhan diblokir selama menutup. */
    private fun dismiss(content: ViewGroup, bar: View) {
        if (bar.parent == null) return
        bar.isClickable = false
        bar.animate().cancel()
        if (!Motion.enabled(bar.context)) {
            content.removeView(bar)
            return
        }
        bar.animate().alpha(0f).setDuration(Motion.FADE_MS).setInterpolator(Motion.gentle)
            .withEndAction { content.removeView(bar) }.start()
    }

    private fun bottomInset(activity: Activity, content: ViewGroup): Int {
        val insets = ViewCompat.getRootWindowInsets(content) ?: return 0
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        ).bottom
        val location = IntArray(2)
        content.getLocationInWindow(location)
        val below = max(0, activity.window.decorView.height - (location[1] + content.height))
        return max(0, bars - below)
    }
}
