package com.sigapku.app

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class ExpiryStatus {
    NONE,
    SAFE,
    SOON,
    EXPIRED,
}

data class TasSiagaItem(
    val id: String,
    val nama: String,
    val keterangan: String,
    val kategori: String,
    val dicentang: Boolean = false,
    val isCustom: Boolean = false,
    val tanggalKedaluwarsa: String? = null,
) {
    fun expiryStatus(): ExpiryStatus {
        val raw = tanggalKedaluwarsa?.trim().orEmpty()
        if (raw.isBlank()) return ExpiryStatus.NONE
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = runCatching { sdf.parse(raw) }.getOrNull() ?: return ExpiryStatus.NONE
        val diffDays = TimeUnit.MILLISECONDS.toDays(parsed.time - Date().time)
        return when {
            diffDays < 0 -> ExpiryStatus.EXPIRED
            diffDays <= 30 -> ExpiryStatus.SOON
            else -> ExpiryStatus.SAFE
        }
    }

    fun formattedExpiry(): String? {
        val raw = tanggalKedaluwarsa?.trim().orEmpty()
        if (raw.isBlank()) return null
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID"))
        val parsed = runCatching { inFmt.parse(raw) }.getOrNull() ?: return raw
        return outFmt.format(parsed)
    }
}
