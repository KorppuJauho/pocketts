package io.github.korppujauho.pocketts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.webrtc.VideoSink
import org.webrtc.VideoTrack
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** A view and its track's end never touch the track at once, and no view touches it after. */
class TrackViewsTest {
    private val calls = java.util.Collections.synchronizedList(mutableListOf<String>())
    private val inside = CountDownLatch(1)
    private val goOn = CountDownLatch(1)
    private var slow = false

    /** A track without WebRTC behind it (1: any number that isn't 0), which tells what it's asked. */
    private val track = object : VideoTrack(1) {
        override fun addSink(sink: VideoSink) { calls += "add" }
        override fun removeSink(sink: VideoSink) {
            inside.countDown()
            if (slow) goOn.await(5, TimeUnit.SECONDS)
            calls += "remove"
        }
    }
    private val view = VideoSink {}

    @Test
    fun viewsComeAndGo() {
        TrackViews.show(track, view)
        TrackViews.leave(track, view)
        assertEquals(listOf("add", "remove"), calls)
    }

    @Test
    fun notTouchedAfterItsEnd() {
        TrackViews.show(track, view)
        TrackViews.end(track)
        TrackViews.leave(track, view)
        TrackViews.show(track, view)
        assertEquals(listOf("add"), calls)
    }

    /** A view is just leaving: the track's end waits for it. */
    @Test
    fun theEndWaitsForALeavingView() {
        slow = true
        val leaving = thread { TrackViews.leave(track, view) }
        assertTrue(inside.await(5, TimeUnit.SECONDS))
        val ending = thread { TrackViews.end(track); calls += "let go" }
        ending.join(200)
        assertTrue("the track ended while a view was leaving", ending.isAlive)
        goOn.countDown()
        leaving.join(5000)
        ending.join(5000)
        assertFalse(ending.isAlive)
        assertEquals(listOf("remove", "let go"), calls)
    }
}
