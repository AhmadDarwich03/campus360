package com.example.campus360.ui

import android.Manifest
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.example.campus360.MainActivity
import com.example.campus360.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @get:Rule
    val permissionRule: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    @Test
    fun testMapToggleFlow() {
        // Navigate to Map first
        onView(withId(R.id.nav_map)).perform(click())
        Thread.sleep(1000) 

        onView(withId(R.id.btn_toggle_map))
            .check(matches(isDisplayed()))

        onView(withId(R.id.btn_toggle_map)).perform(click())
        Thread.sleep(1000)

        onView(withId(R.id.indoor_map_container))
            .check(matches(isDisplayed()))
    }
}
