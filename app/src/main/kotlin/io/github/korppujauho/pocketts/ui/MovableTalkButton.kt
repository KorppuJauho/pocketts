// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts.ui

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Where the floating push-to-talk button rests: on the left or the right side, and how far up the free height
 * ([up]: 0 is the bottom, 1 the top). A share of the height rather than pixels, as the space changes: the chat is
 * shorter with the keyboard open, and the channels and the chat aren't the same height.
 */
data class TalkButtonPlace(val left: Boolean = false, val up: Float = 0f) {
    /** Where it rests after being dropped with its centre at [centreX] and its bottom [fromBottom] above the space's
     * bottom: on the nearer side, at that height ([lowest] to [lowest] + [range], all in pixels). */
    fun dropped(centreX: Float, fromBottom: Float, width: Float, lowest: Float, range: Float) = TalkButtonPlace(
        left = centreX < width / 2,
        up = if (range <= 0f) 0f else ((fromBottom - lowest) / range).coerceIn(0f, 1f),
    )

    fun save(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("left", left).putFloat("up", up).apply()
    }

    companion object {
        private const val PREFS = "talk_button"

        fun load(context: Context): TalkButtonPlace {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return TalkButtonPlace(p.getBoolean("left", false), p.getFloat("up", 0f).coerceIn(0f, 1f))
        }
    }
}

// From the side, as before; a finger moving further than this is moving the button, not talking (as over other apps)
private val EDGE = 1.dp
private val DRAG = 24.dp
// Room left above the button at the top
private val TOP = 8.dp

/**
 * The floating push-to-talk button over the channels or the chat, filling that space: hold it to talk, drag it to
 * move it. It rests on the nearer side when let go, at the height it was left, and never lower than [lowest] (above
 * the chat's message box). The place is kept for next time.
 */
@Composable
fun MovableTalkButton(held: Boolean, onHold: (Boolean) -> Unit, lowest: Dp) {
    val context = LocalContext.current
    var place by remember { mutableStateOf(TalkButtonPlace.load(context)) }
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scope = rememberCoroutineScope()
    val hold by rememberUpdatedState(onHold)
    // Where the button is on the screen: the finger is followed in the screen's terms, as the button's own move with it
    val where = remember { arrayOfNulls<LayoutCoordinates>(1) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val px = LocalDensity.current
        val width = constraints.maxWidth.toFloat()
        val size = with(px) { 60.dp.toPx() }
        val edge = with(px) { EDGE.toPx() }
        val low = with(px) { lowest.toPx() }
        // The free height, with room for the button as it is while held (a little bigger)
        val range = (constraints.maxHeight - low - with(px) { (66.dp + TOP).toPx() }).coerceAtLeast(0f)
        val now by rememberUpdatedState(Triple(width, low, range))
        val bottom = with(px) { (low + place.up * range).toDp() }
        FloatingPtt(
            held, onHold,
            Modifier.align(if (place.left) AbsoluteAlignment.BottomLeft else AbsoluteAlignment.BottomRight)
                .absolutePadding(left = EDGE, right = EDGE, bottom = bottom)
                .offset { drag.value.let { IntOffset(it.x.roundToInt(), it.y.roundToInt()) } }
                .onGloballyPositioned { where[0] = it },
            touch = Modifier.pointerInput(Unit) {
                    val slop = DRAG.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        // Talking starts at once, as with the other talk buttons: waiting to see whether it's a drag
                        // would make every press slower
                        hold(true)
                        fun onScreen(p: Offset) = where[0]?.takeIf { it.isAttached }?.localToRoot(p) ?: p
                        val start = onScreen(down.position)
                        var moved = Offset.Zero
                        var dragging = false
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                moved = onScreen(change.position) - start
                                change.consume()
                                if (!dragging && moved.getDistance() > slop) {
                                    dragging = true
                                    hold(false)
                                }
                                if (dragging) scope.launch { drag.snapTo(moved) }
                            }
                        } finally {
                            if (!dragging) hold(false)
                            else {
                                val (w, l, r) = now
                                val restX = if (place.left) edge + size / 2 else w - edge - size / 2
                                val restBottom = l + place.up * r
                                val centreX = restX + moved.x
                                val fromBottom = restBottom - moved.y
                                val next = place.dropped(centreX, fromBottom, w, l, r)
                                // From where the finger left it to the new resting place
                                val nextX = if (next.left) edge + size / 2 else w - edge - size / 2
                                val nextBottom = l + next.up * r
                                scope.launch {
                                    drag.snapTo(Offset(centreX - nextX, nextBottom - fromBottom))
                                    place = next
                                    next.save(context)
                                    drag.animateTo(Offset.Zero)
                                }
                            }
                        }
                    }
                },
        )
    }
}
