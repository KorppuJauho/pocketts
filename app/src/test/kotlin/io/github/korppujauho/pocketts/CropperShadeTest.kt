package io.github.korppujauho.pocketts

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.korppujauho.pocketts.ui.BackgroundCropper
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Placing a background picture: outside the frame is shaded, inside it is clear. Android 10's drawing filled a path's
 * hole too (the inside was shaded as well), so this is checked there and on today's Android.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [29, 36])
class CropperShadeTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun insideClearOutsideShaded() {
        // White, wider than the screen: the frame (the screen's shape) leaves white at both sides
        val white = android.graphics.Bitmap.createBitmap(800, 600, android.graphics.Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.WHITE)
        }
        rule.setContent { PocketTsTheme { BackgroundCropper(white, 411f / 891f, onCancel = {}) {} } }
        rule.waitForIdle()
        val pixels = rule.onNode(isDialog()).captureToImage().toPixelMap()
        val middle = pixels[pixels.width / 2, pixels.height / 2]
        // The picture's left edge, at the middle's height: outside the centred frame
        val side = (0 until pixels.width / 2).map { pixels[it, pixels.height / 2] }.first { it.red > 0.2f }
        assertTrue("inside the frame is clear: $middle", middle.red > 0.95f && middle.green > 0.95f)
        assertTrue("outside the frame is shaded: $side", side.red < 0.6f)
    }
}
