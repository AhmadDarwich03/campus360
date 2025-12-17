package com.example.campus360.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.campus360.R
import com.example.campus360.model.CampusLocation
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class MapFragment : Fragment(), OnMapReadyCallback {

    private val viewModel: MapViewModel by viewModels()
    private var googleMap: GoogleMap? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_map, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val googleMapContainer = view.findViewById<FrameLayout>(R.id.google_map_container)
        val indoorMapContainer = view.findViewById<ComposeView>(R.id.indoor_map_container)
        val toggleButton = view.findViewById<android.widget.Button>(R.id.btn_toggle_map)

        val mapFragment = childFragmentManager.findFragmentById(R.id.google_map_container) as? SupportMapFragment
            ?: SupportMapFragment.newInstance().also {
                childFragmentManager.beginTransaction().replace(R.id.google_map_container, it).commit()
            }
        mapFragment.getMapAsync(this)

        if (toggleButton == null || indoorMapContainer == null) return

        viewModel.isIndoorMode.observe(viewLifecycleOwner) { isIndoor ->
            if (isIndoor) {
                indoorMapContainer.visibility = View.VISIBLE
                googleMapContainer.visibility = View.GONE
                toggleButton.text = "Show Outdoor Map"

                indoorMapContainer.setContent {
                    IndoorMapScreen(viewModel)
                }
            } else {
                indoorMapContainer.visibility = View.GONE
                googleMapContainer.visibility = View.VISIBLE
                toggleButton.text = "Show Indoor Plans"
            }
        }

        toggleButton.setOnClickListener {
            viewModel.toggleMapMode()
        }

        viewModel.locations.observe(viewLifecycleOwner) { locations ->
            if (googleMap != null) {
                updateMapMarkers(locations)
            }
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        viewModel.locations.value?.let {
            updateMapMarkers(it)
        }

        val startLoc = LatLng(56.181200, 15.590100)
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(startLoc, 17f))
    }

    private fun updateMapMarkers(locations: List<CampusLocation>) {
        googleMap?.clear()

        for (location in locations) {
            if (location.latitude != null && location.longitude != null) {
                val position = LatLng(location.latitude, location.longitude)
                googleMap?.addMarker(
                    MarkerOptions()
                        .position(position)
                        .title(location.name)
                        .snippet(location.type)
                )
            }
        }
    }
}

@Composable
fun IndoorMapScreen(viewModel: MapViewModel) {
    val currentFloor = viewModel.selectedFloor.observeAsState(initial = 1)

    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {

        val imageRes = when (currentFloor.value) {
            1 -> R.drawable.floor_1
            2 -> R.drawable.floor_2
            3 -> R.drawable.floor_3
            else -> R.drawable.floor_1
        }

        if (imageRes == 0) {
            Text("Missing Floor Image", Modifier.align(Alignment.Center))
        } else {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = "Floor Map",
                modifier = Modifier.fillMaxSize().padding(16.dp)
            )
        }

        // Floor Buttons Cluster
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp), // Keeps them just above the "Show Outdoor Map" button
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FloorButton(text = "Floor 1", isActive = currentFloor.value == 1) { viewModel.selectFloor(1) }
            FloorButton(text = "Floor 2", isActive = currentFloor.value == 2) { viewModel.selectFloor(2) }
            FloorButton(text = "Floor 3", isActive = currentFloor.value == 3) { viewModel.selectFloor(3) }
        }
    }
}

@Composable
fun FloorButton(text: String, isActive: Boolean, onClick: () -> Unit) {
    androidx.compose.material3.Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isActive) colorResource(id = R.color.bth_teal_dark) else colorResource(id = R.color.bth_teal),
            contentColor = Color.White
        ),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(text = text)
    }
}