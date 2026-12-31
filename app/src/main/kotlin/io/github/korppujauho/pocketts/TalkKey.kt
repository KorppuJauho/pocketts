// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts

import android.view.KeyEvent

/**
 * The button chosen to talk with (Settings › General › Talk button): in push-to-talk mode, holding it talks while
 * PocketTS is on screen. A volume button, a keyboard's or a remote's key, or a radio's talk button. Kept as Android's
 * key code, 0 for none; either volume button stands for both, as the earlier "Volume buttons are push-to-talk" did.
 */
object TalkKey {
    private val VOLUME = setOf(KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN)

    /** Network radios' talk button: Android names it KEYCODE_PTT but has no constant for it in the SDK. */
    const val PTT = 293

    /** Headphones' buttons: the headset option (HeadsetButton) takes them, and works with the screen off too. */
    val HEADSET = setOf(
        KeyEvent.KEYCODE_HEADSETHOOK, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PAUSE,
    )

    // Android's own buttons, which an app can't take over (or shouldn't: back closes the picker)
    private val ANDROIDS = setOf(
        KeyEvent.KEYCODE_UNKNOWN, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_POWER, KeyEvent.KEYCODE_APP_SWITCH,
    )

    fun isVolume(code: Int) = code in VOLUME

    /** Whether a pressed key can be the talk button: not Android's own, and not one that types (a letter or a digit). */
    fun canBe(code: Int, printing: Boolean) = !printing && code !in ANDROIDS && code !in HEADSET

    /** What's kept when [code] is chosen: either volume button as the same one. */
    fun choose(code: Int) = if (code in VOLUME) KeyEvent.KEYCODE_VOLUME_DOWN else code

    /** Whether [code] is the chosen button ([chosen], 0 for none). */
    fun matches(chosen: Int, code: Int) = chosen != 0 && (code == chosen || (chosen in VOLUME && code in VOLUME))

    /** The button's name as Android knows it ("F1", "CAMERA", from [lookup]), or null when it has only a number. */
    fun name(code: Int, lookup: (Int) -> String = KeyEvent::keyCodeToString): String? =
        if (code == PTT) "PTT" // not every Android has a name for it
        else lookup(code).removePrefix("KEYCODE_").takeIf { n -> n.any { !it.isDigit() } }
}
