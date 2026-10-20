package com.sigapku.app

data class EmergencyItem(
    val id: Int,
    val title: String,
    val dangerLevel: String,
    val description: String,
    val procedure: String,
    val imageResId: Int,
    val bgResId: Int,
)