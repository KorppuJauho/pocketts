package io.github.korppujauho.pocketts

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import io.github.korppujauho.pocketts.proto.ServerModel
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ServerScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The channel list goes to the channel we're in: after connecting, and when moved out of what's in view. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w400dp-h800dp")
class FollowOwnChannelTest {
    @get:Rule
    val compose = createComposeRule()

    /** [channels] of them, with us in [own]; [crowd]: how many people are in the channel just above ours. */
    private fun server(own: Int, ready: Boolean = true, channels: Int = 60, crowd: Int = 0): Session.UiState {
        val tree = (1..channels).map { id ->
            val people = when (id) {
                own -> listOf(ServerModel.Client(1, id, "Jamie"))
                own - 1 -> (1..crowd).map { ServerModel.Client(100 + it, id, "Guest $it") }
                else -> emptyList()
            }
            ServerModel.Node(ServerModel.Channel(id, 0, id - 1, "Room $id"), people, emptyList())
        }
        return Example.state().copy(tree = tree, ownId = 1, ownChannel = own, listReady = ready)
    }

    private val state = mutableStateOf(server(own = 40, ready = false))
    private val content: @androidx.compose.runtime.Composable () -> Unit = {
        PocketTsTheme { ServerScreen(state.value, Example.noActions, voices = Example.voices()) }
    }

    private fun open() = compose.setContent { content() }
    private fun room(n: Int) = compose.onNodeWithText("Room $n")
    private fun list() = compose.onNode(hasScrollToIndexAction())
    private fun put(s: Session.UiState) {
        state.value = s
        compose.waitForIdle()
    }
    private fun top(n: Int) = room(n).fetchSemanticsNode().boundsInRoot.top

    @Test
    fun connectingGoesToOurChannel() {
        open()
        room(1).assertIsDisplayed() // not before the list has arrived whole
        put(server(own = 40))
        room(40).assertIsDisplayed()
        room(39).assertIsDisplayed() // and a little of what's above it
    }

    /** The list arrives in parts, people last: a crowd above our channel doesn't push it out of view. */
    @Test
    fun theListArrivesInParts() {
        state.value = server(own = 40, ready = false, channels = 5)
        open()
        put(server(own = 40, ready = false))
        put(server(own = 40, ready = false, crowd = 30))
        room(1).assertIsDisplayed()
        put(server(own = 40, crowd = 30))
        room(40).assertIsDisplayed()
    }

    @Test
    fun theLastChannel() {
        open()
        put(server(own = 60))
        room(60).assertIsDisplayed()
    }

    @Test
    fun inViewAlready() {
        open()
        val before = top(1)
        put(server(own = 5))
        assertEquals(before, top(1), 0.5f)
    }

    @Test
    fun scrolledByHandWhileConnecting() {
        open()
        list().performTouchInput { swipeUp() }
        compose.waitForIdle()
        put(server(own = 60))
        room(60).assertDoesNotShow()
        // Moved later: followed again
        put(server(own = 55))
        room(55).assertIsDisplayed()
    }

    @Test
    fun movedElsewhere() {
        open()
        put(server(own = 40))
        put(server(own = 3))
        room(3).assertIsDisplayed()
        // To one in view: the list stays as it is
        val before = top(3)
        put(server(own = 6))
        assertEquals(before, top(3), 0.5f)
    }

    /** Scrolled away to look at something, while others come and go: left alone. */
    @Test
    fun scrolledAwayStays() {
        open()
        put(server(own = 40))
        list().performScrollToIndex(0)
        put(server(own = 40, crowd = 3))
        room(1).assertIsDisplayed()
        room(40).assertDoesNotShow()
    }

    @Test
    fun reconnecting() {
        open()
        put(server(own = 40))
        list().performScrollToIndex(0)
        put(server(own = 40, ready = false).copy(phase = Session.Phase.CONNECTING))
        put(server(own = 40, ready = false))
        put(server(own = 40))
        room(40).assertIsDisplayed()
    }

    /** Searching: the list shows the matches, and goes to our channel once the search is closed. */
    @Test
    fun notWhileSearching() {
        open()
        put(server(own = 2))
        compose.onNodeWithContentDescription("Search").performClick()
        put(server(own = 40))
        room(1).assertIsDisplayed()
        room(40).assertDoesNotShow()
        compose.onNodeWithContentDescription("Close search").performClick()
        room(40).assertIsDisplayed()
    }

    /** The screen made anew (the phone turned): a list scrolled away from our channel isn't taken back to it. */
    @Test
    fun theScreenMadeAnew() {
        val again = StateRestorationTester(compose)
        again.setContent { content() }
        put(server(own = 40))
        list().performScrollToIndex(0)
        again.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        room(1).assertIsDisplayed()
        room(40).assertDoesNotShow()
    }

    // Not composed at all, or out of view
    private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertDoesNotShow() =
        runCatching { assertDoesNotExist() }.getOrElse { assertIsNotDisplayed() }
}
