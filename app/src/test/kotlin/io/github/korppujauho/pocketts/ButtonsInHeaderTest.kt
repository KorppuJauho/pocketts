package io.github.korppujauho.pocketts

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ServerActions
import io.github.korppujauho.pocketts.ui.ServerScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Settings › UI › Buttons › In the header: the buttons move into the header, and the bar under it goes. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class ButtonsInHeaderTest {
    @get:Rule val rule = createComposeRule()

    private var micTaps = 0
    private val actions = object : ServerActions by Example.noActions {
        override fun toggleMic() { micTaps++ }
    }

    private fun show(voice: VoiceSettings, whisper: Boolean = false) = rule.setContent {
        val s = Example.state()
        PocketTsTheme {
            ServerScreen(
                s.copy(voice = voice, whisperTo = if (whisper) Session.WhisperList(people = listOf(5)) else Session.WhisperList()),
                actions, voices = Example.voices(),
            )
        }
    }

    @Test
    fun theButtonsAreInTheHeader() {
        show(VoiceSettings(buttons = VoiceSettings.Buttons.HEADER))
        // One microphone button (the header's: no bar under it), and it works
        rule.onAllNodesWithContentDescription("Microphone").assertCountEquals(1)
        rule.onNodeWithContentDescription("Microphone").performClick()
        assertEquals(1, micTaps)
        // The app's name gives them its place
        rule.onAllNodesWithText("PocketTS").assertCountEquals(0)
    }

    /** Push-to-talk: a hold button in the header; the round floating one only when it's switched on. */
    @Test
    fun pushToTalkInTheHeader() {
        show(VoiceSettings(buttons = VoiceSettings.Buttons.HEADER, activation = VoiceSettings.Activation.PTT, floatingPtt = false), whisper = true)
        rule.onAllNodesWithContentDescription("Hold to talk").assertCountEquals(1)
        rule.onAllNodesWithContentDescription("Hold to whisper").assertCountEquals(1)
    }

    @Test
    fun theFloatingButtonToo() {
        show(VoiceSettings(buttons = VoiceSettings.Buttons.HEADER, activation = VoiceSettings.Activation.PTT, floatingPtt = true))
        rule.onAllNodesWithContentDescription("Hold to talk").assertCountEquals(2)
    }

    /** A narrow phone: search and favourites go into a menu, so the talk buttons fit. */
    @Test
    @Config(qualifiers = "w360dp-h780dp-xxhdpi")
    fun foldedOnANarrowPhone() {
        show(VoiceSettings(buttons = VoiceSettings.Buttons.HEADER, activation = VoiceSettings.Activation.PTT, floatingPtt = false), whisper = true)
        rule.onAllNodesWithContentDescription("Servers").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("More").assertCountEquals(1)
        rule.onAllNodesWithContentDescription("Hold to talk").assertCountEquals(1)
    }

    @Test
    fun underTheHeaderAsBefore() {
        show(VoiceSettings())
        rule.onAllNodesWithText("PocketTS").assertCountEquals(1)
        rule.onAllNodesWithContentDescription("Microphone").assertCountEquals(1)
    }

    /** "Buttons at the bottom" from before carries over; the choice is kept and read back. */
    @Test
    fun theOldChoiceCarriesOver() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = context.getSharedPreferences("voice", android.content.Context.MODE_PRIVATE)
        prefs.edit().clear().putBoolean("controlsAtBottom", true).commit()
        assertEquals(VoiceSettings.Buttons.BOTTOM, VoiceSettings.load(context).buttons)
        prefs.edit().clear().commit()
        assertEquals(VoiceSettings.Buttons.UNDER_HEADER, VoiceSettings.load(context).buttons)
        VoiceSettings(buttons = VoiceSettings.Buttons.HEADER).save(context)
        assertEquals(VoiceSettings.Buttons.HEADER, VoiceSettings.load(context).buttons)
        VoiceSettings(buttons = VoiceSettings.Buttons.ALL_BOTTOM).save(context)
        assertEquals(VoiceSettings.Buttons.ALL_BOTTOM, VoiceSettings.load(context).buttons)
        prefs.edit().clear().commit()
    }

    /** Everything at the bottom: the header with the buttons in it, below the channels and the Channels/Chat switch. */
    @Test
    fun everythingAtTheBottom() {
        show(VoiceSettings(buttons = VoiceSettings.Buttons.ALL_BOTTOM, activation = VoiceSettings.Activation.PTT, floatingPtt = false))
        rule.onAllNodesWithContentDescription("Microphone").assertCountEquals(1)
        rule.onAllNodesWithContentDescription("Hold to talk").assertCountEquals(1)
        val mic = rule.onNodeWithContentDescription("Microphone").getBoundsInRoot()
        val channels = rule.onNodeWithText("Channels").getBoundsInRoot()
        // The switch above the header, the header in the screen's lower end
        assert(channels.bottom < mic.top) { "switch $channels, header $mic" }
        assert(mic.top > 800.dp) { "header $mic" }
        rule.onNodeWithContentDescription("Microphone").performClick()
        assertEquals(1, micTaps)
    }
}
