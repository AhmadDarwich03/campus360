package com.example.campus360.util

import com.google.android.gms.maps.model.LatLng
import org.junit.Assert
import org.junit.Test
import org.mockito.Mockito

class RouteUtilsTest {

    private fun createLatLng(lat: Double, lng: Double): LatLng {
        // Try to instantiate directly. If it fails due to stubbing, we might need a workaround.
        // In local unit tests without Robolectric, Android classes often throw "Method ... not mocked".
        // However, if LatLng is a simple data class in the library, it might work.
        // If it throws, we can try to mock it, but fields are final.
        // For now, let's assume we can instantiate it or we'll see errors.
        try {
            return LatLng(lat, lng)
        } catch (e: RuntimeException) {
            // Fallback for "Method not mocked" or similar if LatLng logic is Android-dependent
            // But LatLng fields are public final, so we can't easily mock them with Mockito unless we use reflection or deep stubbing?
            // Actually, if we use mockito-inline, we can mock final classes.
            val mock = Mockito.mock(LatLng::class.java)
            // We can't set fields on mock.
            // So we rely on RouteUtils NOT accessing fields directly?
            // RouteUtils DOES access .latitude and .longitude.
            // If LatLng is mocked, those fields are 0.0.
            // We can't change them. 
            // So if direct instantiation fails, we are in trouble without Robolectric.
            throw e
        }
    }

    @Test
    fun generateInstructions_emptyPath_returnsEmpty() {
        val result = RouteUtils.generateInstructions(emptyList())
        Assert.assertTrue(result.isEmpty())
    }

    @Test
    fun generateInstructions_singlePoint_returnsEmpty() {
        // If LatLng crashes, this test will fail
        val p1 = LatLng(0.0, 0.0)
        val result = RouteUtils.generateInstructions(listOf(p1))
        Assert.assertTrue(result.isEmpty())
    }

    @Test
    fun generateInstructions_straightLine() {
        val p1 = LatLng(0.0, 0.0)
        val p2 = LatLng(0.001, 0.0)

        val path = listOf(p1, p2)
        val result = RouteUtils.generateInstructions(path)

        Assert.assertEquals(2, result.size)
        Assert.assertEquals(RouteUtils.InstructionType.START, result[0].iconType)
        Assert.assertEquals(RouteUtils.InstructionType.ARRIVE, result[1].iconType)
        Assert.assertTrue(result[1].distanceMeters > 0)
    }

    @Test
    fun generateInstructions_turnRight() {
        val p1 = LatLng(0.0, 0.0)
        val p2 = LatLng(0.001, 0.0) // North
        val p3 = LatLng(0.001, 0.001) // East

        val path = listOf(p1, p2, p3)
        val result = RouteUtils.generateInstructions(path)
        
        Assert.assertEquals(4, result.size)
        Assert.assertEquals(RouteUtils.InstructionType.START, result[0].iconType)
        Assert.assertEquals(RouteUtils.InstructionType.STRAIGHT, result[1].iconType)
        Assert.assertEquals(RouteUtils.InstructionType.RIGHT, result[2].iconType)
        Assert.assertEquals(RouteUtils.InstructionType.ARRIVE, result[3].iconType)
    }
}