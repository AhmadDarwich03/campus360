package com.example.campus360.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class BookingItem(
    val id: String,
    val roomId: String,
    val userId: String,
    val startTime: Timestamp,
    val endTime: Timestamp
)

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

        // Overlap check
        val snapshot = db.collection("bookings")
            .whereEqualTo("roomId", roomId)
            .whereLessThan("startTime", end) // existing.start < new.end
            .get()
            .await()

        val overlaps = snapshot.documents.any { doc ->
            val existingEnd = doc.getTimestamp("endTime")
            existingEnd != null && existingEnd > start // existing.end > new.start
        }

        if (overlaps) throw IllegalStateException("Room already booked for that time.")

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

    // Load bookings for current user
    suspend fun getUserBookings(userId: String, limit: Long = 50): List<BookingItem> {
        val snap = db.collection("bookings")
            .whereEqualTo("userId", userId)
            .orderBy("startTime") // uses your existing userId + startTime index
            .limit(limit)
            .get()
            .await()

        return snap.documents.mapNotNull { d ->
            val roomId = d.getString("roomId") ?: return@mapNotNull null
            val start = d.getTimestamp("startTime") ?: return@mapNotNull null
            val end = d.getTimestamp("endTime") ?: return@mapNotNull null

            BookingItem(
                id = d.id,
                roomId = roomId,
                userId = userId,
                startTime = start,
                endTime = end
            )
        }
    }

    // NEW: Load bookings for one room (we filter "upcoming" locally in UI to avoid extra range filters)
    suspend fun getRoomBookings(roomId: String, limit: Long = 50): List<BookingItem> {
        val snap = db.collection("bookings")
            .whereEqualTo("roomId", roomId)
            .orderBy("startTime") // uses your existing roomId + startTime index
            .limit(limit)
            .get()
            .await()

        return snap.documents.mapNotNull { d ->
            val userId = d.getString("userId") ?: return@mapNotNull null
            val start = d.getTimestamp("startTime") ?: return@mapNotNull null
            val end = d.getTimestamp("endTime") ?: return@mapNotNull null

            BookingItem(
                id = d.id,
                roomId = roomId,
                userId = userId,
                startTime = start,
                endTime = end
            )
        }
    }

    // Cancel booking
    suspend fun deleteBooking(bookingId: String) {
        db.collection("bookings").document(bookingId).delete().await()
    }
}
