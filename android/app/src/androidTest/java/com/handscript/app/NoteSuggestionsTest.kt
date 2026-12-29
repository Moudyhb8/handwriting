package com.handscript.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.handscript.app.presentation.studio.NoteSuggestions
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class NoteSuggestionsTest {
    @get:Rule val ui=createComposeRule()

    @Test fun ambiguousCharactersRequireExplicitChoice() {
        val picked=mutableListOf<String>()
        ui.setContent {
            var selected by remember { mutableStateOf("") }
            MaterialTheme {
                NoteSuggestions(listOf("0","o"),selected) {
                    selected=it
                    picked+=it
                }
            }
        }
        ui.onNodeWithText("0").assertIsNotSelected()
        ui.onNodeWithText("o").assertIsNotSelected()
        ui.runOnIdle { assertTrue(picked.isEmpty()) }
        ui.onNodeWithText("o").performClick().assertIsSelected()
        ui.onNodeWithText("0").assertIsNotSelected()
        ui.runOnIdle { assertEquals(listOf("o"),picked) }
    }

    @Test fun singleSuggestionNeverSubmitsWhenDisplayed() {
        var picked:String?=null
        ui.setContent { MaterialTheme { NoteSuggestions(listOf("sch"),"") { picked=it } } }
        ui.runOnIdle { assertNull(picked) }
        ui.onNodeWithText("sch",substring=true).performClick()
        ui.runOnIdle { assertEquals("sch",picked) }
    }
}
