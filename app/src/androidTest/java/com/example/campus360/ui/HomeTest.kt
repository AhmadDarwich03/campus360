package com.example.campus360.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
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
class HomeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule
    val permissionRule: GrantPermissionRule = GrantPermissionRule.grant(
        android.Manifest.permission.ACCESS_FINE_LOCATION,
        android.Manifest.permission.ACCESS_COARSE_LOCATION
    )

    @Before
    fun setup() {
        // Inject mock data BEFORE activity launches to avoid Firestore calls
        val mockData = listOf(
            CampusLocation(1, "Library", "Study", "Main Building", false, 0.0, 0.0),
            CampusLocation(2, "Cafeteria", "Food", "Ground Floor", false, 0.0, 0.0)
        )
        CampusRepository.setLocationsForTesting(mockData)
    }

    @Test
    fun testHomeDisplay() {
        ActivityScenario.launch(MainActivity::class.java).use {
            // Check if Search Bar exists
            composeTestRule.onNodeWithText("Search rooms or POIs...").assertIsDisplayed()
            
            composeTestRule.onNodeWithText("Popular Places").assertIsDisplayed()
            
            // Check if Library is displayed
            composeTestRule.waitUntil(timeoutMillis = 5000) {
                try {
                    composeTestRule.onNodeWithText("Library").assertIsDisplayed()
                    true
                } catch (e: AssertionError) {
                    false
                }
            }
        }
    }

    @Test
    fun testSearchNavigation() {
        ActivityScenario.launch(MainActivity::class.java).use {
            // Click search bar
            composeTestRule.onNodeWithText("Search rooms or POIs...").performClick()

            // Check if we navigated to Search Screen
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Search rooms...").assertIsDisplayed()
        }
    }

    @Test
    fun testUseMyLocationNavigation() {
        ActivityScenario.launch(MainActivity::class.java).use {
            // Click "USE MY LOCATION"
            composeTestRule.onNodeWithText("USE MY LOCATION").performClick()
            
            // Check if Map Wrapper is now displayed (which means we switched tabs)
            onView(withId(R.id.maps_wrapper)).check(matches(isDisplayed()))
        }
    }
}
