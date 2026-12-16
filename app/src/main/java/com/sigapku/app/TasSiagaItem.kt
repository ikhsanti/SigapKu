package com.sigapku.app

data class TasSiagaItem(
    val id: String,
    val nama: String,
    val keterangan: String,
    val kategori: String,
    val dicentang: Boolean = false,
)
