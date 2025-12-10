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
// Kart-importer
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity(), OnMapReadyCallback {

    private val CAMPUS_CENTER = LatLng(56.18202031529781, 15.590588735909442)
    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1001
    }

    private lateinit var adapter: CampusAdapter
    private lateinit var favoritesAdapter: CampusAdapter

    private val fullList = MockData.locationList
    private lateinit var bottomNav: BottomNavigationView

    // --- CONTAINERS ---
    private lateinit var homeContainer: LinearLayout
    private lateinit var favoritesContainer: LinearLayout
    private lateinit var settingsContainer: ScrollView
    private lateinit var mapsWrapper: FrameLayout

    // Map specifika containers
    private lateinit var googleMapContainer: FrameLayout
    private lateinit var indoorMapContainer: FrameLayout
    private lateinit var btnToggleMap: Button

    // --- MAP VARIABLES ---
    private var googleMap: GoogleMap? = null
    private var isShowingIndoor = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // --- HOME SCREEN LIST SETUP ---
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        // Här har du logiken för hemskärmen (den fungerade redan)
        adapter = CampusAdapter(fullList) { selectedLocation ->
            Toast.makeText(this, "Navigating to: ${selectedLocation.name}", Toast.LENGTH_SHORT).show()
        }
        recyclerView.adapter = adapter

        // --- SEARCH BAR SETUP ---
        val searchBar = findViewById<EditText>(R.id.searchBar)
        searchBar.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { filter(s.toString()) }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // --- FIND UI VIEWS ---
        homeContainer = findViewById(R.id.home_container)
        favoritesContainer = findViewById(R.id.favorites_container)
        settingsContainer = findViewById(R.id.settings_container)
        bottomNav = findViewById(R.id.bottom_navigation)

        // Map Views
        mapsWrapper = findViewById(R.id.maps_wrapper)
        googleMapContainer = findViewById(R.id.google_map_container)
        indoorMapContainer = findViewById(R.id.indoor_map_container)
        btnToggleMap = findViewById(R.id.btn_toggle_map)

        // --- FAVORITES SETUP (HÄR ÄR FIXEN) ---
        val favoriteLocations = fullList.filter { it.isFavorite }
        val favRecyclerView = findViewById<RecyclerView>(R.id.favoritesRecyclerView)
        favRecyclerView.layoutManager = LinearLayoutManager(this)

        // JAG LADE TILL "TOAST"-KODEN HÄR INNANFÖR KLAMRARNA { }
        favoritesAdapter = CampusAdapter(favoriteLocations) { selectedLocation ->
            Toast.makeText(this, "Navigating to: ${selectedLocation.name}", Toast.LENGTH_SHORT).show()
        }

        favRecyclerView.adapter = favoritesAdapter

        // --- MAP SETUP ---
        setupGoogleMap()
        setupIndoorFragment()

        btnToggleMap.setOnClickListener {
            toggleMapMode(!isShowingIndoor)
        }

        // --- SETTINGS LOGIC ---
        val switchDarkMode = findViewById<SwitchMaterial>(R.id.switchDarkMode)
        switchDarkMode.isChecked = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES
        switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            val mode = if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            AppCompatDelegate.setDefaultNightMode(mode)
        }

        // Språkval
        val languageGroup = findViewById<RadioGroup>(R.id.languageGroup)
        languageGroup.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.radioSwedish) {
                Toast.makeText(this, "Språk: Svenska", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Language: English", Toast.LENGTH_SHORT).show()
            }
        }

        // --- BOTTOM NAVIGATION ---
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
    }

    // --- VIEW SWITCHING FUNCTIONS ---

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

        if (!isShowingIndoor) ensureLocationPermissionAndUpdateMap()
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
        // Uppdatera listan så att den alltid är aktuell
        val latestFavorites = fullList.filter { it.isFavorite }
        favoritesAdapter.updateList(latestFavorites)
    }

    private fun toggleMapMode(showIndoor: Boolean) {
        isShowingIndoor = showIndoor
        if (showIndoor) {
            indoorMapContainer.visibility = View.VISIBLE
            googleMapContainer.visibility = View.GONE
            btnToggleMap.text = "Show Outdoor Map"
        } else {
            indoorMapContainer.visibility = View.GONE
            googleMapContainer.visibility = View.VISIBLE
            btnToggleMap.text = "Show Indoor Plans"
            ensureLocationPermissionAndUpdateMap()
        }
    }

    // --- FRAGMENT LOADING LOGIC ---
    private fun setupGoogleMap() {
        val mapFragment = SupportMapFragment.newInstance()
        supportFragmentManager.beginTransaction()
            .replace(R.id.google_map_container, mapFragment)
            .commit()
        mapFragment.getMapAsync(this)
    }

    private fun setupIndoorFragment() {
        val indoorFragment = MapFragment() // Din väns class
        supportFragmentManager.beginTransaction()
            .replace(R.id.indoor_map_container, indoorFragment)
            .commit()
    }

    // --- GOOGLE MAPS CALLBACKS ---
    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(CAMPUS_CENTER, 17f))
        addCampusMarkers()
        ensureLocationPermissionAndUpdateMap()
    }

    private fun ensureLocationPermissionAndUpdateMap() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            updateMapWithLocation()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_REQUEST_CODE)
        }
    }

    private fun addCampusMarkers() {
        val map = googleMap ?: return
        for (loc in MockData.locationList) {
            if (loc.latitude != null && loc.longitude != null) {
                map.addMarker(MarkerOptions().position(LatLng(loc.latitude, loc.longitude)).title(loc.name).snippet(loc.type))
            }
        }
    }

    private fun updateMapWithLocation() {
        val map = googleMap ?: return
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            map.isMyLocationEnabled = true
        }
    }

    // --- EXTRAS ---
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                updateMapWithLocation()
            }
        }
    }

    private fun filter(query: String) {
        val filteredList = fullList.filter {
                location -> location.name.contains(query, ignoreCase = true) || location.type.contains(query, ignoreCase = true)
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
}