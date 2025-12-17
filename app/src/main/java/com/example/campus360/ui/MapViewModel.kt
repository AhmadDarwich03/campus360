package com.example.campus360.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.campus360.CampusRepository
import com.example.campus360.model.CampusLocation

class MapViewModel : ViewModel() {

    private val _locations = MutableLiveData<List<CampusLocation>>()
    val locations: LiveData<List<CampusLocation>> = _locations

    private val _isIndoorMode = MutableLiveData<Boolean>(false)
    val isIndoorMode: LiveData<Boolean> = _isIndoorMode

    private val _selectedFloor = MutableLiveData<Int>(1)
    val selectedFloor: LiveData<Int> = _selectedFloor

    init {
        loadLocations()
    }

    private fun loadLocations() {
        _locations.value = CampusRepository.getLocations()
    }

    fun toggleMapMode() {
        _isIndoorMode.value = !(_isIndoorMode.value ?: false)
    }

    fun selectFloor(floor: Int) {
        _selectedFloor.value = floor
    }
}