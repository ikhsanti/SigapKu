package com.sigapku.app.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.sigapku.app.BuildConfig
import com.sigapku.app.R
import com.sigapku.app.SessionManager
import com.sigapku.app.TasSiagaItem
import com.sigapku.app.data.AppDatabase
import com.sigapku.app.data.entity.TasSiagaEntity
import com.sigapku.app.data.model.TasSiagaRemote
import com.sigapku.app.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

data class TasSiagaSyncState(
    val items: List<TasSiagaItem>,
    val syncedWithCloud: Boolean,
    val isSupabaseUser: Boolean,
)

class TasSiagaRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = AppDatabase.getInstance(appContext).tasSiagaDao()
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun isOnline(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun ensureInitialized(): List<TasSiagaEntity> = withContext(Dispatchers.IO) {
        val existing = dao.getAll()
        if (existing.isNotEmpty()) return@withContext existing

        // Akun baru selalu mulai dengan 14 item fresh (belum dicentang)
        val defaults = createDefaultEntities(emptySet())
        dao.upsertAll(defaults)
        syncSessionSummary(defaults)
        defaults
    }

    suspend fun loadLocal(): List<TasSiagaItem> = withContext(Dispatchers.IO) {
        val entities = ensureInitialized()
        syncSessionSummary(entities)
        entities.map { it.toModel() }
    }

    suspend fun syncWithCloud(): TasSiagaSyncState = withContext(Dispatchers.IO) {
        val localEntities = ensureInitialized()
        val isAuth = SessionManager.isAuthenticatedWithSupabase(appContext)
        val userId = SessionManager.getUserId(appContext)

        if (!isAuth || userId.isNullOrBlank() || !isOnline() || !RetrofitClient.hasApiKey()) {
            syncSessionSummary(localEntities)
            return@withContext TasSiagaSyncState(
                items = localEntities.map { it.toModel() },
                syncedWithCloud = false,
                isSupabaseUser = isAuth,
            )
        }

        return@withContext try {
            val remote = RetrofitClient.tasSiagaApi.getItems(
                apiKey = BuildConfig.SUPABASE_API_KEY,
                bearer = RetrofitClient.bearerHeader(appContext),
                userIdFilter = "eq.$userId",
            )
            val merged = if (remote.isEmpty()) {
                // Pertama kali akun cloud login -> mulai fresh 14 item default (0 tercentang) & push ke Supabase
                val freshDefaults = createDefaultEntities(emptySet())
                dao.replaceAll(freshDefaults)
                pushAllToCloud(userId, freshDefaults)
                freshDefaults
            } else {
                // Mulai dari 14 default kosong (dicentang=false), lalu timpa persis sesuai data akun ini di cloud
                val byKey = createDefaultEntities(emptySet()).associateBy { it.itemKey }.toMutableMap()
                remote.forEach { r ->
                    byKey[r.itemKey] = TasSiagaEntity(
                        itemKey = r.itemKey,
                        nama = r.nama,
                        keterangan = r.keterangan,
                        kategori = r.kategori,
                        dicentang = r.dicentang,
                        isCustom = r.isCustom,
                        tanggalKedaluwarsa = r.tanggalKedaluwarsa,
                        updatedAt = System.currentTimeMillis(),
                    )
                }
                val mergedList = byKey.values.toList()
                dao.replaceAll(mergedList)
                mergedList
            }
            syncSessionSummary(merged)
            TasSiagaSyncState(
                items = dao.getAll().map { it.toModel() },
                syncedWithCloud = true,
                isSupabaseUser = true,
            )
        } catch (_: Exception) {
            syncSessionSummary(localEntities)
            TasSiagaSyncState(
                items = localEntities.map { it.toModel() },
                syncedWithCloud = false,
                isSupabaseUser = true,
            )
        }
    }

    suspend fun toggleItem(itemKey: String): TasSiagaSyncState = withContext(Dispatchers.IO) {
        ensureInitialized()
        val current = dao.getByKey(itemKey)
        if (current != null) {
            val updated = current.copy(
                dicentang = !current.dicentang,
                updatedAt = System.currentTimeMillis(),
            )
            dao.upsert(updated)
            val pushed = pushSingleToCloud(updated)
            val all = dao.getAll()
            syncSessionSummary(all)
            return@withContext TasSiagaSyncState(
                items = all.map { it.toModel() },
                syncedWithCloud = pushed,
                isSupabaseUser = SessionManager.isAuthenticatedWithSupabase(appContext),
            )
        }
        val all = dao.getAll()
        syncSessionSummary(all)
        TasSiagaSyncState(
            items = all.map { it.toModel() },
            syncedWithCloud = false,
            isSupabaseUser = SessionManager.isAuthenticatedWithSupabase(appContext),
        )
    }

    suspend fun setItemCheckedByNameOrKey(
        itemKey: String,
        nama: String,
        keterangan: String,
        kategori: String,
        checked: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        ensureInitialized()
        val existing = dao.getByKey(itemKey) ?: dao.getAll().firstOrNull {
            it.nama.equals(nama, ignoreCase = true)
        }
        val target = existing?.copy(
            dicentang = checked,
            updatedAt = System.currentTimeMillis(),
        ) ?: TasSiagaEntity(
            itemKey = itemKey,
            nama = nama,
            keterangan = keterangan,
            kategori = kategori,
            dicentang = checked,
            isCustom = true,
            tanggalKedaluwarsa = null,
            updatedAt = System.currentTimeMillis(),
        )
        dao.upsert(target)
        val pushed = pushSingleToCloud(target)
        syncSessionSummary(dao.getAll())
        pushed
    }

    suspend fun addCustomItem(
        nama: String,
        keterangan: String,
        kategori: String,
        tanggalKedaluwarsa: String?,
    ): TasSiagaSyncState = withContext(Dispatchers.IO) {
        ensureInitialized()
        val entity = TasSiagaEntity(
            itemKey = "custom_${UUID.randomUUID().toString().take(8)}",
            nama = nama.trim(),
            keterangan = keterangan.trim().ifBlank { "Perlengkapan tambahan pribadi." },
            kategori = kategori,
            dicentang = false,
            isCustom = true,
            tanggalKedaluwarsa = tanggalKedaluwarsa?.takeIf { it.isNotBlank() },
            updatedAt = System.currentTimeMillis(),
        )
        dao.upsert(entity)
        val pushed = pushSingleToCloud(entity)
        val all = dao.getAll()
        syncSessionSummary(all)
        TasSiagaSyncState(
            items = all.map { it.toModel() },
            syncedWithCloud = pushed,
            isSupabaseUser = SessionManager.isAuthenticatedWithSupabase(appContext),
        )
    }

    suspend fun updateExpiry(itemKey: String, expiryDateIso: String?): TasSiagaSyncState =
        withContext(Dispatchers.IO) {
            ensureInitialized()
            val current = dao.getByKey(itemKey)
            var pushed = false
            if (current != null) {
                val updated = current.copy(
                    tanggalKedaluwarsa = expiryDateIso?.takeIf { it.isNotBlank() },
                    updatedAt = System.currentTimeMillis(),
                )
                dao.upsert(updated)
                pushed = pushSingleToCloud(updated)
            }
            val all = dao.getAll()
            syncSessionSummary(all)
            TasSiagaSyncState(
                items = all.map { it.toModel() },
                syncedWithCloud = pushed,
                isSupabaseUser = SessionManager.isAuthenticatedWithSupabase(appContext),
            )
        }

    suspend fun deleteCustomItem(itemKey: String): TasSiagaSyncState = withContext(Dispatchers.IO) {
        dao.deleteByKey(itemKey)
        var synced = false
        val userId = SessionManager.getUserId(appContext)
        if (SessionManager.isAuthenticatedWithSupabase(appContext) &&
            !userId.isNullOrBlank() &&
            isOnline() &&
            RetrofitClient.hasApiKey()
        ) {
            runCatching {
                var resp = RetrofitClient.tasSiagaApi.deleteItem(
                    apiKey = BuildConfig.SUPABASE_API_KEY,
                    bearer = RetrofitClient.bearerHeader(appContext),
                    userIdFilter = "eq.$userId",
                    itemKeyFilter = "eq.$itemKey",
                )
                if (resp.code() == 401 && RetrofitClient.refreshSessionIfPossible(appContext)) {
                    resp = RetrofitClient.tasSiagaApi.deleteItem(
                        apiKey = BuildConfig.SUPABASE_API_KEY,
                        bearer = RetrofitClient.bearerHeader(appContext),
                        userIdFilter = "eq.$userId",
                        itemKeyFilter = "eq.$itemKey",
                    )
                }
                synced = resp.isSuccessful
            }
        }
        val all = dao.getAll()
        syncSessionSummary(all)
        TasSiagaSyncState(
            items = all.map { it.toModel() },
            syncedWithCloud = synced,
            isSupabaseUser = SessionManager.isAuthenticatedWithSupabase(appContext),
        )
    }

    suspend fun resetAllChecks(): TasSiagaSyncState = withContext(Dispatchers.IO) {
        dao.uncheckAll(System.currentTimeMillis())
        val all = dao.getAll()
        syncSessionSummary(all)
        val userId = SessionManager.getUserId(appContext)
        val pushed = if (SessionManager.isAuthenticatedWithSupabase(appContext) && !userId.isNullOrBlank()) {
            pushAllToCloud(userId, all)
        } else {
            false
        }
        TasSiagaSyncState(
            items = all.map { it.toModel() },
            syncedWithCloud = pushed,
            isSupabaseUser = SessionManager.isAuthenticatedWithSupabase(appContext),
        )
    }

    private suspend fun pushSingleToCloud(entity: TasSiagaEntity): Boolean {
        val userId = SessionManager.getUserId(appContext) ?: return false
        if (!SessionManager.isAuthenticatedWithSupabase(appContext) || !isOnline() || !RetrofitClient.hasApiKey()) {
            return false
        }
        return pushAllToCloud(userId, listOf(entity))
    }

    private suspend fun pushAllToCloud(userId: String, entities: List<TasSiagaEntity>): Boolean {
        if (!isOnline() || !RetrofitClient.hasApiKey() || entities.isEmpty()) return false
        return runCatching {
            val payload = entities.map { e ->
                TasSiagaRemote(
                    userId = userId,
                    itemKey = e.itemKey,
                    nama = e.nama,
                    keterangan = e.keterangan,
                    kategori = e.kategori,
                    dicentang = e.dicentang,
                    isCustom = e.isCustom,
                    tanggalKedaluwarsa = e.tanggalKedaluwarsa,
                )
            }
            var resp = RetrofitClient.tasSiagaApi.upsertItems(
                apiKey = BuildConfig.SUPABASE_API_KEY,
                bearer = RetrofitClient.bearerHeader(appContext),
                items = payload,
            )
            if (resp.code() == 401 && RetrofitClient.refreshSessionIfPossible(appContext)) {
                resp = RetrofitClient.tasSiagaApi.upsertItems(
                    apiKey = BuildConfig.SUPABASE_API_KEY,
                    bearer = RetrofitClient.bearerHeader(appContext),
                    items = payload,
                )
            }
            resp.isSuccessful
        }.getOrDefault(false)
    }

    private fun syncSessionSummary(entities: List<TasSiagaEntity>) {
        val checkedKeys = entities.filter { it.dicentang }.map { it.itemKey }.toSet()
        SessionManager.setTasSiagaChecked(appContext, checkedKeys, entities.size)
    }

    private fun createDefaultEntities(legacyChecked: Set<String>): List<TasSiagaEntity> {
        val docCat = appContext.getString(R.string.tas_siaga_cat_documents)
        val foodCat = appContext.getString(R.string.tas_siaga_cat_food_water)
        val medCat = appContext.getString(R.string.tas_siaga_cat_first_aid)
        val commCat = appContext.getString(R.string.tas_siaga_cat_lighting_comm)
        val otherCat = appContext.getString(R.string.tas_siaga_cat_other)
        val now = System.currentTimeMillis()

        fun item(key: String, nameRes: Int, descRes: Int, cat: String) = TasSiagaEntity(
            itemKey = key,
            nama = appContext.getString(nameRes),
            keterangan = appContext.getString(descRes),
            kategori = cat,
            dicentang = key in legacyChecked,
            isCustom = false,
            tanggalKedaluwarsa = null,
            updatedAt = now,
        )

        return listOf(
            item("dokumen_penting", R.string.tas_siaga_item_dokumen_name, R.string.tas_siaga_item_dokumen_desc, docCat),
            item("uang_tunai", R.string.tas_siaga_item_uang_tunai_name, R.string.tas_siaga_item_uang_tunai_desc, docCat),
            item("air_minum", R.string.tas_siaga_item_air_minum_name, R.string.tas_siaga_item_air_minum_desc, foodCat),
            item("makanan_instan", R.string.tas_siaga_item_makanan_name, R.string.tas_siaga_item_makanan_desc, foodCat),
            item("kotak_p3k", R.string.tas_siaga_item_p3k_name, R.string.tas_siaga_item_p3k_desc, medCat),
            item("obat_pribadi", R.string.tas_siaga_item_obat_name, R.string.tas_siaga_item_obat_desc, medCat),
            item("masker", R.string.tas_siaga_item_masker_name, R.string.tas_siaga_item_masker_desc, medCat),
            item("senter", R.string.tas_siaga_item_senter_name, R.string.tas_siaga_item_senter_desc, commCat),
            item("power_bank", R.string.tas_siaga_item_powerbank_name, R.string.tas_siaga_item_powerbank_desc, commCat),
            item("radio_portabel", R.string.tas_siaga_item_radio_name, R.string.tas_siaga_item_radio_desc, commCat),
            item("peluit", R.string.tas_siaga_item_peluit_name, R.string.tas_siaga_item_peluit_desc, commCat),
            item("selimut_darurat", R.string.tas_siaga_item_selimut_name, R.string.tas_siaga_item_selimut_desc, otherCat),
            item("jas_hujan", R.string.tas_siaga_item_jas_hujan_name, R.string.tas_siaga_item_jas_hujan_desc, otherCat),
            item("pakaian_ganti", R.string.tas_siaga_item_pakaian_name, R.string.tas_siaga_item_pakaian_desc, otherCat),
        )
    }

    private fun TasSiagaEntity.toModel() = TasSiagaItem(
        id = itemKey,
        nama = nama,
        keterangan = keterangan,
        kategori = kategori,
        dicentang = dicentang,
        isCustom = isCustom,
        tanggalKedaluwarsa = tanggalKedaluwarsa,
    )
}
