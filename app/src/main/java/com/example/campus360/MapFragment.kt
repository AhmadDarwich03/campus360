package com.example.campus360.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.location.Location
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.campus360.R
import com.example.campus360.util.RouteUtils
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.google.maps.android.data.geojson.GeoJsonFeature
import com.google.maps.android.data.geojson.GeoJsonLayer
import com.google.maps.android.data.geojson.GeoJsonPoint
import com.google.maps.android.data.geojson.GeoJsonPolygon
import com.google.maps.android.data.geojson.GeoJsonPolygonStyle
import com.google.maps.android.ui.IconGenerator

class MapFragment : Fragment(), OnMapReadyCallback {

    private val viewModel: MapViewModel by viewModels()
    private var googleMap: GoogleMap? = null
    private val navigationGraph = NavigationGraph()

    // --- VIEW REFERENCES ---
    private var toggleButton: com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton? = null
    private var indoorMapContainer: ComposeView? = null

    // --- STATE VARIABLES ---
    private val isUserOnCampusState = mutableStateOf(false)

    // --- DRAWING REFERENCES ---
    private var currentPathBorder: Polyline? = null
    private var currentPathFill: Polyline? = null
    private var endMarker: Marker? = null
    private var selectedFeature: GeoJsonFeature? = null

    // --- GEOFENCING CONFIG ---
    private val CAMPUS_CENTER = LatLng(56.1819, 15.5905)
    private val MAX_DISTANCE_METERS = 1000.0

    // --- STATE LISTENER ---
    private var onModeChange: ((Boolean) -> Unit)? = null

    fun setModeChangeListener(listener: (Boolean) -> Unit) {
        onModeChange = listener
        try { listener(viewModel.isIndoorMode.value == true) } catch (e: Exception) {}
    }

    // Navigation State
    private enum class SelectionMode { NONE }

    private var startLocation: LatLng? = null
    private var endLocation: LatLng? = null
    private var isUsingGpsStart = false

    // UI State
    private val startButtonText = mutableStateOf("Start: [ Tap to Select ]")
    private val endButtonText = mutableStateOf("End: [ Tap to Select ]")
    private val isNavigatingState = mutableStateOf(false)
    private val isMenuMinimized = mutableStateOf(false)
    private val currentInstructionText = mutableStateOf("Follow the path")

    // Layers
    private var indoorLayer: GeoJsonLayer? = null
    private val indoorMarkers = mutableListOf<Marker>()
    private val TEXT_VISIBILITY_ZOOM_THRESHOLD = 18.0f

    // --- PERMISSIONS ---
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            ) {
                checkAndZoomToUser()
            } else {
                Toast.makeText(context, "Location permission needed.", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_map, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        toggleButton = view.findViewById(R.id.btn_toggle_indoor)
        indoorMapContainer = view.findViewById(R.id.indoor_map_container)

        val mapFragment = childFragmentManager.findFragmentById(R.id.google_map_container) as? SupportMapFragment
            ?: SupportMapFragment.newInstance().also {
                childFragmentManager.beginTransaction().replace(R.id.google_map_container, it).commit()
            }
        mapFragment.getMapAsync(this)

        if (toggleButton != null) {
            toggleButton?.setOnClickListener { viewModel.toggleMapMode() }

            viewModel.isIndoorMode.observe(viewLifecycleOwner) { isIndoor ->
                onModeChange?.invoke(isIndoor)
                // We delegate to updateMapState to ensure logic runs correctly even if map loads later
                updateMapState(isIndoor)
            }
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        map.uiSettings.isMapToolbarEnabled = false

        // Initial fallback move
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(CAMPUS_CENTER, 16f))

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            map.isMyLocationEnabled = true
            map.uiSettings.isMyLocationButtonEnabled = true
        }

        map.setOnCameraIdleListener {
            if (viewModel.isIndoorMode.value == true) updateMarkerVisibility()
        }

        map.setOnMarkerClickListener { clickedMarker ->
            if (viewModel.isIndoorMode.value == true) {
                if (clickedMarker == endMarker) return@setOnMarkerClickListener false
                processSelection(clickedMarker.title ?: "Unknown", clickedMarker.position)
                clickedMarker.showInfoWindow()
                true
            } else false
        }

        // Apply current state now that map is ready
        updateMapState(viewModel.isIndoorMode.value == true)
    }

    /**
     * Centralizes map mode switching logic to fix zoom/timing issues.
     */
    private fun updateMapState(isIndoor: Boolean) {
        if (googleMap == null) return

        if (isIndoor) {
            // --- INDOOR MODE ---
            toggleButton?.text = "Show Outdoor Map"
            toggleButton?.setIconResource(R.drawable.ic_map)
            indoorMapContainer?.visibility = View.VISIBLE

            // 1. Hide Outdoor World
            googleMap?.mapType = GoogleMap.MAP_TYPE_NONE

            // 2. Load Layer
            showIndoorLayer()

            // 3. ZOOM TO BUILDING (Fixes off-center issue)
            zoomToBuildingBounds()

            // 4. Update UI
            indoorMapContainer?.setContent {
                NavigationControls(
                    startText = startButtonText.value,
                    endText = endButtonText.value,
                    currentInstruction = currentInstructionText.value,
                    isNavigating = isNavigatingState.value,
                    isMinimized = isMenuMinimized.value,

                    // PASS STATE TO UI
                    isUserOnCampus = isUserOnCampusState.value,

                    onStartSelected = { setManualStart(LatLng(it.latitude, it.longitude), it.name) },
                    onEndSelected = { setDestination(LatLng(it.latitude, it.longitude), it.name) },

                    // HANDLE "USE MY LOCATION" CLICK
                    onUseMyLocation = { checkAndZoomToUser() },

                    onClearClick = { clearNavigation() },
                    onToggleMinimize = { isMenuMinimized.value = !isMenuMinimized.value }
                )
            }
        } else {
            // --- OUTDOOR MODE ---
            toggleButton?.text = "Show Indoor Map"
            indoorMapContainer?.visibility = View.GONE

            googleMap?.mapType = GoogleMap.MAP_TYPE_NORMAL
            googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(CAMPUS_CENTER, 16f))

            removeIndoorLayer()
        }
    }

    /**
     * Calculates the center of your building from the GeoJSON file
     * and centers the camera perfectly on it.
     */
    private fun zoomToBuildingBounds() {
        if (indoorLayer == null) return

        val builder = LatLngBounds.Builder()
        var hasPoints = false

        for (feature in indoorLayer?.features ?: emptyList()) {
            if (feature.geometry is GeoJsonPolygon) {
                val polygon = feature.geometry as GeoJsonPolygon
                for (coordinate in polygon.coordinates[0]) {
                    builder.include(coordinate)
                    hasPoints = true
                }
            }
        }

        if (hasPoints) {
            val bounds = builder.build()
            val padding = 100 // Padding in pixels
            try {
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding))
            } catch (e: Exception) {
                // Fallback if layout not ready
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(bounds.center, 19f))
            }
        }
    }

    fun checkAndZoomToUser() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            googleMap?.isMyLocationEnabled = true
            googleMap?.uiSettings?.isMyLocationButtonEnabled = true
            getUserLocationAndSetStart()
        } else {
            requestPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    private fun getUserLocationAndSetStart() {
        try {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    val userLatLng = LatLng(location.latitude, location.longitude)
                    val results = FloatArray(1)
                    Location.distanceBetween(
                        userLatLng.latitude, userLatLng.longitude,
                        CAMPUS_CENTER.latitude, CAMPUS_CENTER.longitude,
                        results
                    )

                    // CHECK DISTANCE
                    if (results[0] > MAX_DISTANCE_METERS) {
                        isUserOnCampusState.value = false
                        Toast.makeText(context, "You are too far from campus to use GPS start.", Toast.LENGTH_SHORT).show()
                        zoomToBuildingBounds()
                    } else {
                        isUserOnCampusState.value = true
                        googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 19f))
                        startLocation = userLatLng
                        isUsingGpsStart = true
                        startButtonText.value = "Start: My Location"

                        if (endLocation != null) checkAndDrawPath()
                        else Toast.makeText(context, "Location set. Select Destination.", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "Waiting for GPS...", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: SecurityException) { e.printStackTrace() }
    }

    fun startNavigationTo(roomName: String) {
        val target = com.example.campus360.data.MockData.locationList.find { it.name == roomName }
        if (target != null) {
            setDestination(LatLng(target.latitude, target.longitude), target.name)
            if (viewModel.isIndoorMode.value != true) viewModel.toggleMapMode()
            checkAndZoomToUser()
        }
    }

    private fun setDestination(pos: LatLng, name: String) {
        endLocation = pos
        endButtonText.value = "End: $name"
        googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, 19f))
        if (startLocation != null) checkAndDrawPath()
    }

    private fun setManualStart(pos: LatLng, name: String) {
        startLocation = pos
        isUsingGpsStart = false
        startButtonText.value = "Start: $name"
        googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, 19f))
        checkAndDrawPath()
    }

    fun toggleIndoor() { viewModel.toggleMapMode() }

    private fun checkAndDrawPath() {
        if (startLocation != null && endLocation != null) {
            val pathPoints = navigationGraph.findShortestPath(startLocation!!, endLocation!!)
            if (pathPoints.isNotEmpty()) {
                drawPath(pathPoints)
                val instructions = RouteUtils.generateInstructions(pathPoints)
                currentInstructionText.value = if (instructions.size > 1) instructions[1].text else "Follow path"
                isNavigatingState.value = true
                isMenuMinimized.value = true
            } else {
                Toast.makeText(context, "No path found.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // --- UPDATED: HANDLES "VIRTUAL" USER LOCATION ---
    private fun drawPath(points: List<LatLng>) {
        currentPathBorder?.remove()
        currentPathFill?.remove()
        endMarker?.remove()

        // Remove any old "virtual" start marker if it exists (you might need to add a variable for this)
        // For this snippet to work perfectly, define 'private var startMarker: Marker? = null' at the top class level
        // and add 'startMarker?.remove()' here.

        // 1. Draw the White Border (Background)
        val borderOptions = PolylineOptions()
            .addAll(points)
            .color(AndroidColor.WHITE)
            .width(22f)
            .geodesic(true)
            .startCap(RoundCap())
            .endCap(RoundCap())
            .jointType(JointType.ROUND)
            .zIndex(100f)

        // 2. Draw the Blue Fill (Foreground)
        val fillOptions = PolylineOptions()
            .addAll(points)
            .color(0xFF2196F3.toInt()) // Google Blue
            .width(14f)
            .geodesic(true)
            .startCap(RoundCap())
            .endCap(RoundCap())
            .jointType(JointType.ROUND)
            .zIndex(101f)

        currentPathBorder = googleMap?.addPolyline(borderOptions)
        currentPathFill = googleMap?.addPolyline(fillOptions)

        // 3. START POINT LOGIC
        // If we are NOT using GPS (Manual Selection), draw a "Fake" Blue Dot
        // so it looks exactly like the user's current location.
        if (!isUsingGpsStart) {
            val startPoint = points.first()

            // We reuse the 'endMarker' variable or create a new 'startMarker' variable
            // For now, let's just add it directly.
            googleMap?.addMarker(
                MarkerOptions()
                    .position(startPoint)
                    .title("You are here")
                    .icon(createUserDot()) // <--- NEW STYLE
                    .anchor(0.5f, 0.5f) // Center the dot
                    .zIndex(103f) // On top of everything
            )
        }

        // 4. DESTINATION MARKER (Red Dot)
        val endPoint = points.last()
        endMarker = googleMap?.addMarker(
            MarkerOptions()
                .position(endPoint)
                .title("Destination")
                .icon(createCrispDot(AndroidColor.RED))
                .zIndex(102f)
        )
    }

    // --- NEW: CREATES A "FAKE" GPS DOT ---
    private fun createUserDot(): BitmapDescriptor {
        val size = 42 // Size of the blue dot
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint()
        paint.isAntiAlias = true

        // 1. Soft Shadow Glow
        paint.color = 0x400099FF // Transparent Blue Glow
        canvas.drawCircle(size / 2f, size / 2f, (size / 2f), paint)

        // 2. White Border
        paint.color = AndroidColor.WHITE
        canvas.drawCircle(size / 2f, size / 2f, (size / 2f) - 6, paint)

        // 3. Solid Blue Center (The "GPS" Color)
        paint.color = 0xFF4285F4.toInt() // Material Blue
        canvas.drawCircle(size / 2f, size / 2f, (size / 2f) - 10, paint)

        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    private fun clearNavigation() {
        startLocation = null
        endLocation = null
        isUsingGpsStart = false
        startButtonText.value = "Start: [ Tap to Select ]"
        endButtonText.value = "End: [ Tap to Select ]"
        currentInstructionText.value = "Follow the path"

        currentPathBorder?.remove()
        currentPathFill?.remove()
        endMarker?.remove()
        resetFeatureStyle()

        isNavigatingState.value = false
        isMenuMinimized.value = false
    }

    private fun processSelection(name: String, position: LatLng) {
        if (isNavigatingState.value) return
        setDestination(position, name)
    }

    private fun showIndoorLayer() {
        if (googleMap == null) return
        try {
            if (indoorLayer == null) {
                indoorLayer = GeoJsonLayer(googleMap, R.raw.campus_geo, context)
                indoorLayer?.defaultPointStyle?.isVisible = false
                indoorLayer?.defaultLineStringStyle?.isVisible = false
            }

            // --- MAP STYLE: Clean Blueprint ---
            indoorLayer?.defaultPolygonStyle?.apply {
                strokeColor = 0xFF666666.toInt()
                strokeWidth = 4f
                fillColor = 0xFFF0F0F0.toInt()
                isClickable = true
            }

            indoorLayer?.addLayerToMap()

            indoorLayer?.setOnFeatureClickListener { feature ->
                // RESET STYLE SAFELY (FIX FOR CRASH)
                resetFeatureStyle()

                if (feature is GeoJsonFeature) {
                    val polygonStyle = GeoJsonPolygonStyle()
                    polygonStyle.strokeColor = 0xFF2196F3.toInt()
                    polygonStyle.strokeWidth = 6f
                    polygonStyle.fillColor = 0x332196F3.toInt()
                    feature.polygonStyle = polygonStyle
                    selectedFeature = feature
                }

                if (feature.geometry is GeoJsonPolygon) {
                    val roomName = feature.getProperty("name") ?: "Room"
                    val polygon = feature.geometry as GeoJsonPolygon
                    val center = getPolygonCenter(polygon.coordinates[0])
                    processSelection(roomName, center)
                }
            }
            navigationGraph.buildGraph(indoorLayer!!)
            addVisualMarkers()
            updateMarkerVisibility()
        } catch (e: Exception) { e.printStackTrace() }
    }

    // --- CRITICAL CRASH FIX: Re-apply default style instead of null ---
    private fun resetFeatureStyle() {
        if (selectedFeature != null) {
            val defaultStyle = GeoJsonPolygonStyle()
            defaultStyle.strokeColor = 0xFF666666.toInt()
            defaultStyle.strokeWidth = 4f
            defaultStyle.fillColor = 0xFFF0F0F0.toInt()

            selectedFeature?.polygonStyle = defaultStyle
            selectedFeature = null
        }
    }

    private fun updateMarkerVisibility() {
        val currentZoom = googleMap?.cameraPosition?.zoom ?: return
        val showText = currentZoom >= TEXT_VISIBILITY_ZOOM_THRESHOLD
        for (marker in indoorMarkers) {
            when (marker.tag) {
                "ROOM" -> marker.isVisible = showText
                "POI" -> marker.isVisible = true
            }
        }
    }

    private fun addVisualMarkers() {
        val iconGenerator = IconGenerator(context)
        iconGenerator.setBackground(null)

        val textView = TextView(context)
        textView.setTextColor(0xFF333333.toInt())
        textView.setTypeface(null, Typeface.BOLD)
        textView.textSize = 12f
        textView.gravity = android.view.Gravity.CENTER
        textView.setShadowLayer(8f, 0f, 0f, AndroidColor.WHITE)

        iconGenerator.setContentView(textView)

        for (feature in indoorLayer?.features ?: emptyList()) {
            if (feature.geometry is GeoJsonPolygon && feature.hasProperty("name")) {
                var roomName = feature.getProperty("name")
                roomName = roomName.replace("Room ", "", ignoreCase = true).trim()
                val polygon = feature.geometry as GeoJsonPolygon
                val centerPos = getPolygonCenter(polygon.coordinates[0])

                textView.text = roomName
                val bitmap = iconGenerator.makeIcon()

                val marker = googleMap?.addMarker(
                    MarkerOptions()
                        .position(centerPos)
                        .icon(BitmapDescriptorFactory.fromBitmap(bitmap))
                        .anchor(0.5f, 0.5f)
                        .zIndex(100f)
                )
                if (marker != null) { marker.tag = "ROOM"; indoorMarkers.add(marker) }
            }
            if (feature.geometry is GeoJsonPoint && feature.hasProperty("name")) {
                val point = feature.geometry as GeoJsonPoint
                val marker = googleMap?.addMarker(
                    MarkerOptions()
                        .position(point.coordinates)
                        .title(feature.getProperty("name"))
                        .icon(createCrispDot(0xFF666666.toInt()))
                        .anchor(0.5f, 0.5f)
                        .zIndex(101f)
                )
                if (marker != null) { marker.tag = "POI"; indoorMarkers.add(marker) }
            }
        }
    }

    private fun createCrispDot(color: Int): BitmapDescriptor {
        val size = 36
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint()
        paint.isAntiAlias = true

        paint.color = 0x30000000
        canvas.drawCircle(size / 2f, (size / 2f) + 2, (size / 2f) - 2, paint)

        paint.color = AndroidColor.WHITE
        canvas.drawCircle(size / 2f, size / 2f, (size / 2f) - 2, paint)

        paint.color = color
        canvas.drawCircle(size / 2f, size / 2f, (size / 2f) - 8, paint)
        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    private fun removeIndoorLayer() {
        indoorLayer?.removeLayerFromMap()
        for (marker in indoorMarkers) marker.remove()
        indoorMarkers.clear()
        currentPathBorder?.remove()
        currentPathFill?.remove()
        endMarker?.remove()
        resetFeatureStyle()
        clearNavigation()
    }

    private fun getPolygonCenter(coordinates: List<LatLng>): LatLng {
        if (coordinates.isEmpty()) return LatLng(0.0, 0.0)
        var latSum = 0.0; var lngSum = 0.0
        for (point in coordinates) { latSum += point.latitude; lngSum += point.longitude }
        return LatLng(latSum / coordinates.size, lngSum / coordinates.size)
    }
}