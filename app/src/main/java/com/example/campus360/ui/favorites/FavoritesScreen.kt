package com.example.campus360.ui.favorites

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campus360.data.MockData
import com.example.campus360.ui.home.LocationListItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onLocationClick: (Int) -> Unit
) {
    // Trigger to force refresh when items are removed
    var refreshTrigger by remember { mutableIntStateOf(0) }

    // Get the list of favorites
    val favoriteList = remember(refreshTrigger) {
        MockData.locationList.filter { it.isFavorite }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "My Saved Places",
                            fontWeight = FontWeight.Bold
                        )
                        if (favoriteList.isNotEmpty()) {
                            Text(
                                text = "${favoriteList.size} Saved",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->

        // --- CONTENT AREA ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            if (favoriteList.isEmpty()) {
                // --- STYLIZED EMPTY STATE ---
                EmptyFavoritesView()
            } else {
                // --- FAVORITES LIST ---
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(favoriteList, key = { it.id }) { location ->
                        // Wrap in AnimatedVisibility for smooth removal
                        var isVisible by remember { mutableStateOf(true) }

                        AnimatedVisibility(
                            visible = isVisible,
                            exit = shrinkVertically(animationSpec = tween(300)) + fadeOut()
                        ) {
                            LocationListItem(
                                location = location,
                                isFavorite = true, // It's always true in this list
                                onClick = { onLocationClick(location.id) },
                                onFavoriteToggle = {
                                    // 1. Start animation
                                    isVisible = false
                                    // 2. Delay actual data update slightly so animation plays
                                    location.isFavorite = false
                                    // (In a real app, you'd verify removal after anim finishes)
                                    // For now, we rely on the trigger update
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyFavoritesView() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 100.dp), // Push content up slightly
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Big Faded Star Icon
        Icon(
            imageVector = Icons.Outlined.Star,
            contentDescription = null,
            modifier = Modifier.size(120.dp),
            tint = MaterialTheme.colorScheme.surfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "No Favorites Yet",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Browse rooms and click the star icon\nto save them for quick access.",
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )
    }
}