@file:OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)

package io.github.korppujauho.pocketts

import android.content.Context
import android.view.KeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.TalkButtonPicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The talk button (Settings › General): any button held talks, in push-to-talk mode, while the app is on screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class TalkButtonTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun eitherVolumeButtonIsBoth() {
        val chosen = TalkKey.choose(KeyEvent.KEYCODE_VOLUME_UP)
        assertTrue(TalkKey.matches(chosen, KeyEvent.KEYCODE_VOLUME_UP))
        assertTrue(TalkKey.matches(chosen, KeyEvent.KEYCODE_VOLUME_DOWN))
        assertFalse(TalkKey.matches(chosen, KeyEvent.KEYCODE_F1))
        assertTrue(TalkKey.matches(KeyEvent.KEYCODE_F1, KeyEvent.KEYCODE_F1))
        assertFalse(TalkKey.matches(0, KeyEvent.KEYCODE_F1))
    }

    @Test
    fun whichButtonsCanBeChosen() {
        assertTrue(TalkKey.canBe(KeyEvent.KEYCODE_F1, printing = false))
        assertTrue(TalkKey.canBe(261, printing = false)) // a radio's own button, with only a number
        assertFalse(TalkKey.canBe(KeyEvent.KEYCODE_A, printing = true)) // typing
        assertFalse(TalkKey.canBe(KeyEvent.KEYCODE_BACK, printing = false))
        assertFalse(TalkKey.canBe(KeyEvent.KEYCODE_HEADSETHOOK, printing = false)) // the headset option's
    }

    @Test
    fun names() {
        // Android's names come from its own table (not in the tests), so given here as it gives them
        assertEquals("F1", TalkKey.name(KeyEvent.KEYCODE_F1) { "KEYCODE_F1" })
        assertNull(TalkKey.name(900) { "900" }) // Android has no name for it: shown as "Button 900"
    }

    @Test
    fun volumeButtonsOptionCarriesOver() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = app.getSharedPreferences("voice", Context.MODE_PRIVATE)
        prefs.edit().clear().putBoolean("volumeKeysPtt", true).commit()
        val v = VoiceSettings.load(app)
        assertTrue(v.talkKeyOn)
        assertTrue(TalkKey.isVolume(v.talkKey))
        v.copy(talkKey = KeyEvent.KEYCODE_F1).save(app)
        assertFalse(prefs.contains("volumeKeysPtt"))
        assertEquals(KeyEvent.KEYCODE_F1, VoiceSettings.load(app).talkKey)
        // Off, the button is kept for when it's on again
        VoiceSettings.load(app).copy(talkKeyOn = false).save(app)
        assertFalse(VoiceSettings.load(app).talkKeyOn)
        assertEquals(KeyEvent.KEYCODE_F1, VoiceSettings.load(app).talkKey)
        // Without the old option on, there's none, and it's off
        prefs.edit().clear().commit()
        assertEquals(0, VoiceSettings.load(app).talkKey)
        assertFalse(VoiceSettings.load(app).talkKeyOn)
    }

    @Test
    fun pickingAButton() {
        var used: Int? = null
        compose.setContent { PocketTsTheme { TalkButtonPicker(0, onUse = { used = it }, onHeadset = {}, onDismiss = {}) } }
        compose.onNodeWithText("Waiting for a button…").assertExists()
        compose.onNode(isFocused()).performKeyInput { pressKey(Key.F1) }
        compose.onNodeWithText("Use").performClick()
        assertEquals(KeyEvent.KEYCODE_F1, used)
    }

    @Test
    fun aVolumeButtonPicksBoth() {
        var used: Int? = null
        compose.setContent { PocketTsTheme { TalkButtonPicker(0, onUse = { used = it }, onHeadset = {}, onDismiss = {}) } }
        compose.onNode(isFocused()).performKeyInput { pressKey(Key.VolumeUp) }
        compose.onNodeWithText("Volume buttons").assertExists()
        compose.waitForIdle()
        captureScreenRoboImage("${roborazziSystemPropertyOutputDirectory()}/popup-talk-button.png")
        compose.onNodeWithText("Use").performClick()
        assertTrue(TalkKey.isVolume(used!!))
    }

    @Test
    fun theHeadsetButtonTurnsOnTheHeadsetOption() {
        var headset = false
        compose.setContent { PocketTsTheme { TalkButtonPicker(0, onUse = {}, onHeadset = { headset = true }, onDismiss = {}) } }
        compose.onNode(isFocused()).performKeyInput { pressKey(Key.HeadsetHook) }
        assertTrue(headset)
        compose.onNodeWithText("That's your headphones' button", substring = true).assertExists()
    }

    @Test
    fun clearing() {
        var used: Int? = null
        compose.setContent { PocketTsTheme { TalkButtonPicker(KeyEvent.KEYCODE_F1, onUse = { used = it }, onHeadset = {}, onDismiss = {}) } }
        compose.onNodeWithText("Clear").performClick()
        assertEquals(0, used)
    }
}

/** Ticking the hardware talk button with no button chosen yet asks for one first. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class TalkButtonSettingTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun tickingWithoutAButtonOpensThePicker() {
        compose.setContent {
            PocketTsTheme { io.github.korppujauho.pocketts.ui.SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 0) }
        }
        compose.onNodeWithText("Hardware talk button").performClick()
        compose.onNodeWithText("Waiting for a button…").assertExists()
    }
}

/** A radio's talk-button broadcasts talk only for someone who chose its PTT key, connected in push-to-talk mode. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class RadioBroadcastsTest {
    @get:Rule
    val compose = createComposeRule()

    private val radio = VoiceSettings(activation = VoiceSettings.Activation.PTT, talkKeyOn = true, talkKey = TalkKey.PTT)
    private val connected = Session.UiState(phase = Session.Phase.CONNECTED, voice = radio)

    @Test
    fun whenTheyTalk() {
        assertTrue(PttBroadcasts.acting(connected))
        assertFalse(PttBroadcasts.acting(connected.copy(voice = radio.copy(talkKeyOn = false)))) // the setting off
        assertFalse(PttBroadcasts.acting(connected.copy(voice = radio.copy(talkKey = KeyEvent.KEYCODE_VOLUME_DOWN)))) // another button
        assertFalse(PttBroadcasts.acting(connected.copy(voice = radio.copy(activation = VoiceSettings.Activation.VAD)))) // not push-to-talk
        assertFalse(PttBroadcasts.acting(connected.copy(phase = Session.Phase.IDLE))) // not connected
    }

    @Test
    fun theSettingSaysSo() {
        compose.setContent { PocketTsTheme { io.github.korppujauho.pocketts.ui.SettingsContent(radio, Example.noSettings, {}, startTab = 0) } }
        compose.onNodeWithText("PTT").assertExists()
        compose.onNodeWithText("A radio's PTT button also talks with the screen off or another app in front.").assertExists()
    }
}
