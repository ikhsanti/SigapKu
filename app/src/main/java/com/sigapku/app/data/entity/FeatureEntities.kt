package com.sigapku.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "peringatan_darurat")
data class PeringatanEntity(
    @PrimaryKey
    val id: Long,
    val judul: String,
    val deskripsi: String,
    val tingkat: String,
    val wilayah: String,
    val sumber: String,
    val langkahAman: String,
    val latitude: Double?,
    val longitude: Double?,
    val createdAt: String,
    val isFromBmkg: Boolean,
)

@Entity(tableName = "tas_siaga_items")
data class TasSiagaEntity(
    @PrimaryKey
    val itemKey: String,
    val nama: String,
    val keterangan: String,
    val kategori: String,
    val dicentang: Boolean,
    val isCustom: Boolean,
    val tanggalKedaluwarsa: String?,
    val updatedAt: Long,
)
