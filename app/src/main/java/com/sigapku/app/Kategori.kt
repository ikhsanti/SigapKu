package com.sigapku.app

import android.os.Parcel
import android.os.Parcelable

data class Kategori(
    val id: Int,
    val nama: String,
    val tingkatBahaya: String,
    val deskripsiSingkat: String,
    val deskripsiLengkap: String,
    val langkahPenanganan: List<String>,
    val nomorDarurat: String,
    val gambar: Int,
    val jenis: JenisKategori,
) : Parcelable {

    private constructor(parcel: Parcel) : this(
        id = parcel.readInt(),
        nama = parcel.readString()!!,
        tingkatBahaya = parcel.readString()!!,
        deskripsiSingkat = parcel.readString()!!,
        deskripsiLengkap = parcel.readString()!!,
        langkahPenanganan = parcel.createStringArrayList()!!,
        nomorDarurat = parcel.readString()!!,
        gambar = parcel.readInt(),
        jenis = JenisKategori.valueOf(parcel.readString()!!),
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeInt(id)
        parcel.writeString(nama)
        parcel.writeString(tingkatBahaya)
        parcel.writeString(deskripsiSingkat)
        parcel.writeString(deskripsiLengkap)
        parcel.writeStringList(langkahPenanganan)
        parcel.writeString(nomorDarurat)
        parcel.writeInt(gambar)
        parcel.writeString(jenis.name)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR = object : Parcelable.Creator<Kategori> {
            override fun createFromParcel(parcel: Parcel): Kategori = Kategori(parcel)
            override fun newArray(size: Int): Array<Kategori?> = arrayOfNulls(size)
        }
    }

    enum class JenisKategori {
        KEBAKARAN,
        MEDIS,
        KECELAKAAN,
        BENCANA_ALAM,
    }
}
