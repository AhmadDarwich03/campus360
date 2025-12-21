package com.example.campus360.model

data class CampusLocation(
    val id: Int,
    val name: String,
    val type: String,       // e.g., "Classroom", "Food", "Amenity"
    val description: String,
    var isFavorite: Boolean = false,

    // These coordinates match the center of your GeoJSON rooms
    val latitude: Double,
    val longitude: Double
)