package com.sigapku.app.data.remote

import android.content.Context
import com.sigapku.app.BuildConfig
import com.sigapku.app.SessionManager
import com.sigapku.app.data.model.AuthRefreshRequest
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private val sharedHttpClient: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                redactHeader("apikey")
                redactHeader("Authorization")
                level = HttpLoggingInterceptor.Level.BASIC
            }
            builder.addInterceptor(loggingInterceptor)
        }
        builder.build()
    }

    private val restRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.SUPABASE_BASE_URL)
            .client(sharedHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    private val authRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.SUPABASE_AUTH_URL)
            .client(sharedHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val catatanApi: CatatanApiService by lazy {
        restRetrofit.create(CatatanApiService::class.java)
    }

    val peringatanApi: PeringatanApiService by lazy {
        restRetrofit.create(PeringatanApiService::class.java)
    }

    val tasSiagaApi: TasSiagaApiService by lazy {
        restRetrofit.create(TasSiagaApiService::class.java)
    }

    val profileApi: ProfileApiService by lazy {
        restRetrofit.create(ProfileApiService::class.java)
    }

    val authApi: AuthApiService by lazy {
        authRetrofit.create(AuthApiService::class.java)
    }

    fun hasApiKey(): Boolean = BuildConfig.SUPABASE_API_KEY.isNotBlank()

    fun bearerHeader(context: Context): String {
        val userToken = SessionManager.getAccessToken(context)
        val token = if (!userToken.isNullOrBlank()) userToken else BuildConfig.SUPABASE_API_KEY
        return "Bearer $token"
    }

    /**
     * Memperbarui access token Supabase menggunakan refresh token bila JWT kedaluwarsa (1 jam).
     * Mengembalikan true jika token baru berhasil diperoleh & disimpan.
     */
    suspend fun refreshSessionIfPossible(context: Context): Boolean {
        val appContext = context.applicationContext
        val refreshToken = SessionManager.getRefreshToken(appContext)
        if (refreshToken.isNullOrBlank() || !hasApiKey() || SessionManager.isDemoMode(appContext)) {
            return false
        }
        return runCatching {
            val resp = authApi.refreshToken(
                apiKey = BuildConfig.SUPABASE_API_KEY,
                body = AuthRefreshRequest(refreshToken = refreshToken),
            )
            val body = resp.body()
            val newAccess = body?.accessToken
            if (resp.isSuccessful && !newAccess.isNullOrBlank()) {
                SessionManager.updateTokens(appContext, newAccess, body.refreshToken)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }
}
