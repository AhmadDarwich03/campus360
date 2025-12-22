package com.example.campus360.util

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.maps.model.LatLng
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RouteUtilsTest {

    @Test
    fun testGenerateInstructions_StraightPath() {
        val path = listOf(
            LatLng(0.0, 0.0),
            LatLng(0.0, 0.001) // Approx 111 meters east
        )

        val instructions = RouteUtils.generateInstructions(path)

        assertEquals(2, instructions.size)
        assertEquals("Start navigation", instructions[0].text)
        assertTrue(instructions[1].text.contains("Walk"))
        assertTrue(instructions[1].text.contains("destination"))
    }

    @Test
    fun testGenerateInstructions_TurnLeft() {
        // A path that goes East, then turns North (Left)
        val path = listOf(
            LatLng(0.0, 0.0),
            LatLng(0.0, 0.001), // East
            LatLng(0.001, 0.001) // North
        )

        val instructions = RouteUtils.generateInstructions(path)

        // Expected: start, go Straight, turn Left, A  arrive
        assertEquals(4, instructions.size)
        
        assertEquals("Start navigation", instructions[0].text)
        assertTrue(instructions[1].text.contains("Go straight"))
        assertEquals("Turn Left", instructions[2].text)
        assertTrue(instructions[3].text.contains("destination"))
    }
}
