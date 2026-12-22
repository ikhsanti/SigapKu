package com.sigapku.app

data class TipsItem(
    val id: Int,
    val key: String,
    val judul: String,
    val deskripsiSingkat: String,
    val deskripsiLengkap: String,
    val langkah: List<String>,
    val ilustrasi: Int,
    val warnaAksen: Int,
    val sudahDipelajari: Boolean = false,
)
