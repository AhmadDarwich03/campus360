package com.example.campus360

import com.example.campus360.data.MockData // Make sure this import matches your MockData package
import com.example.campus360.model.CampusLocation // Make sure this matches your Model package

object CampusRepository {
    fun getLocations(): List<CampusLocation> {
        return MockData.locationList
    }
}