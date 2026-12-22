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

internal fun android.view.View.applyNavigationAndImeBottomInset() {
    val baseLeft = paddingLeft
    val baseTop = paddingTop
    val baseRight = paddingRight
    val baseBottom = paddingBottom

    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
        view.setPadding(
            baseLeft + bars.left,
            baseTop,
            baseRight + bars.right,
            baseBottom + bars.bottom,
        )
        insets
    }
    ViewCompat.requestApplyInsets(this)
}
