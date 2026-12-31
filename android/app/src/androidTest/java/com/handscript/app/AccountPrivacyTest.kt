package com.handscript.app

import android.view.WindowManager
import android.view.inspector.WindowInspector
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.presentation.studio.tr
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Isolated account build only. No submitted credentials or saved screenshots. */
@SdkSuppress(minSdkVersion = 29)
class AccountPrivacyTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Before fun openAccount() {
        assumeTrue(ui.activity.packageName == "com.handscript.app.auth14" &&
            BuildConfig.SUPABASE_URL == "https://auth.invalid")
        val label = tr("Online-Konto", "Online account")
        ui.waitUntil(20000) { ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText(label).performScrollTo().performClick()
        ui.onNodeWithTag("current").assertExists()
        secure(false)
    }

    private fun secure(expected: Boolean) {
        val hasSecureDialog = ui.runOnIdle {
            WindowInspector.getGlobalWindowViews().any { view ->
                val params = view.layoutParams as? WindowManager.LayoutParams
                params != null && params.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
            }
        }
        assertEquals(expected, hasSecureDialog)
    }

    private fun field(tag: String, value: String) {
        ui.onNodeWithTag(tag).performScrollTo().performTextReplacement(value)
    }

    @Test fun loginPasswordProtectedEvenWhenVisible() {
        field("current", "synthetic input")
        secure(true)
        ui.onNodeWithContentDescription(tr("Passwort anzeigen", "Show password")).performClick()
        secure(true)
        // Check the Android screenshot result in memory. Never retain or export the bitmap.
        val image = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        if (image != null) {
            try {
                var obscured = 0
                for (i in 1..9) for (j in 1..4) {
                    if (image.getPixel(image.width * i / 10, image.height * j / 10) and 0xffffff == 0) obscured++
                }
                assertTrue("Android did not obscure the secure window", obscured >= 30)
            } finally { image.recycle() }
        }
        field("current", "")
        secure(false)
    }

    @Test fun registrationProtectsBothPasswordFields() {
        val create = ui.onNode(hasText(tr("Konto erstellen", "Create account")) and hasClickAction())
        create.performScrollTo().performClick()
        field("email", "synthetic@example.invalid")
        field("password", "💡".repeat(7))
        secure(true)
        field("repeat", "💡".repeat(7))
        ui.onNodeWithTag("agree").performScrollTo().performClick()
        create.assertIsNotEnabled()
        field("password", "💡".repeat(18))
        field("repeat", "💡".repeat(18))
        create.assertIsEnabled()
        field("password", "💡".repeat(18) + "a")
        field("repeat", "💡".repeat(18) + "a")
        create.assertIsNotEnabled()
        field("password", "")
        secure(true)
        field("repeat", "")
        secure(false)
    }
}
