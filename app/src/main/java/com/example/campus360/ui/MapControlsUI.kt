package com.example.campus360.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.campus360.model.CampusLocation
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// --- SHARED ENUM (Required for MapFragment) ---
enum class FilterCategory { ROOMS, EXITS, TOILETS, CAFE, DINING, HALLWAY, STAFF }

private val BthTeal = Color(0xFF00796B)
private val BthDarkTeal = Color(0xFF004D40)
private val LightBg = Color(0xFFF3F4F6)

@Composable
fun NavigationControls(
    isIndoor: Boolean,
    startText: String,
    endText: String,
    currentInstruction: String,
    isNavigating: Boolean,
    isMinimized: Boolean,
    isUserOnCampus: Boolean,
    activeFilters: Set<FilterCategory>,
    onFiltersChanged: (Set<FilterCategory>) -> Unit,
    onStartSelected: (CampusLocation) -> Unit,
    onEndSelected: (CampusLocation) -> Unit,
    onUseMyLocation: () -> Unit,
    onClearClick: () -> Unit,
    onToggleMinimize: () -> Unit,
    onToggleMapMode: () -> Unit
) {
    var activeSearchField by remember { mutableStateOf<String?>(null) }
    var showFilterDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter
    ) {

        // --- 1. MAIN CARD (SETUP MODE) ---
        AnimatedVisibility(
            visible = !isMinimized && !isNavigating && activeSearchField == null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Find your way",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1F2937)
                        )
                        IconButton(
                            onClick = onToggleMinimize,
                            modifier = Modifier.size(32.dp).background(LightBg, CircleShape)
                        ) {
                            Icon(Icons.Rounded.Close, "Close", tint = Color.Gray, modifier = Modifier.size(20.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // INPUTS CONTAINER
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(LightBg, RoundedCornerShape(12.dp))
                            .padding(8.dp)
                    ) {
                        LocationInputRow(
                            label = if (startText.contains("[")) "Start Point" else startText.removePrefix("Start: "),
                            isPlaceholder = startText.contains("["),
                            icon = { Box(modifier = Modifier.size(12.dp).background(BthTeal, CircleShape).padding(2.dp).background(Color.White, CircleShape)) },
                            onClick = { activeSearchField = "START" }
                        )

                        Row(modifier = Modifier.height(24.dp).padding(start = 22.dp)) {
                            Box(modifier = Modifier.width(2.dp).fillMaxHeight().background(Color.LightGray))
                        }

                        LocationInputRow(
                            label = if (endText.contains("[")) "Destination" else endText.removePrefix("End: "),
                            isPlaceholder = endText.contains("["),
                            icon = { Icon(Icons.Rounded.LocationOn, null, tint = Color(0xFFD32F2F), modifier = Modifier.size(20.dp)) },
                            onClick = { activeSearchField = "END" }
                        )
                    }

                    if (!startText.contains("[") || !endText.contains("[")) {
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(onClick = onClearClick, modifier = Modifier.fillMaxWidth()) {
                            Text("Clear Selection", color = Color.Gray)
                        }
                    }
                }
            }
        }

        // --- 2. SEARCH OVERLAY ---
        AnimatedVisibility(
            visible = activeSearchField != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            SearchOverlay(
                title = if (activeSearchField == "START") "Choose Start Point" else "Choose Destination",
                isStartField = activeSearchField == "START",
                isUserOnCampus = isUserOnCampus,
                activeFilters = activeFilters,
                onClose = { activeSearchField = null },
                onUseMyLocation = { onUseMyLocation(); activeSearchField = null },
                onLocationSelected = { location ->
                    if (activeSearchField == "START") onStartSelected(location) else onEndSelected(location)
                    activeSearchField = null
                }
            )
        }

        // --- 3. ACTIVE NAVIGATION CARD ---
        AnimatedVisibility(
            visible = isNavigating,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BthTeal),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ArrowForward, "Direction", tint = Color.White, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(currentInstruction, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("Then: ${endText.removePrefix("End: ")}", color = Color(0xB3FFFFFF), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onClearClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFFD32F2F)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Stop Navigation", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // --- 4. MINIMIZED BUTTON ---
        AnimatedVisibility(
            visible = isMinimized && !isNavigating && activeSearchField == null,
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            FloatingActionButton(
                onClick = onToggleMinimize,
                containerColor = BthTeal,
                contentColor = Color.White
            ) {
                Icon(Icons.Rounded.Menu, "Menu")
            }
        }

        // --- 5. FLOATING BUTTONS (TOGGLE MAP & FILTER) ---
        // Only show these when NOT searching
        if (activeSearchField == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // TOGGLE INDOOR/OUTDOOR BUTTON
                    ExtendedFloatingActionButton(
                        onClick = onToggleMapMode,
                        containerColor = BthTeal,
                        contentColor = Color.White,
                        icon = { Icon(if(isIndoor) Icons.Rounded.Map else Icons.Rounded.Apartment, null) },
                        text = { Text(if(isIndoor) "Show Outdoor" else "Show Indoor") },
                        modifier = Modifier.padding(start = 8.dp)
                    )

                    // FILTER BUTTON
                    FloatingActionButton(
                        onClick = { showFilterDialog = true },
                        containerColor = BthTeal,
                        contentColor = Color.White,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Rounded.FilterList, "Filter")
                    }
                }
            }
        }

        // --- 6. FILTER DIALOG ---
        if (showFilterDialog) {
            FilterOptionsDialog(
                currentFilters = activeFilters,
                onApply = { newFilters ->
                    onFiltersChanged(newFilters)
                    showFilterDialog = false
                },
                onDismiss = { showFilterDialog = false }
            )
        }
    }
}

// --- HELPERS ---
fun classifyLocation(type: String, name: String): FilterCategory {
    val t = type.lowercase(); val n = name.lowercase()
    return when {
        t == "exit" || "exit" in n -> FilterCategory.EXITS
        t == "restroom" || "toilet" in n -> FilterCategory.TOILETS
        t == "food" || "cafe" in n -> FilterCategory.CAFE
        n.contains("hallway") -> FilterCategory.HALLWAY
        n.contains("staff") -> FilterCategory.STAFF
        else -> FilterCategory.ROOMS
    }
}

// --- SEARCH OVERLAY ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchOverlay(
    title: String,
    isStartField: Boolean,
    isUserOnCampus: Boolean,
    activeFilters: Set<FilterCategory>,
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

    fun parseId(docId: String) = docId.removePrefix("room_").toIntOrNull() ?: -1

    LaunchedEffect(Unit) {
        scope.launch {
            isLoading = true
            try {
                val snap = db.collection("rooms").get().await()
                allLocations = snap.documents.mapNotNull { doc ->
                    val name = doc.getString("name") ?: doc.id
                    val type = doc.getString("type") ?: ""
                    val description = doc.getString("description") ?: ""
                    val isFav = doc.getBoolean("isFavorite") ?: false
                    val lat = doc.getDouble("latitude") ?: 0.0
                    val lng = doc.getDouble("longitude") ?: 0.0
                    val id = doc.getLong("mockId")?.toInt() ?: parseId(doc.id)

                    if (lat != 0.0 && lng != 0.0) {
                        val finalId = if (id == -1) name.hashCode() else id

                        // --- FIX: USE NAMED ARGUMENTS ---
                        CampusLocation(
                            id = finalId,
                            name = name,
                            type = type,
                            description = description,
                            latitude = lat,
                            longitude = lng,
                            isFavorite = isFav
                        )
                    } else null
                }
            } catch (_: Exception) {} finally { isLoading = false }
        }
    }

    val filteredList = allLocations.filter {
        val matchesSearch = if (searchQuery.isEmpty()) true else {
            it.name.contains(searchQuery, ignoreCase = true) || it.type.contains(searchQuery, ignoreCase = true)
        }
        val category = classifyLocation(it.type, it.name)
        matchesSearch && activeFilters.contains(category)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = Modifier.fillMaxWidth().fillMaxHeight(0.85f).padding(top = 16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Rounded.ArrowBack, "Back") }
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }

            TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search room, coffee, etc...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp)),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = LightBg,
                    unfocusedContainerColor = LightBg,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.Gray) },
                singleLine = true
            )

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                if (isStartField && searchQuery.isEmpty()) {
                    item {
                        ListItem(
                            modifier = Modifier.clickable { if (isUserOnCampus) onUseMyLocation() else Toast.makeText(context, "Go to school first", Toast.LENGTH_SHORT).show() },
                            headlineContent = { Text("Use Current Location", fontWeight = FontWeight.Bold, color = BthTeal) },
                            leadingContent = { Icon(Icons.Rounded.MyLocation, null, tint = BthTeal) }
                        )
                        Divider(color = Color(0xFFEEEEEE))
                    }
                }

                if (isLoading) item { Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                else items(filteredList) { location ->
                    ListItem(
                        modifier = Modifier.clickable { onLocationSelected(location) },
                        headlineContent = { Text(location.name, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text(location.description, color = Color.Gray) },
                        leadingContent = {
                            val icon = when(location.type) {
                                "Food" -> Icons.Rounded.Star
                                "Exit" -> Icons.Rounded.ArrowBack
                                "Amenity" -> Icons.Rounded.Info
                                else -> Icons.Rounded.Place
                            }
                            Icon(icon, null, tint = BthTeal)
                        }
                    )
                    Divider(color = Color(0xFFEEEEEE))
                }
            }
        }
    }
}

@Composable
fun FilterOptionsDialog(currentFilters: Set<FilterCategory>, onApply: (Set<FilterCategory>) -> Unit, onDismiss: () -> Unit) {
    val tempFilters = remember { mutableStateListOf(*currentFilters.toTypedArray()) }
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.padding(16.dp)) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Filter Map", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BthTeal)
                Spacer(modifier = Modifier.height(16.dp))
                FilterCategory.values().forEach { category ->
                    Row(modifier = Modifier.fillMaxWidth().clickable { if (tempFilters.contains(category)) tempFilters.remove(category) else tempFilters.add(category) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = tempFilters.contains(category), onCheckedChange = { if (it) tempFilters.add(category) else tempFilters.remove(category) }, colors = CheckboxDefaults.colors(checkedColor = BthTeal))
                        Text(category.name.lowercase().replaceFirstChar { it.uppercase() })
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { onApply(tempFilters.toSet()) }, colors = ButtonDefaults.buttonColors(containerColor = BthTeal), modifier = Modifier.fillMaxWidth()) { Text("Apply") }
            }
        }
    }
}

@Composable
fun LocationInputRow(label: String, isPlaceholder: Boolean, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Box(modifier = Modifier.width(24.dp), contentAlignment = Alignment.Center) { icon() }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = if (isPlaceholder) Color(0xFF9CA3AF) else Color(0xFF1F2937),
            fontWeight = if (isPlaceholder) FontWeight.Normal else FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        if (isPlaceholder) Icon(Icons.Rounded.Search, null, tint = Color(0xFF9CA3AF))
    }
}