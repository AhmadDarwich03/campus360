package com.example.campus360.ui.bookings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campus360.data.BookingItem
import com.example.campus360.data.BookingRepository
import com.example.campus360.data.RoomsRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBookingsScreen(
    currentUserId: String?,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val bookingRepo = remember { BookingRepository() }
    val roomsRepo = remember { RoomsRepository() }

    var loadingBookings by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    var roomsMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var bookings by remember { mutableStateOf<List<BookingItem>>(emptyList()) }

    fun formatTs(ts: com.google.firebase.Timestamp): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return sdf.format(Date(ts.toDate().time))
    }

    fun refreshBookings() {
        if (currentUserId == null) return

        scope.launch {
            loadingBookings = true
            try {
                if (roomsMap.isEmpty()) {
                    roomsMap = roomsRepo.getRoomsMap()
                }
                bookings = bookingRepo.getUserBookings(currentUserId)
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load bookings: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                loadingBookings = false
            }
        }
    }

    LaunchedEffect(currentUserId) { refreshBookings() }

    val now = com.google.firebase.Timestamp.now()
    val upcoming = remember(bookings) { bookings.filter { it.endTime > now } }
    val past = remember(bookings) { bookings.filter { it.endTime <= now } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My bookings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(24.dp)
        ) {
            if (currentUserId == null) {
                Text("You must log in to view bookings.")
                return@Column
            }

            if (loadingBookings) {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return@Column
            }

            if (bookings.isEmpty()) {
                Text("No bookings yet.")
                return@Column
            }

            Text(
                text = "Upcoming",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (upcoming.isEmpty()) {
                Text("No upcoming bookings.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                ) {
                    items(upcoming) { b ->
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val roomName = roomsMap[b.roomId] ?: b.roomId

                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Room: $roomName", fontWeight = FontWeight.SemiBold)
                                    Text("${formatTs(b.startTime)}  →  ${formatTs(b.endTime)}")
                                }

                                IconButton(
                                    enabled = deletingId != b.id,
                                    onClick = {
                                        scope.launch {
                                            deletingId = b.id
                                            try {
                                                bookingRepo.deleteBooking(b.id)
                                                Toast.makeText(context, "Booking cancelled", Toast.LENGTH_SHORT).show()
                                                refreshBookings()
                                            } catch (e: Exception) {
                                                Toast.makeText(context, "Cancel failed: ${e.message}", Toast.LENGTH_LONG).show()
                                            } finally {
                                                deletingId = null
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Cancel booking")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Past",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (past.isEmpty()) {
                Text("No past bookings.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                ) {
                    items(past) { b ->
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val roomName = roomsMap[b.roomId] ?: b.roomId

                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Room: $roomName", fontWeight = FontWeight.SemiBold)
                                    Text("${formatTs(b.startTime)}  →  ${formatTs(b.endTime)}")
                                }
                                // No delete button for past bookings
                            }
                        }
                    }
                }
            }
        }
    }
}
