package io.github.korppujauho.pocketts

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.SettingsDialog
import io.github.korppujauho.pocketts.ui.TsColors
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Changing Settings › UI › Size or the background picture redraws everything, and Settings stays where it was. */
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

    /** A background picture chosen, changed or removed in Settings: Settings stays open, at the same tab. */
    @Test
    fun aBackgroundPictureKeepsSettingsOpen() {
        fun picture() = android.graphics.Bitmap.createBitmap(4, 4, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
        var shown by mutableStateOf<ImageBitmap?>(null)
        rule.setContent {
            PocketTsTheme(if (shown == null) TsColors.Dark else TsColors.Dark.overPicture(), picture = shown, solid = TsColors.Dark) {
                // As the screens keep it: open or not is remembered by the screen under Settings
                var open by remember { mutableStateOf(false) }
                Text("Open", Modifier.clickable { open = true })
                if (open) SettingsDialog(VoiceSettings(), Example.noSettings, {})
            }
        }
        rule.onNodeWithText("Open").performClick()
        rule.onNodeWithText("UI").performClick()
        for (next in listOf(picture(), picture(), null)) {
            shown = next
            rule.waitForIdle()
            rule.onNodeWithText("UI").assertIsSelected()
        }
    }
}
