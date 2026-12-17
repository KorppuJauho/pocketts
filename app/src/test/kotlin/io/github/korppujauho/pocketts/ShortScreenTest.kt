@file:OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)

package io.github.korppujauho.pocketts

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ServerActions
import io.github.korppujauho.pocketts.ui.ServerScreen
import io.github.korppujauho.pocketts.ui.View
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A short screen (a network radio's 432 × 240 landscape screen, issue #178, or a phone turned sideways): the buttons in
 * a column on the left, no header, and the channels or the chat in the rest. Pictures in docs/screenshots/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w432dp-h240dp-land-mdpi", sdk = [30])
class ShortScreenTest {
    init {
        io.github.korppujauho.pocketts.ui.chatNow = { Example.T0 + 600_000 }
    }

    @get:Rule
    val compose = createComposeRule()

    private val ptt = Example.state().copy(voice = VoiceSettings(activation = VoiceSettings.Activation.PTT), micAllowed = true, pttHeld = true)

    private fun picture(name: String) {
        compose.waitForIdle()
        captureScreenRoboImage("${roborazziSystemPropertyOutputDirectory()}/$name.png")
    }

    @Test
    fun channels() {
        compose.setContent { PocketTsTheme { ServerScreen(ptt, Example.noActions, voices = Example.voices(setOf(1, 3, 4))) } }
        picture("short-radio-channels")
    }

    @Test
    fun chat() {
        compose.setContent { PocketTsTheme { ServerScreen(Example.chatState(), Example.noActions, voices = Example.voices(), startView = View.CHAT) } }
        picture("short-radio-chat")
    }

    @Test
    fun moreMenu() {
        compose.setContent { PocketTsTheme { ServerScreen(ptt, Example.noActions, voices = Example.voices(setOf(1, 3, 4))) } }
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Share").assertExists()
        compose.onNodeWithText("Servers").assertExists()
        compose.onNodeWithText("Settings").assertExists()
        picture("short-radio-more")
    }

    @Test
    fun buttonsInTheSideColumn() {
        var left = 0
        val actions = object : ServerActions by Example.noActions {
            override fun disconnect() { left++ }
        }
        compose.setContent { PocketTsTheme { ServerScreen(ptt, actions, voices = Example.voices()) } }
        // No header, no floating talk button: one talk button, in the column
        compose.onAllNodesWithText("PocketTS").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Hold to talk").assertCountEquals(1)
        compose.onNodeWithContentDescription("Microphone").assertExists()
        compose.onNodeWithContentDescription("Sound").assertExists()
        compose.onNodeWithContentDescription("Disconnect").performClick()
        assertEquals(1, left)
    }
}

/** A phone turned sideways is a short screen too. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w891dp-h411dp-land-xxhdpi", sdk = [36])
class ShortScreenSidewaysTest {
    init {
        io.github.korppujauho.pocketts.ui.chatNow = { Example.T0 + 600_000 }
    }

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun sideways() {
        compose.setContent { PocketTsTheme { ServerScreen(Example.state(), Example.noActions, voices = Example.voices()) } }
        compose.onNodeWithContentDescription("More").assertExists()
        compose.waitForIdle()
        captureScreenRoboImage("${roborazziSystemPropertyOutputDirectory()}/short-phone-sideways.png")
    }
}

/** An upright phone keeps the header and the buttons above the view. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class TallScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun noSideColumn() {
        compose.setContent { PocketTsTheme { ServerScreen(Example.state(), Example.noActions, voices = Example.voices()) } }
        compose.onAllNodesWithContentDescription("More").assertCountEquals(0)
        compose.onNodeWithText("PocketTS").assertExists()
    }
}

/** The connect screen and Settings on the radio's 432 × 240 screen: tabs in one row, or in a column on the left. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w432dp-h240dp-land-mdpi", sdk = [30])
class ShortConnectAndSettingsTest {
    @get:Rule
    val compose = createComposeRule()

    private val favourites = listOf(
        Favorite("ts.example.com", "Friends", auto = true),
        Favorite("voice.example.org:9988"),
        Favorite("192.0.2.10:9987", "Test server", folder = "Work"),
    )

    private fun connect(favs: List<Favorite> = favourites) = compose.setContent {
        PocketTsTheme {
            io.github.korppujauho.pocketts.ui.ConnectScreen("Jamie", "ts.example.com", "", favs, null, Example.noConnect, settingsActions = Example.noSettings)
        }
    }

    private fun picture(name: String) {
        compose.waitForIdle()
        captureScreenRoboImage("${roborazziSystemPropertyOutputDirectory()}/$name.png")
    }

    private val connectTab = androidx.compose.ui.test.hasText("Connect") and androidx.compose.ui.test.isSelectable()

    @Test
    fun favouritesFirst() {
        connect()
        compose.onNodeWithText("Friends").assertExists()
        compose.onAllNodesWithText("PocketTS").assertCountEquals(0) // no header
        picture("short-radio-connect")
    }

    @Test
    fun theConnectTab() {
        connect()
        compose.onNode(connectTab).performClick()
        compose.onNodeWithText("Nickname").assertExists()
        compose.onNodeWithText("Friends").assertDoesNotExist()
        picture("short-radio-connect-form")
    }

    @Test
    fun withoutFavouritesTheFormComesFirst() {
        connect(emptyList())
        compose.onNodeWithText("Nickname").assertExists()
        compose.onAllNodesWithText("Favourites").assertCountEquals(0)
    }

    @Test
    fun settings() {
        compose.setContent { PocketTsTheme { io.github.korppujauho.pocketts.ui.SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 0) } }
        compose.onNodeWithText("Playback").performClick()
        compose.onNodeWithText("Use connected headphones").assertExists()
        compose.onNodeWithText("General").performClick()
        picture("short-radio-settings")
    }
}

/** The same on a phone turned sideways. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w891dp-h411dp-land-xxhdpi", sdk = [36])
class SidewaysConnectAndSettingsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun connect() {
        compose.setContent {
            PocketTsTheme {
                io.github.korppujauho.pocketts.ui.ConnectScreen(
                    "Jamie", "ts.example.com", "", listOf(Favorite("ts.example.com", "Friends", auto = true), Favorite("voice.example.org:9988")),
                    null, Example.noConnect, settingsActions = Example.noSettings,
                )
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("${roborazziSystemPropertyOutputDirectory()}/short-phone-connect.png")
    }

    @Test
    fun settings() {
        compose.setContent { PocketTsTheme { io.github.korppujauho.pocketts.ui.SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 0) } }
        compose.waitForIdle()
        captureScreenRoboImage("${roborazziSystemPropertyOutputDirectory()}/short-phone-settings.png")
    }
}
