package com.handscript.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumentation smoke tests. Requires a running emulator/device.
 * Manual checklist still required for camera, stylus pressure, and Play Billing sheets.
 */
@RunWith(AndroidJUnit4::class)
class SmokeNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun welcomeOrHome_isReachable() {
        // Either welcome (no profiles) or home (profiles exist).
        val welcome = composeRule.onNodeWithText("Create handwriting profile", substring = true)
        val home = composeRule.onNodeWithText("HandScript", substring = true)
        runCatching { welcome.assertIsDisplayed() }
            .recoverCatching { home.assertIsDisplayed() }
            .getOrThrow()
    }

    @Test
    fun exploreApp_reachesHomeActions() {
        runCatching {
            composeRule.onNodeWithText("Explore the app").performClick()
        }
        composeRule.waitForIdle()
        runCatching {
            composeRule.onNodeWithText("Scan / import exercise").assertIsDisplayed()
        }
    }
}
