package com.sigapku.app.data.remote

import com.google.gson.annotations.SerializedName

data class GempaResponse(
    @SerializedName("Infogempa")
    val infoGempa: InfoGempa? = null,
)

data class InfoGempa(
    @SerializedName("gempa")
    val gempa: List<GempaItem>? = null,
)

data class GempaItem(
    @SerializedName("Tanggal")
    val tanggal: String? = null,
    @SerializedName("Jam")
    val jam: String? = null,
    @SerializedName("DateTime")
    val dateTime: String? = null,
    @SerializedName("Coordinates")
    val coordinates: String? = null,
    @SerializedName("Lintang")
    val lintang: String? = null,
    @SerializedName("Bujur")
    val bujur: String? = null,
    @SerializedName("Magnitude")
    val magnitude: String? = null,
    @SerializedName("Kedalaman")
    val kedalaman: String? = null,
    @SerializedName("Wilayah")
    val wilayah: String? = null,
    @SerializedName("Potensi")
    val potensi: String? = null,
)
