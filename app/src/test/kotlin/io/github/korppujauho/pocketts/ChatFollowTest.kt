package io.github.korppujauho.pocketts

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import io.github.korppujauho.pocketts.proto.Chat
import io.github.korppujauho.pocketts.ui.ChatPanel
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The chat follows its newest line, unless someone scrolled up to read. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class ChatFollowTest {
    @get:Rule
    val compose = createComposeRule()

    private val channel = Chat.Key.Channel(1)
    private fun lines(n: Int, own: Boolean = false, first: Int = 1): Session.UiState = Example.state().copy(
        chat = mapOf(channel to (first..n).map { Chat.Entry(it.toLong(), Example.T0 + it * 1000L, senderName = "Robin", text = "Line $it", outgoing = own && it == n) }),
    )
    private val state = mutableStateOf<Session.UiState>(lines(5))

    private fun open() = compose.setContent {
        PocketTsTheme { ChatPanel(state.value, channel, onView = {}, onCloseTab = {}, onSend = { _, _ -> }, modifier = Modifier.fillMaxSize()) }
    }
    private fun line(n: Int) = compose.onNodeWithText("Line $n", substring = true)
    private fun list() = compose.onNode(hasScrollToIndexAction())

    /** Many lines one after the other, each while the list still scrolls to the one before. */
    @Test
    fun aBurstOfLines() {
        open()
        compose.mainClock.autoAdvance = false
        for (n in 6..60) {
            state.value = lines(n)
            compose.mainClock.advanceTimeBy(50)
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        line(60).assertIsDisplayed()
    }

    /** A full chat drops its oldest line for each new one (300 are kept): as many lines as before, and a new one. */
    @Test
    fun aFullChatFollowsToo() {
        state.value = lines(300)
        open()
        line(300).assertIsDisplayed()
        for (n in 301..320) {
            state.value = lines(n, first = n - 299)
            compose.waitForIdle()
        }
        line(320).assertIsDisplayed()
    }

    @Test
    fun readingBackIsLeftAlone() {
        state.value = lines(60)
        open()
        line(60).assertIsDisplayed()
        list().performTouchInput { swipeDown() }
        compose.waitForIdle()
        state.value = lines(61)
        compose.waitForIdle()
        line(61).assertDoesNotShow()
        // At the end again: it follows again
        repeat(3) { list().performTouchInput { swipeUp() } }
        compose.waitForIdle()
        state.value = lines(62)
        compose.waitForIdle()
        line(62).assertIsDisplayed()
    }

    @Test
    fun ourOwnLineIsShown() {
        state.value = lines(60)
        open()
        list().performTouchInput { swipeDown() }
        compose.waitForIdle()
        state.value = lines(61, own = true)
        compose.waitForIdle()
        line(61).assertIsDisplayed()
    }

    // Not composed at all, or out of view
    private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertDoesNotShow() =
        runCatching { assertDoesNotExist() }.getOrElse { assertIsNotDisplayed() }
}
