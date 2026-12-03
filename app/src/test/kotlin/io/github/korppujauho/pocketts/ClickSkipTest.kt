package io.github.korppujauho.pocketts

import org.junit.Assert.assertEquals
import org.junit.Test

/** A hardware talk button's click: the first 0.1 s after it's pressed is sent silent (issue #178). */
class ClickSkipTest {
    private fun frame() = ShortArray(960) { 1000 }

    @Test
    fun theFirstFramesAfterAPressAreSilent() {
        val skip = ClickSkip()
        skip.pressed()
        repeat(ClickSkip.FRAMES) {
            val pcm = frame()
            skip.apply(pcm)
            assertEquals(0, pcm.count { it != 0.toShort() })
        }
        val after = frame()
        skip.apply(after)
        assertEquals(960, after.count { it == 1000.toShort() }) // then as recorded
    }

    @Test
    fun withoutAPressNothingIsSilenced() {
        val pcm = frame()
        ClickSkip().apply(pcm)
        assertEquals(960, pcm.count { it == 1000.toShort() })
    }

    @Test
    fun lettingGoEndsIt() {
        val skip = ClickSkip()
        skip.pressed()
        skip.released()
        val pcm = frame()
        skip.apply(pcm)
        assertEquals(960, pcm.count { it == 1000.toShort() })
    }
}
