package io.github.korppujauho.pocketts

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import io.github.korppujauho.pocketts.proto.Chat
import io.github.korppujauho.pocketts.ui.ChatPanel
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.PokeCards
import io.github.korppujauho.pocketts.ui.TsColors
import io.github.korppujauho.pocketts.ui.WarningBanner
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Notices and menus are over the screens, not over the background picture: solid, however much of it shows through. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class NoticesSolidTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(content: @Composable () -> Unit) {
        val white = android.graphics.Bitmap.createBitmap(8, 8, android.graphics.Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }
        rule.setContent {
            PocketTsTheme(TsColors.Dark.overPicture(1f), picture = white.asImageBitmap(), solid = TsColors.Dark) {
                Box(Modifier.fillMaxSize()) { content() }
            }
        }
        rule.waitForIdle()
    }

    /** How much of it is exactly [color]. See-through, over a white picture, none is. */
    private fun SemanticsNodeInteraction.share(color: Color): Float {
        val p: PixelMap = captureToImage().toPixelMap()
        var same = 0
        for (y in 0 until p.height step 4) for (x in 0 until p.width step 4) if (p[x, y] == color) same++
        return same * 16f / (p.width * p.height)
    }

    @Test
    fun aPoke() {
        show { PokeCards(listOf(Chat.Poke(1, Example.T0, 1, "Lee", "", "Come to Gaming!")), {}) }
        assertTrue(rule.onRoot().share(TsColors.Dark.card) > 0.05f)
    }

    @Test
    fun aWarning() {
        show { WarningBanner("Wrong password", {}) }
        assertTrue(rule.onRoot().share(TsColors.Dark.errorBg) > 0.03f)
    }

    @Test
    fun theChatsPictureMenu() {
        show { ChatPanel(Example.state(), Chat.Key.Channel(1), {}, {}, { _, _ -> }, { _, _ -> }) }
        rule.onNodeWithContentDescription("Send a picture").performClick()
        rule.waitForIdle()
        assertTrue(rule.onNode(isPopup()).share(TsColors.Dark.card) > 0.3f)
    }
}
