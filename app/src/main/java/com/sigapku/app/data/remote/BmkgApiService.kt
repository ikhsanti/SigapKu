package com.sigapku.app.data.remote

import retrofit2.http.GET

interface BmkgApiService {
    @GET("DataMKG/TEWS/gempaterkini.json")
    suspend fun getGempaTerkini(): GempaResponse
}
