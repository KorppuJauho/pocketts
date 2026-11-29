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
 * With the debug log on, notes the talk-button broadcasts that radios and PTT devices send for other apps (Zello's,
 * and Android's generic ones). Only noted, not acted on: a log from a radio shows whether its button could also talk
 * when PocketTS isn't on screen. Any app can send these, so acting on them would need its own opt-in.
 */
object PttBroadcasts {
    private val ACTIONS = listOf(
        "com.zello.ptt.down", "com.zello.ptt.up",
        "android.intent.action.PTT.down", "android.intent.action.PTT.up",
    )
    private var started = false
    private var receiver: BroadcastReceiver? = null

    /** Follows the debug log setting from now on (main thread). */
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        MainScope().launch {
            Session.state.map { it.voice.debugLog }.distinctUntilChanged().collect { on -> if (on) listen(app) else stop(app) }
        }
    }

    private fun listen(app: Context) {
        if (receiver != null) return
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                AppLog.log("Talk button broadcast: ${intent.action}")
            }
        }
        val filter = IntentFilter().apply { ACTIONS.forEach(::addAction) }
        // Sent by the radio's own software, another app: so exported
        if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(r, filter, Context.RECEIVER_EXPORTED) else app.registerReceiver(r, filter)
        receiver = r
    }

    private fun stop(app: Context) {
        val r = receiver ?: return
        receiver = null
        app.unregisterReceiver(r)
    }
}
