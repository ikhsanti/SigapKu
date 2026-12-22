package com.sigapku.app.data.remote

import com.sigapku.app.data.model.AuthRefreshRequest
import com.sigapku.app.data.model.AuthResponse
import com.sigapku.app.data.model.AuthSignInRequest
import com.sigapku.app.data.model.AuthSignUpRequest
import com.sigapku.app.data.model.PeringatanDarurat
import com.sigapku.app.data.model.PeringatanInsertBody
import com.sigapku.app.data.model.TasSiagaRemote
import com.sigapku.app.data.model.UserProfileRemote
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

interface AuthApiService {
    @POST("token?grant_type=password")
    suspend fun signIn(
        @Header("apikey") apiKey: String,
        @Body body: AuthSignInRequest,
    ): Response<AuthResponse>

    @POST("signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Body body: AuthSignUpRequest,
    ): Response<AuthResponse>

    @POST("token?grant_type=refresh_token")
    suspend fun refreshToken(
        @Header("apikey") apiKey: String,
        @Body body: AuthRefreshRequest,
    ): Response<AuthResponse>

    @POST("logout")
    suspend fun logout(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
    ): Response<Unit>
}

interface PeringatanApiService {
    @Headers("Accept-Profile: sigapku")
    @GET("peringatan_darurat")
    suspend fun getPeringatan(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") select: String = "*",
        @Query("is_active") isActive: String = "eq.true",
        @Query("order") order: String = "created_at.desc",
    ): List<PeringatanDarurat>

    @Headers("Content-Profile: sigapku", "Prefer: return=minimal")
    @POST("peringatan_darurat")
    suspend fun addPeringatan(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body body: PeringatanInsertBody,
    ): Response<Unit>
}

interface TasSiagaApiService {
    @Headers("Accept-Profile: sigapku")
    @GET("tas_siaga_items")
    suspend fun getItems(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("user_id") userIdFilter: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "is_custom.asc,kategori.asc,nama.asc",
    ): List<TasSiagaRemote>

    @Headers(
        "Content-Profile: sigapku",
        "Prefer: resolution=merge-duplicates,return=minimal",
    )
    @POST("tas_siaga_items")
    suspend fun upsertItems(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("on_conflict") onConflict: String = "user_id,item_key",
        @Body items: List<TasSiagaRemote>,
    ): Response<Unit>

    @Headers("Content-Profile: sigapku")
    @DELETE("tas_siaga_items")
    suspend fun deleteItem(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("user_id") userIdFilter: String,
        @Query("item_key") itemKeyFilter: String,
    ): Response<Unit>
}

interface ProfileApiService {
    @Headers("Accept-Profile: sigapku")
    @GET("user_profiles")
    suspend fun getProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("user_id") userIdFilter: String,
        @Query("select") select: String = "*",
    ): List<UserProfileRemote>

    @Headers(
        "Content-Profile: sigapku",
        "Prefer: resolution=merge-duplicates,return=minimal",
    )
    @POST("user_profiles")
    suspend fun upsertProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("on_conflict") onConflict: String = "user_id",
        @Body profile: UserProfileRemote,
    ): Response<Unit>
}
