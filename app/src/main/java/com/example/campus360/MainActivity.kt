package com.example.campus360

import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.ComposeView
import com.example.campus360.ui.MapFragment
import com.example.campus360.ui.favorites.FavoritesScreen
import com.example.campus360.ui.home.HomeScreen
import com.example.campus360.ui.home.LocationDetailScreen
import com.example.campus360.ui.search.SearchScreen
import com.example.campus360.ui.settings.SettingsScreen
import com.example.campus360.ui.theme.Campus360Theme
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView
    private lateinit var homeContainer: LinearLayout
    private lateinit var mapsWrapper: FrameLayout
    private var mapFragment: MapFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 1. SETUP VIEWS
        homeContainer = findViewById(R.id.home_container)
        mapsWrapper = findViewById(R.id.maps_wrapper)
        bottomNav = findViewById(R.id.bottom_navigation)

        // 2. SETUP MAP FRAGMENT
        if (savedInstanceState == null) {
            mapFragment = MapFragment()
            supportFragmentManager.beginTransaction()
                .replace(R.id.maps_wrapper, mapFragment!!)
                .commit()
        } else {
            mapFragment = supportFragmentManager.findFragmentById(R.id.maps_wrapper) as? MapFragment
        }

        // 3. COMPOSE CONTENT (Home, Favorites, Settings)
        val composeView = ComposeView(this).apply {
            setContent {
                Campus360Theme {
                    // We use this state to switch CONTENT inside the home_container
                    var currentScreen by rememberSaveable { mutableStateOf("home") }
                    var selectedLocationId by rememberSaveable { mutableIntStateOf(0) }

                    // Dark Mode Helper
                    val isDark = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES

                    // EXPOSE A FUNCTION TO CHANGE SCREENS (For BottomNav to call)
                    // We store this in a "SideEffect" or just rely on the variable being updated
                    // by the "bottomNav" listener below.
                    // Actually, we can just observe a variable that we update from outside.
                    // But simpler: We let THIS block control the content based on 'currentScreen'.

                    // We need a way for the BottomNav (outside) to update 'currentScreen' (inside).
                    // The easiest way in Hybrid is to use a mutable state holder defined here,
                    // but updated via a public function or shared ViewModel.
                    // HOWEVER, for simplicity, we will keep the navigation logic INSIDE Compose
                    // for the "screens", and let the Activity switch the "Containers".

                    // Let's pass 'currentScreen' state to a global holder or handle it here.
                    // A cleaner trick for Hybrid:
                    // Use a ViewModel, OR simply define the navigation logic here.

                    // We need to sync the Activity Tabs with this Compose State.
                    // We will do that by exposing a callback or using a shared object.
                    // For now, let's keep it simple:

                    LaunchedEffect(Unit) {
                        // This block runs once. We can set up a listener here if needed.
                    }

                    // RENDER CONTENT
                    when (currentScreen) {
                        "home" -> HomeScreen(
                            onNavigateToSearch = { currentScreen = "search" },
                            onLocationClick = { id ->
                                selectedLocationId = id
                                currentScreen = "detail"
                            }
                        )
                        "search" -> SearchScreen(
                            onNavigateBack = { currentScreen = "home" },
                            onLocationClick = { id ->
                                selectedLocationId = id
                                currentScreen = "detail"
                            }
                        )
                        "favorites" -> FavoritesScreen(
                            onLocationClick = { id ->
                                selectedLocationId = id
                                currentScreen = "detail"
                            }
                        )
                        "settings" -> SettingsScreen(
                            isDarkTheme = isDark,
                            onThemeChanged = { enableDark ->
                                val mode = if (enableDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
                                AppCompatDelegate.setDefaultNightMode(mode)
                            },
                            onLanguageChanged = {}
                        )
                        "detail" -> LocationDetailScreen(
                            locationId = selectedLocationId,
                            onNavigateBack = { currentScreen = "home" },
                            onStartNavigation = { roomName ->
                                // Switch to Map Tab Programmatically
                                switchToMapTab()
                                mapFragment?.startNavigationTo(roomName)
                            }
                        )
                    }

                    // SYNC: Listen to BottomNav clicks
                    DisposableEffect(bottomNav) {
                        val listener = BottomNavigationView.OnNavigationItemSelectedListener { item ->
                            when (item.itemId) {
                                R.id.nav_home -> {
                                    currentScreen = "home"
                                    showView(homeContainer)
                                    true
                                }
                                R.id.nav_map -> {
                                    // Don't change Compose screen, just hide container
                                    showView(mapsWrapper)
                                    true
                                }
                                R.id.nav_saved -> {
                                    currentScreen = "favorites"
                                    showView(homeContainer)
                                    true
                                }
                                R.id.nav_settings -> {
                                    currentScreen = "settings"
                                    showView(homeContainer)
                                    true
                                }
                                else -> false
                            }
                        }
                        bottomNav.setOnItemSelectedListener(listener)
                        onDispose { bottomNav.setOnItemSelectedListener(null) }
                    }
                }
            }
        }

        homeContainer.removeAllViews()
        homeContainer.addView(composeView)
    }

    private fun showView(viewToShow: View) {
        homeContainer.visibility = View.GONE
        mapsWrapper.visibility = View.GONE
        viewToShow.visibility = View.VISIBLE
    }

    private fun switchToMapTab() {
        runOnUiThread {
            bottomNav.selectedItemId = R.id.nav_map
        }
    }
}