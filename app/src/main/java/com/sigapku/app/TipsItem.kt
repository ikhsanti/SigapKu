package com.sigapku.app

data class TipsItem(
    val id: Int,
    val judul: String,
    val deskripsiSingkat: String,
    val deskripsiLengkap: String,
    val langkah: List<String>,
    val ilustrasi: Int,
    val warnaAksen: Int,
)
