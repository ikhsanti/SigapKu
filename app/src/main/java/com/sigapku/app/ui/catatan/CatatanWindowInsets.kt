package com.sigapku.app.ui.catatan

import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.google.android.material.appbar.MaterialToolbar

internal fun MaterialToolbar.applyCatatanStatusBarInset() {
    val baseHeight = layoutParams.height
    val basePaddingStart = paddingStart
    val basePaddingTop = paddingTop
    val basePaddingEnd = paddingEnd
    val basePaddingBottom = paddingBottom

    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
        view.updateLayoutParams {
            height = baseHeight + statusBarHeight
        }
        view.setPaddingRelative(
            basePaddingStart,
            basePaddingTop + statusBarHeight,
            basePaddingEnd,
            basePaddingBottom,
        )
        insets
    }
    ViewCompat.requestApplyInsets(this)
}
