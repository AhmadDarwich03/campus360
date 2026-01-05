package com.example.campus360.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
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

        assertFalse("isFavorite should be false by default", loc.isFavorite)
        assertEquals(0.0, loc.latitude, 0.0)
        assertEquals(0.0, loc.longitude, 0.0)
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

        assertEquals(56.18, loc.latitude, 0.0001)
        assertEquals(15.59, loc.longitude, 0.0001)
    }

    @Test
    fun equality_check() {
        val loc1 = CampusLocation(1, "A", "Type", "Desc", false, 1.0, 1.0)
        val loc2 = CampusLocation(1, "A", "Type", "Desc", false, 1.0, 1.0)
        val loc3 = CampusLocation(2, "B", "Type", "Desc", false, 1.0, 1.0)

        assertEquals("Same data should be equal", loc1, loc2)
        assertNotEquals("Different IDs should not be equal", loc1, loc3)
    }

    @Test
    fun copy_modifiesFields() {
        val loc1 = CampusLocation(1, "A", "Type", "Desc", false, 1.0, 1.0)

        val loc2 = loc1.copy(isFavorite = true)

        assertTrue("Copy should have new value", loc2.isFavorite)
        assertFalse("Original should be unchanged", loc1.isFavorite)
        assertEquals("ID should remain the same", loc1.id, loc2.id)
    }
}