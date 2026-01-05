package com.example.campus360.ui

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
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

    private fun getString(id: Int): String {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return context.getString(id)
    }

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
            // 1. Navigate to Map Tab
            onView(withId(R.id.nav_map)).perform(click())
            composeTestRule.waitForIdle()

            // 2. Wait for Header
            composeTestRule.waitUntil(timeoutMillis = 5000) {
                try {
                    composeTestRule.onNodeWithTag("MapMainCardHeader").assertIsDisplayed()
                    true
                } catch (e: AssertionError) {
                    false
                }
            }

            val startLabel = getString(R.string.lbl_start_point)
            val endLabel = getString(R.string.lbl_destination)

            composeTestRule.onNodeWithTag("LocationInput_$startLabel").assertIsDisplayed()
            composeTestRule.onNodeWithTag("LocationInput_$endLabel").assertIsDisplayed()

            composeTestRule.waitUntil(timeoutMillis = 5000) {
                composeTestRule.onAllNodesWithTag("ToggleMapModeButton").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.onNodeWithTag("ToggleMapModeButton").assertIsDisplayed()

            composeTestRule.onNodeWithTag("FilterMapButton").assertExists()
        }
    }

    @Test
    fun testFilterDialog() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.nav_map)).perform(click())
            composeTestRule.waitForIdle()

            val filterDesc = getString(R.string.cd_filter)

            composeTestRule.waitUntil(timeoutMillis = 5000) {
                try {
                    composeTestRule.onNodeWithContentDescription(filterDesc).assertIsDisplayed()
                    true
                } catch (e: AssertionError) {
                    false
                }
            }

            composeTestRule.onNodeWithContentDescription(filterDesc).performClick()

            composeTestRule.onNodeWithText(getString(R.string.filter_map_title)).assertIsDisplayed()
            composeTestRule.onNodeWithText(getString(R.string.btn_apply)).assertIsDisplayed()

            composeTestRule.onNodeWithText(getString(R.string.btn_apply)).performClick()
            composeTestRule.onNodeWithText(getString(R.string.filter_map_title)).assertDoesNotExist()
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

            val startLabel = getString(R.string.lbl_start_point)
            composeTestRule.onNodeWithTag("LocationInput_$startLabel").performClick()

            composeTestRule.onNodeWithText(getString(R.string.title_choose_start)).assertIsDisplayed()

            composeTestRule.onNodeWithText(getString(R.string.use_current_location)).assertIsDisplayed()

            composeTestRule.onNodeWithTag("SearchOverlayItem_Library").assertIsDisplayed()
            composeTestRule.onNodeWithTag("SearchOverlayItem_Cafeteria").assertIsDisplayed()

            composeTestRule.onNodeWithContentDescription(getString(R.string.cd_back)).performClick()
            composeTestRule.onNodeWithText(getString(R.string.title_choose_start)).assertDoesNotExist()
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

            val endLabel = getString(R.string.lbl_destination)
            composeTestRule.onNodeWithTag("LocationInput_$endLabel").performClick()

            composeTestRule.onNodeWithTag("SearchOverlayItem_Library").performClick()

            composeTestRule.onNodeWithTag("LocationInput_Library").assertIsDisplayed()
        }
    }
}