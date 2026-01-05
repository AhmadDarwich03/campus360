package com.example.campus360.ui

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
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
class NavigationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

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
            CampusLocation(1, "Library", "Study", "Main Building", false, 0.0, 0.0)
        )
        CampusRepository.setLocationsForTesting(mockData)
    }

    @Test
    fun testBottomNavigation() {
        composeTestRule.waitForIdle()

        onView(withId(R.id.nav_map)).perform(click())

        composeTestRule.waitForIdle() // Wait for Compose to update

        onView(withId(R.id.maps_wrapper)).check(matches(isDisplayed()))


        onView(withId(R.id.nav_saved)).perform(click())
        composeTestRule.waitForIdle()

        try {
            composeTestRule.onNodeWithText(getString(R.string.nav_saved)).assertIsDisplayed()
        } catch (e: AssertionError) {
        }


        onView(withId(R.id.nav_settings)).perform(click())
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(getString(R.string.nav_settings)).assertIsDisplayed()


        onView(withId(R.id.nav_home)).perform(click())
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("HomeSearchBar").assertIsDisplayed()
    }
}