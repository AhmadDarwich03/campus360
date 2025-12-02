package com.example.campus360.model

data class CampusLocation(
    val id: Int,
    val name: String,         // e.g. "Room E412"
    val type: String,         // e.g. "Lecture Hall"
    val description: String,  // e.g. "2nd Floor"
    var isFavorite: Boolean = false // We need this for your future Favorites screen!
)