// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts

import android.Manifest
import android.os.Build
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import io.github.korppujauho.pocketts.proto.Chat
import io.github.korppujauho.pocketts.proto.JoinLink
import io.github.korppujauho.pocketts.proto.ServerModel
import io.github.korppujauho.pocketts.ui.ConnectActions
import io.github.korppujauho.pocketts.ui.ConnectScreen
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ServerActions
import io.github.korppujauho.pocketts.ui.ServerScreen
import io.github.korppujauho.pocketts.ui.IdentityInfo
import io.github.korppujauho.pocketts.ui.SettingsActions
import io.github.korppujauho.pocketts.ui.TsColors

class MainActivity : ComponentActivity() {
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    private val askMic = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        Session.micPermission(this, granted)
    }

    private var cameraWanted: (() -> Unit)? = null
    private val askCamera = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val start = cameraWanted ?: return@registerForActivityResult
        cameraWanted = null
        if (granted) start()
    }

    /** The camera: asked for first if needed. */
    fun shareCamera(front: Boolean, quality: Int, sound: Boolean) = withCamera { Session.shareCamera(front, quality, sound) }

    fun shareBothCameras(quality: Int, sound: Boolean) = withCamera { Session.shareBothCameras(quality, sound) }

    private fun withCamera(start: () -> Unit) {
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            start()
        } else {
            cameraWanted = start
            askCamera.launch(Manifest.permission.CAMERA)
        }
    }

    // ====== The watched stream as a small window (picture-in-picture), like a video app ======

    private fun pipParams(): android.app.PictureInPictureParams {
        // Android allows shapes between 1:2.39 and 2.39:1
        val w = io.github.korppujauho.pocketts.ui.StreamSize.width
        val h = io.github.korppujauho.pocketts.ui.StreamSize.height
        val ratio = (w * 1000L / h).coerceIn(419L, 2390L).toInt()
        val b = android.app.PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(ratio, 1000))
        if (Build.VERSION.SDK_INT >= 31) b.setAutoEnterEnabled(Session.state.value.stream.watching != 0).setSeamlessResizeEnabled(false)
        return b.build()
    }

    // Some devices have no small windows at all (network radios, some car units): there they're not asked for. A
    // low-memory device turns them off though it says it has them (issue #178's radio did), and one that still refuses
    // is asked no more while the app runs
    private val pipSupported by lazy {
        packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) &&
            !getSystemService(android.app.ActivityManager::class.java).isLowRamDevice
    }

    private fun pip(ask: () -> Unit) {
        if (!pipSupported || pipRefused) return
        try {
            ask()
        } catch (e: IllegalStateException) {
            pipRefused = true
            AppLog.log("Small windows refused here: ${e.message}")
        } catch (e: Exception) {
            AppLog.log("Small window: $e")
        }
    }

    /** Leaving the app while watching makes the stream a small window (Android 12 and later do it by themselves). */
    fun updatePip() = pip { setPictureInPictureParams(pipParams()) }

    fun enterPip() = pip { enterPictureInPictureMode(pipParams()) }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT < 31 && Session.state.value.stream.watching != 0) enterPip()
    }

    private val askScreen = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == RESULT_OK && data != null) {
            val m = resources.displayMetrics
            Session.shareScreen(data, m.widthPixels, m.heightPixels)
        }
    }

    /** The screen ([sound]: with what the phone plays): Android asks the person first. */
    fun shareScreen(sound: Boolean) {
        Session.setScreenSound(sound) // remembered now: the app may be made again while Android asks
        val pm = getSystemService(android.media.projection.MediaProjectionManager::class.java)
        askScreen.launch(pm.createScreenCaptureIntent())
    }

    /** Asks for the microphone if it isn't allowed yet; true when it already is. */
    fun ensureMic(): Boolean {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) return true
        askMic.launch(Manifest.permission.RECORD_AUDIO)
        return false
    }

    // The app's own language, on Androids older than 13 (newer ones do it themselves)
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    // The talk button (Settings > General): held, it talks, while the app is on screen
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val s = Session.state.value
        // With the debug log on, which buttons are pressed: how a radio's or a remote's talk button can be found. Not the
        // ones that type, which could be a message
        if (s.voice.debugLog && event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 && !event.isPrintingKey) {
            AppLog.log("Button pressed: ${KeyEvent.keyCodeToString(event.keyCode)} (${event.keyCode})")
        }
        if (s.voice.talkKeyOn && TalkKey.matches(s.voice.talkKey, event.keyCode) && s.phase == Session.Phase.CONNECTED &&
            s.voice.activation == VoiceSettings.Activation.PTT
        ) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> if (event.repeatCount == 0) Session.setPtt(true, button = true)
                KeyEvent.ACTION_UP -> Session.setPtt(false)
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLog.start(this)
        // The chat's event lines in the app's language (made in the protocol module, which has no text of its own)
        io.github.korppujauho.pocketts.proto.Chat.words = io.github.korppujauho.pocketts.proto.Chat.Words(
            connected = getString(R.string.event_connected),
            joinedFrom = getString(R.string.event_joined_from),
            youMovedTo = getString(R.string.event_you_moved_to),
            youKickedFrom = getString(R.string.event_you_kicked_from),
            movedHereFrom = getString(R.string.event_moved_here_from),
            kickedFrom = getString(R.string.event_kicked_from),
            movedTo = getString(R.string.event_moved_to),
            kickedFromChannel = getString(R.string.event_kicked_from_channel),
            leftTo = getString(R.string.event_left_to),
            youKickedFromServer = getString(R.string.event_you_kicked_from_server),
            youBanned = getString(R.string.event_you_banned),
            lostConnection = getString(R.string.event_lost_connection),
            kickedFromServer = getString(R.string.event_kicked_from_server),
            banned = getString(R.string.event_banned),
            disconnected = getString(R.string.event_disconnected),
            by = getString(R.string.event_by),
            because = getString(R.string.event_because),
            anotherChannel = getString(R.string.event_another_channel),
        )
        FrameLog.start(this)
        ServerFiles.install(applicationContext)
        // The theme (Settings › UI) from the first frame: a light one shouldn't start dark and then flash light
        VoiceSettings.settleTheme(this)
        val phoneDark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val startColors = TsColors.of(getSharedPreferences("voice", MODE_PRIVATE).getString("theme", null) ?: TsColors.THEME_DARK, phoneDark)
        val bars = if (startColors.light) {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(startColors.page.toArgb()))
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        current = this
        favorites.value = Favorites.load(this)
        // The picture behind the screens, when one was chosen (Settings › UI)
        // Read once: a screen made again (turned, a new language) keeps the one already read
        val hasPicture = Wallpaper.file(this) != null
        if (hasPicture && backgroundImage.value == null) decodeBackground(applicationContext)
        backgroundOn.value = hasPicture
        Session.load(this)
        // A TeamSpeak link that opened the app: asked first, and no favourite connects by itself meanwhile
        val linked = savedInstanceState == null && openLink(intent)
        if (savedInstanceState == null && !linked && Session.state.value.phase == Session.Phase.IDLE && !Session.autoConnected) {
            Session.autoConnected = true
            favorites.value.firstOrNull { it.auto }?.let { connectFavorite(applicationContext, it) }
        }
        TalkOverlay.start(this)
        HeadsetButton.start(this)
        PttBroadcasts.start(this)
        UpdateCheck.start(this)
        io.github.korppujauho.pocketts.ui.StreamSize.onChange = { runOnUiThread { current?.updatePip() } }
        addOnPictureInPictureModeChangedListener { info ->
            inPip.value = info.isInPictureInPictureMode
            Session.pip = info.isInPictureInPictureMode
            // The small window closed (not opened full again): watching ends, as in a video app
            if (!info.isInPictureInPictureMode && lifecycle.currentState == androidx.lifecycle.Lifecycle.State.CREATED) Session.stopWatching()
        }
        setContent {
            val picture by backgroundImage.collectAsState()
            // With a picture, the page is clear and the boxes are see-through: chosen once, as it turns on
            val on by backgroundOn.collectAsState()
            // The theme, size and how much the picture shows, chosen in Settings › UI, applied as they're saved
            val look by remember { Session.state.map { Triple(it.voice.theme, it.voice.uiScale, it.voice.pictureShow) }.distinctUntilChanged() }
                .collectAsState(Session.state.value.voice.let { Triple(it.theme, it.uiScale, it.pictureShow) })
            val base = TsColors.of(look.first, androidx.compose.foundation.isSystemInDarkTheme())
            val colors = remember(on, base, look.third) { if (on) base.overPicture(look.third / 100f) else base }
            // Popups keep the solid colours: they're over the screens, not over the picture
            PocketTsTheme(colors, picture = picture, solid = base, scale = look.second / 100f) { App() }
        }
        // How long a start took, from the app's process starting to the first screen drawn (only a fresh start: the
        // process's own): to see what the baseline profile and later changes do
        if (savedInstanceState == null && !startLogged) {
            startLogged = true
            val began = android.os.Process.getStartUptimeMillis()
            window.decorView.post { AppLog.log("Started in ${android.os.SystemClock.uptimeMillis() - began} ms") }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openLink(intent)
    }

    /** A ts3server:// or teamspeak:// link: asked about before connecting (a web page can open one). True when it was one. */
    private fun openLink(intent: Intent?): Boolean {
        val data = intent?.dataString ?: return false
        if (!JoinLink.isLink(data)) return false
        openLinkText(this, data)
        return true
    }

    override fun onStart() {
        super.onStart()
        Session.foreground = true
    }

    override fun onStop() {
        Session.foreground = false
        super.onStop()
    }

    override fun onDestroy() {
        if (current === this) current = null
        super.onDestroy()
    }

    companion object {
        var current: MainActivity? = null
        private var startLogged = false // the start time is logged once a process
        private var pipRefused = false // Android refused a small window: not asked again while the app runs
    }
}

/** The app is a small picture-in-picture window. */
private val inPip = mutableStateOf(false)

/** A TeamSpeak link waiting for the person's yes or no. */
private val pendingLink = mutableStateOf<JoinLink?>(null)

/**
 * A TeamSpeak link (opened, or pasted into the address field): asked about before connecting. An invite's server is
 * looked up from TeamSpeak's invite service first (in the background); one it doesn't know has expired.
 */
private fun openLinkText(context: Context, text: String) {
    val app = context.applicationContext
    fun say(text: Int) = android.widget.Toast.makeText(app, text, android.widget.Toast.LENGTH_LONG).show()
    // (not the link itself in the log: it can hold passwords and a privilege key)
    val link = JoinLink.parse(text)
    if (link == null) {
        AppLog.log("A TeamSpeak link without a usable address was opened")
        say(R.string.not_an_address)
        return
    }
    if (link.invite.isEmpty()) {
        AppLog.log("A TeamSpeak link was opened")
        pendingLink.value = link
        return
    }
    AppLog.log("A TeamSpeak invite was opened: looking it up")
    val main = android.os.Handler(android.os.Looper.getMainLooper())
    kotlin.concurrent.thread(name = "invite", isDaemon = true) {
        val found = try {
            Result.success(io.github.korppujauho.pocketts.proto.Invites.resolve(link))
        } catch (e: Exception) {
            AppLog.log("Looking up the invite failed: ${io.github.korppujauho.pocketts.proto.LogPrivacy.text(e.message)}")
            Result.failure(e)
        }
        main.post {
            found.onSuccess { resolved ->
                if (resolved == null) {
                    AppLog.log("The invite has expired or doesn't exist")
                    say(R.string.invite_expired)
                } else {
                    pendingLink.value = resolved
                }
            }.onFailure { say(R.string.invite_failed) }
        }
    }
}

/** Whether this phone can use both cameras at once (asked once). */
private val canBoth by lazy { MainActivity.current?.let { DualCamera.pair(it) != null } ?: false }

/** The favourites, shared by the screens (they change from both). */
private val favorites = kotlinx.coroutines.flow.MutableStateFlow<List<Favorite>>(emptyList())

/** The background picture (Settings › UI) in two parts, so nothing is cached in between:
 *  - [backgroundOn]: whether there is one, known as soon as the app starts, so the colours darken for it at once;
 *  - [backgroundImage]: the picture itself, decoded from the file off the screen's thread. A new picture is decoded
 *    again and arrives as a new bitmap, so the screens redraw with it at once. */
private val backgroundOn = kotlinx.coroutines.flow.MutableStateFlow(false)
private val backgroundImage = kotlinx.coroutines.flow.MutableStateFlow<androidx.compose.ui.graphics.ImageBitmap?>(null)

// Each new picture (or its removal) counts up: a reading that finishes after a newer change is dropped
private val backgroundVersion = java.util.concurrent.atomic.AtomicInteger()

/**
 * The kept picture, read off the screen's thread at the screen's size and handed to the screens. Straight into
 * [backgroundImage] (a state flow takes it from any thread), so it isn't lost while no screen is there (turning).
 */
private fun decodeBackground(app: android.content.Context) {
    val version = backgroundVersion.incrementAndGet()
    kotlin.concurrent.thread(name = "background", isDaemon = true) { readBackground(app, version) }
}

/** [decodeBackground]'s reading, on the calling thread (not the screen's). */
private fun readBackground(app: android.content.Context, version: Int) {
    val image = Wallpaper.load(app)?.asImageBitmap() ?: return
    if (backgroundVersion.get() == version) backgroundImage.value = image
}

@Composable
private fun App() {
    val state by Session.state.collectAsState()
    val voices = Session.voices.collectAsState() // handed on as it is: only the talking indicators read it
    val favs by favorites.collectAsState()
    val ctx = LocalContext.current
    val settings = remember { Settings(ctx) }
    val pip by inPip
    androidx.compose.runtime.LaunchedEffect(state.stream.watching) { MainActivity.current?.updatePip() }
    if (state.phase == Session.Phase.IDLE) {
        Connect(state, favs)
        // The server needs a higher security level than our identity's: raise it, then connect again
        if (state.neededLevel > 0) {
            val current = remember { IdentityRaise.level(ctx, state.identity) }
            if (current != null) {
                io.github.korppujauho.pocketts.ui.RaiseLevelDialog(
                    current, needed = state.neededLevel, identity = state.identity, onReached = Session::connectAgain,
                    onClose = Session::dismissNeededLevel,
                )
            }
        }
    } else {
        val egl = Session.streams().egl
        androidx.compose.foundation.layout.Box {
            ServerScreen(
                state, SessionActions, AppSettingsActions(ctx), favorites = favs, egl = egl,
                canBoth = canBoth, pip = pip, voices = voices,
            )
            if (pip) io.github.korppujauho.pocketts.ui.PipPlayer(state.stream, egl)
        }
    }
    pendingLink.value?.let { link ->
        val nickname = settings.nickname.ifBlank { link.nickname }.ifBlank { "PocketTS user" }
        io.github.korppujauho.pocketts.ui.LinkDialog(
            link, nickname,
            leaving = if (state.phase != Session.Phase.IDLE) state.serverName.ifEmpty { state.address } else null,
            onConnect = { useKey ->
                pendingLink.value = null
                Session.switchTo {
                    connect(
                        ctx, link.address, nickname, link.password,
                        channel = link.channel, channelPassword = link.channelPassword, privilegeKey = if (useKey) link.token else "",
                    )
                }
            },
            onDismiss = { pendingLink.value = null },
        )
    }
}

/**
 * Connects with [identity] (by its key; "" is the default one). The microphone is asked for once; talking starts when
 * it's allowed. [keepNickname]: the nickname typed is remembered as the identity's.
 */
private fun connect(
    context: Context, address: String, nickname: String, password: String, filePort: Int? = null,
    channel: String = "", channelPassword: String = "", privilegeKey: String = "",
    channelId: Int = 0, identity: String = "", keepNickname: Boolean = true, onChannel: ((Int, String) -> Unit)? = null,
) {
    Settings(context).let {
        if (keepNickname) it.setNickname(it.identityKey(identity), nickname)
        it.address = address
    }
    MainActivity.current?.ensureMic()
    Session.connect(context, address, nickname, password, filePort, channel, channelPassword, privilegeKey, channelId, onChannel, identity)
}

private fun connectFavorite(context: Context, f: Favorite) =
    connect(
        context, f.address, f.nickname.ifBlank { Settings(context).identityEntry(f.identity).nickname }, f.password, f.filePort,
        channel = f.channel, channelPassword = f.channelPassword, channelId = f.channelId, identity = f.identity,
        keepNickname = false, // a favourite's own nickname is only for its server
    ) { id, path ->
        // Where its channel is now (learned on the first visit, or renamed since): remembered in the favourite
        val ctx = context.applicationContext
        saveFavorites(ctx, favorites.value.map {
            if (Favorites.same(it.address, f.address) && it.channel == f.channel) it.copy(channel = path, channelId = id) else it
        })
    }

private fun saveFavorites(context: Context, list: List<Favorite>) {
    Favorites.save(context, list)
    favorites.value = Favorites.load(context)
}

@Composable
private fun Connect(state: Session.UiState, favs: List<Favorite>) {
    val ctx = LocalContext.current
    val settings = remember { Settings(ctx) }
    ConnectScreen(
        settings.nickname, settings.address, settings.serverPassword, favs, state.error,
        actions = object : ConnectActions {
            override fun connect(address: String, nickname: String, password: String, remember: Boolean, favorite: Boolean, identity: String) {
                // A teamspeak:// or tmspk.gg link pasted in: as when it's opened (an invite is looked up, then asked
                // about). A ts3server:// one connects straight away, with its channel and passwords; one with a
                // privilege key is asked about first, as when it's opened.
                val ts3 = address.trim().startsWith("ts3server://", ignoreCase = true)
                val link = if (ts3) JoinLink.parse(address) else null
                if (JoinLink.isLink(address) && (!ts3 || link == null || link.token.isNotEmpty())) {
                    settings.setNickname(settings.identityKey(identity), nickname)
                    openLinkText(ctx, address)
                    return
                }
                // Only the server is kept as the address: the link can hold passwords, which go where passwords do
                val server = link?.address ?: address
                val pw = password.ifEmpty { link?.password.orEmpty() }
                settings.serverPassword = if (remember) pw else ""
                // A new favourite goes into the first folder, with the identity chosen (when not the default one)
                if (favorite) saveFavorites(
                    ctx,
                    favs + Favorite(
                        server, password = if (remember) pw else "", folder = favs.firstOrNull()?.folder.orEmpty(),
                        identity = identity.takeIf { it != settings.defaultIdentity }.orEmpty(),
                    ),
                )
                connect(ctx, server, nickname, pw, channel = link?.channel.orEmpty(), channelPassword = link?.channelPassword.orEmpty(), identity = identity)
            }
            override fun connectFavorite(f: Favorite) = connectFavorite(ctx, f)
            override fun saveFavorite(old: Favorite?, new: Favorite) =
                saveFavorites(ctx, if (old == null) favs + new else Favorites.edited(favs, old, new))
            override fun removeFavorite(f: Favorite) = saveFavorites(ctx, favs - f)
            override fun toggleAuto(f: Favorite) = saveFavorites(ctx, favs.map { it.copy(auto = if (it == f) !f.auto else false) })
            override fun renameFolder(folder: String, name: String) = saveFavorites(ctx, Favorites.renamed(favs, folder, name))
            override fun moveFavorite(f: Favorite, folder: String, to: Int) = saveFavorites(ctx, Favorites.moved(favs, f, folder, to))
            override fun moveFolder(folder: String, up: Boolean) = saveFavorites(ctx, Favorites.folderMoved(favs, folder, up))
            override fun setFolded(folders: Set<String>) = Favorites.setFolded(ctx, folders)
            override fun setConnectHidden(hidden: Boolean) {
                settings.connectHidden = hidden
            }
        },
        voice = state.voice, settingsActions = AppSettingsActions(ctx), onDismissError = Session::clearError,
        folded = remember { Favorites.folded(ctx) }, connectHidden = remember { settings.connectHidden },
    )
}

private object SessionActions : ServerActions {
    override fun join(channel: ServerModel.Channel, password: String, remember: Boolean, quiet: Boolean) =
        Session.joinChannel(channel.id, password, remember, quiet)
    override fun savedPassword(channel: ServerModel.Channel) = Session.savedChannelPassword(channel.id)
    override fun passwordAsked() = Session.passwordAsked()
    override fun disconnect() = Session.disconnect()
    override fun toggleMic() {
        if (!Session.state.value.micAllowed) {
            if (MainActivity.current?.ensureMic() == true) Session.micPermission(MainActivity.current!!, true)
            return
        }
        Session.toggleMic()
    }
    override fun toggleSound() = Session.toggleSound()
    override fun openSettings() {}
    override fun send(key: Chat.Key, text: String) = Session.send(key, text)
    override fun draft(key: Chat.Key) = Session.draft(key)
    override fun setDraft(key: Chat.Key, text: String) = Session.setDraft(key, text)
    override fun openPrivate(person: ServerModel.Client) = Session.openPrivate(person)
    override fun closePrivate(uid: String) = Session.closePrivate(uid)
    override fun poke(person: ServerModel.Client, text: String) = Session.poke(person, text)
    override fun moveClient(person: ServerModel.Client, channelId: Int) = Session.moveClient(person, channelId)
    override fun kick(person: ServerModel.Client, fromServer: Boolean, reason: String) = Session.kick(person, fromServer, reason)
    override fun ban(person: ServerModel.Client, seconds: Long, reason: String) = Session.ban(person, seconds, reason)
    override fun setServerGroup(person: ServerModel.Client, group: ServerModel.Group, member: Boolean) =
        Session.setServerGroup(person, group, member)
    override fun setChannelGroup(person: ServerModel.Client, group: ServerModel.Group) = Session.setChannelGroup(person, group)
    override fun createChannel(settings: io.github.korppujauho.pocketts.proto.ChannelEdits.Settings) = Session.createChannel(settings)
    override fun editChannel(channel: ServerModel.Channel, settings: io.github.korppujauho.pocketts.proto.ChannelEdits.Settings) =
        Session.editChannel(channel, settings)
    override fun reorderChannel(channel: ServerModel.Channel, after: Int) = Session.reorderChannel(channel, after)
    override fun deleteChannel(channel: ServerModel.Channel) = Session.deleteChannel(channel)
    override fun channelDescription(channel: ServerModel.Channel) = Session.channelDescription(channel.id)
    override fun usePrivilegeKey(key: String) = Session.usePrivilegeKey(key)
    override fun listFiles(channel: ServerModel.Channel, path: String, done: (Result<List<io.github.korppujauho.pocketts.proto.FileTransfer.Entry>>) -> Unit) =
        Session.listFiles(channel.id, path, done)
    override fun downloadFile(channel: ServerModel.Channel, path: String, target: android.net.Uri) {
        val ctx = MainActivity.current?.applicationContext ?: return
        Session.downloadFile(ctx, channel.id, path, target)
    }
    override fun cancelDownload() = Session.cancelDownload()
    override fun downloadResultSeen() = Session.downloadResultSeen()
    override fun uploadFile(channel: ServerModel.Channel, path: String, source: android.net.Uri, size: Long, overwrite: Boolean) {
        val ctx = MainActivity.current?.applicationContext ?: return
        Session.uploadFile(ctx, channel.id, path, source, size, overwrite)
    }
    override fun deleteFile(channel: ServerModel.Channel, path: String, done: (String?) -> Unit) = Session.deleteFile(channel.id, path, done)
    override fun renameFile(channel: ServerModel.Channel, from: String, to: String, done: (String?) -> Unit) =
        Session.renameFile(channel.id, from, to, done)
    override fun createFolder(channel: ServerModel.Channel, path: String, done: (String?) -> Unit) = Session.createFolder(channel.id, path, done)
    override fun dismissPoke(id: Long) = Session.dismissPoke(id)
    override fun setVolume(person: ServerModel.Client, volume: Float) = Session.setVolume(person, volume)
    override fun setPtt(held: Boolean) = Session.setPtt(held)
    override fun setWhisper(held: Boolean) = Session.setWhisper(held)
    override fun toggleWhisperPerson(person: ServerModel.Client) = Session.toggleWhisperPerson(person.id)
    override fun toggleWhisperChannel(channel: ServerModel.Channel) = Session.toggleWhisperChannel(channel.id)
    override fun clearWhisper() = Session.clearWhisper()
    override fun sendPictures(uris: List<android.net.Uri>, text: String) {
        MainActivity.current?.let { Session.sendPictures(it.applicationContext, uris, text) }
    }
    override fun viewing(key: Chat.Key?) {
        Session.viewing = key
    }
    override fun setAway(away: Boolean, message: String) = Session.setAway(away, message)
    override fun switchTo(f: Favorite) {
        val ctx = MainActivity.current?.applicationContext ?: return
        Session.switchTo { connectFavorite(ctx, f) }
    }
    override fun watch(person: ServerModel.Client) {
        Session.watch(person)
    }
    override fun stopWatching() {
        Session.stopWatching()
    }
    override fun shareCamera(front: Boolean, quality: Int, sound: Boolean) {
        MainActivity.current?.shareCamera(front, quality, sound)
    }
    override fun shareScreen(sound: Boolean) {
        MainActivity.current?.shareScreen(sound)
    }
    override fun stopShare() {
        Session.stopShare()
    }
    override fun flipCamera() {
        Session.flipCamera()
    }
    override fun shareBothCameras(quality: Int, sound: Boolean) {
        MainActivity.current?.shareBothCameras(quality, sound)
    }
    override fun setRotateLock(on: Boolean) = Session.setRotateLock(on)
    override fun setTorch(on: Boolean) {
        Session.setTorch(on)
    }
    override fun setZoom(zoom: Float) {
        Session.setZoom(zoom)
    }
    override fun nextLens() {
        Session.nextLens()
    }
    override fun focusAt(x: Float, y: Float) {
        Session.focusAt(x, y)
    }
    override fun setWatchMuted(muted: Boolean) {
        Session.setWatchMuted(muted)
    }
    override fun dismissError() = Session.clearError()
    override fun setWatchVolume(volume: Float) {
        Session.setWatchVolume(volume)
    }
    override fun pictureInPicture() {
        MainActivity.current?.enterPip()
    }
    override fun addFavorite(f: Favorite) {
        val ctx = MainActivity.current?.applicationContext ?: return
        saveFavorites(ctx, favorites.value.map { if (f.auto) it.copy(auto = false) else it } + f)
    }
}

private class AppSettingsActions(private val context: Context) : SettingsActions {
    override fun save(voice: VoiceSettings) {
        // Turned on: Android's own page to allow it, if not allowed yet
        if (voice.overlayPtt && !Session.state.value.voice.overlayPtt && !TalkOverlay.allowed(context)) {
            MainActivity.current?.startActivity(
                android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${context.packageName}"))
            )
        }
        Session.updateVoice(voice)
    }
    override fun language() = AppLanguage.current(context)
    override fun setLanguage(tag: String) {
        MainActivity.current?.let { AppLanguage.set(it, tag) }
    }
    override fun micLevel() = Session.micLevel()
    override fun micTest(on: Boolean) = Session.micTest(on)
    override fun audioInUse() = Session.audioInUse()
    override fun playTestSound() = TestSound.play(Session.state.value.voice)
    override fun setAvatar(uri: android.net.Uri) = Session.setAvatar(context, uri)
    override fun removeAvatar() = Session.removeAvatar()

    override fun wallpaperOn() = backgroundOn.value
    override fun wallpaperPicture() = backgroundImage.value

    override fun readPicture(uri: android.net.Uri, done: (android.graphics.Bitmap?) -> Unit) {
        val app = context.applicationContext
        // A photo is large: it's read and made smaller off the screen's thread, then the frame opens over it
        kotlin.concurrent.thread(name = "background", isDaemon = true) {
            val picture = Wallpaper.read(app, uri)
            MainActivity.current?.runOnUiThread { done(picture) }
        }
    }

    override fun setWallpaper(picture: android.graphics.Bitmap, done: (Boolean) -> Unit) {
        val app = context.applicationContext
        kotlin.concurrent.thread(name = "background", isDaemon = true) {
            val kept = Wallpaper.save(app, picture) // takes the picture with it
            if (kept) {
                // What the screens show is what was written to the file, decoded anew: a new picture always arrives.
                // Before [done]: Settings, still open, then shows the new picture in its preview
                readBackground(app, backgroundVersion.incrementAndGet())
                backgroundOn.value = true
            }
            MainActivity.current?.runOnUiThread { done(kept) }
        }
    }

    override fun removeWallpaper() {
        Wallpaper.clear(context.applicationContext)
        backgroundVersion.incrementAndGet() // a reading still going doesn't bring it back
        backgroundImage.value = null
        backgroundOn.value = false
    }
    override fun identities(): List<IdentityInfo> {
        val s = Settings(context)
        val default = s.defaultIdentity
        val all = s.identities()
        // A favourite without one of its own (or with one since deleted) uses the default one
        val used = favorites.value.map { f -> all.firstOrNull { it.key == f.identity }?.key ?: default }
        return all.map { e ->
            IdentityInfo(
                e.key, e.name, e.nickname, isDefault = e.key == default, level = IdentityRaise.level(context, e.key),
                problem = s.identityProblem(e.key), favourites = used.count { it == e.key },
            )
        }
    }
    override fun editIdentity(key: String, name: String, nickname: String) {
        val s = Settings(context)
        val was = s.identityEntry(key).nickname
        s.editIdentity(key, name.trim(), nickname.trim())
        // Connected with it: the server hears the new nickname now
        val state = Session.state.value
        if (nickname.isNotBlank() && nickname.trim() != was && state.phase == Session.Phase.CONNECTED && state.identity == key) {
            Session.setNickname(nickname.trim())
        }
    }
    override fun makeDefaultIdentity(key: String) {
        Settings(context).defaultIdentity = key
    }
    override fun identitiesOpen() = Settings(context).identitiesOpen
    override fun setIdentitiesOpen(open: Boolean) { Settings(context).identitiesOpen = open }
    override fun newIdentity(name: String, nickname: String, text: String?): String? =
        if (Settings(context).newIdentity(name, nickname, text) == null) context.getString(R.string.identity_not_valid) else null
    override fun newIdentityFile(name: String, nickname: String, uri: android.net.Uri): String? {
        val text = readIdentityFile(uri) ?: return context.getString(R.string.file_not_opened)
        return newIdentity(name, nickname, text)
    }
    override fun exportIdentity(key: String, uri: android.net.Uri): String? = try {
        // Into the file the person chose, as TeamSpeak apps save it (so they can open it too); nowhere else
        val s = Settings(context)
        val e = s.identityEntry(key)
        val ini = s.identity(e.key).exportIni(e.name.ifBlank { "PocketTS" }, e.nickname)
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(ini.toByteArray(Charsets.UTF_8)) }
            ?: throw java.io.IOException("no file")
        AppLog.log("Identity saved to a file")
        null
    } catch (e: Settings.IdentityUnreadable) {
        context.getString(R.string.identity_export_unreadable)
    } catch (e: Exception) {
        AppLog.log("Couldn't save the identity: ${e.javaClass.simpleName}")
        context.getString(R.string.file_not_written)
    }
    override fun deleteIdentity(key: String) {
        val s = Settings(context)
        val default = s.defaultIdentity
        s.deleteIdentity(key)
        // Its favourites use the default one from now on (also when the default one was the one deleted)
        if (key != default) saveFavorites(context, favorites.value.map { if (it.identity == key) it.copy(identity = "") else it })
    }

    /** An identity file a TeamSpeak app saved (its .ini export); null when it can't be read. */
    private fun readIdentityFile(uri: android.net.Uri): String? = try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            // An identity file is small: past 64 KB it isn't one
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(8192)
            while (out.size() < 64 * 1024) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
            }
            out.toString(Charsets.UTF_8.name())
        }
    } catch (e: Exception) {
        AppLog.log("Couldn't read the identity file: ${e.javaClass.simpleName}")
        null
    }
    override fun soundPack() = SoundPack.pack?.let {
        io.github.korppujauho.pocketts.ui.SoundPackInfo(it.name, it.files.size, UiSounds.Cue.entries.size, it.files.keys)
    }
    override fun importSoundPack(uri: android.net.Uri, folder: Boolean): String? = try {
        SoundPack.import(context, uri, folder)
        null
    } catch (e: SoundPack.ImportFailed) {
        e.message
    } catch (e: Exception) {
        AppLog.log("Sound pack not imported: ${e.javaClass.simpleName}")
        context.getString(R.string.file_not_opened)
    }
    override fun removeSoundPack() = SoundPack.remove(context)
    override fun clearChatHistory() = Session.clearChatHistory(context)
    override fun forgetChannelPasswords() = ChannelPasswords(context).clear()
}
