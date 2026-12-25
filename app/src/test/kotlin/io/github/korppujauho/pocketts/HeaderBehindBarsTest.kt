package io.github.korppujauho.pocketts

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import io.github.korppujauho.pocketts.ui.ConnectScreen
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ServerScreen
import io.github.korppujauho.pocketts.ui.TsColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Over a background picture, the header's colour goes on behind the status bar, or the navigation bar when it's at the bottom. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class HeaderBehindBarsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val top = 90
    private val bottom = 140

    private val white = android.graphics.Bitmap.createBitmap(8, 8, android.graphics.Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }

    /** [screen] over [picture], with a status and a navigation bar. */
    private fun show(picture: android.graphics.Bitmap = white, screen: @Composable () -> Unit) {
        rule.setContent { PocketTsTheme(TsColors.Dark.overPicture(), picture = picture.asImageBitmap(), solid = TsColors.Dark) { screen() } }
        rule.runOnUiThread {
            val bars = WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, top, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, bottom)).build()
            ViewCompat.dispatchApplyWindowInsets(rule.activity.window.decorView, bars)
        }
        rule.waitForIdle()
    }

    private fun pixels(screen: @Composable () -> Unit): PixelMap {
        show(screen = screen)
        return rule.onRoot().captureToImage().toPixelMap()
    }

    // At the left edge, where the header has no buttons: in the bar and in the header beside it
    private fun PixelMap.statusBar() = this[2, top / 2]
    private fun PixelMap.topHeader() = this[2, top + 20]
    private fun PixelMap.navigationBar() = this[2, height - bottom / 2]
    private fun PixelMap.bottomHeader() = this[2, height - bottom - 20]

    private fun server(buttons: VoiceSettings.Buttons) = pixels {
        ServerScreen(Example.state().copy(voice = VoiceSettings(buttons = buttons)), Example.noActions, voices = Example.voices())
    }

    @Test
    fun behindTheStatusBar() {
        val p = server(VoiceSettings.Buttons.HEADER)
        assertEquals(p.topHeader(), p.statusBar())
        // The other end isn't the header's: the picture shows there, as in the gaps
        assertNotEquals(p.topHeader(), p.navigationBar())
    }

    @Test
    fun behindTheNavigationBarWithTheHeaderAtTheBottom() {
        val p = server(VoiceSettings.Buttons.ALL_BOTTOM)
        assertEquals(p.bottomHeader(), p.navigationBar())
        assertNotEquals(p.bottomHeader(), p.statusBar())
    }

    /** Pictures of both, over light stripes (docs/screenshots/). The bars' own icons aren't drawn here. */
    private fun shot(name: String, buttons: VoiceSettings.Buttons) {
        val stripes = android.graphics.Bitmap.createBitmap(300, 650, android.graphics.Bitmap.Config.ARGB_8888).apply {
            val c = android.graphics.Canvas(this)
            val paint = android.graphics.Paint()
            for (y in 0 until 650 step 13) {
                paint.color = android.graphics.Color.HSVToColor(floatArrayOf(y * 0.5f, 0.4f, 0.9f))
                c.drawRect(0f, y.toFloat(), 300f, y + 13f, paint)
            }
        }
        show(stripes) {
            ServerScreen(Example.state().copy(voice = VoiceSettings(buttons = buttons)), Example.noActions, voices = Example.voices())
        }
        rule.onRoot().captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/$name.png")
    }

    @Test
    fun pictureHeaderAtTheTop() = shot("background-header-top", VoiceSettings.Buttons.HEADER)

    @Test
    fun pictureHeaderAtTheBottom() = shot("background-header-bottom", VoiceSettings.Buttons.ALL_BOTTOM)

    @Test
    fun theServerListToo() {
        val p = pixels {
            ConnectScreen(
                "Jamie", "ts.example.com", "", emptyList(), null, Example.noConnect,
                voice = VoiceSettings(buttons = VoiceSettings.Buttons.ALL_BOTTOM), settingsActions = Example.noSettings,
            )
        }
        assertEquals(p.bottomHeader(), p.navigationBar())
        assertNotEquals(Color.White, p.navigationBar())
    }
}
