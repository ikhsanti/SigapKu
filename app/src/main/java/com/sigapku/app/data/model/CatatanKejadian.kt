package com.sigapku.app.data.model

import com.google.gson.annotations.SerializedName

data class CatatanKejadian(
    val id: Long,
    val judul: String,
    val kategori: String?,
    @SerializedName("tingkat_bahaya")
    val tingkatBahaya: String?,
    val lokasi: String?,
    val deskripsi: String?,
    @SerializedName("create_at")
    val createAt: String? = null,
)
