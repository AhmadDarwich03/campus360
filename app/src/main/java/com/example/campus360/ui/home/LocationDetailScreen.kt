package com.example.campus360.ui.home

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campus360.model.RoomLocation
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationDetailScreen(
    locationId: Int,
    onNavigateBack: () -> Unit,
    onStartNavigation: (String) -> Unit,
    currentUser: FirebaseUser?,
    onRequireLogin: () -> Unit,
    viewModel: LocationDetailViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(locationId) {
        viewModel.loadLocation(locationId)
    }

    LaunchedEffect(uiState.bookingSuccessMessage) {
        uiState.bookingSuccessMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(uiState.bookingError) {
        uiState.bookingError?.let {
            Toast.makeText(context, "❌ $it", Toast.LENGTH_LONG).show()
            snackbarHostState.showSnackbar("❌ $it", duration = SnackbarDuration.Long)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(uiState.locationError) {
        uiState.locationError?.let {
            Toast.makeText(context, "Failed to load location: $it", Toast.LENGTH_LONG).show()
        }
    }

    // Scroll state for the main content
    val scrollState = rememberScrollState()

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

    if (uiState.isLoadingLocation) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val loc = uiState.location
    if (loc == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Location not found", color = MaterialTheme.colorScheme.onBackground)
            Button(onClick = onNavigateBack, modifier = Modifier.padding(top = 16.dp)) {
                Text("Go Back")
            }
        }
        return
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 96.dp)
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
                        // Require login
                        if (currentUser == null) {
                            onRequireLogin()
                            return@IconButton
                        }
                        viewModel.toggleFavorite()
                    }) {
                        Icon(
                            imageVector = if (loc.isFavorite) Icons.Default.Star else Icons.Outlined.Star,
                            contentDescription = "Favorite",
                            tint = if (loc.isFavorite) Color(0xFFFFC107) else MaterialTheme.colorScheme.onBackground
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
                    OutlinedButton(
                        onClick = {
                            if (currentUser == null) {
                                onRequireLogin()
                            } else {
                                viewModel.refreshBookings()
                                showBookingDialog = true
                            }
                        },
                        enabled = loc.type != "Exit",
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Book")
                    }

                    Button(
                        onClick = { onStartNavigation(loc.name) },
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
                text = loc.name,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = loc.type,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

//            if (loc.type != "Exit") {
//                StatusChip(isOccupied = uiState.isOccupied)
//            }

            Spacer(modifier = Modifier.height(24.dp))

            if (loc.type != "Exit") {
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

                        if (uiState.isLoadingBookings) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        } else if (uiState.roomBookings.isEmpty()) {
                            Text(
                                text = "No upcoming bookings for this room.",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                uiState.roomBookings.take(3).forEach { b ->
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
                        text = loc.description,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 24.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    if (showBookingDialog) {
        val isTimeValid = startDateTime != null &&
                endDateTime != null &&
                (endDateTime!!.isAfter(startDateTime!!))

        val overlaps = if (isTimeValid) {
            val startTs = startDateTime!!.toFirebaseTimestamp()
            val endTs = endDateTime!!.toFirebaseTimestamp()
            uiState.roomBookings.any { existing ->
                existing.startTime < endTs && existing.endTime > startTs
            }
        } else {
            false
        }

        val canConfirm = currentUser != null && isTimeValid && !overlaps

        AlertDialog(
            onDismissRequest = { showBookingDialog = false },
            title = { Text("Book ${loc.name}") },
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
                    enabled = canConfirm && !uiState.isBooking,
                    onClick = {
                        val user = currentUser ?: return@Button
                        val start = startDateTime ?: return@Button
                        val end = endDateTime ?: return@Button

                        viewModel.createBooking(user.uid, start, end)
                        
                        // We close the dialog immediately or wait for result? 
                        // The original logic closed it immediately inside the coroutine.
                        // Here we close it. Success/Fail will be handled by effects.
                        showBookingDialog = false
                        startDateTime = null
                        endDateTime = null
                    }
                ) {
                    Text(if (uiState.isBooking) "Booking..." else "Confirm")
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

//@Composable
//fun StatusChip(isOccupied: Boolean) {
////    val backgroundColor = if (isOccupied) Color(0xFFFFEBEE) else Color(0xFFE8F5E9)
////    val contentColor = if (isOccupied) Color(0xFFD32F2F) else Color(0xFF388E3C)
////    val text = if (isOccupied) "Occupied" else "Available"
//
//    Surface(
//        color = backgroundColor,
//        shape = RoundedCornerShape(50),
//        modifier = Modifier.height(32.dp)
//    ) {
//        Row(
//            verticalAlignment = Alignment.CenterVertically,
//            modifier = Modifier.padding(horizontal = 12.dp)
//        ) {
//            Box(modifier = Modifier.size(8.dp).background(contentColor, CircleShape))
//            Spacer(modifier = Modifier.width(8.dp))
//            Text(text = text, color = contentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
//        }
//    }
//}
