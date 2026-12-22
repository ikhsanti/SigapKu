package com.sigapku.app.data.repository

import android.content.Context
import com.google.gson.Gson
import com.sigapku.app.BuildConfig
import com.sigapku.app.SessionManager
import com.sigapku.app.data.model.AuthErrorResponse
import com.sigapku.app.data.model.AuthSignInRequest
import com.sigapku.app.data.model.AuthSignUpRequest
import com.sigapku.app.data.model.UserProfileRemote
import com.sigapku.app.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface AuthResult {
    data class Success(val displayName: String, val isDemo: Boolean = false) : AuthResult
    data class EmailConfirmationNeeded(val email: String) : AuthResult
    data class Failure(val message: String) : AuthResult
}

class AuthRepository(private val context: Context) {
    private val appContext = context.applicationContext
    private val gson = Gson()

    private suspend fun resetLocalAccountState() {
        SessionManager.clearUserLocalPrefs(appContext)
        runCatching {
            com.sigapku.app.data.AppDatabase.getInstance(appContext).tasSiagaDao().clearAll()
        }
    }

    suspend fun signIn(emailInput: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val email = emailInput.trim()

        // Backward compatibility: tetap dukung akun klasik laporan (admin / 123456)
        if (email.equals("admin", ignoreCase = true) && password == "123456") {
            resetLocalAccountState()
            SessionManager.saveDemoSession(appContext, "admin")
            return@withContext AuthResult.Success("admin", isDemo = true)
        }

        if (!RetrofitClient.hasApiKey()) {
            return@withContext AuthResult.Failure(
                "SUPABASE_API_KEY belum diatur di local.properties. Gunakan Mode Demo atau isi API key terlebih dahulu.",
            )
        }

        try {
            val response = RetrofitClient.authApi.signIn(
                apiKey = BuildConfig.SUPABASE_API_KEY,
                body = AuthSignInRequest(email = email, password = password),
            )
            if (response.isSuccessful) {
                val body = response.body()
                val token = body?.accessToken
                val user = body?.user
                val userId = user?.id
                if (!token.isNullOrBlank() && !userId.isNullOrBlank()) {
                    val displayName = user.displayName()
                    // Pastikan data lokal bersih sebelum memuat data akun yang baru login
                    resetLocalAccountState()
                    SessionManager.saveSupabaseSession(
                        context = appContext,
                        accessToken = token,
                        refreshToken = body.refreshToken,
                        userId = userId,
                        email = user.email ?: email,
                        displayName = displayName,
                    )
                    // Tarik profil & Tas Siaga milik akun ini dari Supabase
                    runCatching { ProfileRepository(appContext).pullFromCloud() }
                    runCatching { TasSiagaRepository(appContext).syncWithCloud() }
                    return@withContext AuthResult.Success(displayName, isDemo = false)
                }
                AuthResult.Failure("Respons login tidak lengkap dari server.")
            } else {
                AuthResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
            }
        } catch (e: Exception) {
            AuthResult.Failure("Tidak dapat terhubung ke server. Periksa internet Anda atau gunakan Mode Demo.")
        }
    }

    suspend fun signUp(
        fullName: String,
        emailInput: String,
        password: String,
    ): AuthResult = withContext(Dispatchers.IO) {
        val name = fullName.trim()
        val email = emailInput.trim()

        if (!RetrofitClient.hasApiKey()) {
            return@withContext AuthResult.Failure(
                "SUPABASE_API_KEY belum diatur di local.properties. Gunakan Mode Demo atau isi API key terlebih dahulu.",
            )
        }

        try {
            val response = RetrofitClient.authApi.signUp(
                apiKey = BuildConfig.SUPABASE_API_KEY,
                body = AuthSignUpRequest(
                    email = email,
                    password = password,
                    data = mapOf("full_name" to name),
                ),
            )
            if (response.isSuccessful) {
                val body = response.body()
                val token = body?.accessToken
                val userId = body?.user?.id ?: body?.id
                if (!token.isNullOrBlank() && !userId.isNullOrBlank()) {
                    val displayName = name.ifBlank { body.user?.displayName().orEmpty() }
                    // Akun baru wajib 100% fresh tanpa sisa data akun lokal sebelumnya
                    resetLocalAccountState()
                    SessionManager.saveSupabaseSession(
                        context = appContext,
                        accessToken = token,
                        refreshToken = body.refreshToken,
                        userId = userId,
                        email = body.user?.email ?: email,
                        displayName = displayName,
                    )
                    // Simpan profil awal kosong ke sigapku.user_profiles
                    runCatching {
                        RetrofitClient.profileApi.upsertProfile(
                            apiKey = BuildConfig.SUPABASE_API_KEY,
                            bearer = "Bearer $token",
                            profile = UserProfileRemote(
                                userId = userId,
                                namaLengkap = displayName,
                            ),
                        )
                    }
                    // Inisialisasi 14 item Tas Siaga fresh (semua belum dicentang) ke cloud
                    runCatching { TasSiagaRepository(appContext).syncWithCloud() }
                    AuthResult.Success(displayName, isDemo = false)
                } else {
                    // Email confirmation aktif di Supabase Dashboard
                    AuthResult.EmailConfirmationNeeded(email)
                }
            } else {
                AuthResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
            }
        } catch (e: Exception) {
            AuthResult.Failure("Gagal mendaftar. Periksa koneksi internet Anda atau coba Mode Demo.")
        }
    }

    private fun parseErrorMessage(raw: String?, code: Int): String {
        val parsed = raw?.let {
            runCatching { gson.fromJson(it, AuthErrorResponse::class.java) }.getOrNull()
        }
        val msg = parsed?.bestMessage().orEmpty()
        return when {
            msg.contains("Invalid login credentials", ignoreCase = true) ->
                "Email atau password salah. Periksa kembali data Anda."
            msg.contains("Email not confirmed", ignoreCase = true) ->
                "Email belum dikonfirmasi. Cek inbox email Anda atau matikan Confirm Email di Supabase."
            msg.contains("User already registered", ignoreCase = true) ->
                "Email sudah terdaftar. Silakan pindah ke tab Masuk."
            msg.contains("Password should be at least", ignoreCase = true) ->
                "Password minimal 6 karakter."
            msg.contains("Unable to validate email", ignoreCase = true) ->
                "Format email tidak valid."
            msg.isNotBlank() -> msg
            else -> "Gagal memproses autentikasi (kode $code)."
        }
    }
}
