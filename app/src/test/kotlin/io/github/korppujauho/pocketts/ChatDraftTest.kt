package io.github.korppujauho.pocketts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import io.github.korppujauho.pocketts.proto.Chat
import io.github.korppujauho.pocketts.ui.ChatPanel
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Each conversation keeps its own unsent text: switching chats neither loses it nor carries it to another. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChatDraftTest {
    @get:Rule
    val compose = createComposeRule()

    private val drafts = HashMap<Chat.Key, String>()
    private val sent = mutableListOf<Pair<Chat.Key, String>>()
    private val channel = Chat.Key.Channel(1)
    private val robin = Chat.Key.Private("robin=")

    private fun open() = compose.setContent {
        PocketTsTheme {
            var view by remember { mutableStateOf<Chat.Key>(channel) }
            ChatPanel(
                Example.chatState(), view, onView = { view = it }, onCloseTab = {}, onSend = { k, t -> sent += k to t },
                draft = { drafts[it].orEmpty() }, onDraft = { k, t -> if (t.isEmpty()) drafts.remove(k) else drafts[k] = t },
            )
        }
    }

    // The tab's own click action: a simulated tap on a private tab (which has a close button) didn't select it here
    private fun tab(name: String) = compose.onNodeWithText(name).performSemanticsAction(SemanticsActions.OnClick)
    private fun box() = compose.onNode(hasSetTextAction())
    private fun shown() = box().fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    @Test
    fun eachChatKeepsItsOwnText() {
        open()
        box().performTextInput("Match at 8?")
        tab("Robin")
        assertEquals("", shown())
        box().performTextInput("Psst back")
        tab("Default Channel")
        assertEquals("Match at 8?", shown())
        tab("Robin")
        assertEquals("Psst back", shown())
        assertEquals(mapOf(channel to "Match at 8?", robin to "Psst back"), drafts)
    }

    @Test
    fun sendingEmptiesOnlyThatChat() {
        drafts[robin] = "Psst back"
        open()
        box().performTextInput("Match at 8?")
        compose.onNodeWithContentDescription("Send").performClick()
        assertEquals(listOf(channel to "Match at 8?"), sent)
        assertEquals("", shown())
        assertEquals(mapOf(robin to "Psst back"), drafts)
        // A draft kept earlier (as by the session) is there when its chat opens
        tab("Robin")
        assertEquals("Psst back", shown())
    }
}
