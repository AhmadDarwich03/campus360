package com.example.campus360

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.campus360.data.MockData
import com.example.campus360.ui.MapFragment
import com.example.campus360.ui.home.HomeScreen
import com.example.campus360.ui.home.LocationDetailScreen
import com.example.campus360.ui.search.SearchScreen
import com.example.campus360.ui.theme.Campus360Theme
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView
    private lateinit var homeContainer: LinearLayout
    private lateinit var favoritesContainer: LinearLayout
    private lateinit var settingsContainer: ScrollView
    private lateinit var mapsWrapper: FrameLayout

    // Keep a reference to the map fragment so we can control it
    private var mapFragment: MapFragment? = null

    // For Favorites Logic (Old Style)
    private lateinit var favoritesAdapter: CampusAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // --- 1. SETUP VIEWS ---
        homeContainer = findViewById(R.id.home_container)
        favoritesContainer = findViewById(R.id.favorites_container)
        settingsContainer = findViewById(R.id.settings_container)
        mapsWrapper = findViewById(R.id.maps_wrapper)
        bottomNav = findViewById(R.id.bottom_navigation)

        // Hide the old XML Search Bar if present (since Compose has its own)
        findViewById<View>(R.id.searchBar)?.visibility = View.GONE

        // --- 2. SETUP MAP FRAGMENT ---
        if (savedInstanceState == null) {
            mapFragment = MapFragment()
            supportFragmentManager.beginTransaction()
                .replace(R.id.maps_wrapper, mapFragment!!)
                .commit()
        } else {
            mapFragment = supportFragmentManager.findFragmentById(R.id.maps_wrapper) as? MapFragment
        }

        // --- 3. INJECT COMPOSE INTO HOME CONTAINER ---
        // This replaces the old RecyclerView with the fancy new Compose Screens
        val composeView = ComposeView(this).apply {
            setContent {
                Campus360Theme {
                    // Simple State to switch between Home List, Search, and Details
                    var currentScreen by remember { mutableStateOf("home") }
                    var selectedLocationId by remember { mutableStateOf(0) }

                    when (currentScreen) {
                        "home" -> {
                            HomeScreen(
                                onNavigateToSearch = { currentScreen = "search" },
                                onLocationClick = { id ->
                                    selectedLocationId = id
                                    currentScreen = "detail"
                                }
                            )
                        }
                        "search" -> {
                            SearchScreen(
                                onNavigateBack = { currentScreen = "home" },
                                // --- FIXED: Added the missing parameter here ---
                                onLocationClick = { id ->
                                    selectedLocationId = id
                                    currentScreen = "detail"
                                }
                            )
                        }
                        "detail" -> {
                            LocationDetailScreen(
                                locationId = selectedLocationId,
                                onNavigateBack = { currentScreen = "home" },
                                onStartNavigation = { roomName ->
                                    // *** THE BRIDGE ***
                                    // 1. Switch Tabs
                                    switchToMapTab()
                                    // 2. Tell Map to go there
                                    mapFragment?.startNavigationTo(roomName)
                                }
                            )
                        }
                    }
                }
            }
        }
        // Add the Compose view to the old LinearLayout
        homeContainer.removeAllViews()
        homeContainer.addView(composeView)

        // --- 4. SETUP FAVORITES (Old XML Way) ---
        val favRecyclerView = findViewById<RecyclerView>(R.id.favoritesRecyclerView)
        favRecyclerView.layoutManager = LinearLayoutManager(this)
        val favoriteLocations = MockData.locationList.filter { it.isFavorite }
        favoritesAdapter = CampusAdapter(favoriteLocations) { selectedLocation ->
            switchToMapTab()
            mapFragment?.startNavigationTo(selectedLocation.name)
        }
        favRecyclerView.adapter = favoritesAdapter

        // --- 5. SETUP SETTINGS (Old XML Way) ---
        setupSettings()

        // --- 6. NAVIGATION LOGIC ---
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> { showView(homeContainer); true }
                R.id.nav_map -> { showView(mapsWrapper); true }
                R.id.nav_saved -> {
                    updateFavorites(); showView(favoritesContainer); true
                }
                R.id.nav_settings -> { showView(settingsContainer); true }
                else -> false
            }
        }
    }

    // --- HELPER FUNCTIONS ---

    private fun showView(viewToShow: View) {
        homeContainer.visibility = View.GONE
        mapsWrapper.visibility = View.GONE
        favoritesContainer.visibility = View.GONE
        settingsContainer.visibility = View.GONE
        viewToShow.visibility = View.VISIBLE
    }

    private fun switchToMapTab() {
        bottomNav.selectedItemId = R.id.nav_map
    }

    private fun updateFavorites() {
        val latestFavorites = MockData.locationList.filter { it.isFavorite }
        favoritesAdapter.updateList(latestFavorites)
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
                Toast.makeText(this, "SprÃ¥k: Svenska", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Language: English", Toast.LENGTH_SHORT).show()
            }
        }
    }
}