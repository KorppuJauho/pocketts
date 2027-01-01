package io.github.korppujauho.pocketts

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.SettingsContent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A settings tab opens at its top, however far down the one before was scrolled. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsTabTopTest {
    @get:Rule val rule = createComposeRule()

    private fun fromTheBottomOfGeneral() {
        rule.setContent { PocketTsTheme { SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 0) } }
        rule.onNodeWithText("Show admin functions").performScrollTo()
        rule.onNodeWithText("Advanced").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("About").assertIsDisplayed()
    }

    @Test @Config(qualifiers = "w411dp-h500dp-xxhdpi")
    fun upright() = fromTheBottomOfGeneral()

    /** Turned sideways, the tabs are beside the settings. */
    @Test @Config(qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun sideways() = fromTheBottomOfGeneral()
}
