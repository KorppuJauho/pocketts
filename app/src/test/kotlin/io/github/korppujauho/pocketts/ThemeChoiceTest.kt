package io.github.korppujauho.pocketts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.SettingsActions
import io.github.korppujauho.pocketts.ui.SettingsContent
import io.github.korppujauho.pocketts.ui.TsColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Settings › UI › Theme and Size: which colours each choice gives, that Light reads easily, and the size's scaling. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class ThemeChoiceTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun eachChoicesColours() {
        assertEquals(TsColors(), TsColors.Dark)
        assertEquals(TsColors.Dark, TsColors.of("dark", phoneDark = false))
        assertEquals(TsColors.Light, TsColors.of("light", phoneDark = true))
        // Automatic: as the phone's dark mode is
        assertEquals(TsColors.Dark, TsColors.of("auto", phoneDark = true))
        assertEquals(TsColors.Light, TsColors.of("auto", phoneDark = false))
        // Something unknown (a later version's theme, gone back to this one): today's look
        assertEquals(TsColors.Dark, TsColors.of("glass", phoneDark = false))
        assertTrue(TsColors.Light.light)
    }

    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    /** Light's text reads easily (4.5 : 1, WCAG AA) on every surface it's drawn on, and so does what's written on fills. */
    @Test
    fun lightReadsEasily() {
        val c = TsColors.Light
        val surfaces = mapOf(
            "page" to c.page, "header" to c.header, "panel" to c.panel, "card" to c.card, "input" to c.input,
            "popup" to c.pop.bottom, "row" to c.row.compositeOver(c.panel),
        )
        val texts = mapOf(
            "text" to c.text, "title" to c.title, "bright" to c.bright, "username" to c.username, "muted" to c.muted,
            "faint" to c.faint, "event" to c.event, "tab" to c.tab, "placeholder" to c.placeholder, "spacer" to c.spacer,
            "spacerRepeat" to c.spacerRepeat, "redText" to c.redText, "sender" to c.sender, "talking" to c.talking,
            "accent" to c.accent, "you" to c.you, "afk" to c.afk, "whisper" to c.whisper, "amber" to c.amber, "shareText" to c.shareText,
        )
        val weak = mutableListOf<String>()
        for ((t, fg) in texts) for ((s, bg) in surfaces) {
            val r = contrast(fg, bg)
            if (r < 4.5f) weak += "$t on $s: ${"%.2f".format(r)}"
        }
        for ((name, fill) in mapOf("accentFill" to c.accentFill, "redButton" to c.redButton, "watch" to c.watch, "share" to c.share)) {
            val r = contrast(c.onFill, fill)
            if (r < 4.5f) weak += "onFill on $name: ${"%.2f".format(r)}"
        }
        // The chosen tab's shade carries only the tabs' names
        for ((t, fg) in mapOf("bright" to c.bright, "text" to c.text, "muted" to c.muted, "tab" to c.tab)) {
            val r = contrast(fg, c.selected.compositeOver(c.card))
            if (r < 4.5f) weak += "$t on the chosen tab: ${"%.2f".format(r)}"
        }
        assertTrue(contrast(c.errorText, c.errorBg) >= 4.5f)
        // Icons and marks (not text) need 3 : 1
        for ((name, mark) in mapOf("green" to c.green, "red" to c.red, "brand" to c.brand)) for ((s, bg) in surfaces) {
            val r = contrast(mark, bg)
            if (r < 3f) weak += "$name on $s: ${"%.2f".format(r)}"
        }
        assertEquals(emptyList<String>(), weak)
    }

    @Test
    fun aPictureIsLightenedUnderALightTheme() {
        val through = TsColors.Light.overPicture()
        assertEquals(Color.White, through.page.copy(alpha = 1f))
        assertTrue(through.page.alpha in 0.4f..0.8f)
        assertEquals(TsColors.Light.text, through.text)
        // Dark's as before: darkened
        assertEquals(Color.Black, TsColors.Dark.overPicture().page.copy(alpha = 1f))
    }

    /** Picture shows through: as before at the default, less or more either way, the boxes never under 60 % solid. */
    @Test
    fun howMuchThePictureShows() {
        for (base in listOf(TsColors.Dark, TsColors.Light)) {
            assertEquals(base.overPicture(), base.overPicture(0.5f))
            val less = base.overPicture(0f)
            val more = base.overPicture(1f)
            val usual = base.overPicture()
            assertTrue(less.page.alpha > usual.page.alpha && usual.page.alpha > more.page.alpha)
            for (pick in listOf<(TsColors) -> Color>({ it.panel }, { it.card }, { it.header }, { it.input }, { it.button })) {
                assertTrue(pick(less).alpha >= pick(usual).alpha && pick(usual).alpha >= pick(more).alpha)
                assertTrue(pick(more).alpha >= 0.6f)
            }
            // Only the surfaces: the words keep their colours
            assertEquals(base.text, more.text)
        }
    }

    /** Popups take the solid colours: they're over the screens, not over the picture. */
    @Test
    fun popupsAreSolid() {
        var screens: Color? = null
        var popups: Color? = null
        rule.setContent {
            PocketTsTheme(TsColors.Dark.overPicture(1f), solid = TsColors.Dark) {
                screens = io.github.korppujauho.pocketts.ui.Ts.panel
                io.github.korppujauho.pocketts.ui.Solid { popups = io.github.korppujauho.pocketts.ui.Ts.panel }
            }
        }
        rule.waitForIdle()
        assertTrue(screens!!.alpha < 1f)
        assertEquals(TsColors.Dark.panel, popups)
    }

    /** The size scales every dp and sp, and the screen's size in dp the other way, so layouts by the screen still fit. */
    @Test
    fun theSizeScalesEverything() {
        var plain = 0f
        var scaled = 0f
        var plainHeight = 0
        var scaledHeight = 0
        var scale by mutableStateOf(1f)
        rule.setContent {
            PocketTsTheme(scale = scale) {
                if (scale == 1f) {
                    plain = LocalDensity.current.density
                    plainHeight = LocalConfiguration.current.screenHeightDp
                } else {
                    scaled = LocalDensity.current.density
                    scaledHeight = LocalConfiguration.current.screenHeightDp
                }
            }
        }
        rule.waitForIdle()
        scale = 1.25f
        rule.waitForIdle()
        assertEquals(plain * 1.25f, scaled, 0.001f)
        assertEquals((plainHeight / 1.25f).toInt(), scaledHeight)
    }

    @Test
    fun keptAndReadBack() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        VoiceSettings(theme = "light", uiScale = 90, pictureShow = 75).save(context)
        val back = VoiceSettings.load(context)
        assertEquals(75, back.pictureShow)
        assertEquals(50, VoiceSettings().pictureShow)
        assertEquals("light", back.theme)
        assertEquals(90, back.uiScale)
        // Today's look and size until something is chosen
        assertEquals("dark", VoiceSettings().theme)
        assertEquals(100, VoiceSettings().uiScale)
    }

    private fun voicePrefs() = ApplicationProvider.getApplicationContext<android.content.Context>()
        .getSharedPreferences("voice", android.content.Context.MODE_PRIVATE)

    /** A new install starts Automatic; an update from a version without themes stays Dark; either is kept. */
    @Test
    fun theFirstStartsTheme() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val info = org.robolectric.Shadows.shadowOf(context.packageManager).getInternalMutablePackageInfo(context.packageName)

        voicePrefs().edit().clear().commit()
        info.firstInstallTime = 1_000L
        info.lastUpdateTime = 1_000L
        VoiceSettings.settleTheme(context)
        assertEquals("auto", VoiceSettings.load(context).theme)
        // Updated later: what the first start settled stays
        info.lastUpdateTime = 9_000L
        VoiceSettings.settleTheme(context)
        assertEquals("auto", VoiceSettings.load(context).theme)

        voicePrefs().edit().clear().commit()
        VoiceSettings.settleTheme(context)
        assertEquals("dark", VoiceSettings.load(context).theme)

        // Chosen in Settings: never changed by this
        VoiceSettings(theme = "light").save(context)
        VoiceSettings.settleTheme(context)
        assertEquals("light", VoiceSettings.load(context).theme)
    }

    /** The header keeps Android's size when the rest is made smaller, and grows with the rest. */
    @Test
    fun theHeaderIsNeverSmaller() {
        val seen = mutableMapOf<Float, Pair<Float, Float>>()
        var scale by mutableStateOf(1f)
        rule.setContent {
            PocketTsTheme(scale = scale) {
                val rest = LocalDensity.current.density
                io.github.korppujauho.pocketts.ui.NotSmaller { seen[scale] = rest to LocalDensity.current.density }
            }
        }
        for (s in listOf(1f, 0.85f, 1.2f)) {
            scale = s
            rule.waitForIdle()
        }
        val base = seen.getValue(1f).first
        assertEquals(base * 0.85f, seen.getValue(0.85f).first, 0.001f)
        assertEquals(base, seen.getValue(0.85f).second, 0.001f)
        assertEquals(base * 1.2f, seen.getValue(1.2f).second, 0.001f)
    }

    @Test
    fun choosingLightInSettingsKeepsIt() {
        val saved = mutableListOf<VoiceSettings>()
        val actions = object : SettingsActions by Example.noSettings {
            override fun save(voice: VoiceSettings) { saved += voice }
        }
        rule.setContent { PocketTsTheme { SettingsContent(VoiceSettings(), actions, {}, startTab = 3) } }
        rule.onNodeWithText("Light").performScrollTo().performClick()
        repeat(20) { if (saved.isEmpty()) { rule.waitForIdle(); rule.mainClock.advanceTimeBy(500) } }
        assertEquals("light", saved.last().theme)
    }
}
