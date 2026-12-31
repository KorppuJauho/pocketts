// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts

/**
 * The first moment of talking left silent after a hardware talk button is pressed: a hand microphone's switch clicks,
 * and the microphone hears it, so the others heard a click before every sentence (issue #178). Nobody speaks that
 * soon after pressing. The on-screen buttons make no sound, so they don't use this.
 */
class ClickSkip {
    @Volatile private var left = 0

    /** A hardware talk button was pressed: the next [FRAMES] frames are silent. */
    fun pressed() { left = FRAMES }

    /** Let go: nothing left to silence. */
    fun released() { left = 0 }

    /** Silences [pcm] (one 20 ms frame about to be sent) while the click's moment lasts. */
    fun apply(pcm: ShortArray) {
        if (left <= 0) return
        left--
        pcm.fill(0)
    }

    companion object {
        /** 5 frames of 20 ms: 0.1 s. */
        const val FRAMES = 5
    }
}
