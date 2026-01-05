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
import androidx.compose.ui.res.stringResource // IMPORTED
import com.example.campus360.R          // IMPORTED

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
            // FIX: Context.getString with parameter
            val msg = context.getString(R.string.error_load_loc, it)
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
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
            // FIX: stringResource
            Text(stringResource(R.string.detail_not_found), color = MaterialTheme.colorScheme.onBackground)
            Button(onClick = onNavigateBack, modifier = Modifier.padding(top = 16.dp)) {
                // FIX: stringResource
                Text(stringResource(R.string.btn_go_back))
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
                // FIX: stringResource
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back) // FIX
                        )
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
                            // FIX: stringResource
                            contentDescription = stringResource(R.string.cd_favorite),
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
                        // FIX: stringResource
                        Text(stringResource(R.string.btn_book))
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
                        // FIX: stringResource
                        Text(stringResource(R.string.btn_navigate))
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

            Spacer(modifier = Modifier.height(24.dp))

            if (loc.type != "Exit") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            // FIX: stringResource
                            text = stringResource(R.string.header_next_bookings),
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
                                // FIX: stringResource
                                text = stringResource(R.string.no_bookings_room),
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
                        // FIX: stringResource
                        text = stringResource(R.string.header_about),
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
            // FIX: stringResource with argument
            title = { Text(stringResource(R.string.dialog_book_title, loc.name)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { pickDateTime { picked -> startDateTime = picked } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // FIX: stringResource with conditional argument
                        Text(
                            if (startDateTime != null)
                                stringResource(R.string.picker_start_fmt, startDateTime!!.format(formatter))
                            else
                                stringResource(R.string.picker_start_hint)
                        )
                    }

                    OutlinedButton(
                        onClick = { pickDateTime { picked -> endDateTime = picked } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // FIX: stringResource with conditional argument
                        Text(
                            if (endDateTime != null)
                                stringResource(R.string.picker_end_fmt, endDateTime!!.format(formatter))
                            else
                                stringResource(R.string.picker_end_hint)
                        )
                    }

                    if (startDateTime != null && endDateTime != null && !endDateTime!!.isAfter(startDateTime!!)) {
                        Text(
                            // FIX: stringResource
                            text = stringResource(R.string.error_end_before_start),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (overlaps) {
                        Text(
                            // FIX: stringResource
                            text = stringResource(R.string.error_overlap),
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

                        showBookingDialog = false
                        startDateTime = null
                        endDateTime = null
                    }
                ) {
                    // FIX: stringResource
                    Text(
                        if (uiState.isBooking) stringResource(R.string.btn_booking_progress)
                        else stringResource(R.string.btn_confirm)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBookingDialog = false }) {
                    // FIX: stringResource
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}