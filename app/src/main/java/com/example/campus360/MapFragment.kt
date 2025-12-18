package com.example.campus360.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.campus360.R
import com.example.campus360.model.CampusLocation
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.maps.android.data.geojson.GeoJsonLayer
import com.google.maps.android.data.geojson.GeoJsonPoint
import com.google.maps.android.data.geojson.GeoJsonPolygon
import org.json.JSONException
import java.io.IOException

class MapFragment : Fragment(), OnMapReadyCallback {

    private val viewModel: MapViewModel by viewModels()
    private var googleMap: GoogleMap? = null

    // Lists to keep track of indoor markers so we can remove them later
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

        val mapFragment = childFragmentManager.findFragmentById(R.id.google_map_container) as? SupportMapFragment
            ?: SupportMapFragment.newInstance().also {
                childFragmentManager.beginTransaction().replace(R.id.google_map_container, it).commit()
            }
        mapFragment.getMapAsync(this)

        if (toggleButton == null) return

        // --- TOGGLE LOGIC ---
        viewModel.isIndoorMode.observe(viewLifecycleOwner) { isIndoor ->
            if (googleMap == null) return@observe

            if (isIndoor) {
                // INDOOR MODE
                toggleButton.text = "Show Outdoor Map"

                // 1. Clean Background (No Satellite/Roads)
                googleMap?.mapType = GoogleMap.MAP_TYPE_NONE

                // 2. Show GeoJSON Rooms & Labels
                showIndoorLayer()

                // 3. Zoom In Tight to the Building
                val buildingLocation = LatLng(56.1828, 15.5905)
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(buildingLocation, 19f))

            } else {
                // OUTDOOR MODE
                toggleButton.text = "Show Indoor Plans"

                // 1. Restore Normal Map
                googleMap?.mapType = GoogleMap.MAP_TYPE_NORMAL

                // 2. Remove Indoor Rooms/Labels
                removeIndoorLayer()

                // 3. Zoom Out to Campus Overview
                val campusView = LatLng(56.181200, 15.590100)
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(campusView, 16f))
            }
        }

        toggleButton.setOnClickListener {
            viewModel.toggleMapMode()
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        // INSTANTLY Move Camera to Campus (Prevents "Globe View")
        val campusStart = LatLng(56.181200, 15.590100)
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(campusStart, 16f))

        // Note: Uncomment below if you want the "Main Building" red marker back in Outdoor mode
        // viewModel.locations.value?.let { updateMapMarkers(it) }
    }

    // --- HELPER: SHOW INDOOR MAP ---
    private fun showIndoorLayer() {
        if (googleMap == null) return
        try {
            if (indoorLayer == null) {
                indoorLayer = GeoJsonLayer(googleMap, R.raw.campus_geo, context)

                // Style: Blue Outline, Transparent Fill
                val polygonStyle = indoorLayer?.defaultPolygonStyle
                polygonStyle?.strokeColor = android.graphics.Color.BLUE
                polygonStyle?.strokeWidth = 3f
                polygonStyle?.fillColor = 0x220000FF

                // Hide default points so we can add our own clickable ones
                val pointStyle = indoorLayer?.defaultPointStyle
                pointStyle?.isVisible = false
            }
            indoorLayer?.addLayerToMap()

            // PROCESS FEATURES (Rooms & Exits)
            for (feature in indoorLayer?.features ?: emptyList()) {

                // 1. HANDLE ROOM LABELS (Polygons)
                if (feature.geometry is GeoJsonPolygon && feature.hasProperty("name")) {
                    val roomName = feature.getProperty("name")
                    val polygon = feature.geometry as GeoJsonPolygon

                    // Calculate Center of the Room
                    val centerPos = getPolygonCenter(polygon.coordinates[0])

                    // Add Blue Text Marker
                    val marker = googleMap?.addMarker(
                        MarkerOptions()
                            .position(centerPos)
                            .title(roomName)
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
                    )
                    marker?.showInfoWindow() // Auto-show label
                    if (marker != null) indoorMarkers.add(marker)
                }

                // 2. HANDLE EXITS & MICROWAVES (Points)
                if (feature.geometry is GeoJsonPoint && feature.hasProperty("name")) {
                    val pointName = feature.getProperty("name")
                    val point = feature.geometry as GeoJsonPoint

                    // Add Red Clickable Marker
                    val marker = googleMap?.addMarker(
                        MarkerOptions()
                            .position(point.coordinates)
                            .title(pointName)
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
                    )
                    if (marker != null) indoorMarkers.add(marker)
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // --- HELPER: REMOVE INDOOR MAP ---
    private fun removeIndoorLayer() {
        indoorLayer?.removeLayerFromMap()
        for (marker in indoorMarkers) {
            marker.remove()
        }
        indoorMarkers.clear()
    }

    // --- HELPER: MATH FOR CENTERING LABELS ---
    private fun getPolygonCenter(coordinates: List<LatLng>): LatLng {
        if (coordinates.isEmpty()) return LatLng(0.0, 0.0)

        var minLat = Double.MAX_VALUE
        var maxLat = Double.MIN_VALUE
        var minLng = Double.MAX_VALUE
        var maxLng = Double.MIN_VALUE

        for (point in coordinates) {
            if (point.latitude < minLat) minLat = point.latitude
            if (point.latitude > maxLat) maxLat = point.latitude
            if (point.longitude < minLng) minLng = point.longitude
            if (point.longitude > maxLng) maxLng = point.longitude
        }

        val centerLat = (minLat + maxLat) / 2
        val centerLng = (minLng + maxLng) / 2
        return LatLng(centerLat, centerLng)
    }

    // Unused logic for outdoor markers (with !! safety fix included just in case)
    private fun updateMapMarkers(locations: List<CampusLocation>) {
        if (viewModel.isIndoorMode.value == true) return

        googleMap?.clear()
        for (location in locations) {
            if (location.latitude != null && location.longitude != null) {
                googleMap?.addMarker(
                    MarkerOptions()
                        .position(LatLng(location.latitude!!, location.longitude!!))
                        .title(location.name)
                        .snippet(location.type)
                )
            }
        }
    }
}