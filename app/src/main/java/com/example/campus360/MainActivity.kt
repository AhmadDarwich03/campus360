package com.example.campus360

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.campus360.data.MockData
import com.example.campus360.ui.MapFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() { // Removed OnMapReadyCallback (MapFragment handles it now)

    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1001
    }

    private lateinit var adapter: CampusAdapter
    private lateinit var favoritesAdapter: CampusAdapter

    private val fullList = MockData.locationList
    private lateinit var bottomNav: BottomNavigationView

    private lateinit var homeContainer: LinearLayout
    private lateinit var favoritesContainer: LinearLayout
    private lateinit var settingsContainer: ScrollView
    private lateinit var mapsWrapper: FrameLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // --- 1. SETUP RECYCLERVIEWS ---
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = CampusAdapter(fullList) { selectedLocation ->
            Toast.makeText(this, "Navigating to: ${selectedLocation.name}", Toast.LENGTH_SHORT).show()
        }
        recyclerView.adapter = adapter

        val favRecyclerView = findViewById<RecyclerView>(R.id.favoritesRecyclerView)
        favRecyclerView.layoutManager = LinearLayoutManager(this)
        val favoriteLocations = fullList.filter { it.isFavorite }
        favoritesAdapter = CampusAdapter(favoriteLocations) { selectedLocation ->
            Toast.makeText(this, "Navigating to: ${selectedLocation.name}", Toast.LENGTH_SHORT).show()
        }
        favRecyclerView.adapter = favoritesAdapter

        // --- 2. SEARCH BAR ---
        val searchBar = findViewById<EditText>(R.id.searchBar)
        searchBar.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { filter(s.toString()) }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // --- 3. FIND CONTAINERS ---
        homeContainer = findViewById(R.id.home_container)
        favoritesContainer = findViewById(R.id.favorites_container)
        settingsContainer = findViewById(R.id.settings_container)
        mapsWrapper = findViewById(R.id.maps_wrapper)
        bottomNav = findViewById(R.id.bottom_navigation)

        // --- 4. MAP INIT (The Critical Fix) ---
        // We add MapFragment once. It handles all the map logic (Indoor/Outdoor/Buttons).
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .add(R.id.maps_wrapper, MapFragment())
                .commit()
        }

        // --- 5. SETTINGS LOGIC ---
        val switchDarkMode = findViewById<SwitchMaterial>(R.id.switchDarkMode)
        switchDarkMode.isChecked = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES
        switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            val mode = if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            AppCompatDelegate.setDefaultNightMode(mode)
        }

        val languageGroup = findViewById<RadioGroup>(R.id.languageGroup)
        languageGroup.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.radioSwedish) {
                Toast.makeText(this, "Språk: Svenska", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Language: English", Toast.LENGTH_SHORT).show()
            }
        }

        // --- 6. NAVIGATION ---
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> { showHome(); true }
                R.id.nav_map -> { showMap(); true }
                R.id.nav_saved -> {
                    updateFavoritesList()
                    showFavorites()
                    true
                }
                R.id.nav_settings -> { showSettings(); true }
                else -> false
            }
        }

        // Handle "Use My Location" button on Home Screen
        findViewById<Button>(R.id.btn_my_location).setOnClickListener {
            checkLocationPermission()
        }
    }

    // --- VIEW SWITCHING ---
    private fun showHome() {
        homeContainer.visibility = View.VISIBLE
        mapsWrapper.visibility = View.GONE
        favoritesContainer.visibility = View.GONE
        settingsContainer.visibility = View.GONE
    }

    private fun showMap() {
        homeContainer.visibility = View.GONE
        mapsWrapper.visibility = View.VISIBLE
        favoritesContainer.visibility = View.GONE
        settingsContainer.visibility = View.GONE
    }

    private fun showFavorites() {
        homeContainer.visibility = View.GONE
        mapsWrapper.visibility = View.GONE
        favoritesContainer.visibility = View.VISIBLE
        settingsContainer.visibility = View.GONE
    }

    private fun showSettings() {
        homeContainer.visibility = View.GONE
        mapsWrapper.visibility = View.GONE
        favoritesContainer.visibility = View.GONE
        settingsContainer.visibility = View.VISIBLE
    }

    private fun updateFavoritesList() {
        val latestFavorites = fullList.filter { it.isFavorite }
        favoritesAdapter.updateList(latestFavorites)
    }

    // --- UTILS ---
    private fun filter(query: String) {
        val filteredList = fullList.filter { location ->
            location.name.contains(query, ignoreCase = true) || location.type.contains(query, ignoreCase = true)
        }
        val emptyView = findViewById<LinearLayout>(R.id.empty_view)
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)

        if (filteredList.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyView.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyView.visibility = View.GONE
            adapter.updateList(filteredList)
        }
    }

    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Location Access Granted", Toast.LENGTH_SHORT).show()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_REQUEST_CODE)
        }
    }
}