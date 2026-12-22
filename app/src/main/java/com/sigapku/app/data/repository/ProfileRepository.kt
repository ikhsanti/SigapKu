package com.sigapku.app.data.repository

import android.content.Context
import com.sigapku.app.BuildConfig
import com.sigapku.app.MedicalProfile
import com.sigapku.app.SessionManager
import com.sigapku.app.data.model.UserProfileRemote
import com.sigapku.app.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ProfileRepository(context: Context) {
    private val appContext = context.applicationContext

    suspend fun pullFromCloud(): Boolean = withContext(Dispatchers.IO) {
        val userId = SessionManager.getUserId(appContext) ?: return@withContext false
        if (!SessionManager.isAuthenticatedWithSupabase(appContext) || !RetrofitClient.hasApiKey()) {
            return@withContext false
        }
        runCatching {
            val remote = RetrofitClient.profileApi.getProfile(
                apiKey = BuildConfig.SUPABASE_API_KEY,
                bearer = RetrofitClient.bearerHeader(appContext),
                userIdFilter = "eq.$userId",
            ).firstOrNull() ?: return@runCatching false

            if (remote.namaLengkap.isNotBlank()) {
                SessionManager.setDisplayName(appContext, remote.namaLengkap)
            }
            SessionManager.saveMedicalProfile(
                appContext,
                MedicalProfile(
                    golonganDarah = remote.golonganDarah,
                    alergi = remote.alergi,
                    riwayatMedis = remote.riwayatMedis,
                ),
            )
            SessionManager.applyEmergencyContactsJson(appContext, remote.kontakDaruratJson)
            true
        }.getOrDefault(false)
    }

    suspend fun pushToCloud(): Boolean = withContext(Dispatchers.IO) {
        val userId = SessionManager.getUserId(appContext) ?: return@withContext false
        if (!SessionManager.isAuthenticatedWithSupabase(appContext) || !RetrofitClient.hasApiKey()) {
            return@withContext false
        }
        val medical = SessionManager.getMedicalProfile(appContext)
        val payload = UserProfileRemote(
            userId = userId,
            namaLengkap = SessionManager.getDisplayName(appContext),
            golonganDarah = medical.golonganDarah,
            alergi = medical.alergi,
            riwayatMedis = medical.riwayatMedis,
            kontakDaruratJson = SessionManager.getEmergencyContactsJson(appContext),
        )
        runCatching {
            var resp = RetrofitClient.profileApi.upsertProfile(
                apiKey = BuildConfig.SUPABASE_API_KEY,
                bearer = RetrofitClient.bearerHeader(appContext),
                profile = payload,
            )
            if (resp.code() == 401 && RetrofitClient.refreshSessionIfPossible(appContext)) {
                resp = RetrofitClient.profileApi.upsertProfile(
                    apiKey = BuildConfig.SUPABASE_API_KEY,
                    bearer = RetrofitClient.bearerHeader(appContext),
                    profile = payload,
                )
            }
            resp.isSuccessful
        }.getOrDefault(false)
    }
}
