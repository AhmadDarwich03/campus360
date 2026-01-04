package com.example.campus360.ui

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campus360.MainActivity
import com.example.campus360.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun testBottomNavigation() {
        // Navigate to Map
        onView(withId(R.id.nav_map)).perform(click())
        onView(withId(R.id.maps_wrapper)).check(matches(isDisplayed()))

        // Navigate to Saved (Favorites) - Hosted in home_container
        onView(withId(R.id.nav_saved)).perform(click())
        onView(withId(R.id.home_container)).check(matches(isDisplayed()))

        // Navigate to Settings - Hosted in home_container
        onView(withId(R.id.nav_settings)).perform(click())
        onView(withId(R.id.home_container)).check(matches(isDisplayed()))

        // Navigate back to Home - Hosted in home_container
        onView(withId(R.id.nav_home)).perform(click())
        onView(withId(R.id.home_container)).check(matches(isDisplayed()))
    }
}
