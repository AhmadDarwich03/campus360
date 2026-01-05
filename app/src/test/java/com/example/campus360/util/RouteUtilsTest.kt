package com.example.campus360.util

import android.content.Context
import com.example.campus360.R
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.MockitoAnnotations

class RouteUtilsTest {

    @Mock
    private lateinit var mockContext: Context

    private fun p(lat: Double, lng: Double): RouteUtils.NavPoint {
        return RouteUtils.NavPoint(lat, lng)
    }

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)

        Mockito.`when`(mockContext.getString(R.string.nav_instruction_start)).thenReturn("Start")
        Mockito.`when`(mockContext.getString(R.string.nav_instruction_arrive)).thenReturn("Arrive")
        Mockito.`when`(mockContext.getString(R.string.nav_instruction_straight)).thenReturn("Go Straight")
        Mockito.`when`(mockContext.getString(R.string.nav_instruction_left)).thenReturn("Turn Left")
        Mockito.`when`(mockContext.getString(R.string.nav_instruction_right)).thenReturn("Turn Right")
        Mockito.`when`(mockContext.getString(R.string.nav_instruction_walk)).thenReturn("Walk")
    }

    @Test
    fun generateInstructions_emptyPath_returnsEmpty() {
        val result = RouteUtils.generateInstructionsFromPoints(mockContext, emptyList())
        Assert.assertTrue(result.isEmpty())
    }

    @Test
    fun generateInstructions_singlePoint_returnsEmpty() {
        val p1 = p(0.0, 0.0)
        val result = RouteUtils.generateInstructionsFromPoints(mockContext, listOf(p1))
        Assert.assertTrue(result.isEmpty())
    }

    @Test
    fun generateInstructions_straightLine() {
        val p1 = p(0.0, 0.0)
        val p2 = p(0.001, 0.0)

        val path = listOf(p1, p2)
        val result = RouteUtils.generateInstructionsFromPoints(mockContext, path)

        Assert.assertEquals(2, result.size)
        Assert.assertEquals(RouteUtils.InstructionType.START, result[0].iconType)
        Assert.assertEquals(RouteUtils.InstructionType.ARRIVE, result[1].iconType)
        Assert.assertTrue(result[1].distanceMeters > 0)
    }

    @Test
    fun generateInstructions_turnRight() {
        val p1 = p(0.0, 0.0)
        val p2 = p(0.001, 0.0) // North
        val p3 = p(0.001, 0.001) // East

        val path = listOf(p1, p2, p3)
        val result = RouteUtils.generateInstructionsFromPoints(mockContext, path)

        Assert.assertEquals(4, result.size)
        Assert.assertEquals(RouteUtils.InstructionType.START, result[0].iconType)
        Assert.assertEquals(RouteUtils.InstructionType.STRAIGHT, result[1].iconType)
        Assert.assertEquals(RouteUtils.InstructionType.RIGHT, result[2].iconType)
        Assert.assertEquals(RouteUtils.InstructionType.ARRIVE, result[3].iconType)
    }
}