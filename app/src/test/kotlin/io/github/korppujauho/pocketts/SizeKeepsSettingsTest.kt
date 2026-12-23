package io.github.korppujauho.pocketts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.SettingsDialog
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Changing Settings › UI › Size redraws everything larger or smaller, and Settings stays where it was. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class SizeKeepsSettingsTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun theOpenTabStays() {
        var scale by mutableStateOf(1f)
        rule.setContent { PocketTsTheme(scale = scale) { SettingsDialog(VoiceSettings(), Example.noSettings, {}) } }
        rule.onNodeWithText("UI").performClick()
        rule.onNodeWithText("UI").assertIsSelected()
        scale = 0.9f
        rule.waitForIdle()
        rule.onNodeWithText("UI").assertIsSelected()
        scale = 1.2f
        rule.waitForIdle()
        rule.onNodeWithText("UI").assertIsSelected()
    }
}
