package com.example.campus360

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campus360.ui.AuthViewModel
import com.example.campus360.ui.MapFragment
import com.example.campus360.ui.auth.LoginScreen
import com.example.campus360.ui.bookings.MyBookingsScreen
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

        // 3. COMPOSE CONTENT
        val composeView = ComposeView(this).apply {
            setContent {
                Campus360Theme {
                    val authViewModel: AuthViewModel = viewModel()
                    val currentUser by authViewModel.user.collectAsState()

                    // We use this state to switch CONTENT inside the home_container
                    var currentScreen by rememberSaveable { mutableStateOf("home") }
                    var screenAfterLogin by rememberSaveable { mutableStateOf("home") }
                    var selectedLocationId by rememberSaveable { mutableIntStateOf(0) }

                    // Auto-navigate if logged in (optional safety check)
                    LaunchedEffect(currentUser) {
                        if (currentUser != null && currentScreen == "login") {
                            currentScreen = screenAfterLogin
                        }
                    }

                    // Dark Mode Helper
                    val isDark = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES

                    // RENDER CONTENT
                    when (currentScreen) {

                        "bookings" -> MyBookingsScreen(
                            currentUserId = currentUser?.uid,
                            onNavigateBack = { currentScreen = "settings" }
                        )

                        "login" -> LoginScreen(
                            onLoginSuccess = { currentScreen = screenAfterLogin },
                            viewModel = authViewModel
                        )
                        "home" -> HomeScreen(
                            onNavigateToSearch = { currentScreen = "search" },
                            onLocationClick = { id ->
                                selectedLocationId = id
                                currentScreen = "detail"
                            },
                            // --- NEW: Handle "Use My Location" click ---
                            onUseMyLocation = {
                                switchToMapTab()
                                mapFragment?.checkAndZoomToUser()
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

                            // --- THIS IS THE NEW PART ---
                            onLanguageChanged = { langCode ->
                                // This tells Android to restart the app in the new language
                                val localeList = LocaleListCompat.forLanguageTags(langCode)
                                AppCompatDelegate.setApplicationLocales(localeList)
                            },
                            // ----------------------------

                            currentUserEmail = currentUser?.email,
                            currentUserId = currentUser?.uid,
                            onLoginClick = {
                                screenAfterLogin = "settings"
                                currentScreen = "login"
                            },
                            onLogoutClick = {
                                authViewModel.signOut()
                                currentScreen = "settings"
                            },
                            onViewAllBookings = {
                                currentScreen = "bookings"
                            }
                        )

                        "detail" -> LocationDetailScreen(
                            locationId = selectedLocationId,
                            onNavigateBack = { currentScreen = "home" },
                            onStartNavigation = { roomName ->
                                // Switch to Map Tab Programmatically
                                switchToMapTab()
                                mapFragment?.startNavigationTo(roomName)
                            },
                            currentUser = currentUser,
                            onRequireLogin = {
                                screenAfterLogin = "detail" // Return to detail after login
                                currentScreen = "login"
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

                    // Hide BottomNav on Login Screen
                    LaunchedEffect(currentScreen) {
                        if (currentScreen == "login") {
                            bottomNav.visibility = View.GONE
                        } else {
                            bottomNav.visibility = View.VISIBLE
                        }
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