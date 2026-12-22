package io.github.korppujauho.pocketts

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ServerScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The header's search: typed, counted, ▲ ▼ going round the matches, ✕ back to the header. */
@RunWith(RobolectricTestRunner::class)
// A phone held upright: the header with its buttons (a short screen has them in the side column)
@Config(sdk = [36], qualifiers = "w400dp-h800dp")
class SearchBarTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun findsGoesRoundAndCloses() {
        compose.setContent { PocketTsTheme { ServerScreen(Example.state(), Example.noActions, voices = Example.voices()) } }
        compose.onNodeWithContentDescription("Search").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("squad")
        compose.onNodeWithText("1/2").assertIsDisplayed()
        compose.onNodeWithContentDescription("Next match").performClick()
        compose.onNodeWithText("2/2").assertIsDisplayed()
        // Past the last, round to the first; and back again from there
        compose.onNodeWithContentDescription("Next match").performClick()
        compose.onNodeWithText("1/2").assertIsDisplayed()
        compose.onNodeWithContentDescription("Previous match").performClick()
        compose.onNodeWithText("2/2").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close search").performClick()
        compose.onNodeWithContentDescription("Search").assertIsDisplayed()
    }

    @Test
    fun nothingFoundSaysSo() {
        compose.setContent { PocketTsTheme { ServerScreen(Example.state(), Example.noActions, voices = Example.voices(), startSearch = "") } }
        compose.onNode(hasSetTextAction()).performTextInput("zzz")
        compose.onNodeWithText("0/0").assertIsDisplayed()
        compose.onNodeWithContentDescription("No matches").assertExists()
    }
}
