package com.example.campus360

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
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
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.gms.maps.model.MarkerOptions


class MainActivity : AppCompatActivity(), OnMapReadyCallback {
    private val CAMPUS_CENTER = LatLng(56.18202031529781, 15.590588735909442)

    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1001
    }

    private lateinit var adapter: CampusAdapter
    private val fullList = MockData.locationList
    private lateinit var bottomNav: BottomNavigationView

    // containers
    private lateinit var homeContainer: LinearLayout
    private lateinit var settingsContainer: ScrollView
    private lateinit var mapContainer: FrameLayout

    // map + location
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var googleMap: GoogleMap? = null
    private var mapFragment: SupportMapFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // --- SETUP HOME SCREEN ---
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = CampusAdapter(fullList) { selectedLocation ->
            Toast.makeText(
                this,
                "Navigating to: ${selectedLocation.name}",
                Toast.LENGTH_SHORT
            ).show()
        }
        recyclerView.adapter = adapter

        val searchBar = findViewById<EditText>(R.id.searchBar)
        searchBar.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                filter(s.toString())
            }

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {
            }

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
            }
        })

        // --- SETUP UI REFERENCES ---
        homeContainer = findViewById(R.id.home_container)
        settingsContainer = findViewById(R.id.settings_container)
        mapContainer = findViewById(R.id.map_container)
        bottomNav = findViewById(R.id.bottom_navigation)

        // --- SETTINGS LOGIC ---
        val switchDarkMode = findViewById<SwitchMaterial>(R.id.switchDarkMode)
        val currentNightMode = AppCompatDelegate.getDefaultNightMode()
        switchDarkMode.isChecked =
            currentNightMode == AppCompatDelegate.MODE_NIGHT_YES

        switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(
                    AppCompatDelegate.MODE_NIGHT_YES
                )
            } else {
                AppCompatDelegate.setDefaultNightMode(
                    AppCompatDelegate.MODE_NIGHT_NO
                )
            }
        }

        // --- LOCATION CLIENT ---
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // --- MAP FRAGMENT SETUP (once) ---
        setupMapFragment()

        // --- BOTTOM NAVIGATION LOGIC ---
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    showHome()
                    true
                }

                R.id.nav_map -> {
                    showMap()
                    true
                }

                R.id.nav_saved -> {
                    Toast.makeText(
                        this,
                        "Saved Items Coming Soon!",
                        Toast.LENGTH_SHORT
                    ).show()
                    true
                }

                R.id.nav_settings -> {
                    showSettings()
                    true
                }

                else -> false
            }
        }

        // --- RESTORE STATE ---
        if (savedInstanceState != null) {
            val savedTabId =
                savedInstanceState.getInt("SELECTED_TAB", R.id.nav_home)
            bottomNav.selectedItemId = savedTabId
        } else {
            bottomNav.selectedItemId = R.id.nav_home
        }
    }

    private fun setupMapFragment() {
        val existing =
            supportFragmentManager.findFragmentById(R.id.map_container)
                    as? SupportMapFragment

        mapFragment = existing ?: SupportMapFragment.newInstance().also { frag ->
            supportFragmentManager
                .beginTransaction()
                .replace(R.id.map_container, frag)
                .commit()
        }

        mapFragment?.getMapAsync(this)
    }

    // tab visibility helpers
    private fun showHome() {
        homeContainer.visibility = View.VISIBLE
        mapContainer.visibility = View.GONE
        settingsContainer.visibility = View.GONE
    }

    private fun showMap() {
        homeContainer.visibility = View.GONE
        mapContainer.visibility = View.VISIBLE
        settingsContainer.visibility = View.GONE

        // when user opens map, ensure we have permission
        ensureLocationPermissionAndUpdateMap()
    }

    private fun showSettings() {
        homeContainer.visibility = View.GONE
        mapContainer.visibility = View.GONE
        settingsContainer.visibility = View.VISIBLE
    }

    // save selected tab
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("SELECTED_TAB", bottomNav.selectedItemId)
    }

    // list filter
    private fun filter(query: String) {
        val filteredList = fullList.filter { location ->
            location.name.contains(query, ignoreCase = true) ||
                    location.type.contains(query, ignoreCase = true)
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

    // ----- MAP & LOCATION -----

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        // Center on campus
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(CAMPUS_CENTER, 17f))

        addCampusMarkers()
        // Handle location permission + blue dot
        ensureLocationPermissionAndUpdateMap()
    }

    private fun ensureLocationPermissionAndUpdateMap() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST_CODE
            )
            return
        }

        updateMapWithLocation()
    }

    private fun addCampusMarkers() {
        val map = googleMap ?: return

        for (loc in MockData.locationList) {
            val lat = loc.latitude
            val lng = loc.longitude

            // Only add marker if both coords are set
            if (lat != null && lng != null) {
                val position = LatLng(lat, lng)
                map.addMarker(
                    MarkerOptions()
                        .position(position)
                        .title(loc.name)
                        .snippet(loc.type)
                )
            }
        }
    }


    private fun updateMapWithLocation() {
        val map = googleMap ?: return

        // show blue "my location" dot, but DON'T move the camera
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            map.isMyLocationEnabled = true
        }

        // We don’t move the camera anymore.
        // The map stays on CAMPUS_CENTER from onMapReady().
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                updateMapWithLocation()
            } else {
                Toast.makeText(
                    this,
                    "Location permission denied. Cannot show your location.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
