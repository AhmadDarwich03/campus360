package com.example.campus360.ui.home

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campus360.data.BookingItem
import com.example.campus360.data.BookingRepository
import com.example.campus360.data.MockData
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.random.Random
import android.widget.Toast

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationDetailScreen(
    locationId: Int,
    onNavigateBack: () -> Unit,
    onStartNavigation: (String) -> Unit,
    currentUser: FirebaseUser?,
    onRequireLogin: () -> Unit
) {
    val location = MockData.locationList.find { it.id == locationId }
    var isFavorite by remember { mutableStateOf(location?.isFavorite ?: false) }
    val isOccupied = remember { Random.nextBoolean() }


    // Scroll state for the main content
    val scrollState = rememberScrollState()

    // Booking state
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val bookingRepo = remember { BookingRepository() }
    var isBooking by remember { mutableStateOf(false) }

    // NEW: Room availability (next bookings)
    var isLoadingRoomBookings by remember { mutableStateOf(false) }
    var roomBookings by remember { mutableStateOf<List<BookingItem>>(emptyList()) }

    var showBookingDialog by remember { mutableStateOf(false) }
    var startDateTime by remember { mutableStateOf<LocalDateTime?>(null) }
    var endDateTime by remember { mutableStateOf<LocalDateTime?>(null) }

    val formatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm") }

    fun LocalDateTime.toFirebaseTimestamp(): Timestamp {
        val instant = this.atZone(ZoneId.systemDefault()).toInstant()
        return Timestamp(Date.from(instant))
    }

    fun formatTs(ts: Timestamp): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return sdf.format(Date(ts.toDate().time))
    }

    fun pickDateTime(onPicked: (LocalDateTime) -> Unit) {
        val now = LocalDateTime.now()
        DatePickerDialog(
            context,
            { _, y, m, d ->
                val pickedDate = LocalDate.of(y, m + 1, d)
                TimePickerDialog(
                    context,
                    { _, hh, mm ->
                        val pickedTime = LocalTime.of(hh, mm)
                        onPicked(LocalDateTime.of(pickedDate, pickedTime))
                    },
                    now.hour,
                    now.minute,
                    true
                ).show()
            },
            now.year,
            now.monthValue - 1,
            now.dayOfMonth
        ).show()
    }

    if (location == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Location not found", color = MaterialTheme.colorScheme.onBackground)
            Button(onClick = onNavigateBack, modifier = Modifier.padding(top = 16.dp)) {
                Text("Go Back")
            }
        }
        return
    }

    // Room document id in Firestore (room_1..room_14)
    val roomDocId = "room_${location.id}"

    fun refreshRoomBookings() {
        if (location.type == "Exit") return

        scope.launch {
            isLoadingRoomBookings = true
            try {
                // Load, then filter upcoming locally (avoid extra Firestore range filters)
                val list = bookingRepo.getRoomBookings(roomDocId)
                val now = Timestamp.now()
                roomBookings = list.filter { it.endTime > now }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load room bookings: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                isLoadingRoomBookings = false
            }
        }
    }

    // Load room bookings when screen opens / when location changes
    LaunchedEffect(location.id) {
        refreshRoomBookings()
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 96.dp) // push above bottom bar
            )
        },
        topBar = {
            TopAppBar(
                title = { Text("Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        isFavorite = !isFavorite
                        location.isFavorite = isFavorite
                    }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.Star,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color(0xFFFFC107) else MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. BOOK BUTTON (now working)
                    OutlinedButton(
                        onClick = {
                            if (currentUser == null) {
                                onRequireLogin()
                            } else {
                                // Refresh so overlap check is based on newest data
                                refreshRoomBookings()
                                showBookingDialog = true
                            }
                        },
                        enabled = location.type != "Exit",
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Book")
                    }

                    // 2. NAVIGATE BUTTON (unchanged)
                    Button(
                        onClick = { onStartNavigation(location.name) },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Navigate")
                    }
                }
            }
        }
    ) { paddingValues ->
        // MAIN CONTENT (mostly unchanged)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(scrollState)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(50.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = location.name,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = location.type,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (location.type != "Exit") {
                StatusChip(isOccupied = isOccupied)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // NEW: Next bookings card (room availability)
            if (location.type != "Exit") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Next bookings",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (isLoadingRoomBookings) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        } else if (roomBookings.isEmpty()) {
                            Text(
                                text = "No upcoming bookings for this room.",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                roomBookings.take(3).forEach { b ->
                                    Text(
                                        text = "${formatTs(b.startTime)}  →  ${formatTs(b.endTime)}",
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "About",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = location.description,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 24.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    // BOOKING DIALOG
    if (showBookingDialog) {
        val isTimeValid = startDateTime != null &&
                endDateTime != null &&
                (endDateTime!!.isAfter(startDateTime!!))

        val overlaps = if (isTimeValid) {
            val startTs = startDateTime!!.toFirebaseTimestamp()
            val endTs = endDateTime!!.toFirebaseTimestamp()
            roomBookings.any { existing ->
                existing.startTime < endTs && existing.endTime > startTs
            }
        } else {
            false
        }

        val canConfirm = currentUser != null && isTimeValid && !overlaps

        AlertDialog(
            onDismissRequest = { showBookingDialog = false },
            title = { Text("Book ${location.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { pickDateTime { picked -> startDateTime = picked } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(startDateTime?.let { "Start: ${it.format(formatter)}" } ?: "Pick start time")
                    }

                    OutlinedButton(
                        onClick = { pickDateTime { picked -> endDateTime = picked } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(endDateTime?.let { "End: ${it.format(formatter)}" } ?: "Pick end time")
                    }

                    if (startDateTime != null && endDateTime != null && !endDateTime!!.isAfter(startDateTime!!)) {
                        Text(
                            "End time must be after start time.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (overlaps) {
                        Text(
                            "Selected time overlaps with an existing booking.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = canConfirm && !isBooking,
                    onClick = {
                        val user = currentUser ?: return@Button
                        val start = startDateTime ?: return@Button
                        val end = endDateTime ?: return@Button

                        scope.launch {
                            isBooking = true
                            try {
                                bookingRepo.createBooking(
                                    roomId = roomDocId,
                                    userId = user.uid,
                                    start = start.toFirebaseTimestamp(),
                                    end = end.toFirebaseTimestamp(),
                                )

                                // Close dialog FIRST
                                showBookingDialog = false
                                startDateTime = null
                                endDateTime = null

                                // Refresh availability list on the page
                                refreshRoomBookings()

                                // Then show confirmation (snackbar)
                                Toast.makeText(context, "✅ Booking confirmed!", Toast.LENGTH_SHORT).show()

                                snackbarHostState.showSnackbar(
                                    message = "✅ Booking confirmed!",
                                    duration = SnackbarDuration.Short
                                )

                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    "❌ Booking failed: ${e.message ?: "Unknown error"}",
                                    Toast.LENGTH_LONG
                                ).show()

                                snackbarHostState.showSnackbar(
                                    message = "❌ Booking failed: ${e.message ?: "Unknown error"}",
                                    duration = SnackbarDuration.Long
                                )
                                android.util.Log.e("Booking", "createBooking failed", e)
                            } finally {
                                isBooking = false
                            }
                        }
                    }
                ) {
                    Text(if (isBooking) "Booking..." else "Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBookingDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun StatusChip(isOccupied: Boolean) {
    val backgroundColor = if (isOccupied) Color(0xFFFFEBEE) else Color(0xFFE8F5E9)
    val contentColor = if (isOccupied) Color(0xFFD32F2F) else Color(0xFF388E3C)
    val text = if (isOccupied) "Occupied" else "Available"

    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(50),
        modifier = Modifier.height(32.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Box(modifier = Modifier.size(8.dp).background(contentColor, CircleShape))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = text, color = contentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}
