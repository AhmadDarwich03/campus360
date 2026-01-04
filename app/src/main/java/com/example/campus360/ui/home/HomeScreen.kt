package com.example.campus360.ui.home

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campus360.model.CampusLocation
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.compose.ui.res.stringResource // IMPORTED
import com.example.campus360.R          // IMPORTED

@Composable
fun HomeScreen(
    onNavigateToSearch: () -> Unit,
    onLocationClick: (Int) -> Unit,
    onUseMyLocation: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { FirebaseFirestore.getInstance() }

    var loading by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    var locations by remember { mutableStateOf<List<CampusLocation>>(emptyList()) }

    fun parseIdFromDoc(docId: String): Int {
        return docId.removePrefix("room_").toIntOrNull() ?: -1
    }

    fun loadRooms() {
        scope.launch {
            loading = true
            errorText = null
            try {
                val snap = db.collection("rooms").get().await()

                val list = snap.documents.mapNotNull { doc ->
                    val name = doc.getString("name") ?: doc.id
                    val type = doc.getString("type") ?: ""
                    val description = doc.getString("description") ?: ""

                    val isFavorite = doc.getBoolean("isFavorite") ?: false
                    val latitude = doc.getDouble("latitude") ?: 0.0
                    val longitude = doc.getDouble("longitude") ?: 0.0

                    val id = doc.getLong("mockId")?.toInt() ?: parseIdFromDoc(doc.id)
                    if (id == -1) return@mapNotNull null

                    CampusLocation(
                        id = id,
                        name = name,
                        type = type,
                        description = description,
                        latitude = latitude,
                        longitude = longitude,
                        isFavorite = isFavorite
                    )
                }

                locations = list.sortedByDescending { it.isFavorite }
            } catch (e: Exception) {
                // FIX: Use context.getString() for logic strings
                errorText = e.message ?: context.getString(R.string.error_load_rooms)
                locations = emptyList()
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadRooms()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        SearchTrigger(onClick = onNavigateToSearch)

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { onUseMyLocation() },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            // FIX: stringResource
            Text(stringResource(R.string.btn_use_my_location), fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            // FIX: stringResource
            text = stringResource(R.string.header_popular_places),
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        when {
            loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    CircularProgressIndicator()
                }
            }

            errorText != null -> {
                Text(
                    // FIX: stringResource for default error
                    text = errorText ?: stringResource(R.string.error_generic),
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = { loadRooms() }) {
                    // FIX: stringResource
                    Text(stringResource(R.string.btn_try_again))
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(locations, key = { it.id }) { location ->
                        LocationListItem(
                            location = location,
                            isFavorite = location.isFavorite,
                            onClick = { onLocationClick(location.id) },
                            onFavoriteToggle = {
                                val docId = "room_${location.id}"
                                val newValue = !location.isFavorite

                                val oldList = locations
                                locations = locations.map {
                                    if (it.id == location.id) it.copy(isFavorite = newValue) else it
                                }.sortedByDescending { it.isFavorite }

                                scope.launch {
                                    try {
                                        db.collection("rooms")
                                            .document(docId)
                                            .update("isFavorite", newValue)
                                            .await()
                                    } catch (e: Exception) {
                                        locations = oldList
                                        // FIX: context.getString with parameter
                                        val msg = context.getString(R.string.error_update_favorite, e.message)
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SearchTrigger(onClick: () -> Unit) {
    val barColor = MaterialTheme.colorScheme.surfaceVariant

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(barColor)
            .clickable { onClick() }
            .padding(horizontal = 16.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            // FIX: stringResource
            contentDescription = stringResource(R.string.cd_search),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            // FIX: stringResource
            text = stringResource(R.string.search_placeholder),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 16.sp
        )
    }
}

@Composable
fun LocationListItem(
    location: CampusLocation,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteToggle: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = location.name,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${location.type} • ${location.description}",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp
                )
            }

            IconButton(onClick = { onFavoriteToggle() }) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.Star,
                    // FIX: stringResource
                    contentDescription = stringResource(R.string.cd_favorite),
                    tint = if (isFavorite) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}