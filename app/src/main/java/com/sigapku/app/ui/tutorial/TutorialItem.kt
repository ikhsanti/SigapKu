package com.sigapku.app.ui.tutorial

import androidx.annotation.DrawableRes

data class TutorialItem(
    @DrawableRes val ilustrasi: Int,
    val judul: String,
    val deskripsi: String,
    val poin: List<String>,
)
