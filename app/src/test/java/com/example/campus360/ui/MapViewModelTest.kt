package com.example.campus360.ui

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import org.junit.Assert
import org.junit.Rule
import org.junit.Test

class MapViewModelTest {

    @Rule
    @JvmField
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Test
    fun initialState_isCorrect() {
        val viewModel = MapViewModel()
        
        // Check locations loaded
        Assert.assertNotNull(viewModel.locations.value)
        Assert.assertFalse(viewModel.locations.value!!.isEmpty())

        // Check defaults
        Assert.assertEquals(false, viewModel.isIndoorMode.value)
        Assert.assertEquals(1, viewModel.selectedFloor.value)
    }

    @Test
    fun toggleMapMode_switchesState() {
        val viewModel = MapViewModel()
        val initial = viewModel.isIndoorMode.value ?: false
        
        viewModel.toggleMapMode()
        
        Assert.assertNotEquals(initial, viewModel.isIndoorMode.value)
    }

    @Test
    fun selectFloor_updatesState() {
        val viewModel = MapViewModel()
        
        viewModel.selectFloor(3)
        Assert.assertEquals(3, viewModel.selectedFloor.value)
    }
}