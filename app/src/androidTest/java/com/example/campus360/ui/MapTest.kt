package com.example.campus360.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.example.campus360.CampusRepository
import com.example.campus360.MainActivity
import com.example.campus360.R
import com.example.campus360.model.CampusLocation
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule
    val permissionRule: GrantPermissionRule = GrantPermissionRule.grant(
        android.Manifest.permission.ACCESS_FINE_LOCATION,
        android.Manifest.permission.ACCESS_COARSE_LOCATION
    )

    @Before
    fun setup() {
        val mockData = listOf(
            CampusLocation(1, "Library", "Study", "Main Building", false, 0.0, 0.0),
            CampusLocation(2, "Cafeteria", "Food", "Ground Floor", false, 0.0, 0.0)
        )
        CampusRepository.setLocationsForTesting(mockData)
    }

    @Test
    fun testMapNavigationAndControls() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.nav_map)).perform(click())
            composeTestRule.waitForIdle()

            composeTestRule.waitUntil(timeoutMillis = 5000) {
                try {
                    composeTestRule.onNodeWithTag("MapMainCardHeader").assertIsDisplayed()
                    true
                } catch (e: AssertionError) {
                    false
                }
            }

            // Verify Inputs
            composeTestRule.onNodeWithTag("LocationInput_Start Point").assertIsDisplayed()
            composeTestRule.onNodeWithTag("LocationInput_Destination").assertIsDisplayed()

            // Verify Toggle Buttons
            composeTestRule.waitUntil(timeoutMillis = 5000) {
                 composeTestRule.onAllNodesWithTag("ToggleMapModeButton").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.onNodeWithTag("ToggleMapModeButton").assertIsDisplayed()

            // Verify Filter Button
            composeTestRule.onNodeWithTag("FilterMapButton").assertExists()
        }
    }

    @Test
    fun testFilterDialog() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.nav_map)).perform(click())
            composeTestRule.waitForIdle()

            composeTestRule.waitUntil(timeoutMillis = 5000) {
                try {
                    composeTestRule.onNodeWithContentDescription("Filter").assertIsDisplayed()
                    true
                } catch (e: AssertionError) {
                    false
                }
            }

            composeTestRule.onNodeWithContentDescription("Filter").performClick()
            composeTestRule.onNodeWithText("Filter Map").assertIsDisplayed()
            composeTestRule.onNodeWithText("Apply").assertIsDisplayed()
            composeTestRule.onNodeWithText("Apply").performClick()
            composeTestRule.onNodeWithText("Filter Map").assertDoesNotExist()
        }
    }

    @Test
    fun testSearchOverlayTriggers() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.nav_map)).perform(click())
            composeTestRule.waitForIdle()

            composeTestRule.waitUntil(timeoutMillis = 5000) {
                try {
                    composeTestRule.onNodeWithTag("MapMainCardHeader").assertIsDisplayed()
                    true
                } catch (e: AssertionError) {
                    false
                }
            }

            // Click on Start Point input
            composeTestRule.onNodeWithTag("LocationInput_Start Point").performClick()

            // Check if Search Overlay appears
            composeTestRule.onNodeWithText("Choose Start Point").assertIsDisplayed()
            
            // Check "Use Current Location" (only in Start Point)
            composeTestRule.onNodeWithText("Use Current Location").assertIsDisplayed()

            // Check Mock Data presence using Tags
            composeTestRule.onNodeWithTag("SearchOverlayItem_Library").assertIsDisplayed()
            composeTestRule.onNodeWithTag("SearchOverlayItem_Cafeteria").assertIsDisplayed()
            
            // Close overlay
            composeTestRule.onNodeWithContentDescription("Back").performClick()
            composeTestRule.onNodeWithText("Choose Start Point").assertDoesNotExist()
        }
    }

    @Test
    fun testLocationSelection() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.nav_map)).perform(click())
            composeTestRule.waitForIdle()
            
            composeTestRule.waitUntil(timeoutMillis = 5000) {
                 composeTestRule.onAllNodesWithTag("MapMainCardHeader").fetchSemanticsNodes().isNotEmpty()
            }

            composeTestRule.onNodeWithTag("LocationInput_Destination").performClick()

            composeTestRule.onNodeWithTag("SearchOverlayItem_Library").performClick()

            composeTestRule.onNodeWithTag("LocationInput_Library").assertIsDisplayed()
        }
    }
}
