// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The talk-button broadcasts that network radios and PTT devices send for other apps (Zello's, and Android's generic
 * ones), as well as their PTT key. A radio sends them also with the screen off or another app in front, which a key
 * press doesn't reach.
 *
 * They talk when the hardware talk button is on and is the PTT key ([TalkKey.PTT]), connected in
 * push-to-talk mode: any app can send these, so only someone who chose their radio's PTT key gets them acted on. With
 * the debug log on, every one that arrives is noted, to see what a radio sends.
 */
object PttBroadcasts {
    private val DOWN = setOf("com.zello.ptt.down", "android.intent.action.PTT.down")
    private val UP = setOf("com.zello.ptt.up", "android.intent.action.PTT.up")
    private var started = false
    private var receiver: BroadcastReceiver? = null
    private var talking = false // talking that a radio's button started

    /** Whether a radio's broadcasts talk now. */
    internal fun acting(s: Session.UiState) = s.voice.talkKeyOn && s.voice.talkKey == TalkKey.PTT &&
        s.voice.activation == VoiceSettings.Activation.PTT && s.phase == Session.Phase.CONNECTED

    /** Follows the settings and the connection from now on (main thread). */
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        MainScope().launch {
            Session.state.map { it.voice.debugLog || acting(it) }.distinctUntilChanged().collect { on -> if (on) listen(app) else stop(app) }
        }
    }

    private fun listen(app: Context) {
        if (receiver != null) return
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val s = Session.state.value
                if (s.voice.debugLog) AppLog.log("Talk button broadcast: ${intent.action}")
                if (!acting(s)) return
                when (intent.action) {
                    in DOWN -> { talking = true; Session.setPtt(true, button = true) }
                    in UP -> { talking = false; Session.setPtt(false) }
                }
            }
        }
        val filter = IntentFilter().apply { (DOWN + UP).forEach(::addAction) }
        // Sent by the radio's own software, another app: so exported
        if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(r, filter, Context.RECEIVER_EXPORTED) else app.registerReceiver(r, filter)
        receiver = r
    }

    private fun stop(app: Context) {
        val r = receiver ?: return
        receiver = null
        app.unregisterReceiver(r)
        // Let go of talking that a radio's button started, in case its "up" doesn't come now
        if (talking) { talking = false; Session.setPtt(false) }
    }
}
