package com.example.campus360.util

import com.example.campus360.model.CampusLocation
import org.junit.Assert
import org.junit.Test

class LocationFilterTest {

    private val data = listOf(
        CampusLocation(
            id = 1,
            name = "Room E412",
            type = "Lecture Hall",
            description = "2nd Floor",
            latitude = 0.0,
            longitude = 0.0
        ),
        CampusLocation(id = 2, name = "Library", type = "POI", description = "Building A", latitude = 0.0, longitude = 0.0),
        CampusLocation(id = 3, name = "Cafe 1", type = "Cafeteria", description = "Ground Floor", latitude = 0.0, longitude = 0.0),
    )

    @Test
    fun emptyQuery_returnsFullList() {
        val result = LocationFilter.filterLocations(data, "   ")
        Assert.assertEquals(3, result.size)
    }

    @Test
    fun filtersByName_caseInsensitive() {
        val result = LocationFilter.filterLocations(data, "e412")
        Assert.assertEquals(1, result.size)
        Assert.assertEquals("Room E412", result.first().name)
    }

    @Test
    fun filtersByType_caseInsensitive() {
        val result = LocationFilter.filterLocations(data, "cafeteria")
        Assert.assertEquals(1, result.size)
        Assert.assertEquals("Cafe 1", result.first().name)
    }

    @Test
    fun queryWithNoMatch_returnsEmpty() {
        val result = LocationFilter.filterLocations(data, "zzz")
        Assert.assertTrue(result.isEmpty())
    }
}