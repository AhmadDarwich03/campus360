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
import android.widget.ScrollView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.campus360.data.MockData
// Note: We are using your friend's MapFragment now, not the Compose MapScreen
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
    private val fullList = MockData.locationList
    private lateinit var bottomNav: BottomNavigationView

    // --- CONTAINERS ---
    private lateinit var homeContainer: LinearLayout
    private lateinit var settingsContainer: ScrollView
    private lateinit var mapsWrapper: FrameLayout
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
        settingsContainer = findViewById(R.id.settings_container)
        bottomNav = findViewById(R.id.bottom_navigation)

        // Map Views (Updated IDs)
        mapsWrapper = findViewById(R.id.maps_wrapper)
        googleMapContainer = findViewById(R.id.google_map_container)
        indoorMapContainer = findViewById(R.id.indoor_map_container)
        btnToggleMap = findViewById(R.id.btn_toggle_map)

        // --- MAP SETUP ---
        setupGoogleMap()       // Load Outdoor Map
        setupIndoorFragment()  // Load Friend's Indoor Map

        // --- TOGGLE BUTTON LOGIC ---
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

        // --- BOTTOM NAVIGATION ---
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> { showHome(); true }
                R.id.nav_map -> { showMap(); true }
                R.id.nav_saved -> {
                    Toast.makeText(this, "Saved Items Coming Soon!", Toast.LENGTH_SHORT).show()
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
        settingsContainer.visibility = View.GONE
    }

    private fun showMap() {
        homeContainer.visibility = View.GONE
        mapsWrapper.visibility = View.VISIBLE
        settingsContainer.visibility = View.GONE

        // Ensure outdoor map is shown first by default, unless user left it on indoor
        if (!isShowingIndoor) ensureLocationPermissionAndUpdateMap()
    }

    private fun showSettings() {
        homeContainer.visibility = View.GONE
        mapsWrapper.visibility = View.GONE
        settingsContainer.visibility = View.VISIBLE
    }

    private fun toggleMapMode(showIndoor: Boolean) {
        isShowingIndoor = showIndoor
        if (showIndoor) {
            // SHOW INDOOR (Friend's Fragment), HIDE OUTDOOR
            indoorMapContainer.visibility = View.VISIBLE
            googleMapContainer.visibility = View.GONE
            btnToggleMap.text = "Show Outdoor Map"
        } else {
            // SHOW OUTDOOR (Google), HIDE INDOOR
            indoorMapContainer.visibility = View.GONE
            googleMapContainer.visibility = View.VISIBLE
            btnToggleMap.text = "Show Indoor Plans"
            ensureLocationPermissionAndUpdateMap()
        }
    }

    // --- FRAGMENT LOADING LOGIC ---

    private fun setupGoogleMap() {
        // Load the Google Maps Fragment into the 'google_map_container'
        val mapFragment = SupportMapFragment.newInstance()
        supportFragmentManager.beginTransaction()
            .replace(R.id.google_map_container, mapFragment)
            .commit()
        mapFragment.getMapAsync(this)
    }

    private fun setupIndoorFragment() {
        // Load your friend's 'MapFragment' into the 'indoor_map_container'
        val indoorFragment = MapFragment() // This is your friend's class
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

    // --- EXTRAS (Permissions, Search, etc.) ---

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