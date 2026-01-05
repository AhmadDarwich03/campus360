package com.example.campus360.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.compose.ui.res.stringResource // IMPORTED
import com.example.campus360.R          // IMPORTED

// --- Local Data Models ---
private data class SearchLocation(
    val id: Int,
    val name: String,
    val type: String,
    val description: String
)

// --- Filter Definitions ---
private enum class SearchFilterCategory { ROOMS, EXITS, TOILETS, CAFE, DINING, HALLWAY, STAFF }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onNavigateBack: () -> Unit,
    onLocationClick: (Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    val db = remember { FirebaseFirestore.getInstance() }

    var searchQuery by remember { mutableStateOf("") }
    var showFilterDialog by remember { mutableStateOf(false) }

    // Default: All filters active
    var activeFilters by remember { mutableStateOf(SearchFilterCategory.values().toSet()) }

    // Firestore data state
    var loading by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var allLocations by remember { mutableStateOf<List<SearchLocation>>(emptyList()) }

    fun parseIdFromDoc(docId: String): Int {
        return docId.removePrefix("room_").toIntOrNull() ?: -1
    }

    fun loadRooms() {
        scope.launch {
            loading = true
            errorText = null
            try {
                val snap = db.collection("rooms").get().await()
                allLocations = snap.documents.mapNotNull { doc ->
                    val name = doc.getString("name") ?: doc.id
                    val type = doc.getString("type") ?: ""
                    val description = doc.getString("description") ?: ""

                    val id = doc.getLong("mockId")?.toInt() ?: parseIdFromDoc(doc.id)
                    if (id == -1) return@mapNotNull null

                    SearchLocation(
                        id = id,
                        name = name,
                        type = type,
                        description = description
                    )
                }
            } catch (e: Exception) {
                // Keep generic error or use string resource if you added one for "Load failed"
                errorText = e.message ?: "Failed to load rooms."
                allLocations = emptyList()
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadRooms()
    }

    // --- FILTER LOGIC ---
    val filteredList = remember(searchQuery, allLocations, activeFilters) {
        allLocations.filter { location ->
            // 1. Text Match
            val matchesText = if (searchQuery.isBlank()) true else {
                location.name.contains(searchQuery, ignoreCase = true) ||
                        location.type.contains(searchQuery, ignoreCase = true)
            }

            // 2. Category Match
            val category = classifySearchLocation(location.type, location.name)
            val matchesCategory = activeFilters.contains(category)

            matchesText && matchesCategory
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // 1. Search Bar Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Back Button
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    // FIX: stringResource
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Text Input Field
            TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    // FIX: stringResource
                    Text(stringResource(R.string.search_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp)),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                Icons.Default.Close,
                                // FIX: stringResource
                                contentDescription = stringResource(R.string.cd_clear_search),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Filter Button
            IconButton(
                onClick = { showFilterDialog = true },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (activeFilters.size < SearchFilterCategory.values().size) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (activeFilters.size < SearchFilterCategory.values().size) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                // FIX: stringResource
                Icon(Icons.Default.FilterList, stringResource(R.string.cd_filter))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Content Area
        when {
            loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    CircularProgressIndicator()
                }
            }

            errorText != null -> {
                Text(
                    // FIX: stringResource reuse generic error
                    text = errorText ?: stringResource(R.string.error_generic),
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = { loadRooms() }) {
                    // FIX: stringResource reuse try again
                    Text(stringResource(R.string.btn_try_again))
                }
            }

            filteredList.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Text(
                        // FIX: stringResource
                        text = stringResource(R.string.no_results),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(top = 32.dp)
                    )
                }
            }

            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filteredList, key = { it.id }) { location ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLocationClick(location.id) }
                                .padding(vertical = 12.dp, horizontal = 8.dp)
                        ) {
                            Text(
                                text = location.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${location.type} • ${location.description}",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        // 3. Filter Dialog Popup
        if (showFilterDialog) {
            SearchFilterDialog(
                currentFilters = activeFilters,
                onApply = {
                    activeFilters = it
                    showFilterDialog = false
                },
                onDismiss = { showFilterDialog = false }
            )
        }
    }
}

// --- HELPER: Classify Location ---
private fun classifySearchLocation(type: String, name: String): SearchFilterCategory {
    val t = type.lowercase()
    val n = name.lowercase()
    return when {
        t == "exit" || "exit" in n -> SearchFilterCategory.EXITS
        t == "restroom" || "toilet" in n || "wc" in n -> SearchFilterCategory.TOILETS
        t == "food" || "cafe" in n || "dining" in n -> SearchFilterCategory.CAFE
        n.contains("hallway") || n.contains("corridor") -> SearchFilterCategory.HALLWAY
        n.contains("staff") -> SearchFilterCategory.STAFF
        else -> SearchFilterCategory.ROOMS
    }
}

// Helper to get string ID for enum
private fun getFilterLabel(category: SearchFilterCategory): Int {
    return when(category) {
        SearchFilterCategory.ROOMS -> R.string.cat_rooms
        SearchFilterCategory.EXITS -> R.string.cat_exits
        SearchFilterCategory.TOILETS -> R.string.cat_toilets
        SearchFilterCategory.CAFE -> R.string.cat_cafe
        SearchFilterCategory.DINING -> R.string.cat_dining
        SearchFilterCategory.HALLWAY -> R.string.cat_hallway
        SearchFilterCategory.STAFF -> R.string.cat_staff
    }
}

// --- FILTER DIALOG UI ---
@Composable
private fun SearchFilterDialog(
    currentFilters: Set<SearchFilterCategory>,
    onApply: (Set<SearchFilterCategory>) -> Unit,
    onDismiss: () -> Unit
) {
    val tempFilters = remember { mutableStateListOf(*currentFilters.toTypedArray()) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    // FIX: stringResource
                    text = stringResource(R.string.filter_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(16.dp))

                SearchFilterCategory.values().forEach { category ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (tempFilters.contains(category)) tempFilters.remove(category)
                                else tempFilters.add(category)
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        Checkbox(
                            checked = tempFilters.contains(category),
                            onCheckedChange = { checked ->
                                if (checked) tempFilters.add(category) else tempFilters.remove(category)
                            },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            // FIX: Translate enum dynamically
                            text = stringResource(getFilterLabel(category)),
                            fontSize = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss) {
                        // FIX: stringResource reuse cancel
                        Text(stringResource(R.string.btn_cancel), color = MaterialTheme.colorScheme.outline)
                    }
                    Button(onClick = { onApply(tempFilters.toSet()) }) {
                        // FIX: stringResource
                        Text(stringResource(R.string.btn_apply_filters))
                    }
                }
            }
        }
    }
}