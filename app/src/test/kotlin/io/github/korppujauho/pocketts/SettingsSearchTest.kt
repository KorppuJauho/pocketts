package io.github.korppujauho.pocketts

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.SettingsContent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Searching Settings: found from any tab by name or explanation, and picked straight into its tab. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class SettingsSearchTest {
    @get:Rule
    val compose = createComposeRule()

    private fun open() {
        compose.setContent { PocketTsTheme { SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 3) } }
        compose.onNodeWithContentDescription("Search settings").performClick()
    }

    @Test
    fun foundFromAnotherTabAndPicked() {
        open()
        compose.onNode(hasSetTextAction()).performTextInput("gain")
        // On the Capture tab, found from the UI tab; its tab is named in the result
        compose.onNodeWithText("Automatic gain control").assertIsDisplayed()
        compose.onAllNodesWithText("Capture").assertCountEquals(2) // the tab, and the result's tab name
        compose.onNodeWithText("Automatic gain control").performClick()
        compose.onNodeWithText("Capture").assertIsSelected()
        compose.onNodeWithText("Automatic gain control").assertIsDisplayed()
        // The search is closed again
        compose.onNodeWithContentDescription("Search settings").assertIsDisplayed()
    }

    @Test
    fun foundByItsExplanation() {
        open()
        // "thumb" is only in the explanation of Buttons at the bottom, which is shown so it's clear why
        compose.onNode(hasSetTextAction()).performTextInput("thumb")
        compose.onNodeWithText("Buttons at the bottom").assertIsDisplayed()
    }

    @Test
    fun nothingFound() {
        open()
        compose.onNode(hasSetTextAction()).performTextInput("zzzz")
        compose.onNodeWithText("No matching settings").assertIsDisplayed()
    }
}
