package com.handscript.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.handscript.app.presentation.studio.ProfileShortcut
import com.handscript.app.presentation.studio.actionColors
import com.handscript.app.presentation.studio.tr
import com.handscript.app.presentation.theme.HandScriptTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class StudioAccessibilityTest {
    @get:Rule val ui = createComposeRule()

    @Test fun profileControlKeepsItsAccessibleLabelAndSizeWhenAnInitialIsShown() {
        val name = mutableStateOf("")
        var visits = 0
        ui.setContent { HandScriptTheme { ProfileShortcut(name.value) { visits++ } } }
        for (text in listOf("", "Sky", "🌿 Test")) {
            ui.runOnIdle { name.value = text }
            ui.onNodeWithContentDescription(tr("Mein Profil", "My profile"))
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
                .assertHasClickAction().performClick()
        }
        ui.runOnIdle { assertEquals(3,visits) }
    }

    private fun contrast(a: Color, b: Color): Float {
        val x = a.luminance()
        val y = b.luminance()
        return (maxOf(x,y) + .05f) / (minOf(x,y) + .05f)
    }

    @Test fun activeHomeTextHasAtLeastFourAndAHalfToOneContrast() {
        val night = mutableStateOf(false)
        val pairs = mutableMapOf<String,Float>()
        ui.setContent {
            HandScriptTheme(darkTheme = night.value) {
                val theme = MaterialTheme.colorScheme
                val prefix = if (night.value) "dark" else "light"
                pairs["$prefix helper"] = contrast(theme.onSurfaceVariant,theme.background)
                pairs["$prefix action"] = contrast(theme.primary,theme.surface)
                pairs["$prefix account"] = contrast(theme.primary,theme.primaryContainer)
                pairs["$prefix body"] = contrast(theme.onSurface,theme.background)
                val card = if (night.value) Color(0xff363553) else Color(0xffe6e3ff)
                pairs["$prefix status"] = contrast(theme.onSurfaceVariant,card)
            }
        }
        ui.runOnIdle { night.value = true }
        ui.runOnIdle {
            assertEquals(10,pairs.size)
            actionColors.forEachIndexed { i, color -> pairs["gradient $i"] = contrast(Color.White,color) }
            pairs.forEach { (key,value) -> assertTrue("$key $value",value >= 4.5f) }
        }
    }
}
