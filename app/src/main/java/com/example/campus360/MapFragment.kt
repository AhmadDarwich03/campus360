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
import androidx.lifecycle.lifecycleScope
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
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MapFragment : Fragment(), OnMapReadyCallback {

    private val viewModel: MapViewModel by viewModels()
    private var googleMap: GoogleMap? = null
    private val navigationGraph = NavigationGraph()

    private var indoorMapContainer: ComposeView? = null
    private val isUserOnCampusState = mutableStateOf(false)
    private val activeFilters = mutableStateOf<Set<FilterCategory>>(
        setOf(FilterCategory.ROOMS, FilterCategory.EXITS, FilterCategory.TOILETS, FilterCategory.CAFE, FilterCategory.DINING, FilterCategory.HALLWAY, FilterCategory.STAFF)
    )

    private var currentPathBorder: Polyline? = null
    private var currentPathFill: Polyline? = null
    private var endMarker: Marker? = null
    private var startMarker: Marker? = null
    private var selectedFeature: GeoJsonFeature? = null

    private val CAMPUS_CENTER = LatLng(56.1819, 15.5905)
    private val MAX_DISTANCE_METERS = 1000.0

    private var onModeChange: ((Boolean) -> Unit)? = null
    fun setModeChangeListener(listener: (Boolean) -> Unit) {
        onModeChange = listener
        try {
            val isIndoor: Boolean = viewModel.isIndoorMode.value == true
            listener(isIndoor)
        } catch (_: Exception) {}
    }

    private var startLocation: LatLng? = null
    private var endLocation: LatLng? = null
    private var isUsingGpsStart = false

    private val startButtonText = mutableStateOf("Start: [ Tap to Select ]")
    private val endButtonText = mutableStateOf("End: [ Tap to Select ]")
    private val isNavigatingState = mutableStateOf(false)
    private val isMenuMinimized = mutableStateOf(false)
    private val currentInstructionText = mutableStateOf("Follow the path")

    private var indoorLayer: GeoJsonLayer? = null
    private val indoorMarkers = mutableListOf<Marker>()
    private val TEXT_VISIBILITY_ZOOM_THRESHOLD = 18.0f

    private val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true || permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            checkAndZoomToUser()
        } else Toast.makeText(context, "Location permission needed.", Toast.LENGTH_SHORT).show()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? = inflater.inflate(R.layout.fragment_map, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        indoorMapContainer = view.findViewById(R.id.indoor_map_container)
        val mapFragment = childFragmentManager.findFragmentById(R.id.google_map_container) as? SupportMapFragment
            ?: SupportMapFragment.newInstance().also { childFragmentManager.beginTransaction().replace(R.id.google_map_container, it).commit() }
        mapFragment.getMapAsync(this)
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
        map.setOnCameraIdleListener { if (viewModel.isIndoorMode.value == true) updateMarkerVisibility() }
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

    private fun updateMapState(isIndoor: Boolean) {
        val map = googleMap ?: return

        // --- CRITICAL FIX: Always keep UI visible so buttons show ---
        indoorMapContainer?.visibility = View.VISIBLE

        if (isIndoor) {
            map.mapType = GoogleMap.MAP_TYPE_NONE
            showIndoorLayer()
            zoomToBuildingBounds()
        } else {
            map.mapType = GoogleMap.MAP_TYPE_NORMAL
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(CAMPUS_CENTER, 16f))
            removeIndoorLayer()
        }

        indoorMapContainer?.setContent {
            NavigationControls(
                isIndoor = isIndoor, // Pass the state!
                startText = startButtonText.value,
                endText = endButtonText.value,
                currentInstruction = currentInstructionText.value,
                isNavigating = isNavigatingState.value,
                isMinimized = isMenuMinimized.value,
                isUserOnCampus = isUserOnCampusState.value,
                activeFilters = activeFilters.value,
                onFiltersChanged = { newFilters -> activeFilters.value = newFilters; applyFiltersToIndoorMap() },
                onUseMyLocation = { checkAndZoomToUser() },
                onStartSelected = { setManualStart(LatLng(it.latitude, it.longitude), it.name) },
                onEndSelected = { setDestination(LatLng(it.latitude, it.longitude), it.name) },
                onClearClick = { clearNavigation() },
                onToggleMinimize = { isMenuMinimized.value = !isMenuMinimized.value },
                onToggleMapMode = { viewModel.toggleMapMode() }
            )
        }
    }

    fun startNavigationTo(roomName: String) {
        val db = FirebaseFirestore.getInstance()
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val snapshot = db.collection("rooms").whereEqualTo("name", roomName).limit(1).get().await()
                if (!snapshot.isEmpty) {
                    val doc = snapshot.documents[0]
                    val lat = doc.getDouble("latitude")
                    val lng = doc.getDouble("longitude")
                    if (lat != null && lng != null) {
                        setDestination(LatLng(lat, lng), roomName)
                        if (viewModel.isIndoorMode.value != true) viewModel.toggleMapMode()
                        checkAndZoomToUser()
                    } else Toast.makeText(context, "Coordinates missing.", Toast.LENGTH_SHORT).show()
                } else Toast.makeText(context, "Location not found.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) { Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
        }
    }

    private fun zoomToBuildingBounds() {
        val layer = indoorLayer ?: return
        val builder = LatLngBounds.Builder()
        var hasPoints = false
        for (feature in layer.features) {
            if (feature.geometry is GeoJsonPolygon) {
                val polygon = feature.geometry as GeoJsonPolygon
                for (coordinate in polygon.coordinates[0]) { builder.include(coordinate); hasPoints = true }
            }
        }
        if (hasPoints) {
            try { googleMap?.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 100)) }
            catch (_: Exception) { googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(builder.build().center, 19f)) }
        }
    }

    fun checkAndZoomToUser() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            googleMap?.isMyLocationEnabled = true
            googleMap?.uiSettings?.isMyLocationButtonEnabled = true
            getUserLocationAndSetStart()
        } else requestPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    private fun getUserLocationAndSetStart() {
        try {
            LocationServices.getFusedLocationProviderClient(requireActivity()).lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    val userLatLng = LatLng(location.latitude, location.longitude)
                    val results = FloatArray(1)
                    Location.distanceBetween(userLatLng.latitude, userLatLng.longitude, CAMPUS_CENTER.latitude, CAMPUS_CENTER.longitude, results)
                    if (results[0] > MAX_DISTANCE_METERS) {
                        isUserOnCampusState.value = false
                        Toast.makeText(context, "Too far from campus to use GPS start.", Toast.LENGTH_SHORT).show()
                        zoomToBuildingBounds()
                    } else {
                        isUserOnCampusState.value = true
                        googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 19f))
                        startLocation = userLatLng
                        isUsingGpsStart = true
                        startButtonText.value = "Start: My Location"
                        if (endLocation != null) checkAndDrawPath() else Toast.makeText(context, "Location set. Select Destination.", Toast.LENGTH_SHORT).show()
                    }
                } else Toast.makeText(context, "Waiting for GPS...", Toast.LENGTH_SHORT).show()
            }
        } catch (e: SecurityException) { e.printStackTrace() }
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
            } else Toast.makeText(context, "No path found.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun drawPath(points: List<LatLng>) {
        currentPathBorder?.remove(); currentPathFill?.remove(); endMarker?.remove(); startMarker?.remove()
        currentPathBorder = googleMap?.addPolyline(PolylineOptions().addAll(points).color(AndroidColor.WHITE).width(22f).zIndex(100f))
        currentPathFill = googleMap?.addPolyline(PolylineOptions().addAll(points).color(0xFF2196F3.toInt()).width(14f).zIndex(101f))
        if (!isUsingGpsStart) startMarker = googleMap?.addMarker(MarkerOptions().position(points.first()).title("You").icon(createUserDot()).anchor(0.5f, 0.5f).zIndex(103f))
        endMarker = googleMap?.addMarker(MarkerOptions().position(points.last()).title("End").icon(createCrispDot(AndroidColor.RED)).zIndex(102f))
    }

    private fun createUserDot(): BitmapDescriptor {
        val bitmap = Bitmap.createBitmap(42, 42, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply { isAntiAlias = true }
        paint.color = 0x400099FF; canvas.drawCircle(21f, 21f, 21f, paint)
        paint.color = AndroidColor.WHITE; canvas.drawCircle(21f, 21f, 15f, paint)
        paint.color = 0xFF4285F4.toInt(); canvas.drawCircle(21f, 21f, 11f, paint)
        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    private fun clearNavigation() {
        startLocation = null; endLocation = null; isUsingGpsStart = false
        startButtonText.value = "Start: [ Tap to Select ]"
        endButtonText.value = "End: [ Tap to Select ]"
        currentInstructionText.value = "Follow the path"
        currentPathBorder?.remove(); currentPathFill?.remove(); endMarker?.remove(); startMarker?.remove()
        resetFeatureStyle()
        isNavigatingState.value = false; isMenuMinimized.value = false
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
            indoorLayer?.defaultPolygonStyle?.apply { strokeColor = 0xFF666666.toInt(); strokeWidth = 4f; fillColor = 0xFFF0F0F0.toInt(); isClickable = true }
            indoorLayer?.addLayerToMap()
            indoorLayer?.setOnFeatureClickListener { feature ->
                resetFeatureStyle()
                if (feature is GeoJsonFeature) {
                    feature.polygonStyle = GeoJsonPolygonStyle().apply { strokeColor = 0xFF2196F3.toInt(); strokeWidth = 6f; fillColor = 0x332196F3.toInt() }
                    selectedFeature = feature
                }
                if (feature.geometry is GeoJsonPolygon) {
                    val polygon = feature.geometry as GeoJsonPolygon
                    processSelection(feature.getProperty("name") ?: "Room", getPolygonCenter(polygon.coordinates[0]))
                }
            }
            navigationGraph.buildGraph(indoorLayer!!)
            addVisualMarkers()
            applyFiltersToIndoorMap()
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun resetFeatureStyle() {
        selectedFeature?.polygonStyle = GeoJsonPolygonStyle().apply { strokeColor = 0xFF666666.toInt(); strokeWidth = 4f; fillColor = 0xFFF0F0F0.toInt(); isVisible = true }
        selectedFeature = null
    }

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
            else -> FilterCategory.ROOMS
        }
    }

    private fun markerAllowedByFilter(title: String?): Boolean {
        val cat = inferCategoryFromName(title)
        return activeFilters.value.contains(cat)
    }

    private fun applyFiltersToIndoorMap() {
        val layer = indoorLayer ?: return
        val filters = activeFilters.value
        for (feature in layer.features) {
            val shouldShow = filters.contains(inferCategoryFromName(feature.getProperty("name")))
            when (feature.geometry) {
                is GeoJsonPolygon -> (feature.polygonStyle ?: GeoJsonPolygonStyle().also { feature.polygonStyle = it }).isVisible = shouldShow
                is GeoJsonPoint -> feature.pointStyle.isVisible = shouldShow
                else -> {}
            }
        }
        selectedFeature?.polygonStyle?.isVisible = true
        for (marker in indoorMarkers) marker.isVisible = markerAllowedByFilter(marker.title)
        updateMarkerVisibility()
    }

    private fun updateMarkerVisibility() {
        val zoom = googleMap?.cameraPosition?.zoom ?: return
        val showText = zoom >= TEXT_VISIBILITY_ZOOM_THRESHOLD
        for (marker in indoorMarkers) {
            val allowed = markerAllowedByFilter(marker.title)
            marker.isVisible = if (marker.tag == "ROOM") allowed && showText else allowed
        }
    }

    private fun addVisualMarkers() {
        val iconGenerator = IconGenerator(context).apply { setBackground(null) }
        val textView = TextView(context).apply {
            setTextColor(0xFF333333.toInt()); setTypeface(null, Typeface.BOLD); textSize = 12f
            gravity = android.view.Gravity.CENTER; setShadowLayer(8f, 0f, 0f, AndroidColor.WHITE)
        }
        iconGenerator.setContentView(textView)
        for (feature in indoorLayer?.features ?: emptyList()) {
            if (feature.geometry is GeoJsonPolygon && feature.hasProperty("name")) {
                val roomName = feature.getProperty("name").replace("Room ", "", true).trim()
                textView.text = roomName
                val marker = googleMap?.addMarker(MarkerOptions().position(getPolygonCenter((feature.geometry as GeoJsonPolygon).coordinates[0])).title(feature.getProperty("name")).icon(BitmapDescriptorFactory.fromBitmap(iconGenerator.makeIcon())).anchor(0.5f, 0.5f).zIndex(100f))
                if (marker != null) { marker.tag = "ROOM"; indoorMarkers.add(marker) }
            }
            if (feature.geometry is GeoJsonPoint && feature.hasProperty("name")) {
                val marker = googleMap?.addMarker(MarkerOptions().position((feature.geometry as GeoJsonPoint).coordinates).title(feature.getProperty("name")).icon(createCrispDot(0xFF666666.toInt())).anchor(0.5f, 0.5f).zIndex(101f))
                if (marker != null) { marker.tag = "POI"; indoorMarkers.add(marker) }
            }
        }
    }

    private fun createCrispDot(color: Int): BitmapDescriptor {
        val bitmap = Bitmap.createBitmap(36, 36, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply { isAntiAlias = true }
        paint.color = 0x30000000; canvas.drawCircle(18f, 20f, 16f, paint)
        paint.color = AndroidColor.WHITE; canvas.drawCircle(18f, 18f, 16f, paint)
        paint.color = color; canvas.drawCircle(18f, 18f, 10f, paint)
        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    private fun removeIndoorLayer() {
        indoorLayer?.removeLayerFromMap()
        indoorMarkers.forEach { it.remove() }; indoorMarkers.clear()
        clearNavigation()
    }

    private fun getPolygonCenter(coordinates: List<LatLng>): LatLng {
        if (coordinates.isEmpty()) return LatLng(0.0, 0.0)
        var latSum = 0.0; var lngSum = 0.0
        for (p in coordinates) { latSum += p.latitude; lngSum += p.longitude }
        return LatLng(latSum / coordinates.size, lngSum / coordinates.size)
    }
}