package com.sigapku.app.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.sigapku.app.BuildConfig
import com.sigapku.app.R
import com.sigapku.app.data.AppDatabase
import com.sigapku.app.data.dao.CatatanKejadianDao
import com.sigapku.app.data.entity.CatatanKejadianEntity
import com.sigapku.app.data.model.CatatanKejadian
import com.sigapku.app.data.remote.CatatanApiService
import com.sigapku.app.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OfflineException(message: String) : IllegalStateException(message)

class HttpResponseException(val code: Int, message: String) : RuntimeException(message)

// Mengelola sinkronisasi Catatan Kejadian antara Supabase (remote) dan Room (cache lokal).
class CatatanRepository(
    context: Context,
    private val dao: CatatanKejadianDao = AppDatabase.getInstance(context).catatanKejadianDao(),
    private val api: CatatanApiService = RetrofitClient.catatanApi,
) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun isOnline(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun refresh(): List<CatatanKejadian> {
        val remoteList = api.getCatatan(
            apiKey = BuildConfig.SUPABASE_API_KEY,
            bearer = RetrofitClient.bearerHeader(appContext),
        )
        withContext(Dispatchers.IO) {
            dao.replaceAll(remoteList.map { it.toEntity() })
        }
        return remoteList
    }

    suspend fun getCache(): List<CatatanKejadian> = withContext(Dispatchers.IO) {
        dao.getAll().map { it.toModel() }
    }

    suspend fun getCatatanById(id: Long): Result<CatatanKejadian> {
        if (!isOnline()) {
            return Result.failure(OfflineException(appContext.getString(R.string.catatan_need_internet)))
        }
        return runCatching {
            api.getCatatanById(
                apiKey = BuildConfig.SUPABASE_API_KEY,
                bearer = RetrofitClient.bearerHeader(appContext),
                idFilter = "eq.$id",
            ).firstOrNull()
                ?: throw IllegalStateException(appContext.getString(R.string.catatan_load_failed))
        }
    }

    suspend fun tambah(
        judul: String,
        kategori: String,
        tingkatBahaya: String,
        lokasi: String,
        deskripsi: String,
    ): Result<Unit> {
        if (!isOnline()) {
            return Result.failure(OfflineException(appContext.getString(R.string.catatan_need_internet)))
        }
        val body = buildBody(judul, kategori, tingkatBahaya, lokasi, deskripsi)
        var response = api.addCatatan(
            apiKey = BuildConfig.SUPABASE_API_KEY,
            bearer = RetrofitClient.bearerHeader(appContext),
            catatan = body,
        )
        if (response.code() == 401 && RetrofitClient.refreshSessionIfPossible(appContext)) {
            response = api.addCatatan(
                apiKey = BuildConfig.SUPABASE_API_KEY,
                bearer = RetrofitClient.bearerHeader(appContext),
                catatan = body,
            )
        }
        return if (response.isSuccessful) {
            runCatching { refresh() }
            Result.success(Unit)
        } else {
            Result.failure(
                HttpResponseException(
                    response.code(),
                    buildFriendlyHttpError(response.code()),
                ),
            )
        }
    }

    suspend fun ubah(
        id: Long,
        judul: String,
        kategori: String,
        tingkatBahaya: String,
        lokasi: String,
        deskripsi: String,
    ): Result<Unit> {
        if (!isOnline()) {
            return Result.failure(OfflineException(appContext.getString(R.string.catatan_need_internet)))
        }
        val body = buildBody(judul, kategori, tingkatBahaya, lokasi, deskripsi)
        var response = api.editCatatan(
            apiKey = BuildConfig.SUPABASE_API_KEY,
            bearer = RetrofitClient.bearerHeader(appContext),
            idFilter = "eq.$id",
            catatan = body,
        )
        if (response.code() == 401 && RetrofitClient.refreshSessionIfPossible(appContext)) {
            response = api.editCatatan(
                apiKey = BuildConfig.SUPABASE_API_KEY,
                bearer = RetrofitClient.bearerHeader(appContext),
                idFilter = "eq.$id",
                catatan = body,
            )
        }
        return if (response.isSuccessful) {
            runCatching { refresh() }
            Result.success(Unit)
        } else {
            Result.failure(
                HttpResponseException(
                    response.code(),
                    buildFriendlyHttpError(response.code()),
                ),
            )
        }
    }

    suspend fun hapus(id: Long): Result<Unit> {
        if (!isOnline()) {
            return Result.failure(OfflineException(appContext.getString(R.string.catatan_need_internet)))
        }
        var response = api.deleteCatatan(
            apiKey = BuildConfig.SUPABASE_API_KEY,
            bearer = RetrofitClient.bearerHeader(appContext),
            idFilter = "eq.$id",
        )
        if (response.code() == 401 && RetrofitClient.refreshSessionIfPossible(appContext)) {
            response = api.deleteCatatan(
                apiKey = BuildConfig.SUPABASE_API_KEY,
                bearer = RetrofitClient.bearerHeader(appContext),
                idFilter = "eq.$id",
            )
        }
        return if (response.isSuccessful) {
            runCatching { refresh() }
            Result.success(Unit)
        } else {
            Result.failure(
                HttpResponseException(
                    response.code(),
                    buildFriendlyHttpError(response.code()),
                ),
            )
        }
    }

    private fun buildFriendlyHttpError(code: Int): String = when (code) {
        401, 403 -> "Akses ditolak ($code). Jalankan skrip RLS terbaru di Supabase SQL Editor."
        else -> appContext.getString(R.string.catatan_request_failed, code)
    }

    private fun buildBody(
        judul: String,
        kategori: String,
        tingkatBahaya: String,
        lokasi: String,
        deskripsi: String,
    ): Map<String, String> = mapOf(
        "judul" to judul,
        "kategori" to kategori,
        "tingkat_bahaya" to tingkatBahaya,
        "lokasi" to lokasi,
        "deskripsi" to deskripsi,
    )

    private fun CatatanKejadian.toEntity(): CatatanKejadianEntity = CatatanKejadianEntity(
        id = id,
        judul = judul,
        kategori = kategori.orEmpty(),
        tingkatBahaya = tingkatBahaya.orEmpty(),
        lokasi = lokasi.orEmpty(),
        deskripsi = deskripsi.orEmpty(),
        createAt = createAt.orEmpty(),
    )

    private fun CatatanKejadianEntity.toModel(): CatatanKejadian = CatatanKejadian(
        id = id,
        judul = judul,
        kategori = kategori,
        tingkatBahaya = tingkatBahaya,
        lokasi = lokasi,
        deskripsi = deskripsi,
        createAt = createAt.ifBlank { null },
    )
}
