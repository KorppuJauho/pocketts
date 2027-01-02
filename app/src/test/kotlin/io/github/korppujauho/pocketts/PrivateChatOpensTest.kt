package io.github.korppujauho.pocketts

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.korppujauho.pocketts.proto.Chat
import io.github.korppujauho.pocketts.proto.ServerModel
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ServerActions
import io.github.korppujauho.pocketts.ui.ServerScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A private chat's tab comes a moment after it's opened: what's typed meanwhile must not go to the channel. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w400dp-h800dp")
class PrivateChatOpensTest {
    @get:Rule
    val compose = createComposeRule()

    private val alex = ServerModel.Client(2, 1, "Alex", uid = "alex=")
    private val state = mutableStateOf(
        Example.state().copy(
            tree = listOf(ServerModel.Node(ServerModel.Channel(1, 0, 0, "Lobby"), listOf(ServerModel.Client(1, 1, "Jamie", uid = "jamie="), alex), emptyList())),
            ownId = 1, ownChannel = 1, privateTabs = emptyList(),
        ),
    )
    private var opened: String? = null
    private var viewing: Chat.Key? = null
    private val actions = object : ServerActions by Example.noActions {
        override fun openPrivate(person: ServerModel.Client) { opened = person.uid }
        override fun viewing(key: Chat.Key?) { viewing = key }
    }

    private fun openChatWithAlex() {
        compose.setContent { PocketTsTheme { ServerScreen(state.value, actions, voices = Example.voices()) } }
        compose.onNodeWithText("Alex").performClick()
        // The switch at the top says Chat too: the person's window is drawn over it, last
        val all = compose.onAllNodesWithText("Chat")
        all[all.fetchSemanticsNodes().size - 1].performClick()
        compose.waitForIdle()
        assertEquals("alex=", opened)
    }

    private fun tabCame() {
        state.value = state.value.copy(privateTabs = listOf(Session.PrivateTab("alex=", "Alex")))
        compose.waitForIdle()
    }

    @Test
    fun theChannelsChatIsNeverShownInstead() {
        openChatWithAlex()
        assertNull("the channel's chat was on screen", viewing)
        tabCame()
        assertEquals(Chat.Key.Private("alex="), viewing)
        compose.onAllNodesWithText("Message to Alex…").onFirst().assertIsDisplayed()
    }

    /** No tab came, as the connection just went: the chat doesn't open by itself when they write much later. */
    @Test
    fun givesUpAfterAWhile() {
        openChatWithAlex()
        compose.mainClock.advanceTimeBy(6000)
        tabCame()
        assertNull(viewing)
    }
}
