package com.example.campus360

import android.Manifest
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import org.hamcrest.Matchers.allOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InstrumentedTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @get:Rule
    val permissionRule: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    @Test
    fun testMapToggleFlow() {
        onView(withId(R.id.nav_map)).perform(click())
        Thread.sleep(2000)

        onView(withId(R.id.btn_toggle_map))
            .check(matches(isDisplayed()))

        onView(withId(R.id.btn_toggle_map)).perform(click())
        Thread.sleep(2000)

        onView(withId(R.id.indoor_map_container))
            .check(matches(isDisplayed()))

        Thread.sleep(2000)
    }

    @Test
    fun testBottomNavigation() {
        onView(withId(R.id.nav_map)).perform(click())
        Thread.sleep(2000)
        onView(withId(R.id.btn_toggle_map)).check(matches(isDisplayed()))

        onView(withId(R.id.nav_settings)).perform(click())
        Thread.sleep(2000)

        onView(withId(R.id.settings_container)).check(matches(isDisplayed()))

        onView(withId(R.id.nav_home)).perform(click())
        Thread.sleep(2000)

        onView(allOf(withId(R.id.searchBar), isDisplayed()))
            .check(matches(isDisplayed()))
    }

    @Test
    fun testSettingsDisplay() {
        onView(withId(R.id.nav_settings)).perform(click())
        Thread.sleep(2000)

        onView(withId(R.id.switchDarkMode)).check(matches(isDisplayed()))

        onView(withId(R.id.languageGroup)).check(matches(isDisplayed()))
        Thread.sleep(2000)
    }
}