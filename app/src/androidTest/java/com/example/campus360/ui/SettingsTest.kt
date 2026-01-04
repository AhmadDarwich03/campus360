package com.example.campus360.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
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
        // Navigate to Settings using BottomNav (View)
        onView(withId(R.id.nav_settings)).perform(click())
        
        composeTestRule.waitForIdle()

        // Check headers (Compose)
        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
        
        // Use performScrollTo() to ensure items are visible on smaller screens
        composeTestRule.onNodeWithText("Appearance").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Dark Mode").performScrollTo().assertIsDisplayed()
        
        composeTestRule.onNodeWithText("Language").performScrollTo().assertIsDisplayed()
        
        // Check Languages
        composeTestRule.onNodeWithText("English").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Svenska").performScrollTo().assertIsDisplayed()
    }
}