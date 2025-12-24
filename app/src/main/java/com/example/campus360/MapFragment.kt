package com.example.campus360.ui

import androidx.appcompat.app.AlertDialog

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.campus360.R
import com.example.campus360.util.RouteUtils // Ensure this matches your package structure
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.google.maps.android.data.geojson.GeoJsonLayer
import com.google.maps.android.data.geojson.GeoJsonPoint
import com.google.maps.android.data.geojson.GeoJsonPolygon
import com.google.maps.android.ui.IconGenerator
import com.example.campus360.CampusRepository

class MapFragment : Fragment(), OnMapReadyCallback {

    private val viewModel: MapViewModel by viewModels()
    private var googleMap: GoogleMap? = null
    private val navigationGraph = NavigationGraph()
    private var currentPathPolyline: Polyline? = null

    // Navigation State
    private enum class SelectionMode { NONE, PICK_START, PICK_END }
    private var currentMode = SelectionMode.NONE
    private var startLocation: LatLng? = null
    private var endLocation: LatLng? = null

    // Filter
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


    // UI State
    private val startButtonText = mutableStateOf("Start: [ Tap to Select ]")
    private val endButtonText = mutableStateOf("End: [ Tap to Select ]")
    private val isNavigatingState = mutableStateOf(false)
    private val isMenuMinimized = mutableStateOf(false)

    // --- NEW: Instruction Text State ---
    private val currentInstructionText = mutableStateOf("Follow the path")

    // Layers
    private var indoorLayer: GeoJsonLayer? = null
    private val indoorMarkers = mutableListOf<Marker>()

    // Zoom Threshold: Zooming out past this level hides text
    private val TEXT_VISIBILITY_ZOOM_THRESHOLD = 18.0f

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_map, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val toggleButton = view.findViewById<android.widget.Button>(R.id.btn_toggle_map)
        val indoorMapContainer = view.findViewById<ComposeView>(R.id.indoor_map_container)
        val filterButton = view.findViewById<View>(R.id.btn_filter)

        filterButton?.setOnClickListener {
            if (viewModel.isIndoorMode.value == true) {
                showFilterDialog()
            } else {
                Toast.makeText(
                    context,
                    "Switch to Indoor Plans to filter.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }


        val mapFragment = childFragmentManager.findFragmentById(R.id.google_map_container) as? SupportMapFragment
            ?: SupportMapFragment.newInstance().also {
                childFragmentManager.beginTransaction().replace(R.id.google_map_container, it).commit()
            }
        mapFragment.getMapAsync(this)

        if (toggleButton == null || indoorMapContainer == null) return

        viewModel.isIndoorMode.observe(viewLifecycleOwner) { isIndoor ->
            if (googleMap == null) return@observe

            if (isIndoor) {
                toggleButton.text = "Show Outdoor Map"
                googleMap?.mapType = GoogleMap.MAP_TYPE_NONE
                showIndoorLayer()

                indoorMapContainer.visibility = View.VISIBLE

                indoorMapContainer.setContent {
                    NavigationControls(
                        startText = startButtonText.value,
                        endText = endButtonText.value,
                        // --- PASS THE INSTRUCTION HERE ---
                        currentInstruction = currentInstructionText.value,
                        isNavigating = isNavigatingState.value,
                        isMinimized = isMenuMinimized.value,

                        // Handle result from "Start" Search
                        onStartSelected = { location ->
                            // Convert Double coordinates to LatLng
                            val pos = LatLng(location.latitude!!, location.longitude!!)

                            // Fly camera to the room
                            googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, 20f))

                            // Update State
                            startLocation = pos
                            startButtonText.value = "Start: ${location.name}"
                            currentMode = SelectionMode.NONE
                            checkAndDrawPath()
                        },

                        // Handle result from "End" Search
                        onEndSelected = { location ->
                            val pos = LatLng(location.latitude!!, location.longitude!!)
                            googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, 20f))

                            endLocation = pos
                            endButtonText.value = "End: ${location.name}"
                            currentMode = SelectionMode.NONE
                            checkAndDrawPath()
                        },

                        onClearClick = { clearNavigation() },
                        onToggleMinimize = { isMenuMinimized.value = !isMenuMinimized.value }
                    )
                }

                val buildingLocation = LatLng(56.1828, 15.5905)
                // Start zoomed in enough to see text (19f)
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(buildingLocation, 19f))

            } else {
                toggleButton.text = "Show Indoor Plans"
                googleMap?.mapType = GoogleMap.MAP_TYPE_NORMAL
                indoorMapContainer.visibility = View.GONE
                removeIndoorLayer()

                val campusView = LatLng(56.181200, 15.590100)
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(campusView, 16f))
            }
        }

        toggleButton.setOnClickListener { viewModel.toggleMapMode() }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        map.uiSettings.isMapToolbarEnabled = false
        val campusStart = LatLng(56.181200, 15.590100)
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(campusStart, 16f))

        // --- Camera Idle Listener for Zoom Logic ---
        map.setOnCameraIdleListener {
            if (viewModel.isIndoorMode.value == true) {
                updateMarkerVisibility()
            }
        }

        map.setOnMarkerClickListener { clickedMarker ->
            if (viewModel.isIndoorMode.value == true) {
                // Allow clicking even if the marker is a POI
                processSelection(clickedMarker.title ?: "Unknown", clickedMarker.position)
                clickedMarker.showInfoWindow()
                true
            } else { false }
        }

        map.setOnInfoWindowClickListener { clickedMarker ->
            if (viewModel.isIndoorMode.value == true) {
                processSelection(clickedMarker.title ?: "Unknown", clickedMarker.position)
            }
        }
    }

    // --- Toggle visibility based on Zoom Level ---
    private fun updateMarkerVisibility() {
        val currentZoom = googleMap?.cameraPosition?.zoom ?: return
        val showRoomText = currentZoom >= TEXT_VISIBILITY_ZOOM_THRESHOLD

        for (marker in indoorMarkers) {
            val allowed = markerAllowedByFilter(marker.title)

            when (marker.tag) {
                "ROOM" -> marker.isVisible = allowed && showRoomText
                "POI" -> marker.isVisible = allowed
                else -> marker.isVisible = allowed
            }
        }
    }


    private fun processSelection(name: String, position: LatLng) {
        if (isNavigatingState.value) {
            Toast.makeText(context, "Clear route first to select new points.", Toast.LENGTH_SHORT).show()
            return
        }

        // Note: With the new Search UI, currentMode might usually be NONE.
        // You can add logic here if you want to allow tapping the map to override the search.
        if (currentMode == SelectionMode.NONE) {
            Toast.makeText(context, "Use the search menu or clear navigation first.", Toast.LENGTH_SHORT).show()
        }

        when (currentMode) {
            SelectionMode.PICK_START -> {
                startLocation = position
                startButtonText.value = "Start: $name"
                currentMode = SelectionMode.NONE
                checkAndDrawPath()
            }
            SelectionMode.PICK_END -> {
                endLocation = position
                endButtonText.value = "End: $name"
                currentMode = SelectionMode.NONE
                checkAndDrawPath()
            }
            else -> {}
        }
    }

    private fun checkAndDrawPath() {
        if (startLocation != null && endLocation != null) {
            val pathPoints = navigationGraph.findShortestPath(startLocation!!, endLocation!!)
            if (pathPoints.isNotEmpty()) {
                drawPath(pathPoints)

                // --- NEW: GENERATE INSTRUCTIONS ---
                val instructions = RouteUtils.generateInstructions(pathPoints)
                if (instructions.size > 1) {
                    // Show the first "Action" instruction (skipping "Start Navigation")
                    currentInstructionText.value = instructions[1].text
                } else {
                    currentInstructionText.value = "Follow path to destination"
                }

                isNavigatingState.value = true
                isMenuMinimized.value = true
                Toast.makeText(context, "Navigation Started", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "No path found.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun clearNavigation() {
        startLocation = null
        endLocation = null
        startButtonText.value = "Start: [ Tap to Select ]"
        endButtonText.value = "End: [ Tap to Select ]"
        currentInstructionText.value = "Follow the path" // Reset text
        currentPathPolyline?.remove()
        currentMode = SelectionMode.NONE
        isNavigatingState.value = false
        isMenuMinimized.value = false
    }

    private fun drawPath(points: List<LatLng>) {
        currentPathPolyline?.remove()
        val polylineOptions = PolylineOptions()
            .addAll(points)
            .color(AndroidColor.RED)
            .width(12f)
            .pattern(listOf(Dash(20f), Gap(10f)))
            .jointType(JointType.ROUND)
            .zIndex(100f)
        currentPathPolyline = googleMap?.addPolyline(polylineOptions)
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
                strokeColor = AndroidColor.BLUE
                strokeWidth = 3f
                fillColor = 0x220000FF.toInt()
                isClickable = true
            }

            indoorLayer?.addLayerToMap()

            indoorLayer?.setOnFeatureClickListener { feature ->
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

    private fun addVisualMarkers() {
        val iconGenerator = IconGenerator(context)

        // 1. Setup Text Style
        iconGenerator.setBackground(null)
        val textView = TextView(context)
        textView.setTextColor(AndroidColor.BLACK)
        textView.setTypeface(null, Typeface.BOLD)
        textView.textSize = 12f
        textView.setShadowLayer(3f, 0f, 0f, AndroidColor.WHITE)
        textView.gravity = android.view.Gravity.CENTER
        iconGenerator.setContentView(textView)

        for (feature in indoorLayer?.features ?: emptyList()) {

            // --- ROOMS (Text Labels) ---
            if (feature.geometry is GeoJsonPolygon && feature.hasProperty("name")) {
                var roomName = feature.getProperty("name")
                roomName = roomName.replace("Room ", "", ignoreCase = true).trim()

                val polygon = feature.geometry as GeoJsonPolygon
                val centerPos = getPolygonCenter(polygon.coordinates[0])

                textView.text = roomName
                val textIcon: Bitmap = iconGenerator.makeIcon()

                val marker = googleMap?.addMarker(
                    MarkerOptions()
                        .position(centerPos)
                        .title(feature.getProperty("name"))
                        .icon(BitmapDescriptorFactory.fromBitmap(textIcon))
                        .anchor(0.5f, 0.5f)
                        .zIndex(100f)
                )
                if (marker != null) {
                    marker.tag = "ROOM"
                    indoorMarkers.add(marker)
                }
            }

            // --- POIS (Red Dots) ---
            if (feature.geometry is GeoJsonPoint && feature.hasProperty("name")) {
                val pointName = feature.getProperty("name")
                val point = feature.geometry as GeoJsonPoint

                val marker = googleMap?.addMarker(
                    MarkerOptions()
                        .position(point.coordinates)
                        .title(pointName)
                        .icon(createSmallDot(AndroidColor.RED))
                        .anchor(0.5f, 0.5f)
                        .zIndex(101f)
                )
                if (marker != null) {
                    marker.tag = "POI"
                    indoorMarkers.add(marker)
                }
            }
        }
    }

    private fun inferCategoryFromName(name: String?): FilterCategory? {
        val n = (name ?: "").trim().lowercase()

        return when {
            n.startsWith("room") -> FilterCategory.ROOMS
            n == "exit" -> FilterCategory.EXITS
            "toilet" in n -> FilterCategory.TOILETS
            "cafeteria" in n -> FilterCategory.CAFE
            "dining" in n -> FilterCategory.DINING
            "hallway" in n -> FilterCategory.HALLWAY
            "staff" in n -> FilterCategory.STAFF
            else -> null // unknown -> on laisse visible (structure)
        }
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
            .setPositiveButton("Apply") { _, _ ->
                applyFiltersToIndoorMap()
            }
            .setNeutralButton("Show all") { _, _ ->
                selectedFilters.clear()
                selectedFilters.addAll(categories)
                applyFiltersToIndoorMap()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun applyFiltersToIndoorMap() {
        // Si la layer n'est pas chargée, rien à filtrer
        val layer = indoorLayer ?: return

        // 1) Filtrer les features GeoJSON
        for (feature in layer.features) {
            val name = feature.getProperty("name") // peut être null sur les LineString de structure
            val cat = inferCategoryFromName(name)

            // Règle: si cat == null (structure/unknown), on laisse visible.
            // Sinon, visible uniquement si la catégorie est cochée.
            val shouldShow = (cat == null) || selectedFilters.contains(cat)

            when (val geom = feature.geometry) {
                is GeoJsonPolygon -> feature.polygonStyle.isVisible = shouldShow
                is GeoJsonPoint -> feature.pointStyle.isVisible = shouldShow
                else -> {
                    // LineString etc.
                    // Vous les avez déjà mis invisibles par défaut, donc on ne touche pas.
                }
            }
        }

        // 2) Filtrer les markers (labels et points)
        // On s'appuie sur leur title pour déterminer la catégorie
        for (marker in indoorMarkers) {
            val title = marker.title
            val cat = inferCategoryFromName(title)

            // Les markers sans catégorie claire -> visibles
            val shouldShow = (cat == null) || selectedFilters.contains(cat)

            // Garder votre logique zoom pour les rooms :
            if (marker.tag == "ROOM") {
                // On applique d'abord le filtre, puis updateMarkerVisibility gérera le zoom
                marker.isVisible = shouldShow
            } else {
                marker.isVisible = shouldShow
            }
        }

        // Re-applique la règle de zoom si on est indoor
        updateMarkerVisibility()
    }

    private fun markerAllowedByFilter(title: String?): Boolean {
        val cat = inferCategoryFromName(title)
        return cat == null || selectedFilters.contains(cat)
    }



    private fun createSmallDot(color: Int): BitmapDescriptor {
        val size = 30
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint()

        paint.color = color
        paint.style = Paint.Style.FILL
        paint.isAntiAlias = true
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)

        paint.color = AndroidColor.WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        canvas.drawCircle(size / 2f, size / 2f, (size / 2f) - 2, paint)

        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    private fun removeIndoorLayer() {
        indoorLayer?.removeLayerFromMap()
        for (marker in indoorMarkers) marker.remove()
        indoorMarkers.clear()
        currentPathPolyline?.remove()
        clearNavigation()
    }

    private fun getPolygonCenter(coordinates: List<LatLng>): LatLng {
        if (coordinates.isEmpty()) return LatLng(0.0, 0.0)
        var latSum = 0.0
        var lngSum = 0.0
        for (point in coordinates) {
            latSum += point.latitude
            lngSum += point.longitude
        }
        return LatLng(latSum / coordinates.size, lngSum / coordinates.size)
    }
    fun startNavigationTo(roomName: String) {
        // 1. Find the room in our data
        val target = CampusRepository.getLocations().find { it.name == roomName }

        if (target != null && googleMap != null) {
            val targetPos = LatLng(target.latitude, target.longitude)

            // 2. Set the Destination
            endLocation = targetPos
            endButtonText.value = "End: ${target.name}"

            // 3. Switch to Indoor Mode if not already
            if (viewModel.isIndoorMode.value != true) {
                viewModel.toggleMapMode()
            }

            // 4. Move Camera
            googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(targetPos, 20f))

            // 5. Prompt user to pick start (since we don't have GPS yet)
            currentMode = SelectionMode.PICK_START
            Toast.makeText(context, "Destination set! Now tap a Start Point.", Toast.LENGTH_LONG).show()
        }
    }
}
