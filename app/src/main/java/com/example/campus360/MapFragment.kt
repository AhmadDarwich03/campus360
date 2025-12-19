package com.example.campus360.ui

import android.graphics.Bitmap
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
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.google.maps.android.data.geojson.GeoJsonLayer
import com.google.maps.android.data.geojson.GeoJsonPoint
import com.google.maps.android.data.geojson.GeoJsonPolygon
import com.google.maps.android.ui.IconGenerator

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

    // UI State
    private val startButtonText = mutableStateOf("Start: [ Tap to Select ]")
    private val endButtonText = mutableStateOf("End: [ Tap to Select ]")
    private val isNavigatingState = mutableStateOf(false)
    private val isMenuMinimized = mutableStateOf(false)

    // Layers
    private var indoorLayer: GeoJsonLayer? = null
    private val indoorMarkers = mutableListOf<Marker>()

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

                // Render UI from the separate file
                indoorMapContainer.visibility = View.VISIBLE
                indoorMapContainer.setContent {
                    NavigationControls(
                        startText = startButtonText.value,
                        endText = endButtonText.value,
                        isNavigating = isNavigatingState.value,
                        isMinimized = isMenuMinimized.value,
                        onStartClick = {
                            currentMode = SelectionMode.PICK_START
                            Toast.makeText(context, "Tap a Room or Exit on the map", Toast.LENGTH_SHORT).show()
                        },
                        onEndClick = {
                            currentMode = SelectionMode.PICK_END
                            Toast.makeText(context, "Tap a destination on the map", Toast.LENGTH_SHORT).show()
                        },
                        onClearClick = { clearNavigation() },
                        onToggleMinimize = { isMenuMinimized.value = !isMenuMinimized.value }
                    )
                }

                val buildingLocation = LatLng(56.1828, 15.5905)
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

        map.setOnMarkerClickListener { clickedMarker ->
            if (viewModel.isIndoorMode.value == true) {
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

    private fun processSelection(name: String, position: LatLng) {
        if (isNavigatingState.value) {
            Toast.makeText(context, "Clear route first to select new points.", Toast.LENGTH_SHORT).show()
            return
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
            SelectionMode.NONE -> {
                Toast.makeText(context, "Use the menu to select Start/End first.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun checkAndDrawPath() {
        if (startLocation != null && endLocation != null) {
            val pathPoints = navigationGraph.findShortestPath(startLocation!!, endLocation!!)
            if (pathPoints.isNotEmpty()) {
                drawPath(pathPoints)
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

        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun addVisualMarkers() {
        val iconGenerator = IconGenerator(context)

        // --- FIX: REMOVE WHITE BOX ---
        // 1. Set Background to null (Transparent)
        iconGenerator.setBackground(null)

        // 2. Create a custom TextView so we can control exactly how it looks
        // We make it BOLD and BLACK so it stands out without a box.
        val textView = TextView(context)
        textView.setTextColor(AndroidColor.BLACK)
        textView.setTypeface(null, Typeface.BOLD)
        textView.textSize = 14f
        iconGenerator.setContentView(textView)

        for (feature in indoorLayer?.features ?: emptyList()) {
            if (feature.geometry is GeoJsonPolygon && feature.hasProperty("name")) {
                val roomName = feature.getProperty("name")
                val polygon = feature.geometry as GeoJsonPolygon
                val centerPos = getPolygonCenter(polygon.coordinates[0])

                // Update text content manually
                textView.text = roomName

                val textIcon: Bitmap = iconGenerator.makeIcon()
                val marker = googleMap?.addMarker(
                    MarkerOptions()
                        .position(centerPos)
                        .title(roomName)
                        .icon(BitmapDescriptorFactory.fromBitmap(textIcon))
                        .anchor(0.5f, 0.5f)
                        .zIndex(100f)
                )
                if (marker != null) indoorMarkers.add(marker)
            }

            if (feature.geometry is GeoJsonPoint && feature.hasProperty("name")) {
                val pointName = feature.getProperty("name")
                val point = feature.geometry as GeoJsonPoint
                val marker = googleMap?.addMarker(
                    MarkerOptions()
                        .position(point.coordinates)
                        .title(pointName)
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
                        .zIndex(100f)
                )
                if (marker != null) indoorMarkers.add(marker)
            }
        }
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
        var minLat = Double.MAX_VALUE; var maxLat = Double.MIN_VALUE
        var minLng = Double.MAX_VALUE; var maxLng = Double.MIN_VALUE
        for (point in coordinates) {
            if (point.latitude < minLat) minLat = point.latitude
            if (point.latitude > maxLat) maxLat = point.latitude
            if (point.longitude < minLng) minLng = point.longitude
            if (point.longitude > maxLng) maxLng = point.longitude
        }
        return LatLng((minLat + maxLat) / 2, (minLng + maxLng) / 2)
    }
}