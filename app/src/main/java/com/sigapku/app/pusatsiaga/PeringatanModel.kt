package com.sigapku.app.pusatsiaga

import android.content.Context
import com.sigapku.app.R

data class PeringatanModel(
    val judul: String,
    val deskripsi: String,
    val tingkat: String,
    val waktu: String,
)

object PeringatanData {
    fun items(context: Context): List<PeringatanModel> = listOf(
        PeringatanModel(
            context.getString(R.string.peringatan_weather_title),
            context.getString(R.string.peringatan_weather_description),
            context.getString(R.string.peringatan_level_waspada),
            context.getString(R.string.peringatan_time_morning),
        ),
        PeringatanModel(
            context.getString(R.string.peringatan_flood_title),
            context.getString(R.string.peringatan_flood_description),
            context.getString(R.string.peringatan_level_siaga),
            context.getString(R.string.peringatan_time_noon),
        ),
        PeringatanModel(
            context.getString(R.string.peringatan_aftershock_title),
            context.getString(R.string.peringatan_aftershock_description),
            context.getString(R.string.peringatan_level_waspada),
            context.getString(R.string.peringatan_time_afternoon),
        ),
        PeringatanModel(
            context.getString(R.string.peringatan_forest_fire_title),
            context.getString(R.string.peringatan_forest_fire_description),
            context.getString(R.string.peringatan_level_awas),
            context.getString(R.string.peringatan_time_evening),
        ),
    )
}
