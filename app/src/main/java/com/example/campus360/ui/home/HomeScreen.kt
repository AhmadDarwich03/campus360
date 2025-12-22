package com.example.campus360.ui.home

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campus360.data.MockData
import com.example.campus360.model.CampusLocation

@Composable
fun HomeScreen(
    onNavigateToSearch: () -> Unit,
    onLocationClick: (Int) -> Unit
) {
    // This state acts as a "pulse" to tell the screen to redraw when data changes
    var refreshTrigger by remember { mutableIntStateOf(0) }

    // Re-sort the list whenever the trigger changes
    val locations = remember(refreshTrigger) {
        MockData.locationList.sortedByDescending { it.isFavorite }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // 1. Search Bar
        SearchTrigger(onClick = onNavigateToSearch)

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Use My Location Button
        Button(
            onClick = { /* Future GPS Logic */ },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("USE MY LOCATION", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            "Popular Places",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // 3. List of Rooms
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            items(locations, key = { it.id }) { location ->
                LocationListItem(
                    location = location,
                    // FIX: Pass the favorite status explicitly so the UI notices the change
                    isFavorite = location.isFavorite,
                    onClick = { onLocationClick(location.id) },
                    onFavoriteToggle = {
                        // 1. Update the data
                        location.isFavorite = !location.isFavorite
                        // 2. Fire the trigger to refresh the UI immediately
                        refreshTrigger++
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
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
            contentDescription = "Search",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "Search rooms or POIs...",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 16.sp
        )
    }
}

@Composable
fun LocationListItem(
    location: CampusLocation,
    isFavorite: Boolean, // <--- New parameter to force updates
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
            // Left Side: Text Info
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

            // Right Side: Favorite Star
            IconButton(onClick = { onFavoriteToggle() }) {
                Icon(
                    // Use the 'isFavorite' parameter we passed in, NOT 'location.isFavorite' directly
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.Star,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}