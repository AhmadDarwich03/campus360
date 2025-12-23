package com.example.campus360.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campus360.BuildConfig
import com.example.campus360.data.RoomRepository
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.ui.text.style.TextOverflow
import com.example.campus360.data.BookingRepository
import com.example.campus360.data.BookingItem
import com.example.campus360.data.RoomsRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    isDarkTheme: Boolean,
    onThemeChanged: (Boolean) -> Unit,
    onLanguageChanged: (String) -> Unit,
    currentUserEmail: String?,
    currentUserId: String?,
    onLoginClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onViewAllBookings: () -> Unit = {}
) {
    var selectedLanguage by remember { mutableStateOf("English") }
    val languages = listOf("English", "Svenska")

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSeeding by remember { mutableStateOf(false) }

    val bookingRepo = remember { BookingRepository() }
    val roomsRepo = remember { RoomsRepository() }

    var bookings by remember { mutableStateOf<List<BookingItem>>(emptyList()) }
    var roomsMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var isLoadingBookings by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .padding(24.dp)
        ) {

            // --- PROFILE SECTION ---
            Text(
                text = "Profile",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Profile",
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentUserEmail ?: "Not logged in",
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentUserId?.let { "UID: ${it.take(8)}..." } ?: "Login required to book rooms",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (currentUserId == null) {
                            Button(
                                onClick = onLoginClick,
                                modifier = Modifier.weight(1f)
                            ) { Text("Log in") }
                        } else {
                            OutlinedButton(
                                onClick = onLogoutClick,
                                modifier = Modifier.weight(1f)
                            ) { Text("Log out") }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- MY BOOKINGS SECTION ---
            if (currentUserId != null) {
                val bookingRepo = remember { BookingRepository() }
                val roomsRepo = remember { RoomsRepository() }
                val scope = rememberCoroutineScope()
                val context = LocalContext.current

                var loadingBookings by remember { mutableStateOf(false) }
                var deletingId by remember { mutableStateOf<String?>(null) }
                var bookings by remember { mutableStateOf(emptyList<com.example.campus360.data.BookingItem>()) }
                var roomsMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

                fun formatTs(ts: com.google.firebase.Timestamp): String {
                    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    return sdf.format(Date(ts.toDate().time))
                }

                fun refreshBookings() {
                    scope.launch {
                        loadingBookings = true
                        try {
                            // Load rooms map once (roomId -> room name)
                            if (roomsMap.isEmpty()) {
                                roomsMap = roomsRepo.getRoomsMap()
                            }

                            val list = bookingRepo.getUserBookings(currentUserId)
                            // Optional: keep only future/ongoing
                            val now = com.google.firebase.Timestamp.now()
                            bookings = list.filter { it.endTime > now }
                        } catch (e: Exception) {
                            Toast.makeText(context, "Failed to load bookings: ${e.message}", Toast.LENGTH_LONG).show()
                        } finally {
                            loadingBookings = false
                        }
                    }
                }

                LaunchedEffect(currentUserId) { refreshBookings() }

                Text(
                    text = "My bookings",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (loadingBookings) {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (bookings.isEmpty()) {
                        Text(
                            text = "No upcoming bookings yet.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .padding(8.dp)
                        ) {
                            items(bookings.take(2)) { b ->
                                Card(
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(6.dp),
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
                }

                if (bookings.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onViewAllBookings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("View all bookings")
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // --- SECTION 1: APPEARANCE ---
            Text(
                text = "Appearance",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Dark Mode",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isDarkTheme) "On" else "Off",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = { onThemeChanged(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // --- SECTION 2: LANGUAGE ---
            Text(
                text = "Language",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    languages.forEach { language ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (language == selectedLanguage),
                                    onClick = {
                                        selectedLanguage = language
                                        onLanguageChanged(language)
                                    },
                                    role = Role.RadioButton
                                )
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (language == selectedLanguage),
                                onClick = null
                            )
                            Text(
                                text = language,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(start = 16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // --- SECTION 3: DEV TOOLS (DEBUG ONLY) ---
            if (BuildConfig.DEBUG) {
                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = "Developer Tools",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Seed Firestore with rooms from MockData",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = {
                                scope.launch {
                                    isSeeding = true
                                    try {
                                        RoomRepository().seedRoomsFromMockData()
                                        Toast.makeText(context, "✅ Rooms seeded to Firestore!", Toast.LENGTH_SHORT).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "❌ Seed failed: ${e.message ?: "Unknown error"}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } finally {
                                        isSeeding = false
                                    }
                                }
                            },
                            enabled = !isSeeding,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isSeeding) "Seeding..." else "Seed Rooms to Firestore")
                        }
                    }
                }
            }
        }
    }
}
