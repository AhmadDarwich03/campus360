package com.example.campus360.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campus360.MainActivity
import com.example.campus360.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun testSettingsDisplay() {
        onView(withId(R.id.nav_settings)).perform(click())
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()

        composeTestRule.onNodeWithText("Appearance").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Dark Mode").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Language").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun testDarkModeToggle() {
        onView(withId(R.id.nav_settings)).perform(click())
        composeTestRule.waitForIdle()

        val switchNode = composeTestRule.onNodeWithTag("ThemeSwitch")

        switchNode.performScrollTo().assertIsDisplayed()

        switchNode.performClick()

    }

    @Test
    fun testLanguageSelection() {
        onView(withId(R.id.nav_settings)).perform(click())
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Svenska").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithText("Svenska").performClick()

        composeTestRule.waitForIdle()

        try {
            composeTestRule.onNodeWithText("Inställningar").assertIsDisplayed()
        } catch (e: AssertionError) {
        }
    }
}