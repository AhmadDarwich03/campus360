package com.example.campus360.model

import org.junit.Assert
import org.junit.Test

class CampusLocationTest {

    @Test
    fun defaultValues_areCorrect() {
        val loc = CampusLocation(
            id = 1,
            name = "Room E412",
            type = "Lecture Hall",
            description = "2nd Floor"
        )

        Assert.assertFalse(loc.isFavorite)
        Assert.assertNull(loc.latitude)
        Assert.assertNull(loc.longitude)
    }

    @Test
    fun coordinates_canBeSet() {
        val loc = CampusLocation(
            id = 2,
            name = "Main Entrance",
            type = "POI",
            description = "Outside",
            latitude = 56.18,
            longitude = 15.59
        )

        Assert.assertEquals(56.18, loc.latitude!!, 0.0001)
        Assert.assertEquals(15.59, loc.longitude!!, 0.0001)
    }
}