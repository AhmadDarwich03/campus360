package com.example.campus360.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class RoomRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /**
     * Uploads all rooms from MockData into Firestore collection "rooms".
     * Document id: room_<mockId> (example: room_12)
     */
    suspend fun seedRoomsFromMockData() {
        val batch = db.batch()
        val roomsCol = db.collection("rooms")

        MockData.locationList.forEach { loc ->
            val docId = "room_${loc.id}"
            val docRef = roomsCol.document(docId)

            val data = mapOf(
                "name" to loc.name,
                "type" to loc.type,
                "description" to loc.description,
                "isBookable" to (loc.type != "Exit"),
                "mockId" to loc.id,
                "isFavorite" to (loc.isFavorite == true)
            )

            batch.set(docRef, data)
        }

        batch.commit().await()
    }
}
