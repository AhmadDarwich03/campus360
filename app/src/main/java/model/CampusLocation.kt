package com.example.campus360.model

data class CampusLocation(
    val id: Int,
    val name: String,
    val type: String,
    val description: String,
    var isFavorite: Boolean = false,

    val latitude: Double? = null,
    val longitude: Double? = null
)
