package com.example.campus360.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.campus360.R
import com.example.campus360.model.BookingItem
import data.BookingRepository
import data.RoomsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    // 1. STATE FOR LOADING OVERLAY
    var isSwitchingLanguage by remember { mutableStateOf(false) }

    // 2. DETECT CURRENT LANGUAGE
    val currentLocale = Locale.getDefault().language
    var selectedLanguage by remember { mutableStateOf(if (currentLocale == "sv") "Svenska" else "English") }
    val languages = listOf("English", "Svenska")

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 3. THE LOADING DIALOG (Visible when switching languages)
    if (isSwitchingLanguage) {
        Dialog(onDismissRequest = {}) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.changing_language),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.settings_title), fontWeight = FontWeight.Bold) },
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
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {

            Text(
                text = stringResource(R.string.profile_section),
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
                                text = currentUserEmail ?: stringResource(R.string.not_logged_in),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentUserId?.let { "UID: ${it.take(8)}..." } ?: stringResource(R.string.login_required),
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
                            ) { Text(stringResource(R.string.btn_login)) }
                        } else {
                            OutlinedButton(
                                onClick = onLogoutClick,
                                modifier = Modifier.weight(1f)
                            ) { Text(stringResource(R.string.btn_logout)) }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // MY BOOKINGS SECTION
            if (currentUserId != null) {
                val bookingRepo = remember { BookingRepository() }
                val roomsRepo = remember { RoomsRepository() }

                var loadingBookings by remember { mutableStateOf(false) }
                var deletingId by remember { mutableStateOf<String?>(null) }
                var bookings by remember { mutableStateOf(emptyList<BookingItem>()) }
                var roomsMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

                fun formatTs(ts: com.google.firebase.Timestamp): String {
                    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    return sdf.format(Date(ts.toDate().time))
                }

                fun refreshBookings() {
                    scope.launch {
                        loadingBookings = true
                        try {
                            if (roomsMap.isEmpty()) {
                                roomsMap = roomsRepo.getRoomsMap()
                            }
                            val list = bookingRepo.getUserBookings(currentUserId)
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
                    text = stringResource(R.string.my_bookings_section),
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
                            text = stringResource(R.string.no_bookings),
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
                                            Text("${stringResource(R.string.room_label)} $roomName", fontWeight = FontWeight.SemiBold)
                                            Text("${formatTs(b.startTime)}  →  ${formatTs(b.endTime)}")
                                        }

                                        IconButton(
                                            enabled = deletingId != b.id,
                                            onClick = {
                                                scope.launch {
                                                    deletingId = b.id
                                                    try {
                                                        bookingRepo.deleteBooking(b.id)
                                                        // FIX: Use context.getString() here, NOT stringResource()
                                                        val msg = context.getString(R.string.booking_cancelled)
                                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
                        Text(stringResource(R.string.view_all_bookings))
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            Text(
                text = stringResource(R.string.appearance_section),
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
                            text = stringResource(R.string.dark_mode),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isDarkTheme) stringResource(R.string.on) else stringResource(R.string.off),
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

            Text(
                text = stringResource(R.string.language_section),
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
                                        // 4. LANGUAGE SWITCH LOGIC
                                        if (language != selectedLanguage) {
                                            selectedLanguage = language
                                            isSwitchingLanguage = true

                                            // Launch coroutine: Show dialog -> Wait -> Switch
                                            scope.launch {
                                                delay(500) // Small delay so user sees "Changing language..."
                                                val code = if (language == "Svenska") "sv" else "en"
                                                onLanguageChanged(code)
                                            }
                                        }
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
        }
    }
}