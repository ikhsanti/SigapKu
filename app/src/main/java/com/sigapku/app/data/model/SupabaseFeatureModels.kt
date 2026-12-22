package com.sigapku.app.data.model

import com.google.gson.annotations.SerializedName

data class PeringatanDarurat(
    val id: Long = 0L,
    val judul: String = "",
    val deskripsi: String = "",
    val tingkat: String = "Waspada",
    val wilayah: String = "",
    val sumber: String = "SigapKu / BPBD",
    @SerializedName("langkah_aman")
    val langkahAman: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerializedName("is_active")
    val isActive: Boolean = true,
    @SerializedName("created_at")
    val createdAt: String? = null,
    val isFromBmkg: Boolean = false,
) {
    fun langkahList(): List<String> =
        langkahAman.split("|")
            .map { it.trim() }
            .filter { it.isNotBlank() }
}

data class PeringatanInsertBody(
    val judul: String,
    val deskripsi: String,
    val tingkat: String,
    val wilayah: String,
    val sumber: String,
    @SerializedName("langkah_aman")
    val langkahAman: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerializedName("is_active")
    val isActive: Boolean = true,
)

data class TasSiagaRemote(
    val id: Long? = null,
    @SerializedName("user_id")
    val userId: String,
    @SerializedName("item_key")
    val itemKey: String,
    val nama: String,
    val keterangan: String = "",
    val kategori: String,
    val dicentang: Boolean = false,
    @SerializedName("is_custom")
    val isCustom: Boolean = false,
    @SerializedName("tanggal_kedaluwarsa")
    val tanggalKedaluwarsa: String? = null,
    @SerializedName("updated_at")
    val updatedAt: String? = null,
)

data class UserProfileRemote(
    @SerializedName("user_id")
    val userId: String,
    @SerializedName("nama_lengkap")
    val namaLengkap: String = "",
    @SerializedName("golongan_darah")
    val golonganDarah: String = "Belum Tahu",
    val alergi: String = "",
    @SerializedName("riwayat_medis")
    val riwayatMedis: String = "",
    @SerializedName("kontak_darurat_json")
    val kontakDaruratJson: String = "[]",
    @SerializedName("updated_at")
    val updatedAt: String? = null,
)
