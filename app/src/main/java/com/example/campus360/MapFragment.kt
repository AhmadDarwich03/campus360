package com.example.campus360.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.location.Location
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.campus360.R
import com.example.campus360.util.RouteUtils
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.JointType
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.Polyline
import com.google.android.gms.maps.model.PolylineOptions
import com.google.android.gms.maps.model.RoundCap
import com.google.maps.android.data.geojson.GeoJsonFeature
import com.google.maps.android.data.geojson.GeoJsonLayer
import com.google.maps.android.data.geojson.GeoJsonPoint
import com.google.maps.android.data.geojson.GeoJsonPolygon
import com.google.maps.android.data.geojson.GeoJsonPolygonStyle
import com.google.maps.android.ui.IconGenerator
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import android.graphics.Color as AndroidColor

class MapFragment : Fragment(), OnMapReadyCallback {

    private val viewModel: MapViewModel by viewModels()
    private var googleMap: GoogleMap? = null
    private val navigationGraph = NavigationGraph()

    // VIEW REFERENCES (support both layouts)
    private var toggleFab: com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton? = null
    private var toggleButton: android.widget.Button? = null
    private var filterButton: View? = null
    private var indoorMapContainer: ComposeView? = null

    // STATE VARIABLES
    private val isUserOnCampusState = mutableStateOf(false)

    // DRAWING REFERENCES
    private var currentPathBorder: Polyline? = null
    private var currentPathFill: Polyline? = null
    private var endMarker: Marker? = null
    private var startMarker: Marker? = null
    private var selectedFeature: GeoJsonFeature? = null

    // GEOFENCING CONFIG
    private val CAMPUS_CENTER = LatLng(56.1819, 15.5905)
    private val MAX_DISTANCE_METERS = 1000.0

    // STATE LISTENER
    private var onModeChange: ((Boolean) -> Unit)? = null
    fun setModeChangeListener(listener: (Boolean) -> Unit) {
        onModeChange = listener
        try { listener(viewModel.isIndoorMode.value == true) } catch (_: Exception) {}
    }

    // Navigation State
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

    // Filters (merged from older file)
    private enum class FilterCategory { ROOMS, EXITS, TOILETS, CAFE, DINING, HALLWAY, STAFF }
    private val selectedFilters = mutableSetOf(
        FilterCategory.ROOMS,
        FilterCategory.EXITS,
        FilterCategory.TOILETS,
        FilterCategory.CAFE,
        FilterCategory.DINING,
        FilterCategory.HALLWAY,
        FilterCategory.STAFF
    )

    // PERMISSIONS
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
    ): View? = inflater.inflate(R.layout.fragment_map, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Support both layouts
        toggleFab = view.findViewById(R.id.btn_toggle_map)

        toggleButton = findOptionalView<android.widget.Button>(view, "btn_toggle_map")
        filterButton = findOptionalView<View>(view, "btn_filter")
        indoorMapContainer = view.findViewById(R.id.indoor_map_container)

        val mapFragment = childFragmentManager.findFragmentById(R.id.google_map_container) as? SupportMapFragment
            ?: SupportMapFragment.newInstance().also {
                childFragmentManager.beginTransaction().replace(R.id.google_map_container, it).commit()
            }
        mapFragment.getMapAsync(this)

        toggleFab?.setOnClickListener { viewModel.toggleMapMode() }
        toggleButton?.setOnClickListener { viewModel.toggleMapMode() }

        filterButton?.setOnClickListener {
            if (viewModel.isIndoorMode.value == true) showFilterDialog()
            else Toast.makeText(context, "Switch to Indoor Map to filter.", Toast.LENGTH_SHORT).show()
        }

        viewModel.isIndoorMode.observe(viewLifecycleOwner) { isIndoor ->
            onModeChange?.invoke(isIndoor)
            updateMapState(isIndoor)
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        map.uiSettings.isMapToolbarEnabled = false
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

        updateMapState(viewModel.isIndoorMode.value == true)
    }
    private fun <T : View> findOptionalView(root: View, idName: String): T? {
        val id = resources.getIdentifier(idName, "id", requireContext().packageName)
        return if (id != 0) root.findViewById(id) else null
    }

    private fun updateMapState(isIndoor: Boolean) {
        val map = googleMap ?: return

        if (isIndoor) {
            // Toggle text for both possible buttons
            toggleFab?.text = "Show Outdoor Map"
            toggleFab?.setIconResource(R.drawable.ic_map)
            toggleButton?.text = "Show Outdoor Map"

            indoorMapContainer?.visibility = View.VISIBLE
            map.mapType = GoogleMap.MAP_TYPE_NONE

            showIndoorLayer()
            zoomToBuildingBounds()

            indoorMapContainer?.setContent {
                NavigationControls(
                    startText = startButtonText.value,
                    endText = endButtonText.value,
                    currentInstruction = currentInstructionText.value,
                    isNavigating = isNavigatingState.value,
                    isMinimized = isMenuMinimized.value,

                    isUserOnCampus = isUserOnCampusState.value,
                    onUseMyLocation = { checkAndZoomToUser() },

                    onStartSelected = { setManualStart(LatLng(it.latitude, it.longitude), it.name) },
                    onEndSelected = { setDestination(LatLng(it.latitude, it.longitude), it.name) },

                    onClearClick = { clearNavigation() },
                    onToggleMinimize = { isMenuMinimized.value = !isMenuMinimized.value }
                )
            }
        } else {
            toggleFab?.text = "Show Indoor Map"
            toggleButton?.text = "Show Indoor Map"
            indoorMapContainer?.visibility = View.GONE

            map.mapType = GoogleMap.MAP_TYPE_NORMAL
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(CAMPUS_CENTER, 16f))

            removeIndoorLayer()
        }
    }

    private fun zoomToBuildingBounds() {
        val layer = indoorLayer ?: return
        val builder = LatLngBounds.Builder()
        var hasPoints = false

        for (feature in layer.features) {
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
            val padding = 100
            try {
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding))
            } catch (_: Exception) {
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
        val ctx = context ?: return
        val db = FirebaseFirestore.getInstance()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val snap = db.collection("rooms")
                    .whereEqualTo("name", roomName)
                    .limit(1)
                    .get()
                    .await()

                val doc = snap.documents.firstOrNull()
                if (doc == null) {
                    Toast.makeText(ctx, "Destination not found in database.", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val lat = doc.getDouble("latitude") ?: 0.0
                val lng = doc.getDouble("longitude") ?: 0.0

                if (lat == 0.0 && lng == 0.0) {
                    Toast.makeText(ctx, "This destination has no coordinates yet.", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                setDestination(LatLng(lat, lng), roomName)

                if (viewModel.isIndoorMode.value != true) viewModel.toggleMapMode()
                checkAndZoomToUser()

            } catch (e: Exception) {
                Toast.makeText(ctx, "Failed to start navigation: ${e.message}", Toast.LENGTH_SHORT).show()
            }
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

    private fun drawPath(points: List<LatLng>) {
        currentPathBorder?.remove()
        currentPathFill?.remove()
        endMarker?.remove()
        startMarker?.remove()

        val borderOptions = PolylineOptions()
            .addAll(points)
            .color(AndroidColor.WHITE)
            .width(22f)
            .geodesic(true)
            .startCap(RoundCap())
            .endCap(RoundCap())
            .jointType(JointType.ROUND)
            .zIndex(100f)

        val fillOptions = PolylineOptions()
            .addAll(points)
            .color(0xFF2196F3.toInt())
            .width(14f)
            .geodesic(true)
            .startCap(RoundCap())
            .endCap(RoundCap())
            .jointType(JointType.ROUND)
            .zIndex(101f)

        currentPathBorder = googleMap?.addPolyline(borderOptions)
        currentPathFill = googleMap?.addPolyline(fillOptions)

        if (!isUsingGpsStart) {
            val startPoint = points.first()
            startMarker = googleMap?.addMarker(
                MarkerOptions()
                    .position(startPoint)
                    .title("You are here")
                    .icon(createUserDot())
                    .anchor(0.5f, 0.5f)
                    .zIndex(103f)
            )
        }

        val endPoint = points.last()
        endMarker = googleMap?.addMarker(
            MarkerOptions()
                .position(endPoint)
                .title("Destination")
                .icon(createCrispDot(AndroidColor.RED))
                .zIndex(102f)
        )
    }

    private fun createUserDot(): BitmapDescriptor {
        val size = 42
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply { isAntiAlias = true }

        paint.color = 0x400099FF
        canvas.drawCircle(size / 2f, size / 2f, (size / 2f), paint)

        paint.color = AndroidColor.WHITE
        canvas.drawCircle(size / 2f, size / 2f, (size / 2f) - 6, paint)

        paint.color = 0xFF4285F4.toInt()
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
        startMarker?.remove()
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

            indoorLayer?.defaultPolygonStyle?.apply {
                strokeColor = 0xFF666666.toInt()
                strokeWidth = 4f
                fillColor = 0xFFF0F0F0.toInt()
                isClickable = true
            }

            indoorLayer?.addLayerToMap()

            indoorLayer?.setOnFeatureClickListener { feature ->
                resetFeatureStyle()

                if (feature is GeoJsonFeature) {
                    val polygonStyle = GeoJsonPolygonStyle().apply {
                        strokeColor = 0xFF2196F3.toInt()
                        strokeWidth = 6f
                        fillColor = 0x332196F3.toInt()
                    }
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

            // Apply filters immediately (so dialog state affects map)
            applyFiltersToIndoorMap()

        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun resetFeatureStyle() {
        val feature = selectedFeature ?: return
        val defaultStyle = GeoJsonPolygonStyle().apply {
            strokeColor = 0xFF666666.toInt()
            strokeWidth = 4f
            fillColor = 0xFFF0F0F0.toInt()
            isVisible = true
        }
        feature.polygonStyle = defaultStyle
        selectedFeature = null
    }

    // --- Zoom + Filter aware marker visibility ---
    private fun updateMarkerVisibility() {
        val currentZoom = googleMap?.cameraPosition?.zoom ?: return
        val showText = currentZoom >= TEXT_VISIBILITY_ZOOM_THRESHOLD

        for (marker in indoorMarkers) {
            val allowed = markerAllowedByFilter(marker.title)
            when (marker.tag) {
                "ROOM" -> marker.isVisible = allowed && showText
                "POI" -> marker.isVisible = allowed
                else -> marker.isVisible = allowed
            }
        }
    }

    private fun addVisualMarkers() {
        val iconGenerator = IconGenerator(context).apply { setBackground(null) }

        val textView = TextView(context).apply {
            setTextColor(0xFF333333.toInt())
            setTypeface(null, Typeface.BOLD)
            textSize = 12f
            gravity = android.view.Gravity.CENTER
            setShadowLayer(8f, 0f, 0f, AndroidColor.WHITE)
        }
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
                        .title(feature.getProperty("name")) // important for filters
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
        val paint = Paint().apply { isAntiAlias = true }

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
        startMarker?.remove()
        resetFeatureStyle()
        clearNavigation()
    }

    private fun getPolygonCenter(coordinates: List<LatLng>): LatLng {
        if (coordinates.isEmpty()) return LatLng(0.0, 0.0)
        var latSum = 0.0; var lngSum = 0.0
        for (point in coordinates) { latSum += point.latitude; lngSum += point.longitude }
        return LatLng(latSum / coordinates.size, lngSum / coordinates.size)
    }

    // =========================
    // FILTER SYSTEM (merged in)
    // =========================

    private fun inferCategoryFromName(name: String?): FilterCategory? {
        val n = (name ?: "").trim().lowercase()
        return when {
            n.startsWith("room") -> FilterCategory.ROOMS
            n == "exit" || "exit" in n -> FilterCategory.EXITS
            "toilet" in n || "wc" in n -> FilterCategory.TOILETS
            "cafe" in n || "cafeteria" in n -> FilterCategory.CAFE
            "dining" in n || "restaurant" in n -> FilterCategory.DINING
            "hallway" in n || "corridor" in n || "korr" in n -> FilterCategory.HALLWAY
            "staff" in n -> FilterCategory.STAFF
            else -> null
        }
    }

    private fun markerAllowedByFilter(title: String?): Boolean {
        val cat = inferCategoryFromName(title)
        return cat == null || selectedFilters.contains(cat)
    }

    private fun showFilterDialog() {
        val items = arrayOf(
            "Rooms",
            "Exits",
            "Toilets",
            "Cafeteria",
            "Dining area",
            "Hallways",
            "Staff area"
        )

        val categories = arrayOf(
            FilterCategory.ROOMS,
            FilterCategory.EXITS,
            FilterCategory.TOILETS,
            FilterCategory.CAFE,
            FilterCategory.DINING,
            FilterCategory.HALLWAY,
            FilterCategory.STAFF
        )

        val checked = BooleanArray(categories.size) { i -> selectedFilters.contains(categories[i]) }

        AlertDialog.Builder(requireContext())
            .setTitle("Filter locations")
            .setMultiChoiceItems(items, checked) { _, which, isChecked ->
                if (isChecked) selectedFilters.add(categories[which]) else selectedFilters.remove(categories[which])
            }
            .setPositiveButton("Apply") { _, _ -> applyFiltersToIndoorMap() }
            .setNeutralButton("Show all") { _, _ ->
                selectedFilters.clear()
                selectedFilters.addAll(categories)
                applyFiltersToIndoorMap()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun applyFiltersToIndoorMap() {
        val layer = indoorLayer ?: return

        // 1) Filter GeoJSON features (polygons/points)
        for (feature in layer.features) {
            val name = feature.getProperty("name")
            val cat = inferCategoryFromName(name)
            val shouldShow = (cat == null) || selectedFilters.contains(cat)

            when (feature.geometry) {
                is GeoJsonPolygon -> {
                    val style = feature.polygonStyle ?: GeoJsonPolygonStyle().also { feature.polygonStyle = it }
                    style.isVisible = shouldShow
                }
                is GeoJsonPoint -> {
                    val style = feature.pointStyle
                    style.isVisible = shouldShow
                }
                else -> {
                    // keep default for lines etc
                }
            }
        }

        // Always keep selected polygon visible if one is selected
        selectedFeature?.polygonStyle?.isVisible = true

        // 2) Filter markers
        for (marker in indoorMarkers) {
            val title = marker.title
            val cat = inferCategoryFromName(title)
            val shouldShow = (cat == null) || selectedFilters.contains(cat)
            marker.isVisible = shouldShow
        }

        // re-apply zoom rule for room labels
        updateMarkerVisibility()
    }
}
