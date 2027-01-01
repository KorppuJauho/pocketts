package io.github.korppujauho.pocketts

import org.junit.Assert.assertEquals
import org.junit.Test

/** Voice that comes in one go after the network stood still: the oldest is left out, so we aren't behind. */
class VoiceCatchUpTest {
    @Test
    fun onlyAfterALongPause() {
        assertEquals(0, VoicePlayer.tooOld(3))
        assertEquals(0, VoicePlayer.tooOld(30))
        assertEquals("only the newest 120 ms are kept", 25, VoicePlayer.tooOld(31))
    }
}
