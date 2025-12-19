package com.example.campus360.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NavigationControls(
    startText: String,
    endText: String,
    isNavigating: Boolean,
    isMinimized: Boolean,
    onStartClick: () -> Unit,
    onEndClick: () -> Unit,
    onClearClick: () -> Unit,
    onToggleMinimize: () -> Unit
) {
    val CampusTeal = Color(0xFF00796B)
    val LightGray = Color(0xFFF5F5F5)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 48.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {

        // 1. MAIN MENU CARD
        AnimatedVisibility(
            visible = !isMinimized,
            enter = slideInHorizontally(),
            exit = slideOutHorizontally()
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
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
                            text = if (isNavigating) "Navigating..." else "Campus Navigation",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = CampusTeal
                        )
                        Row {
                            // Minimize Button
                            IconButton(onClick = onToggleMinimize, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Minimize", tint = Color.Gray)
                            }
                            // Clear Button (if not navigating)
                            if (!isNavigating) {
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(onClick = onClearClick) {
                                    Text("Clear", color = Color.Gray)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    // Start Input
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(LightGray)
                            .clickable { onStartClick() }
                            .padding(12.dp)
                    ) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(CampusTeal))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (startText.contains("[")) "Choose Start Point" else startText.removePrefix("Start: "),
                            color = if (startText.contains("[")) Color.Gray else Color.Black,
                            fontSize = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    // End Input
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(LightGray)
                            .clickable { onEndClick() }
                            .padding(12.dp)
                    ) {
                        Icon(Icons.Default.Place, contentDescription = null, tint = Color.Red, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (endText.contains("[")) "Choose Destination" else endText.removePrefix("End: "),
                            color = if (endText.contains("[")) Color.Gray else Color.Black,
                            fontSize = 16.sp
                        )
                    }

                    // Stop Button
                    if (isNavigating) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onClearClick,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Stop Navigation")
                        }
                    }
                }
            }
        }

        // 2. MINIMIZED SIDE BUTTON
        AnimatedVisibility(
            visible = isMinimized,
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            Card(
                shape = RoundedCornerShape(50),
                colors = CardDefaults.cardColors(containerColor = CampusTeal),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .wrapContentSize()
                    .clickable { onToggleMinimize() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Menu",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}