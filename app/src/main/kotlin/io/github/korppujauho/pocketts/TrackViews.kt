// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).
package io.github.korppujauho.pocketts

import org.webrtc.VideoSink
import org.webrtc.VideoTrack
import java.util.Collections
import java.util.WeakHashMap

/**
 * Puts a track's pictures on a view and takes them off again, never at the same moment as the track ends. WebRTC keeps
 * a track's views without a lock: a view leaving on the main thread, just as the stream's thread let the track go,
 * could have its link freed twice, which closes the app. (From Teamsheep, by chadillac3006.)
 */
object TrackViews {
    private val ended = Collections.newSetFromMap(WeakHashMap<VideoTrack, Boolean>())

    @Synchronized
    fun show(track: VideoTrack, view: VideoSink) {
        if (track !in ended) track.addSink(view)
    }

    @Synchronized
    fun leave(track: VideoTrack, view: VideoSink) {
        if (track !in ended) try { track.removeSink(view) } catch (_: Exception) {}
    }

    /** To call before [track] is let go: no view touches it after this, and it frees those it still has by itself. */
    @Synchronized
    fun end(track: VideoTrack?) {
        if (track != null) ended += track
    }
}
