package com.sigapku.app.data.remote

import com.sigapku.app.data.model.CatatanKejadian
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface CatatanApiService {
    @Headers("Accept-Profile: sigapku")
    @GET("catatan_kejadian")
    suspend fun getCatatan(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.desc",
    ): List<CatatanKejadian>

    @Headers("Accept-Profile: sigapku")
    @GET("catatan_kejadian")
    suspend fun getCatatanById(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
        @Query("select") select: String = "*",
    ): List<CatatanKejadian>

    @Headers("Content-Profile: sigapku", "Prefer: return=minimal")
    @POST("catatan_kejadian")
    suspend fun addCatatan(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body catatan: Map<String, String>,
    ): Response<Unit>

    @Headers("Content-Profile: sigapku", "Prefer: return=minimal")
    @PATCH("catatan_kejadian")
    suspend fun editCatatan(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
        @Body catatan: Map<String, String>,
    ): Response<Unit>

    @Headers("Content-Profile: sigapku", "Prefer: return=minimal")
    @DELETE("catatan_kejadian")
    suspend fun deleteCatatan(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
    ): Response<Unit>
}
