package io.github.korppujauho.pocketts

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.korppujauho.pocketts.ui.Pop
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.PopColors
import io.github.korppujauho.pocketts.ui.Ts
import io.github.korppujauho.pocketts.ui.TsColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The screens take their colours from the theme they're shown in. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun defaultColours() {
        var seen: TsColors? = null
        compose.setContent { PocketTsTheme { seen = Ts } }
        compose.waitForIdle()
        assertEquals(TsColors(), seen)
        assertEquals(Color(0xFF3B82F6), seen?.accent)
    }

    @Test
    fun anotherSetReachesEveryone() {
        val red = TsColors(accent = Color.Red, page = Color.Black, pop = PopColors(field = Color.Green))
        val seen = mutableListOf<Color>()
        compose.setContent {
            PocketTsTheme(red) {
                seen += Ts.accent
                seen += Pop.field
                seen += MaterialTheme.colorScheme.primary // Material's own parts (switches, text boxes) follow too
                seen += MaterialTheme.colorScheme.background
            }
        }
        compose.waitForIdle()
        assertEquals(listOf(Color.Red, Color.Green, Color.Red, Color.Black), seen.take(4))
    }

    @Test
    fun todaysCornersByDefault() {
        var corner: androidx.compose.ui.graphics.Shape? = null
        compose.setContent { PocketTsTheme { corner = io.github.korppujauho.pocketts.ui.TsShape.corner(12.dp) } }
        compose.waitForIdle()
        assertEquals(androidx.compose.foundation.shape.RoundedCornerShape(12.dp), corner)
    }

    @Test
    fun squareCornersReachEveryone() {
        // A theme with square corners and square buttons, as a classic light theme might have
        val square = io.github.korppujauho.pocketts.ui.TsShapes(radius = { 0.dp }, button = androidx.compose.ui.graphics.RectangleShape)
        val seen = mutableListOf<androidx.compose.ui.graphics.Shape>()
        compose.setContent {
            PocketTsTheme(shapes = square) {
                seen += io.github.korppujauho.pocketts.ui.TsShape.corner(12.dp)
                seen += io.github.korppujauho.pocketts.ui.TsShape.top(28.dp)
                seen += io.github.korppujauho.pocketts.ui.TsShape.button
            }
        }
        compose.waitForIdle()
        assertEquals(
            listOf(
                androidx.compose.foundation.shape.RoundedCornerShape(0.dp),
                androidx.compose.foundation.shape.RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp),
                androidx.compose.ui.graphics.RectangleShape,
            ),
            seen.take(3),
        )
    }

    @Test
    fun aBackgroundPictureShowsAsItIs() {
        val plain = TsColors()
        val through = plain.overPicture()
        // Today's screens are solid: nothing behind them would show
        assertEquals(1f, plain.page.alpha)
        assertEquals(1f, plain.panel.alpha)
        // A picture is seen as it is in the gaps, and a little through the boxes, which keep their own colour
        assertEquals(0f, through.page.alpha)
        assertTrue(through.panel.alpha >= 0.8f)
        assertTrue(through.card.alpha >= 0.8f)
        // Only the surfaces are see-through: the words keep the colours they had
        assertEquals(plain.text, through.text)
        assertEquals(plain.muted, through.muted)
        assertEquals(plain.accent, through.accent)
    }
}

/** A light theme turns Android's own parts and the status bar's icons light-theme too; the window follows the page. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LightThemeTest {
    @get:Rule
    val compose = androidx.compose.ui.test.junit4.createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private fun window() = compose.activity.window

    private fun statusBarsLight() = androidx.core.view.WindowCompat.getInsetsController(window(), window().decorView).isAppearanceLightStatusBars

    @Test
    fun light() {
        val page = Color(0xFFF4F5F7)
        var scheme: androidx.compose.material3.ColorScheme? = null
        compose.setContent { PocketTsTheme(TsColors(light = true, page = page)) { scheme = MaterialTheme.colorScheme } }
        compose.waitForIdle()
        assertTrue(statusBarsLight())
        // Material's light defaults underneath ours: its inverse surface is dark
        assertEquals(androidx.compose.material3.lightColorScheme().inverseSurface, scheme?.inverseSurface)
        assertEquals(page.toArgb(), (window().decorView.background as android.graphics.drawable.ColorDrawable).color)
    }

    @Test
    fun darkAsToday() {
        compose.setContent { PocketTsTheme { } }
        compose.waitForIdle()
        assertFalse(statusBarsLight())
        assertEquals(TsColors().page.toArgb(), (window().decorView.background as android.graphics.drawable.ColorDrawable).color)
    }

    @Test
    fun thePageIsThereUntilThePictureIsRead() {
        compose.setContent { PocketTsTheme(TsColors().overPicture(), picture = null, solid = TsColors()) { } }
        compose.waitForIdle()
        assertEquals(TsColors().page.toArgb(), (window().decorView.background as android.graphics.drawable.ColorDrawable).color)
    }

    @Test
    fun aPictureLeavesTheWindowBlackUnderIt() {
        // The page is see-through under a picture: what's under it is black, so no white flashes before it's drawn
        val picture = android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
        compose.setContent { PocketTsTheme(TsColors().overPicture(), picture = picture) { } }
        compose.waitForIdle()
        assertEquals(Color.Black.toArgb(), (window().decorView.background as android.graphics.drawable.ColorDrawable).color)
    }
}
