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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.compose.ui.platform.LocalContext // IMPORTED
import androidx.compose.ui.res.stringResource   // IMPORTED
import com.example.campus360.R            // IMPORTED

private data class FavoriteRoom(
    val docId: String,
    val id: Int,
    val name: String,
    val type: String,
    val description: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onLocationClick: (Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    val db = remember { FirebaseFirestore.getInstance() }
    val context = LocalContext.current // Needed for non-UI string loading

    // Trigger to force refresh when items are removed
    var refreshTrigger by remember { mutableIntStateOf(0) }

    var loading by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    var favoriteList by remember { mutableStateOf<List<FavoriteRoom>>(emptyList()) }

    fun parseMockId(docId: String): Int {
        return docId.removePrefix("room_").toIntOrNull() ?: -1
    }

    fun refreshFavorites() {
        scope.launch {
            loading = true
            errorText = null
            try {
                val snap = db.collection("rooms")
                    .whereEqualTo("isFavorite", true)
                    .get()
                    .await()

                favoriteList = snap.documents.mapNotNull { doc ->
                    val name = doc.getString("name") ?: doc.id
                    val type = doc.getString("type") ?: ""
                    val description = doc.getString("description") ?: ""
                    val mockId = doc.getLong("mockId")?.toInt() ?: parseMockId(doc.id)

                    if (mockId == -1) return@mapNotNull null

                    FavoriteRoom(
                        docId = doc.id,
                        id = mockId,
                        name = name,
                        type = type,
                        description = description
                    )
                }
            } catch (e: Exception) {
                // FIX: context.getString
                errorText = e.message ?: context.getString(R.string.fav_error_load)
                favoriteList = emptyList()
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(refreshTrigger) {
        refreshFavorites()
    }

    // IMPORTANT: refresh whenever user returns to this tab/screen
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshFavorites()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // FIX: stringResource
                        Text(
                            text = stringResource(R.string.fav_title),
                            fontWeight = FontWeight.Bold
                        )
                        if (favoriteList.isNotEmpty() && !loading) {
                            // FIX: stringResource inside string template
                            Text(
                                text = "${favoriteList.size} ${stringResource(R.string.fav_count_suffix)}",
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            when {
                loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 24.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        CircularProgressIndicator()
                    }
                }

                errorText != null -> {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        // FIX: stringResource (reusing generic error from Home step)
                        text = errorText ?: stringResource(R.string.error_generic),
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { refreshTrigger++ }) {
                        // FIX: stringResource (reusing button text from Home step)
                        Text(stringResource(R.string.btn_try_again))
                    }
                }

                favoriteList.isEmpty() -> {
                    EmptyFavoritesView()
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(favoriteList, key = { it.docId }) { room ->
                            var isVisible by remember { mutableStateOf(true) }

                            AnimatedVisibility(
                                visible = isVisible,
                                exit = shrinkVertically(animationSpec = tween(300)) + fadeOut()
                            ) {
                                FavoriteRoomListItem(
                                    room = room,
                                    onClick = { onLocationClick(room.id) },
                                    onRemoveFavorite = {
                                        isVisible = false
                                        scope.launch {
                                            delay(300)
                                            try {
                                                db.collection("rooms")
                                                    .document(room.docId)
                                                    .update("isFavorite", false)
                                                    .await()
                                            } finally {
                                                refreshTrigger++
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteRoomListItem(
    room: FavoriteRoom,
    onClick: () -> Unit,
    onRemoveFavorite: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.name,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (room.type.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = room.type,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (room.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = room.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            }

            IconButton(onClick = onRemoveFavorite) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    // FIX: stringResource
                    contentDescription = stringResource(R.string.cd_remove_fav)
                )
            }
        }
    }
}

@Composable
fun EmptyFavoritesView() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 100.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.Star,
            contentDescription = null,
            modifier = Modifier.size(120.dp),
            tint = MaterialTheme.colorScheme.surfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            // FIX: stringResource
            text = stringResource(R.string.fav_empty_title),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            // FIX: stringResource
            text = stringResource(R.string.fav_empty_body),
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )
    }
}