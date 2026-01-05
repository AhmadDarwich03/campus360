package com.example.campus360.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.campus360.R
import com.example.campus360.model.RoomLocation
import com.example.campus360.model.BookingItem
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import data.BookingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date
import kotlin.random.Random

data class LocationDetailUiState(
    val isLoadingLocation: Boolean = true,
    val location: RoomLocation? = null,
    val locationError: String? = null,
    val isLoadingBookings: Boolean = false,
    val roomBookings: List<BookingItem> = emptyList(),
    val isBooking: Boolean = false,
    val bookingError: String? = null,
    val bookingSuccessMessage: String? = null,
    val isOccupied: Boolean = false
)

// CHANGE: Inherit from AndroidViewModel to access strings
class LocationDetailViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(LocationDetailUiState())
    val uiState: StateFlow<LocationDetailUiState> = _uiState.asStateFlow()

    private val db = FirebaseFirestore.getInstance()
    private val bookingRepo = BookingRepository()
    private var currentLocationId: Int = -1

    init {
        // Initialize random occupancy status once
        _uiState.update { it.copy(isOccupied = Random.nextBoolean()) }
    }

    // Helper to get translated strings
    private fun getString(resId: Int): String {
        return getApplication<Application>().getString(resId)
    }

    fun loadLocation(locationId: Int) {
        if (currentLocationId == locationId) return
        currentLocationId = locationId
        val roomDocId = "room_$locationId"

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLocation = true, locationError = null) }
            try {
                val doc = db.collection("rooms").document(roomDocId).get().await()
                if (!doc.exists()) {
                    _uiState.update { it.copy(location = null, isLoadingLocation = false) }
                } else {
                    val name = doc.getString("name") ?: roomDocId
                    val type = doc.getString("type") ?: ""
                    val description = doc.getString("description") ?: ""
                    val fav = doc.getBoolean("isFavorite") ?: false

                    val location = RoomLocation(
                        id = locationId,
                        name = name,
                        type = type,
                        description = description,
                        isFavorite = fav
                    )
                    _uiState.update { it.copy(location = location, isLoadingLocation = false) }
                    refreshRoomBookings(locationId, type)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(locationError = e.message, isLoadingLocation = false) }
            }
        }
    }

    private fun refreshRoomBookings(locationId: Int, type: String) {
        if (type == "Exit") return
        val roomDocId = "room_$locationId"

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBookings = true) }
            try {
                val list = bookingRepo.getRoomBookings(roomDocId)
                val now = Timestamp.now()
                val upcoming = list.filter { it.endTime > now }
                _uiState.update { it.copy(roomBookings = upcoming, isLoadingBookings = false) }
            } catch (e: Exception) {
                // Keep old bookings or empty on error?
                _uiState.update { it.copy(isLoadingBookings = false) }
            }
        }
    }

    fun refreshBookings() {
        val loc = uiState.value.location ?: return
        refreshRoomBookings(loc.id, loc.type)
    }

    fun toggleFavorite() {
        val currentLoc = uiState.value.location ?: return
        val newValue = !currentLoc.isFavorite
        val roomDocId = "room_${currentLoc.id}"

        // Optimistic update
        _uiState.update { it.copy(location = currentLoc.copy(isFavorite = newValue)) }

        viewModelScope.launch {
            try {
                db.collection("rooms")
                    .document(roomDocId)
                    .update("isFavorite", newValue)
                    .await()
            } catch (e: Exception) {
                // Revert
                _uiState.update { it.copy(location = currentLoc.copy(isFavorite = !newValue)) }
            }
        }
    }

    fun createBooking(userId: String, start: LocalDateTime, end: LocalDateTime) {
        val roomDocId = "room_$currentLocationId"
        val startTs = start.toFirebaseTimestamp()
        val endTs = end.toFirebaseTimestamp()

        viewModelScope.launch {
            _uiState.update { it.copy(isBooking = true, bookingError = null, bookingSuccessMessage = null) }
            try {
                bookingRepo.createBooking(
                    roomId = roomDocId,
                    userId = userId,
                    start = startTs,
                    end = endTs,
                )
                // CHANGE: Use translated string here
                val successMsg = getString(R.string.booking_success)
                _uiState.update { it.copy(isBooking = false, bookingSuccessMessage = successMsg) }
                refreshBookings()
            } catch (e: Exception) {
                _uiState.update { it.copy(isBooking = false, bookingError = e.message) }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(bookingError = null, bookingSuccessMessage = null) }
    }

    private fun LocalDateTime.toFirebaseTimestamp(): Timestamp {
        val instant = this.atZone(ZoneId.systemDefault()).toInstant()
        return Timestamp(Date.from(instant))
    }
}