package com.sigapku.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// Mewakili cache lokal satu catatan kejadian dari Supabase di tabel catatan_kejadian.
@Entity(tableName = "catatan_kejadian")
data class CatatanKejadianEntity(
    @PrimaryKey
    val id: Long,
    val judul: String,
    val kategori: String,
    val tingkatBahaya: String,
    val lokasi: String,
    val deskripsi: String,
    val createAt: String,
)
