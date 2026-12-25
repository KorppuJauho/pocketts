package io.github.korppujauho.pocketts

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import io.github.korppujauho.pocketts.ui.MovableTalkButton
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.TalkButtonPlace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The floating push-to-talk button: hold it to talk, drag it to move it, and it stays where it was left. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class MovableTalkButtonTest {
    @get:Rule val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val holds = mutableListOf<Boolean>()

    @Before fun clear() {
        context.getSharedPreferences("talk_button", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun show() = rule.setContent {
        var held by mutableStateOf(false)
        PocketTsTheme {
            // In a box of its own size (the theme stretches what is directly in it)
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.size(400.dp, 600.dp)) {
                    MovableTalkButton(held, { held = it; holds += it }, lowest = 9.dp)
                }
            }
        }
    }

    private val button get() = rule.onNodeWithContentDescription(context.getString(R.string.hold_to_talk))

    @Test fun nearerSideAndShareOfTheHeight() {
        val place = TalkButtonPlace()
        // Width 400, free height 100 to 600
        assertEquals(TalkButtonPlace(left = true, up = 0.5f), place.dropped(150f, 350f, 400f, 100f, 500f))
        assertEquals(TalkButtonPlace(left = false, up = 1f), place.dropped(250f, 900f, 400f, 100f, 500f))
        assertEquals(TalkButtonPlace(left = false, up = 0f), place.dropped(390f, 20f, 400f, 100f, 500f))
        // No room to move up or down: it stays at the bottom
        assertEquals(TalkButtonPlace(left = true, up = 0f), place.dropped(10f, 300f, 400f, 100f, 0f))
    }

    @Test fun holdingTalks() {
        show()
        button.performTouchInput { down(center) }
        rule.waitForIdle()
        assertEquals(listOf(true), holds)
        button.performTouchInput { up() }
        rule.waitForIdle()
        assertEquals(listOf(true, false), holds)
        // Not moved: the place is as it was
        assertEquals(TalkButtonPlace(), TalkButtonPlace.load(context))
    }

    @Test fun draggingMovesItAndStopsTalking() {
        show()
        button.performTouchInput {
            down(center)
            // Up and across to the left side
            repeat(10) { moveBy(androidx.compose.ui.geometry.Offset(-30f * density, -40f * density)) }
            up()
        }
        rule.waitForIdle()
        // Talking began at the press and stopped once it was clearly a drag, and didn't start again
        assertEquals(listOf(true, false), holds)
        val place = TalkButtonPlace.load(context)
        assertTrue(place.left)
        // 400 of the free 517 dp up
        assertEquals(0.77f, place.up, 0.01f)
    }

    @Test fun smallWobbleStillTalks() {
        show()
        button.performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(6f * density, 4f * density))
        }
        rule.waitForIdle()
        assertEquals(listOf(true), holds)
        button.performTouchInput { up() }
        rule.waitForIdle()
        assertFalse(TalkButtonPlace.load(context).left)
    }
}
