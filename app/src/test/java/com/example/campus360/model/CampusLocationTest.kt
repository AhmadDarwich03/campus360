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
            description = "2nd Floor",
            latitude = 0.0,
            longitude = 0.0
        )

        Assert.assertFalse(loc.isFavorite)
        Assert.assertEquals(0.0, loc.latitude, 0.0)
        Assert.assertEquals(0.0, loc.longitude, 0.0)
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

        Assert.assertEquals(56.18, loc.latitude, 0.0001)
        Assert.assertEquals(15.59, loc.longitude, 0.0001)
    }

    @Test
    fun equality_check() {
        val loc1 = CampusLocation(1, "A", "Type", "Desc", false, 1.0, 1.0)
        val loc2 = CampusLocation(1, "A", "Type", "Desc", false, 1.0, 1.0)
        val loc3 = CampusLocation(2, "B", "Type", "Desc", false, 1.0, 1.0)

        Assert.assertEquals(loc1, loc2)
        Assert.assertNotEquals(loc1, loc3)
    }

    @Test
    fun copy_modifiesFields() {
        val loc1 = CampusLocation(1, "A", "Type", "Desc", false, 1.0, 1.0)
        val loc2 = loc1.copy(isFavorite = true)

        Assert.assertTrue(loc2.isFavorite)
        Assert.assertFalse(loc1.isFavorite) // Original should be unchanged
        Assert.assertEquals(loc1.id, loc2.id)
    }
}