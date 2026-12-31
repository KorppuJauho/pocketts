// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts

import android.content.Context

/** How talking works, as in WebTS's Settings: activation, levels and the microphone's processing. */
data class VoiceSettings(
    val activation: Activation = Activation.VAD,
    val vadThreshold: Float = 0.01f, // voice activation level: the microphone's RMS, 0 - 0.1
    val vadTailMs: Int = 600, // delay before deactivation
    val voiceVolumeDb: Int = 0, // everyone's voice, -20 to +12 dB
    val micVolume: Float = 1f, // the microphone, 0 - 3
    val noiseSuppression: Boolean = true,
    val aiNoiseRemoval: Boolean = false, // RNNoise, on the phone: removes noise the phone's own removal lets through
    val echoCancellation: Boolean = true,
    val earpiece: Boolean = false, // voices from the earpiece, as a phone call, not the loudspeaker (the top choice: see callAudio)
    val useHeadset: Boolean = true, // connected headphones play the voices (off: always the phone itself)
    // This phone played call audio from its earpiece though the loudspeaker was asked: found by the app version of this
    // number (0: not found). A later version tries again, and so does choosing the earpiece and the loudspeaker again.
    val speakerRefusedAt: Int = 0,
    val autoGainControl: Boolean = false,
    val floatingPtt: Boolean = true, // the round push-to-talk button
    val talkKeyOn: Boolean = false, // the hardware talk button is on: held, it talks while the app is on screen
    val talkKey: Int = 0, // that button ([TalkKey]), kept while it's off; 0 for none
    val headsetPtt: Boolean = false, // the headset's button starts and stops talking
    val muteOnCalls: Boolean = true, // the microphone and sound go off while a phone call rings or goes on
    val joinSpacers: Boolean = false, // tapping a spacer channel joins it (some servers' AFK channel is one)
    val keepScreenOn: Boolean = false, // the screen stays on while connected (always while sharing or watching a stream)
    val checkUpdates: Boolean = true, // the GitHub version asks GitHub once a day whether a newer one is out
    val turnUrl: String = "", // a relay (TURN) server for streams, e.g. turn:relay.example.com:3478
    val turnUser: String = "",
    val turnPassword: String = "",
    val relayOnly: Boolean = false, // streams only through the relay
    val cameraRotateLock: Boolean = false, // the camera stream's turn is locked (else it follows how the phone is held)
    val cameraSound: Boolean = false, // the camera stream carries what the microphone hears
    val screenSound: Boolean = true, // the screen share carries what the phone plays
    val overlayPtt: Boolean = false, // the push-to-talk button stays on screen over other apps
    val uiSounds: Boolean = true, // sounds for events (people coming and going, messages, pokes, streams, the buttons)
    val uiSoundVolume: Float = 0.6f, // their volume, 0 - 1
    val soundPack: Boolean = false, // the person's own sound pack in place of the tones, when one is imported ([SoundPack])
    val mutedSounds: Set<String> = emptySet(), // the events switched off one by one ([UiSounds.Cue] names): every one plays by default
    val adminTools: Boolean = false, // the person menu offers move, kick and ban (the server decides who may)
    val buttons: Buttons = Buttons.UNDER_HEADER, // Settings › UI › Buttons: where the microphone, sound and share buttons are
    val theme: String = "dark", // Settings › UI › Theme: dark, light, or auto (the phone's dark mode) ([io.github.korppujauho.pocketts.ui.TsColors.of])
    val pictureShow: Int = 15, // Settings › UI › Background picture › Picture shows through: how much of it is seen through the boxes, 0 - 30 per cent
    val uiScale: Int = 100, // Settings › UI › Size, in per cent: everything drawn larger or smaller, 85 - 125
    val debugLog: Boolean = false, // the debug log for bug reports (Settings › Advanced), kept on the phone
) {
    enum class Activation { VAD, PTT, CONTINUOUS }

    /**
     * Where the microphone, sound and share buttons are: in their bar under the header, in it at the bottom of the
     * screen with the Channels/Chat switch (within thumb reach), in the header itself in place of the app's name, or in
     * the header with the header at the bottom ([ALL_BOTTOM]: everything within thumb reach, the server list's header too).
     */
    enum class Buttons { UNDER_HEADER, BOTTOM, HEADER, ALL_BOTTOM }

    val voiceGain: Float get() = Math.pow(10.0, voiceVolumeDb / 20.0).toFloat()

    /**
     * Voices play, and the microphone records, as the phone's call audio rather than as media: for echo cancellation,
     * and always with the earpiece, which only call audio reaches. Where voices play is the choice the rest follows.
     */
    val callAudio: Boolean get() = earpiece || (echoCancellation && !speakerRefused)

    /** Call audio can't play from this phone's loudspeaker (see [speakerRefusedAt]): the loudspeaker then plays as media. */
    val speakerRefused: Boolean get() = speakerRefusedAt != 0 && speakerRefusedAt == BuildConfig.VERSION_CODE

    /** The settings that matter for a bug report, for the debug log (nothing private: no addresses or passwords). */
    fun forLog(): String = listOf(
        "activation $activation", "echo cancellation $echoCancellation", "call audio $callAudio", "earpiece $earpiece", "headphones $useHeadset", "loudspeaker refused $speakerRefused",
        "noise removal $noiseSuppression",
        "AI noise removal $aiNoiseRemoval", "gain control $autoGainControl", "microphone ${(micVolume * 100).toInt()} %",
        "voice $voiceVolumeDb dB", "floating push-to-talk $floatingPtt", "talk button ${if (!talkKeyOn || talkKey == 0) "off" else android.view.KeyEvent.keyCodeToString(talkKey)}", "headset button $headsetPtt",
        "mute on calls $muteOnCalls", "relay ${turnUrl.isNotEmpty()}", "relay only $relayOnly", "buttons $buttons", "theme $theme", "size $uiScale %",
    ).joinToString(", ")

    companion object {
        private const val TURN_PASSWORD = "voice/turnPassword"

        /** Settings › UI › Size's steps, in per cent. */
        val UI_SCALES = 85..125 step 5

        /**
         * The theme before one is chosen, settled once on the first start: Automatic on a new install, but Dark when
         * the app was updated from a version without themes, so an update doesn't change how it looks. Kept, so a
         * later update doesn't turn a new install's Automatic into Dark.
         */
        fun settleTheme(context: Context) {
            val p = context.getSharedPreferences("voice", Context.MODE_PRIVATE)
            if (p.contains("theme")) return
            val updated = runCatching {
                val info = context.packageManager.getPackageInfo(context.packageName, 0)
                info.lastUpdateTime > info.firstInstallTime
            }.getOrDefault(false)
            p.edit().putString("theme", if (updated) "dark" else "auto").apply()
        }

        fun load(context: Context): VoiceSettings {
            val p = context.getSharedPreferences("voice", Context.MODE_PRIVATE)
            val d = VoiceSettings()
            return VoiceSettings(
                activation = p.getString("activation", null)?.let { runCatching { Activation.valueOf(it) }.getOrNull() } ?: d.activation,
                vadThreshold = p.getFloat("vadThreshold", d.vadThreshold),
                vadTailMs = p.getInt("vadTailMs", d.vadTailMs),
                voiceVolumeDb = p.getInt("voiceVolumeDb", d.voiceVolumeDb),
                micVolume = p.getFloat("micVolume", d.micVolume),
                noiseSuppression = p.getBoolean("noiseSuppression", d.noiseSuppression),
                aiNoiseRemoval = p.getBoolean("aiNoiseRemoval", d.aiNoiseRemoval),
                echoCancellation = p.getBoolean("echoCancellation", d.echoCancellation),
                earpiece = p.getBoolean("earpiece", d.earpiece),
                useHeadset = p.getBoolean("useHeadset", d.useHeadset),
                speakerRefusedAt = p.getInt("speakerRefusedAt", d.speakerRefusedAt),
                autoGainControl = p.getBoolean("autoGainControl", d.autoGainControl),
                floatingPtt = p.getBoolean("floatingPtt", d.floatingPtt),
                // Before the hardware talk button, there was only "Volume buttons are push-to-talk": on, it carries over
                talkKeyOn = if (p.contains("talkKeyOn")) p.getBoolean("talkKeyOn", d.talkKeyOn) else p.getBoolean("volumeKeysPtt", false),
                talkKey = if (p.contains("talkKey")) p.getInt("talkKey", d.talkKey)
                else if (p.getBoolean("volumeKeysPtt", false)) android.view.KeyEvent.KEYCODE_VOLUME_DOWN else d.talkKey,
                headsetPtt = p.getBoolean("headsetPtt", d.headsetPtt),
                muteOnCalls = p.getBoolean("muteOnCalls", d.muteOnCalls),
                joinSpacers = p.getBoolean("joinSpacers", d.joinSpacers),
                keepScreenOn = p.getBoolean("keepScreenOn", d.keepScreenOn),
                checkUpdates = p.getBoolean("checkUpdates", d.checkUpdates),
                turnUrl = p.getString("turnUrl", d.turnUrl).orEmpty(),
                turnUser = p.getString("turnUser", d.turnUser).orEmpty(),
                turnPassword = try {
                    secretPrefs(context).getSecret("turnPassword", TURN_PASSWORD, old = p) ?: d.turnPassword
                } catch (e: SecretBox.Unreadable) {
                    AppLog.log("The relay password can't be read: ${e.message}")
                    d.turnPassword
                },
                relayOnly = p.getBoolean("relayOnly", d.relayOnly),
                cameraRotateLock = p.getBoolean("cameraRotateLock", d.cameraRotateLock),
                cameraSound = p.getBoolean("cameraSound", d.cameraSound),
                screenSound = p.getBoolean("screenSound", d.screenSound),
                overlayPtt = p.getBoolean("overlayPtt", d.overlayPtt),
                uiSounds = p.getBoolean("uiSounds", d.uiSounds),
                uiSoundVolume = p.getFloat("uiSoundVolume", d.uiSoundVolume),
                soundPack = p.getBoolean("soundPack", d.soundPack),
                mutedSounds = p.getStringSet("mutedSounds", null)?.toSet() ?: d.mutedSounds,
                adminTools = p.getBoolean("adminTools", d.adminTools),
                // Before the header was a choice, there was only "Buttons at the bottom": on, it carries over
                buttons = p.getString("buttons", null)?.let { runCatching { Buttons.valueOf(it) }.getOrNull() }
                    ?: if (p.getBoolean("controlsAtBottom", false)) Buttons.BOTTOM else d.buttons,
                theme = p.getString("theme", d.theme) ?: d.theme,
                pictureShow = p.getInt("pictureShow", d.pictureShow).coerceIn(0, 30),
                uiScale = p.getInt("uiScale", d.uiScale).coerceIn(UI_SCALES.first, UI_SCALES.last),
                debugLog = p.getBoolean("debugLog", d.debugLog),
            )
        }
    }

    fun save(context: Context) {
        context.getSharedPreferences("voice", Context.MODE_PRIVATE).edit()
            .putString("activation", activation.name)
            .putFloat("vadThreshold", vadThreshold)
            .putInt("vadTailMs", vadTailMs)
            .putInt("voiceVolumeDb", voiceVolumeDb)
            .putFloat("micVolume", micVolume)
            .putBoolean("noiseSuppression", noiseSuppression)
            .putBoolean("aiNoiseRemoval", aiNoiseRemoval)
            .putBoolean("echoCancellation", echoCancellation)
            .putBoolean("earpiece", earpiece)
            .putBoolean("useHeadset", useHeadset)
            .putInt("speakerRefusedAt", speakerRefusedAt)
            .putBoolean("autoGainControl", autoGainControl)
            .putBoolean("floatingPtt", floatingPtt)
            .putBoolean("talkKeyOn", talkKeyOn)
            .putInt("talkKey", talkKey)
            .remove("volumeKeysPtt") // the talk button took its place
            .putBoolean("headsetPtt", headsetPtt)
            .putBoolean("muteOnCalls", muteOnCalls)
            .putBoolean("joinSpacers", joinSpacers)
            .putBoolean("keepScreenOn", keepScreenOn)
            .putBoolean("checkUpdates", checkUpdates)
            .putString("turnUrl", turnUrl.trim())
            .putString("turnUser", turnUser.trim())
            .remove("turnPassword") // kept with the other secrets (see secretPrefs)
            .putBoolean("relayOnly", relayOnly)
            .putBoolean("cameraRotateLock", cameraRotateLock)
            .putBoolean("cameraSound", cameraSound)
            .putBoolean("screenSound", screenSound)
            .putBoolean("overlayPtt", overlayPtt)
            .putBoolean("uiSounds", uiSounds)
            .putFloat("uiSoundVolume", uiSoundVolume)
            .putBoolean("soundPack", soundPack)
            .putStringSet("mutedSounds", mutedSounds)
            .putBoolean("adminTools", adminTools)
            .putString("buttons", buttons.name)
            .remove("controlsAtBottom") // the choice of three took its place
            .putString("theme", theme)
            .putInt("uiScale", uiScale)
            .putInt("pictureShow", pictureShow)
            .putBoolean("debugLog", debugLog)
            .apply()
        secretPrefs(context).edit().putSecret("turnPassword", TURN_PASSWORD, turnPassword).apply()
    }
}
