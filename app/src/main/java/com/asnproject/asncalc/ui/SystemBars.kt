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

import android.graphics.Color
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/** Edge-to-edge dengan ikon system bar terang untuk tema gelap. */
fun ComponentActivity.enableDarkEdgeToEdge() {
    val bars = SystemBarStyle.dark(Color.TRANSPARENT)
    enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
}

fun View.applySystemBarPadding(bottomTarget: View? = null) {
    val targetBase = bottomTarget?.paddingBottom ?: 0
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        view.updatePadding(
            left = bars.left,
            top = bars.top,
            right = bars.right,
            bottom = if (bottomTarget == null) bars.bottom else 0
        )
        bottomTarget?.updatePadding(bottom = targetBase + bars.bottom)
        insets
    }
}
