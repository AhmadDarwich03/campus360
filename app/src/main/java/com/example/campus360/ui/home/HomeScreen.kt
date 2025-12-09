package com.example.campus360.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(
    onNavigateToSearch: () -> Unit,
    onNavigateToMap: (String) -> Unit // <--- NEW: Logic to handle map clicks
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Campus360 – Home",
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // 1. Search Button
        Button(
            onClick = onNavigateToSearch,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Go to Search")
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Select a Floor Plan:",
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // 2. Map Buttons (These send the exact names to MapScreen.kt)

        // Hus H - Floor 2
        Button(
            onClick = { onNavigateToMap("Hus H Floor 2") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            Text("View Hus H - Floor 2")
        }

        // Hus J - Floor 1
        Button(
            onClick = { onNavigateToMap("Hus J Floor 1") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            Text("View Hus J - Floor 1")
        }

        // Hus J - Floor 3
        Button(
            onClick = { onNavigateToMap("Hus J Floor 3") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("View Hus J - Floor 3")
        }
    }
}