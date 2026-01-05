package com.example.campus360.ui

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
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
    fun testHomeDisplay() {
        ActivityScenario.launch(MainActivity::class.java).use {

            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("HomeSearchBar").assertIsDisplayed()

            val popularText = getString(R.string.header_popular_places)
            composeTestRule.onNodeWithText(popularText).assertIsDisplayed()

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
            composeTestRule.onNodeWithTag("HomeSearchBar").performClick()

            composeTestRule.waitForIdle()
            val backDesc = getString(R.string.cd_back) // Ensure this exists in strings.xml
            composeTestRule.onNodeWithContentDescription(backDesc).assertExists()
        }
    }

    @Test
    fun testUseMyLocationNavigation() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val btnText = getString(R.string.btn_use_my_location)

            composeTestRule.onNodeWithText(btnText).performClick()

            onView(withId(R.id.maps_wrapper)).check(matches(isDisplayed()))
        }
    }
}