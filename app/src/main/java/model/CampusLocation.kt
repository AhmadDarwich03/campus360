package com.example.campus360.model

data class CampusLocation(
    val id: Int,
    val name: String,         // e.g. "Room E412"
    val type: String,         // e.g. "Lecture Hall"
    val description: String,  // e.g. "2nd Floor"
    var isFavorite: Boolean = false, // Favorites still work as before

    // NEW OPTIONAL FIELDS – old code doesn't have to use them
    val latitude: Double? = null,
    val longitude: Double? = null
)
