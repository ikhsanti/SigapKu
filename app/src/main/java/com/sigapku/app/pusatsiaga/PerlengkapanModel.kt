package com.sigapku.app.pusatsiaga

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes

data class PerlengkapanModel(
    val key: String,
    val nama: String,
    val kategori: String,
    val keterangan: String,
    @param:DrawableRes val iconRes: Int,
    @param:ColorRes val tintBgRes: Int,
    val sudahSiap: Boolean = false,
)
