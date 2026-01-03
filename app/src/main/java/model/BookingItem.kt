package com.example.campus360.model

import com.google.firebase.Timestamp

data class BookingItem(
    val id: String,
    val roomId: String,
    val userId: String,
    val startTime: Timestamp,
    val endTime: Timestamp
)
