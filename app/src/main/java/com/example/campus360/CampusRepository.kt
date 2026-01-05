package com.example.campus360

import com.example.campus360.model.CampusLocation
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import org.jetbrains.annotations.VisibleForTesting

object CampusRepository {

    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private var cachedLocations: MutableList<CampusLocation> = mutableListOf()
    private var isLoaded: Boolean = false

    fun getLocations(): List<CampusLocation> = cachedLocations

    suspend fun refreshLocations(): List<CampusLocation> {
        val snap = db.collection("rooms").get().await()

        val list = snap.documents.mapNotNull { doc ->
            val mockId = (doc.getLong("mockId") ?: doc.id.removePrefix("room_").toLongOrNull())?.toInt()
                ?: return@mapNotNull null

            val name = doc.getString("name") ?: return@mapNotNull null
            val type = doc.getString("type") ?: "Room"
            val description = doc.getString("description") ?: ""
            val isFavorite = doc.getBoolean("isFavorite") ?: false

            val latitude = doc.getDouble("latitude") ?: 0.0
            val longitude = doc.getDouble("longitude") ?: 0.0

            CampusLocation(
                id = mockId,
                name = name,
                type = type,
                description = description,
                isFavorite = isFavorite,
                latitude = latitude,
                longitude = longitude
            )
        }.sortedBy { it.id }

        cachedLocations = list.toMutableList()
        isLoaded = true
        return cachedLocations
    }

    suspend fun ensureLoaded(): List<CampusLocation> {
        return if (!isLoaded || cachedLocations.isEmpty()) {
            refreshLocations()
        } else {
            cachedLocations
        }
    }

    suspend fun getLocationById(id: Int): CampusLocation? {
        ensureLoaded()
        return cachedLocations.find { it.id == id }
    }

    suspend fun getLocationByName(name: String): CampusLocation? {
        ensureLoaded()
        return cachedLocations.find { it.name == name }
    }

    fun setFavorite(id: Int, isFavorite: Boolean) {
        cachedLocations.find { it.id == id }?.isFavorite = isFavorite
    }

    @VisibleForTesting
    fun setLocationsForTesting(list: List<CampusLocation>) {
        cachedLocations = list.toMutableList()
        isLoaded = true
    }
}
