package com.example.campus360.ui

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campus360.MainActivity
import com.example.campus360.R
import org.hamcrest.CoreMatchers.not
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun testHomeDisplay() {
        onView(withId(R.id.nav_home)).perform(click()) 

        onView(withId(R.id.searchBar)).check(matches(isDisplayed()))
        onView(withId(R.id.recyclerView)).check(matches(isDisplayed()))
    }

    @Test
    fun testSearchFunctionality() {
         onView(withId(R.id.nav_home)).perform(click())

         onView(withId(R.id.searchBar)).perform(replaceText("Library"), closeSoftKeyboard())
         
         onView(withId(R.id.searchBar)).check(matches(withText("Library")))
    }

    @Test
    fun testSearchFindsResult() {
        onView(withId(R.id.nav_home)).perform(click())

        // Search for an existing item "Cafeteria"
        onView(withId(R.id.searchBar)).perform(replaceText("Cafeteria"), closeSoftKeyboard())

        onView(withId(R.id.recyclerView))
            .check(matches(hasDescendant(withText("Cafeteria"))))
    }

    @Test
    fun testSearchNoResult() {
        onView(withId(R.id.nav_home)).perform(click())

        // Search for a non existent item
        onView(withId(R.id.searchBar)).perform(replaceText("NonExistentPlace"), closeSoftKeyboard())

        onView(withId(R.id.empty_view)).check(matches(isDisplayed()))
        
        onView(withId(R.id.recyclerView)).check(matches(not(isDisplayed())))
    }
}
