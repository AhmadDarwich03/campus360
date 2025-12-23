package com.example.campus360.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class RoomsRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun getRoomsMap(): Map<String, String> {
        val snap = db.collection("rooms").get().await()
        // "room_7" -> "Room J1610"
        return snap.documents.associate { doc ->
            val name = doc.getString("name") ?: doc.id
            doc.id to name
        }
    }
}
