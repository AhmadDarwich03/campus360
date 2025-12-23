package com.example.campus360.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class BookingRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun createBooking(
        roomId: String,
        userId: String,
        start: Timestamp,
        end: Timestamp
    ) {
        require(end.seconds > start.seconds) { "End must be after start" }

        // Fetch possible overlaps
        val snapshot = db.collection("bookings")
            .whereEqualTo("roomId", roomId)
            .whereLessThan("startTime", end)
            .get()
            .await()

        val overlaps = snapshot.documents.any { doc ->
            val existingEnd = doc.getTimestamp("endTime")
            existingEnd != null && existingEnd > start
        }

        if (overlaps) throw IllegalStateException("Room already booked for that time.")

        // Create booking
        db.collection("bookings")
            .add(
                mapOf(
                    "roomId" to roomId,
                    "userId" to userId,
                    "startTime" to start,
                    "endTime" to end,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
    }
}
