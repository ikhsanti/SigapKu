package com.sigapku.app.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.sigapku.app.BuildConfig
import com.sigapku.app.data.AppDatabase
import com.sigapku.app.data.entity.PeringatanEntity
import com.sigapku.app.data.model.PeringatanDarurat
import com.sigapku.app.data.model.PeringatanInsertBody
import com.sigapku.app.data.remote.BmkgRetrofitClient
import com.sigapku.app.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PeringatanLoadResult(
    val items: List<PeringatanDarurat>,
    val isOffline: Boolean,
    val fromCloud: Boolean,
)

class PeringatanRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = AppDatabase.getInstance(appContext).peringatanDao()
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun isOnline(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun loadPeringatan(): PeringatanLoadResult = withContext(Dispatchers.IO) {
        if (!isOnline()) {
            val cached = dao.getAll().map { it.toModel() }
            val fallback = if (cached.isNotEmpty()) cached else defaultFallbackItems()
            return@withContext PeringatanLoadResult(fallback, isOffline = true, fromCloud = false)
        }

        val combined = mutableListOf<PeringatanDarurat>()
        var gotSupabase = false

        // 1. Ambil dari Supabase sigapku.peringatan_darurat
        if (RetrofitClient.hasApiKey()) {
            runCatching {
                val remote = RetrofitClient.peringatanApi.getPeringatan(
                    apiKey = BuildConfig.SUPABASE_API_KEY,
                    bearer = RetrofitClient.bearerHeader(appContext),
                )
                combined.addAll(remote)
                gotSupabase = true
            }
        }

        // 2. Auto-merge 3 gempa terbaru dari BMKG Live sebagai Peringatan Seismik
        runCatching {
            val bmkg = BmkgRetrofitClient.bmkgApi.getGempaTerkini()
            val gempaList = bmkg.infoGempa?.gempa.orEmpty().take(3)
            gempaList.forEachIndexed { index, g ->
                val mag = g.magnitude?.toDoubleOrNull() ?: 0.0
                val level = when {
                    mag >= 6.0 -> "Awas"
                    mag >= 5.0 -> "Siaga"
                    else -> "Waspada"
                }
                val coords = g.coordinates?.split(",")?.map { it.trim() }
                val lat = coords?.getOrNull(0)?.toDoubleOrNull()
                val lng = coords?.getOrNull(1)?.toDoubleOrNull()
                val waktu = listOfNotNull(g.tanggal, g.jam).joinToString(" • ").ifBlank { "Baru saja" }
                combined.add(
                    PeringatanDarurat(
                        id = -1000L - index,
                        judul = "Gempa M ${g.magnitude ?: "-"} — ${g.wilayah ?: "Indonesia"}",
                        deskripsi = "Kedalaman ${g.kedalaman ?: "-"}. ${g.potensi ?: "Pantau informasi resmi BMKG."}",
                        tingkat = level,
                        wilayah = g.wilayah ?: "Indonesia",
                        sumber = "BMKG Live",
                        langkahAman = "1. Berlindung di bawah meja kokoh dan lindungi kepala jika merasakan guncangan.|2. Jauhi kaca, tiang listrik, dan bangunan retak.|3. Evakuasi tenang menuju ruang terbuka setelah guncangan reda.|4. Cek informasi tsunami dan gempa susulan melalui menu Gempa BMKG.",
                        latitude = lat,
                        longitude = lng,
                        createdAt = waktu,
                        isFromBmkg = true,
                    ),
                )
            }
        }

        if (combined.isNotEmpty()) {
            val sorted = combined.sortedByDescending { priorityWeight(it.tingkat) }
            dao.replaceAll(sorted.map { it.toEntity() })
            return@withContext PeringatanLoadResult(sorted, isOffline = false, fromCloud = gotSupabase)
        }

        val cached = dao.getAll().map { it.toModel() }
        val fallback = if (cached.isNotEmpty()) cached else defaultFallbackItems()
        PeringatanLoadResult(fallback, isOffline = true, fromCloud = false)
    }

    suspend fun publishPeringatan(
        judul: String,
        deskripsi: String,
        tingkatBahaya: String,
        wilayah: String,
        kategori: String,
        latitude: Double? = null,
        longitude: Double? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isOnline() || !RetrofitClient.hasApiKey()) {
            return@withContext Result.failure(IllegalStateException("Membutuhkan koneksi internet & API key Supabase"))
        }
        val mappedLevel = when (tingkatBahaya) {
            "Kritis", "Sangat Tinggi" -> "Awas"
            "Tinggi" -> "Siaga"
            else -> "Waspada"
        }
        val langkah = when (kategori) {
            "Kebakaran" ->
                "1. Segera evakuasi melalui tangga darurat, jangan gunakan lift.|2. Merunduk di bawah asap dan tutup hidung dengan kain basah.|3. Hubungi pemadam kebakaran 113 dari tempat aman."
            "Bencana Alam" ->
                "1. Menuju tempat tinggi atau titik kumpul aman.|2. Bawa Tas Siaga Bencana dan dokumen penting.|3. Ikuti arahan petugas BPBD setempat."
            "Darurat Medis" ->
                "1. Pastikan lokasi aman dan periksa respons korban.|2. Hubungi ambulans 118 dan berikan lokasi akurat.|3. Jangan memindahkan korban cedera berat kecuali bahaya langsung."
            else ->
                "1. Jauhi area kejadian dan amankan diri terlebih dahulu.|2. Hubungi layanan darurat 112 bila diperlukan.|3. Ikuti arahan petugas di lokasi."
        }
        runCatching {
            val payload = PeringatanInsertBody(
                judul = judul,
                deskripsi = deskripsi,
                tingkat = mappedLevel,
                wilayah = wilayah,
                sumber = "Laporan Warga • SigapKu",
                langkahAman = langkah,
                latitude = latitude,
                longitude = longitude,
            )
            var resp = RetrofitClient.peringatanApi.addPeringatan(
                apiKey = BuildConfig.SUPABASE_API_KEY,
                bearer = RetrofitClient.bearerHeader(appContext),
                body = payload,
            )
            if (resp.code() == 401 && RetrofitClient.refreshSessionIfPossible(appContext)) {
                resp = RetrofitClient.peringatanApi.addPeringatan(
                    apiKey = BuildConfig.SUPABASE_API_KEY,
                    bearer = RetrofitClient.bearerHeader(appContext),
                    body = payload,
                )
            }
            if (!resp.isSuccessful) {
                throw IllegalStateException("Gagal menerbitkan peringatan (kode ${resp.code()})")
            }
        }
    }

    private fun priorityWeight(level: String): Int = when (level) {
        "Awas" -> 3
        "Siaga" -> 2
        else -> 1
    }

    private fun defaultFallbackItems(): List<PeringatanDarurat> = listOf(
        PeringatanDarurat(
            id = 1L,
            judul = "Peringatan Cuaca Ekstrem & Angin Kencang",
            deskripsi = "Waspadai hujan lebat disertai petir dan angin kencang. Hindari berteduh di bawah pohon besar atau papan reklame.",
            tingkat = "Waspada",
            wilayah = "Pekanbaru & Sekitarnya",
            sumber = "Data Offline • BMKG",
            langkahAman = "1. Hindari berteduh di bawah pohon atau baliho.|2. Cabut perangkat elektronik saat petir kuat.|3. Kurangi kecepatan berkendara saat hujan lebat.",
            latitude = 0.507068,
            longitude = 101.447779,
            createdAt = "Mode Offline",
        ),
        PeringatanDarurat(
            id = 2L,
            judul = "Siaga Potensi Banjir & Genangan",
            deskripsi = "Tinggi muka air berpotensi meningkat saat curah hujan tinggi. Pindahkan dokumen & barang penting ke tempat lebih tinggi.",
            tingkat = "Siaga",
            wilayah = "Bantaran Sungai Siak, Riau",
            sumber = "Data Offline • BPBD",
            langkahAman = "1. Amankan dokumen dan perangkat elektronik ke tempat tinggi.|2. Siapkan Tas Siaga dekat pintu keluar.|3. Matikan listrik jika air mulai masuk rumah.",
            latitude = 0.570720,
            longitude = 101.425735,
            createdAt = "Mode Offline",
        ),
        PeringatanDarurat(
            id = 3L,
            judul = "Kewaspadaan Titik Panas & Kabut Asap",
            deskripsi = "Asap terpantau di sekitar area rawan lahan gambut. Gunakan masker saat keluar ruangan dan tutup jendela rumah.",
            tingkat = "Awas",
            wilayah = "Wilayah Gambut Riau",
            sumber = "Data Offline • BPBD",
            langkahAman = "1. Gunakan masker N95/medis saat di luar ruangan.|2. Tutup pintu dan jendela rumah.|3. Siapkan obat pernapasan dan banyak minum air putih.",
            latitude = 0.320400,
            longitude = 101.856200,
            createdAt = "Mode Offline",
        ),
    )

    private fun PeringatanDarurat.toEntity() = PeringatanEntity(
        id = id,
        judul = judul,
        deskripsi = deskripsi,
        tingkat = tingkat,
        wilayah = wilayah,
        sumber = sumber,
        langkahAman = langkahAman,
        latitude = latitude,
        longitude = longitude,
        createdAt = createdAt.orEmpty(),
        isFromBmkg = isFromBmkg,
    )

    private fun PeringatanEntity.toModel() = PeringatanDarurat(
        id = id,
        judul = judul,
        deskripsi = deskripsi,
        tingkat = tingkat,
        wilayah = wilayah,
        sumber = sumber,
        langkahAman = langkahAman,
        latitude = latitude,
        longitude = longitude,
        createdAt = createdAt,
        isFromBmkg = isFromBmkg,
    )
}
