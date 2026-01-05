package com.example.campus360.util

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campus360.R
import com.google.android.gms.maps.model.LatLng
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RouteUtilsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun testGenerateInstructions_StraightPath() {
        val path = listOf(
            LatLng(0.0, 0.0),
            LatLng(0.0, 0.001) // Approx 111 meters east
        )

        val instructions = RouteUtils.generateInstructions(context, path)

        assertEquals(2, instructions.size)

        assertEquals(context.getString(R.string.nav_instruction_start), instructions[0].text)

        assertTrue(instructions[1].text.contains(context.getString(R.string.nav_instruction_walk)))
        assertTrue(instructions[1].text.contains("destination"))
    }

    @Test
    fun testGenerateInstructions_TurnLeft() {
        val path = listOf(
            LatLng(0.0, 0.0),
            LatLng(0.0, 0.001), // East
            LatLng(0.001, 0.001) // North
        )

        val instructions = RouteUtils.generateInstructions(context, path)

        assertEquals(4, instructions.size)

        assertEquals(context.getString(R.string.nav_instruction_start), instructions[0].text)
        assertTrue(instructions[1].text.contains(context.getString(R.string.nav_instruction_straight)))

        assertEquals(context.getString(R.string.nav_instruction_left), instructions[2].text)

        assertTrue(instructions[3].text.contains("destination"))
    }
}