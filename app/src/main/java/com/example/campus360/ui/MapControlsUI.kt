package com.example.campus360.ui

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campus360.data.MockData
import com.example.campus360.model.CampusLocation

@Composable
fun NavigationControls(
    startText: String,
    endText: String,
    // --- NEW: Receive the instruction text here ---
    currentInstruction: String,
    isNavigating: Boolean,
    isMinimized: Boolean,
    onStartSelected: (CampusLocation) -> Unit,
    onEndSelected: (CampusLocation) -> Unit,
    onClearClick: () -> Unit,
    onToggleMinimize: () -> Unit
) {
    // State to track if we are searching and for which field (Start or End)
    var activeSearchField by remember { mutableStateOf<String?>(null) }

    val CampusTeal = Color(0xFF00796B)
    val SurfaceColor = Color(0xFFFFFFFF)
    val InputBackground = Color(0xFFF3F4F6)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 16.dp, start = 16.dp, end = 16.dp),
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
                colors = CardDefaults.cardColors(containerColor = SurfaceColor),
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
                            modifier = Modifier.size(32.dp).background(InputBackground, CircleShape)
                        ) {
                            Icon(Icons.Rounded.Close, "Close", tint = Color.Gray, modifier = Modifier.size(20.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // INPUTS CONTAINER
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(InputBackground, RoundedCornerShape(12.dp))
                            .padding(8.dp)
                    ) {
                        // START POINT INPUT
                        LocationInputRow(
                            label = if (startText.contains("[")) "Start Point" else startText.removePrefix("Start: "),
                            isPlaceholder = startText.contains("["),
                            icon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(CampusTeal, CircleShape)
                                        .padding(2.dp)
                                        .background(Color.White, CircleShape)
                                )
                            },
                            onClick = { activeSearchField = "START" }
                        )

                        // DIVIDER
                        Row(modifier = Modifier.height(24.dp).padding(start = 22.dp)) {
                            Box(modifier = Modifier.width(2.dp).fillMaxHeight().background(Color.LightGray))
                        }

                        // END POINT INPUT
                        LocationInputRow(
                            label = if (endText.contains("[")) "Destination" else endText.removePrefix("End: "),
                            isPlaceholder = endText.contains("["),
                            icon = {
                                Icon(Icons.Rounded.LocationOn, null, tint = Color(0xFFD32F2F), modifier = Modifier.size(20.dp))
                            },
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
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut()
        ) {
            SearchOverlay(
                title = if (activeSearchField == "START") "Choose Start Point" else "Choose Destination",
                onClose = { activeSearchField = null },
                onLocationSelected = { location ->
                    if (activeSearchField == "START") onStartSelected(location)
                    else onEndSelected(location)
                    activeSearchField = null
                }
            )
        }

        // --- 3. ACTIVE NAVIGATION CARD (UPDATED WITH INSTRUCTIONS) ---
        AnimatedVisibility(
            visible = isNavigating,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CampusTeal),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Top Row: Big Arrow & Instruction
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Direction Icon
                        Icon(
                            imageVector = Icons.Rounded.ArrowForward, // Placeholder for turn icon
                            contentDescription = "Direction",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))

                        // Text Column
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentInstruction, // Displays "Turn Left", "Go Straight", etc.
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            )
                            Text(
                                text = "Then: ${endText.removePrefix("End: ")}",
                                color = Color(0xB3FFFFFF),
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Stop Button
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
                containerColor = CampusTeal,
                contentColor = Color.White
            ) {
                Icon(Icons.Rounded.Menu, "Menu")
            }
        }
    }
}

// --- SEARCH SCREEN COMPONENT ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchOverlay(
    title: String,
    onClose: () -> Unit,
    onLocationSelected: (CampusLocation) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val allLocations = MockData.locationList

    val filteredList = if (searchQuery.isEmpty()) allLocations else {
        allLocations.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                    it.type.contains(searchQuery, ignoreCase = true)
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = Modifier.fillMaxWidth().fillMaxHeight(0.8f)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.ArrowBack, "Back")
                }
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
                    focusedContainerColor = Color(0xFFF3F4F6),
                    unfocusedContainerColor = Color(0xFFF3F4F6),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.Gray) },
                singleLine = true
            )

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filteredList) { location ->
                    ListItem(
                        modifier = Modifier.clickable { onLocationSelected(location) },
                        headlineContent = { Text(location.name, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text(location.description, color = Color.Gray) },
                        leadingContent = {
                            val icon = when(location.type) {
                                "Food" -> Icons.Rounded.ShoppingCart
                                "Exit" -> Icons.Rounded.ExitToApp
                                "Amenity" -> Icons.Rounded.Info
                                else -> Icons.Rounded.Place
                            }
                            Icon(icon, null, tint = Color(0xFF00796B))
                        }
                    )
                    Divider(color = Color(0xFFEEEEEE))
                }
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