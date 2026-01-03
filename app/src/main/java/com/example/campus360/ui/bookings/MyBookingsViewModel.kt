package com.example.campus360.ui.bookings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campus360.model.BookingItem
import data.BookingRepository
import data.RoomsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MyBookingsUiState(
    val isLoading: Boolean = false,
    val bookings: List<BookingItem> = emptyList(),
    val roomsMap: Map<String, String> = emptyMap(),
    val error: String? = null,
    val message: String? = null
)

class MyBookingsViewModel : ViewModel() {

    private val bookingRepo = BookingRepository()
    private val roomsRepo = RoomsRepository()

    private val _uiState = MutableStateFlow(MyBookingsUiState())
    val uiState: StateFlow<MyBookingsUiState> = _uiState.asStateFlow()

    fun loadBookings(userId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                // Load rooms map if needed
                if (_uiState.value.roomsMap.isEmpty()) {
                    val map = roomsRepo.getRoomsMap()
                    _uiState.update { it.copy(roomsMap = map) }
                }

                val list = bookingRepo.getUserBookings(userId)
                _uiState.update { it.copy(bookings = list, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message, isLoading = false) }
            }
        }
    }

    fun deleteBooking(bookingId: String, userId: String) {
        viewModelScope.launch {
            try {
                bookingRepo.deleteBooking(bookingId)
                _uiState.update { it.copy(message = "Booking cancelled") }
                // Refresh list
                val list = bookingRepo.getUserBookings(userId)
                _uiState.update { it.copy(bookings = list) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Failed to cancel: ${e.message}") }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null, error = null) }
    }
}
