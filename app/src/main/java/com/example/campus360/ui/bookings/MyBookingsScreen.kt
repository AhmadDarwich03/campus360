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
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.res.stringResource // IMPORTED
import com.example.campus360.R          // IMPORTED

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBookingsScreen(
    currentUserId: String?,
    onNavigateBack: () -> Unit,
    viewModel: MyBookingsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Initial load
    LaunchedEffect(currentUserId) {
        if (currentUserId != null) {
            viewModel.loadBookings(currentUserId)
        }
    }

    // Handle messages
    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearMessage()
        }
    }

    val now = com.google.firebase.Timestamp.now()
    val upcoming = remember(uiState.bookings) { uiState.bookings.filter { it.endTime > now } }
    val past = remember(uiState.bookings) { uiState.bookings.filter { it.endTime <= now } }

    fun formatTs(ts: com.google.firebase.Timestamp): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return sdf.format(Date(ts.toDate().time))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                // FIX: stringResource
                title = { Text(stringResource(R.string.my_bookings_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        // FIX: stringResource
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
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
                // FIX: stringResource
                Text(stringResource(R.string.bookings_login_required))
                return@Column
            }

            if (uiState.isLoading) {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return@Column
            }

            if (uiState.bookings.isEmpty()) {
                // FIX: stringResource
                Text(stringResource(R.string.bookings_empty))
                return@Column
            }

            Text(
                // FIX: stringResource
                text = stringResource(R.string.bookings_upcoming_header),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (upcoming.isEmpty()) {
                // FIX: stringResource
                Text(stringResource(R.string.bookings_upcoming_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                val roomName = uiState.roomsMap[b.roomId] ?: b.roomId

                                Column(modifier = Modifier.weight(1f)) {
                                    // FIX: stringResource for label
                                    Text("${stringResource(R.string.room_label)} $roomName", fontWeight = FontWeight.SemiBold)
                                    Text("${formatTs(b.startTime)}  →  ${formatTs(b.endTime)}")
                                }

                                IconButton(
                                    onClick = {
                                        viewModel.deleteBooking(b.id, currentUserId)
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        // FIX: stringResource
                                        contentDescription = stringResource(R.string.cd_cancel_booking)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                // FIX: stringResource
                text = stringResource(R.string.bookings_past_header),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (past.isEmpty()) {
                // FIX: stringResource
                Text(stringResource(R.string.bookings_past_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                val roomName = uiState.roomsMap[b.roomId] ?: b.roomId

                                Column(modifier = Modifier.weight(1f)) {
                                    // FIX: stringResource
                                    Text("${stringResource(R.string.room_label)} $roomName", fontWeight = FontWeight.SemiBold)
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