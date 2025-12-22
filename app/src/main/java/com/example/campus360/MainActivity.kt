package com.example.campus360

import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.*
import androidx.compose.ui.platform.ComposeView
import com.example.campus360.ui.MapFragment
import com.example.campus360.ui.home.HomeScreen
import com.example.campus360.ui.favorites.FavoritesScreen // Import the new screen
import com.example.campus360.ui.home.LocationDetailScreen
import com.example.campus360.ui.search.SearchScreen
import com.example.campus360.ui.theme.Campus360Theme
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView
    private lateinit var homeContainer: LinearLayout
    private lateinit var settingsContainer: ScrollView
    private lateinit var mapsWrapper: FrameLayout

    // Reference to Map Fragment
    private var mapFragment: MapFragment? = null

    // State for Compose Navigation (Accessible by the Activity)
    private val screenState = mutableStateOf("home")
    private val selectedLocationId = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // --- 1. SETUP VIEWS ---
        homeContainer = findViewById(R.id.home_container)
        settingsContainer = findViewById(R.id.settings_container)
        mapsWrapper = findViewById(R.id.maps_wrapper)
        bottomNav = findViewById(R.id.bottom_navigation)

        // --- 2. SETUP MAP FRAGMENT ---
        if (savedInstanceState == null) {
            mapFragment = MapFragment()
            supportFragmentManager.beginTransaction()
                .replace(R.id.maps_wrapper, mapFragment!!)
                .commit()
        } else {
            mapFragment = supportFragmentManager.findFragmentById(R.id.maps_wrapper) as? MapFragment
        }

        // --- 3. INJECT COMPOSE ---
        val composeView = ComposeView(this).apply {
            setContent {
                Campus360Theme {
                    // Observe the Activity's screen state
                    val currentScreen by remember { screenState }

                    when (currentScreen) {
                        "home" -> {
                            HomeScreen(
                                onNavigateToSearch = { screenState.value = "search" },
                                onLocationClick = { id ->
                                    selectedLocationId.intValue = id
                                    screenState.value = "detail"
                                }
                            )
                        }
                        "search" -> {
                            SearchScreen(
                                onNavigateBack = { screenState.value = "home" },
                                onLocationClick = { id ->
                                    selectedLocationId.intValue = id
                                    screenState.value = "detail"
                                }
                            )
                        }
                        // NEW: Favorites Screen handled by Compose
                        "favorites" -> {
                            FavoritesScreen(
                                onLocationClick = { id ->
                                    selectedLocationId.intValue = id
                                    screenState.value = "detail"
                                }
                            )
                        }
                        "detail" -> {
                            LocationDetailScreen(
                                locationId = selectedLocationId.intValue,
                                onNavigateBack = { screenState.value = "home" },
                                onStartNavigation = { roomName ->
                                    switchToMapTab()
                                    mapFragment?.startNavigationTo(roomName)
                                }
                            )
                        }
                    }
                }
            }
        }

        homeContainer.removeAllViews()
        homeContainer.addView(composeView)

        // --- 4. SETTINGS ---
        setupSettings()

        // --- 5. NAVIGATION LOGIC ---
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    screenState.value = "home" // Switch Compose to Home
                    showView(homeContainer)
                    true
                }
                R.id.nav_map -> {
                    showView(mapsWrapper)
                    true
                }
                R.id.nav_saved -> {
                    screenState.value = "favorites" // Switch Compose to Favorites
                    showView(homeContainer) // Show the Compose container!
                    true
                }
                R.id.nav_settings -> {
                    showView(settingsContainer)
                    true
                }
                else -> false
            }
        }
    }

    // --- HELPER FUNCTIONS ---

    private fun showView(viewToShow: View) {
        // We hide everything...
        homeContainer.visibility = View.GONE
        mapsWrapper.visibility = View.GONE
        settingsContainer.visibility = View.GONE
        // ...and show the one we want
        viewToShow.visibility = View.VISIBLE
    }

    private fun switchToMapTab() {
        bottomNav.selectedItemId = R.id.nav_map
    }

    private fun setupSettings() {
        val switchDarkMode = findViewById<SwitchMaterial>(R.id.switchDarkMode)
        if (switchDarkMode != null) {
            switchDarkMode.isChecked = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES
            switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
                val mode = if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
                AppCompatDelegate.setDefaultNightMode(mode)
            }
        }

        val languageGroup = findViewById<RadioGroup>(R.id.languageGroup)
        languageGroup?.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.radioSwedish) {
                Toast.makeText(this, "Språk: Svenska", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Language: English", Toast.LENGTH_SHORT).show()
            }
        }
    }
}