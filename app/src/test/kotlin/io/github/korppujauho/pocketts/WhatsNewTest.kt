package io.github.korppujauho.pocketts

import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.SettingsContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Settings › Advanced › About: the version, what changed in it, its license, and the ways to GitHub. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class WhatsNewTest {
    @get:Rule val rule = createComposeRule()
    private val opened = mutableListOf<String>()

    private fun show() = rule.setContent {
        val browser = object : UriHandler { override fun openUri(uri: String) { opened += uri } }
        androidx.compose.runtime.CompositionLocalProvider(LocalUriHandler provides browser) {
            PocketTsTheme { SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 4) }
        }
    }

    @Test
    fun theListIsReadAsTitlesAndTexts() {
        val changes = WhatsNew.parse("- **One:** first line\n  and `more`, see [the guide](https://example.com/a).\n- **Two:** second\n- No title\n")
        assertEquals(
            listOf(
                WhatsNew.Change("One", "First line and more, see the guide."),
                WhatsNew.Change("Two", "Second"),
                WhatsNew.Change("", "No title"),
            ),
            changes,
        )
    }

    /** A release without its part of the changelog would have no "What's new": the release workflow stops here. */
    @Test
    fun thisVersionIsInTheChangelog() {
        val changes = WhatsNew.load(RuntimeEnvironment.getApplication())
        assertTrue("CHANGELOG.md has nothing for ${BuildConfig.VERSION_NAME}", changes.isNotEmpty())
        assertTrue("every change has a title: $changes", changes.all { it.title.isNotEmpty() && it.text.isNotEmpty() })
    }

    @Test
    fun aboutShowsTheVersionAndItsChanges() {
        show()
        rule.onNodeWithText("PocketTS ${BuildConfig.VERSION_NAME}").assertExists()
        rule.onNodeWithText("What's new").performScrollTo().performClick()
        rule.onNodeWithText(WhatsNew.load(RuntimeEnvironment.getApplication()).first().title).assertExists()
        rule.onNodeWithText("Full changelog").performClick()
        // Not the releases page: Google Play's version doesn't lead to the APK
        assertEquals(listOf("https://github.com/KorppuJauho/pocketts/blob/main/CHANGELOG.md"), opened)
    }

    @Test
    fun theLicenseComesWithTheApp() {
        show()
        rule.onNodeWithText("License").performScrollTo().performClick()
        rule.onNodeWithText("GNU GENERAL PUBLIC LICENSE", substring = true).assertExists()
    }

    @Test
    fun theAdditionalTermsComeWithTheApp() {
        show()
        rule.onNodeWithText("Terms for modified versions").performScrollTo().performClick()
        // A paragraph is one line, for the phone to wrap
        rule.onNodeWithText("Based on PocketTS by KorppuJauho and contributors", substring = true).assertExists()
    }
}
