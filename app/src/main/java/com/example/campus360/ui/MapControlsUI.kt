package com.example.campus360.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campus360.model.CampusLocation
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// THEME COLORS
private val BthTeal = Color(0xFF00796B)
private val BthDarkTeal = Color(0xFF004D40)
private val LightBg = Color(0xFFF5F7FA)
private val TextDark = Color(0xFF1F2937)

@Composable
fun NavigationControls(
    startText: String,
    endText: String,
    currentInstruction: String,
    isNavigating: Boolean,
    isMinimized: Boolean,
    isUserOnCampus: Boolean,
    onStartSelected: (CampusLocation) -> Unit,
    onEndSelected: (CampusLocation) -> Unit,
    onUseMyLocation: () -> Unit,
    onClearClick: () -> Unit,
    onToggleMinimize: () -> Unit
) {
    var activeSearchField by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 16.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {

        AnimatedVisibility(
            visible = !isMinimized && !isNavigating && activeSearchField == null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Plan your route", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = BthTeal)
                            Text("Navigate Campus BTH", fontSize = 12.sp, color = Color.Gray)
                        }
                        IconButton(
                            onClick = onToggleMinimize,
                            modifier = Modifier.size(36.dp).background(LightBg, CircleShape)
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowUp, "Minimize", tint = BthTeal)
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Box(
                        modifier = Modifier.fillMaxWidth().background(LightBg, RoundedCornerShape(16.dp)).padding(12.dp)
                    ) {
                        Column {
                            LocationInputRow(
                                label = if (startText.contains("[")) "Choose Start Point" else startText.removePrefix("Start: "),
                                isPlaceholder = startText.contains("["),
                                icon = { Box(modifier = Modifier.size(16.dp).border(4.dp, BthTeal, CircleShape)) },
                                onClick = { activeSearchField = "START" }
                            )

                            Row(modifier = Modifier.height(20.dp).padding(start = 27.dp)) {
                                Box(modifier = Modifier.width(2.dp).fillMaxHeight().background(Brush.verticalGradient(listOf(BthTeal, Color(0xFFE57373)))))
                            }

                            LocationInputRow(
                                label = if (endText.contains("[")) "Choose Destination" else endText.removePrefix("End: "),
                                isPlaceholder = endText.contains("["),
                                icon = { Icon(Icons.Rounded.LocationOn, null, tint = Color(0xFFD32F2F), modifier = Modifier.size(24.dp)) },
                                onClick = { activeSearchField = "END" }
                            )
                        }
                    }

                    if (!startText.contains("[") || !endText.contains("[")) {
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = onClearClick,
                            modifier = Modifier.fillMaxWidth(),
                            border = null,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Gray)
                        ) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reset Route")
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = activeSearchField != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            SearchOverlay(
                title = if (activeSearchField == "START") "Where are you starting?" else "Where are you going?",
                isStartField = activeSearchField == "START",
                isUserOnCampus = isUserOnCampus,
                onClose = { activeSearchField = null },
                onUseMyLocation = {
                    onUseMyLocation()
                    activeSearchField = null
                },
                onLocationSelected = { location ->
                    if (activeSearchField == "START") onStartSelected(location)
                    else onEndSelected(location)
                    activeSearchField = null
                }
            )
        }

        AnimatedVisibility(
            visible = isNavigating,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = BthTeal),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).shadow(10.dp, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(48.dp).background(Color(0x33FFFFFF), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ArrowForward, null, tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(currentInstruction, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp)
                            Text("To: ${endText.removePrefix("End: ")}", color = Color(0xCCFFFFFF), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = onClearClick, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFFD32F2F)), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(45.dp)) {
                            Text("Exit", fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(onClick = onToggleMinimize, colors = ButtonDefaults.filledTonalButtonColors(containerColor = BthDarkTeal, contentColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.height(45.dp)) {
                            Icon(Icons.Rounded.KeyboardArrowUp, null)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isMinimized && !isNavigating && activeSearchField == null,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp)
        ) {
            ExtendedFloatingActionButton(
                onClick = onToggleMinimize,
                containerColor = BthTeal,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(8.dp)
            ) {
                Icon(Icons.Rounded.Search, "Search")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Search Route")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchOverlay(
    title: String,
    isStartField: Boolean,
    isUserOnCampus: Boolean,
    onClose: () -> Unit,
    onUseMyLocation: () -> Unit,
    onLocationSelected: (CampusLocation) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { FirebaseFirestore.getInstance() }

    var allLocations by remember { mutableStateOf<List<CampusLocation>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun parseIdFromDoc(docId: String): Int {
        return docId.removePrefix("room_").toIntOrNull() ?: -1
    }

    fun loadRooms() {
        scope.launch {
            isLoading = true
            errorText = null
            try {
                val snap = db.collection("rooms").get().await()
                allLocations = snap.documents.mapNotNull { doc ->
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
            } catch (e: Exception) {
                errorText = e.message ?: "Failed to load rooms."
                allLocations = emptyList()
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadRooms()
    }

    val filteredList = if (searchQuery.isEmpty()) allLocations else {
        allLocations.filter {
            it.name.contains(searchQuery, ignoreCase = true) || it.type.contains(searchQuery, ignoreCase = true)
        }
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
        modifier = Modifier.fillMaxWidth().fillMaxHeight(0.85f).padding(top = 16.dp)
    ) {
        Column {
            Column(modifier = Modifier.fillMaxWidth().background(BthTeal).padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose, modifier = Modifier.size(32.dp).background(Color(0x33FFFFFF), CircleShape)) {
                        Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Spacer(modifier = Modifier.height(16.dp))
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search room...", color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = BthTeal,
                        focusedTextColor = Color.Black
                    ),
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = BthTeal) },
                    singleLine = true
                )
            }

            LazyColumn(modifier = Modifier.fillMaxSize().background(Color.White)) {

                if (isStartField && searchQuery.isEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isUserOnCampus) {
                                        onUseMyLocation()
                                    } else {
                                        Toast.makeText(context, "Go to school to use this feature", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).background(if(isUserOnCampus) BthTeal.copy(alpha=0.1f) else Color.LightGray.copy(alpha=0.3f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.MyLocation,
                                    null,
                                    tint = if(isUserOnCampus) BthTeal else Color.Gray,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    "Current Location",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = if(isUserOnCampus) BthTeal else Color.Gray
                                )
                                Text(
                                    if(isUserOnCampus) "Using GPS" else "Not available (Off Campus)",
                                    color = Color.Gray,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        Divider(color = LightBg, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }

                when {
                    isLoading -> {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    errorText != null -> {
                        item {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                Text(
                                    text = errorText ?: "Something went wrong.",
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = { loadRooms() }) {
                                    Text("Try again")
                                }
                            }
                        }
                    }

                    else -> {
                        items(filteredList) { location ->
                            LocationListItem(location = location, onClick = { onLocationSelected(location) })
                            Divider(color = LightBg, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LocationListItem(location: CampusLocation, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(40.dp).background(LightBg, CircleShape), contentAlignment = Alignment.Center) {
            val icon = when(location.type) {
                "Food" -> Icons.Rounded.Star
                "Exit" -> Icons.Rounded.ArrowBack
                "Amenity" -> Icons.Rounded.Info
                "Restroom" -> Icons.Rounded.Info
                else -> Icons.Rounded.Place
            }
            val tint = when(location.type) {
                "Exit" -> Color(0xFFD32F2F)
                "Food", "Amenity" -> Color(0xFFF57C00)
                else -> BthTeal
            }
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(location.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextDark)
            Text(location.description, color = Color.Gray, fontSize = 13.sp)
        }
        Spacer(modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, null, tint = Color.LightGray)
    }
}

@Composable
fun LocationInputRow(label: String, isPlaceholder: Boolean, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).clickable { onClick() }.padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Box(modifier = Modifier.width(32.dp), contentAlignment = Alignment.Center) { icon() }
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = label, color = if (isPlaceholder) Color.Gray else TextDark, fontWeight = if (isPlaceholder) FontWeight.Normal else FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (isPlaceholder) Icon(Icons.Rounded.Search, null, tint = BthTeal.copy(alpha = 0.5f))
    }
}
