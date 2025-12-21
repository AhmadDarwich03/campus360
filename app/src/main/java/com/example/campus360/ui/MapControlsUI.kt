package com.example.campus360.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    // Custom Colors
    val CampusTeal = Color(0xFF00796B)
    val SurfaceColor = Color(0xFFFFFFFF)
    val InputBackground = Color(0xFFF3F4F6)
    val TextPrimary = Color(0xFF1F2937)
    val TextSecondary = Color(0xFF6B7280)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 16.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {

        // 1. MAIN CARD (SETUP MODE)
        AnimatedVisibility(
            visible = !isMinimized && !isNavigating,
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
                            color = TextPrimary
                        )
                        IconButton(
                            onClick = onToggleMinimize,
                            modifier = Modifier.size(32.dp).background(InputBackground, CircleShape)
                        ) {
                            Icon(Icons.Rounded.Close, "Close", tint = TextSecondary, modifier = Modifier.size(20.dp))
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
                        // START POINT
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
                            onClick = onStartClick
                        )

                        // DIVIDER WITH DOTS
                        Row(modifier = Modifier.height(24.dp).padding(start = 22.dp)) {
                            Box(modifier = Modifier.width(2.dp).fillMaxHeight().background(Color.LightGray))
                        }

                        // END POINT
                        LocationInputRow(
                            label = if (endText.contains("[")) "Destination" else endText.removePrefix("End: "),
                            isPlaceholder = endText.contains("["),
                            icon = {
                                Icon(Icons.Rounded.LocationOn, null, tint = Color(0xFFD32F2F), modifier = Modifier.size(20.dp))
                            },
                            onClick = onEndClick
                        )
                    }

                    // Action Buttons
                    if (!startText.contains("[") && !endText.contains("[")) {
                        Spacer(modifier = Modifier.height(16.dp))
                        // Note: The actual logic handles "Navigation Started" automatically
                        // but we could add a "Swap" or "History" button here later.
                        Text(
                            text = "Route calculated automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = CampusTeal,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    } else if (startText.contains("[") || endText.contains("[")) {
                        // Optional: Recent/Favorites could go here
                    }

                    if (!startText.contains("[") || !endText.contains("[")) {
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(
                            onClick = onClearClick,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Clear Selection", color = TextSecondary)
                        }
                    }
                }
            }
        }

        // 2. ACTIVE NAVIGATION CARD (Compact Mode)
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
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Navigating to", color = Color(0xB3FFFFFF), fontSize = 12.sp)
                        Text(
                            text = endText.removePrefix("End: "),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onClearClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFFD32F2F)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Exit", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. MINIMIZED PILL (Only when minimized AND not navigating)
        AnimatedVisibility(
            visible = isMinimized && !isNavigating,
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            FloatingActionButton(
                onClick = onToggleMinimize,
                containerColor = CampusTeal,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Menu")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Search", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// --- HELPER COMPONENT FOR INPUT ROWS ---
@Composable
fun LocationInputRow(
    label: String,
    isPlaceholder: Boolean,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Box(modifier = Modifier.width(24.dp), contentAlignment = Alignment.Center) {
            icon()
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = if (isPlaceholder) Color(0xFF9CA3AF) else Color(0xFF1F2937),
            fontWeight = if (isPlaceholder) FontWeight.Normal else FontWeight.SemiBold,
            fontSize = 16.sp,
            modifier = Modifier.weight(1f)
        )
        if (isPlaceholder) {
            Icon(Icons.Rounded.Search, null, tint = Color(0xFF9CA3AF), modifier = Modifier.size(20.dp))
        }
    }
}