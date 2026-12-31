@file:OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)

package io.github.korppujauho.pocketts

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import io.github.korppujauho.pocketts.ui.BannerPicture
import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import io.github.korppujauho.pocketts.proto.Chat
import io.github.korppujauho.pocketts.proto.Commands
import io.github.korppujauho.pocketts.proto.ServerModel
import io.github.korppujauho.pocketts.ui.ConnectActions
import io.github.korppujauho.pocketts.ui.ConnectScreen
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ServerActions
import io.github.korppujauho.pocketts.ui.ServerScreen
import io.github.korppujauho.pocketts.ui.View
import io.github.korppujauho.pocketts.ui.SettingsActions
import io.github.korppujauho.pocketts.ui.SettingsContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Pictures of the screens with example data, for checking the look without a phone
 * (scripts/dev.sh screenshots → docs/screenshots/). The size is a common phone's: 411 × 891 dp.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class ScreenshotTest {
    init {
        io.github.korppujauho.pocketts.ui.chatNow = { Example.T0 + 600_000 } // the example lines are "today"
    }

    private fun shot(name: String, content: @Composable () -> Unit) =
        captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/$name.png") { PocketTsTheme { content() } }

    @Test
    fun connect() = shot("connect") {
        ConnectScreen(
            "Jamie", "ts.example.com", "", listOf(
                Favorite("ts.example.com", "Friends", auto = true),
                Favorite("voice.example.org:9988"),
                Favorite("192.0.2.10:9987", "Test server", folder = "Work"),
            ), null, Example.noConnect, settingsActions = Example.noSettings,
        )
    }

    @Test
    fun server() = shot("server") { ServerScreen(Example.state(), Example.noActions, voices = Example.voices()) }

    /** Searching the list: "am" found in two names and a channel, the first match shown. */
    @Test
    fun search() = shot("search") { ServerScreen(Example.state(), Example.noActions, voices = Example.voices(), startSearch = "am") }

    @Test
    fun chat() = shot("chat") { ServerScreen(Example.chatState(), Example.noActions, voices = Example.voices(), startView = View.CHAT) }

    /** Settings › UI › Buttons at the bottom, with push-to-talk's round button kept above them. */
    @Test
    fun buttonsAtBottom() = shot("buttons-at-bottom") {
        ServerScreen(
            Example.state().copy(voice = VoiceSettings(buttons = VoiceSettings.Buttons.BOTTOM, activation = VoiceSettings.Activation.PTT), micAllowed = true),
            Example.noActions, voices = Example.voices(),
        )
    }

    @Test
    fun chatButtonsAtBottom() = shot("chat-buttons-at-bottom") {
        ServerScreen(Example.chatState().copy(voice = VoiceSettings(buttons = VoiceSettings.Buttons.BOTTOM)), Example.noActions, voices = Example.voices(), startView = View.CHAT)
    }

    /** Settings › UI › Buttons › In the header. */
    @Test
    fun buttonsInHeader() = shot("buttons-in-header") {
        ServerScreen(Example.state().copy(voice = VoiceSettings(buttons = VoiceSettings.Buttons.HEADER)), Example.noActions, voices = Example.voices())
    }

    /** Everything at the bottom: the header with the buttons in it at the bottom, the switch above it. */
    @Test
    fun buttonsAllBottom() = shot("buttons-all-bottom") {
        ServerScreen(
            Example.state().copy(voice = VoiceSettings(buttons = VoiceSettings.Buttons.ALL_BOTTOM, activation = VoiceSettings.Activation.PTT)),
            Example.noActions, voices = Example.voices(),
        )
    }

    /** The server list with everything at the bottom: its header at the bottom too. */
    @Test
    fun connectAllBottom() = shot("connect-all-bottom") {
        ConnectScreen(
            "Jamie", "ts.example.com", "", listOf(Favorite("ts.example.com", "Friends", auto = true), Favorite("voice.example.org:9988")),
            null, Example.noConnect, voice = VoiceSettings(buttons = VoiceSettings.Buttons.ALL_BOTTOM), settingsActions = Example.noSettings,
        )
    }

    /** In the header with push-to-talk and a whisper list, on a narrow phone: search and favourites in the ⋮ menu. */
    @Test
    @Config(qualifiers = "w360dp-h780dp-xxhdpi")
    fun buttonsInHeaderNarrow() = shot("buttons-in-header-narrow") {
        ServerScreen(
            Example.state().copy(
                voice = VoiceSettings(buttons = VoiceSettings.Buttons.HEADER, activation = VoiceSettings.Activation.PTT, floatingPtt = false),
                whisperTo = Session.WhisperList(people = listOf(5)), pttHeld = true,
            ),
            Example.noActions, voices = Example.voices(setOf(1, 3, 4)),
        )
    }

    /** Settings › UI › Show admin functions, after holding a channel: edit mode. */
    @Test
    fun channelEditing() = shot("channel-editing") {
        ServerScreen(Example.state().copy(voice = VoiceSettings(adminTools = true)), Example.noActions, voices = Example.voices(), startEditing = true)
    }

    @Test
    fun channelNew() = popup("popup-channel-new") {
        io.github.korppujauho.pocketts.ui.ChannelDialog(
            null, io.github.korppujauho.pocketts.proto.ChannelEdits.Settings("Squad 3", password = true, newPassword = "pw", parent = 0),
            Example.state().tree, "", onSave = {}, onDelete = null, onDismiss = {},
        )
    }

    /** From the channel menu's New channel below, as a guest: temporary, its place said instead of chosen. */
    @Test
    fun channelNewBelow() = popup("popup-channel-new-below") {
        io.github.korppujauho.pocketts.ui.ChannelDialog(
            null, io.github.korppujauho.pocketts.proto.ChannelEdits.Settings("Raid night", kind = io.github.korppujauho.pocketts.proto.ChannelEdits.Kind.TEMPORARY, parent = 0, after = 2),
            Example.state().tree, "", onSave = {}, onDelete = null, onDismiss = {}, place = "Below Gaming",
        )
    }

    @Test
    fun channelEdit() = popup("popup-channel-edit") {
        val s = Example.state()
        val ch = s.tree.first { it.channel.name == "Gaming" }.channel.copy(description = "Games every evening.", maxClients = 10)
        io.github.korppujauho.pocketts.ui.ChannelDialog(
            ch, io.github.korppujauho.pocketts.proto.ChannelEdits.settingsOf(ch), s.tree, ch.description, onSave = {}, onDelete = {}, onDismiss = {},
        )
    }

    /** Choosing where a channel goes: Gaming picked, the new channel shown dashed at the end of it. */
    @Test
    fun channelLocation() = popup("popup-channel-location") {
        val tree = Example.state().tree
        io.github.korppujauho.pocketts.ui.LocationDialog(tree, tree.first { it.channel.name == "Gaming" }.channel.id, null, "Squad 3", {}, {})
    }

    /** A channel's files: folders first, a picture being saved at the bottom. */
    @Test
    fun files() = popup("popup-files") {
        val ch = Example.state().tree.first { it.channel.name == "Gaming" }.channel
        val files = sampleFiles()
        io.github.korppujauho.pocketts.ui.FileBrowser(
            ch, Session.FileDownload("boss-fight.mp4", 19_000_000, 48_234_496), null,
            list = { _, done -> done(Result.success(files)) },
            onDownload = { _, _ -> }, onCancelDownload = {}, onResultSeen = {}, onDismiss = {},
        )
    }

    private fun sampleFiles(): List<io.github.korppujauho.pocketts.proto.FileTransfer.Entry> {
        val day = Example.T0
        return listOf(
            io.github.korppujauho.pocketts.proto.FileTransfer.Entry("Screenshots", folder = true, size = 0, time = day - 86_400_000L * 3),
            io.github.korppujauho.pocketts.proto.FileTransfer.Entry("PocketTS", folder = true, size = 0, time = day - 3_600_000),
            io.github.korppujauho.pocketts.proto.FileTransfer.Entry("raid-plan.pdf", folder = false, size = 245_760, time = day - 86_400_000L * 10),
            io.github.korppujauho.pocketts.proto.FileTransfer.Entry("boss-fight.mp4", folder = false, size = 48_234_496, time = day - 86_400_000L),
            io.github.korppujauho.pocketts.proto.FileTransfer.Entry("map.png", folder = false, size = 1_621_351, time = day - 600_000),
            io.github.korppujauho.pocketts.proto.FileTransfer.Entry("theme.ogg", folder = false, size = 3_145_728, time = day - 86_400_000L * 30),
        )
    }

    /** Deleting a folder from a channel's files: asked first, and its contents go too. */
    @Test
    fun filesDelete() = popup("popup-files-delete") {
        val ch = Example.state().tree.first { it.channel.name == "Gaming" }.channel
        val files = sampleFiles()
        io.github.korppujauho.pocketts.ui.FileBrowser(
            ch, null, null,
            list = { _, done -> done(Result.success(files)) },
            onDownload = { _, _ -> }, onCancelDownload = {}, onResultSeen = {}, onDismiss = {},
            startAsk = io.github.korppujauho.pocketts.ui.FileAsk.Delete(files.first()),
        )
    }

    /** A file from the phone on its way into a channel's files. */
    @Test
    fun filesUpload() = popup("popup-files-upload") {
        val ch = Example.state().tree.first { it.channel.name == "Gaming" }.channel
        val files = sampleFiles()
        io.github.korppujauho.pocketts.ui.FileBrowser(
            ch, Session.FileDownload("holiday.jpg", 2_400_000, 3_600_000, upload = true), null,
            list = { _, done -> done(Result.success(files)) },
            onDownload = { _, _ -> }, onCancelDownload = {}, onResultSeen = {}, onDismiss = {},
        )
    }

    /** A password channel's files without its password remembered. */
    @Test
    fun filesPassword() = popup("popup-files-password") {
        val ch = Example.state().tree.first { it.channel.name == "Gaming" }.channel
        val why = androidx.compose.ui.res.stringResource(io.github.korppujauho.pocketts.R.string.files_needs_password)
        io.github.korppujauho.pocketts.ui.FileBrowser(
            ch, null, null,
            list = { _, done -> done(Result.failure(IllegalStateException(why))) },
            onDownload = { _, _ -> }, onCancelDownload = {}, onResultSeen = {}, onDismiss = {},
        )
    }

    /** A TeamSpeak link opened while on another server: asked first, with its privilege key left unticked. */
    @Test
    fun link() = popup("popup-link") {
        val link = io.github.korppujauho.pocketts.proto.JoinLink(
            "voice.example.org:9988", channel = "Games/Raid", password = "x", token = "KEY",
        )
        io.github.korppujauho.pocketts.ui.LinkDialog(link, "Jamie", leaving = "Friends", onConnect = {}, onDismiss = {})
    }

    /** A TeamSpeak invite, looked up: the server's name, its address and the invited channel. */
    @Test
    fun invite() = popup("popup-invite") {
        val link = io.github.korppujauho.pocketts.proto.JoinLink(
            "voice.example.org:9987", serverName = "Friends", channel = "/5", channelName = "Games",
        )
        io.github.korppujauho.pocketts.ui.LinkDialog(link, "Jamie", leaving = null, onConnect = {}, onDismiss = {})
    }

    /** Using a privilege key from the server's admin (from the server info window). */
    @Test
    fun privilegeKey() = popup("popup-privilege-key") {
        io.github.korppujauho.pocketts.ui.PrivilegeKeyDialog(onUse = {}, onDismiss = {})
    }

    /** Holding a channel: its info, with the admin buttons (the admin functions on). */
    @Test
    fun channelInfo() = popup("popup-channel-info") {
        val node = Example.state().tree.first { it.channel.name == "Gaming" }
        val ch = node.channel.copy(
            topic = "Tonight: co-op", maxClients = 10, hasPassword = true, codecQuality = 8,
            description = "[b]Games every evening.[/b]\nAsk Lee for the password. Rules: https://example.com/rules",
        )
        io.github.korppujauho.pocketts.ui.ChannelInfoDialog(ch, people = 3, here = false, onJoin = {}, onEdit = {}, onArrange = {}, onDismiss = {}, onFiles = {}, onNewBelow = {}, onWhisper = {})
    }

    @Test
    fun channelDelete() = popup("popup-channel-delete") {
        val ch = Example.state().tree.first { it.channel.name == "Gaming" }.channel
        io.github.korppujauho.pocketts.ui.DeleteChannelDialog(ch, subChannels = 2, people = 3, onDelete = {}, onDismiss = {})
    }

    @Test
    fun poked() = shot("poke") {
        ServerScreen(Example.state().copy(pokes = listOf(Chat.Poke(1, Example.T0 + 300_000, 1, "Lee", "", "Come to Gaming!"))), Example.noActions, voices = Example.voices())
    }

    @Test
    fun pushToTalk() = shot("push-to-talk") {
        val s = Example.state()
        ServerScreen(
            s.copy(voice = VoiceSettings(activation = VoiceSettings.Activation.PTT), micAllowed = true, pttHeld = true),
            Example.noActions, voices = Example.voices(setOf(1, 3, 4)),
        )
    }

    /** Whispering: Lee whispers to you while you hold the whisper button, your list being Alex and a channel. */
    @Test
    fun whisper() = shot("whisper") {
        val s = Example.state()
        ServerScreen(
            s.copy(
                micAllowed = true, whisperTo = Session.WhisperList(people = listOf(5), channels = listOf(6)), whisperHeld = true,
            ),
            Example.noActions, voices = Example.voices(setOf(1, 3, 4), whispering = setOf(1, 3)),
        )
    }

    @get:Rule
    val compose = androidx.compose.ui.test.junit4.createComposeRule()

    /** The example server's creation time: a fixed day (October 2025), so its pictures don't change with the month. */
    private val CREATED = "1760000000"

    // Popups open in windows of their own: the whole screen is captured
    private fun popup(name: String, content: @Composable () -> Unit) {
        compose.setContent { PocketTsTheme { content() } }
        compose.waitForIdle()
        com.github.takahirom.roborazzi.captureScreenRoboImage("${roborazziSystemPropertyOutputDirectory()}/$name.png")
    }

    @Test
    fun favouritePopup() = popup("popup-favourite") {
        io.github.korppujauho.pocketts.ui.FavoriteDialog(
            Favorite("ts.example.com", "Friends", "Jamie"), {}, onDelete = {}, identities = Example.identities,
        ) {}
    }

    @Test
    fun personAdminPopup() = popup("popup-person-admin") {
        val s = Example.state()
        io.github.korppujauho.pocketts.ui.PersonSheet(
            s.client(2)!!, s.serverKey, isSelf = false, volume = 1f, onVolume = {}, onPoke = {}, onChat = {}, onDismiss = {},
            admin = true, onGroups = {},
        )
    }

    /** One's own menu with admin functions on: Away, and one's own groups. */
    @Test
    fun selfPopup() = popup("popup-person-self") {
        val s = Example.state()
        io.github.korppujauho.pocketts.ui.PersonSheet(
            s.client(1)!!, s.serverKey, isSelf = true, volume = 1f, onVolume = {}, onPoke = {}, onChat = {}, onDismiss = {},
            admin = true, onGroups = {},
        )
    }

    /** The server's info: its welcome, numbers, website, version, and the privilege key. */
    @Test
    fun serverInfoPopup() = popup("popup-server-info") {
        val now = System.currentTimeMillis()
        val s = Example.state().copy(
            serverName = "TeamSpeak 6 Server", address = "ts.example.com", clientCount = 7, channelCount = 12,
            server = hashMapOf(
                "virtualserver_welcomemessage" to "Welcome! Be nice, and read the [b]rules[/b] channel.",
                "virtualserver_maxclients" to "32", "virtualserver_uptime" to "${3 * 86400 + 4 * 3600}", "received_at" to "$now",
                "virtualserver_created" to CREATED,
                "virtualserver_hostbutton_url" to "https://example.com", "virtualserver_hostbutton_tooltip" to "Our website",
                "virtualserver_version" to "6.0.0-beta5 [Build: 1730000000]", "virtualserver_platform" to "Linux",
            ),
        )
        io.github.korppujauho.pocketts.ui.ServerInfoDialog(s, onDismiss = {})
    }

    /** Without a website, welcome or banner: the numbers and the privilege key. */
    @Test
    fun serverInfoPlainPopup() = popup("popup-server-info-plain") {
        val now = System.currentTimeMillis()
        val s = Example.state().copy(
            serverName = "TeamSpeak 6 Server", address = "ts.example.com", clientCount = 7, channelCount = 12,
            server = hashMapOf(
                "virtualserver_maxclients" to "32", "virtualserver_uptime" to "${3 * 86400}", "received_at" to "$now",
                "virtualserver_created" to CREATED, "virtualserver_version" to "6.0.0-beta5", "virtualserver_platform" to "Linux",
            ),
        )
        io.github.korppujauho.pocketts.ui.ServerInfoDialog(s, onDismiss = {})
    }

    @Test
    fun groupsPopup() = popup("popup-groups") {
        io.github.korppujauho.pocketts.ui.ServerGroupsDialog(
            Example.state().client(2)!!.copy(serverGroups = listOf(7), channelGroup = 7), Example.groupChoices, onChange = { _, _ -> }, onDismiss = {},
            channelGroups = Example.channelGroups,
        )
    }

    @Test
    fun personPopup() = popup("popup-person") {
        val s = Example.state()
        io.github.korppujauho.pocketts.ui.PersonSheet(s.client(2)!!, s.serverKey, isSelf = false, volume = 1f, onVolume = {}, onPoke = {}, onChat = {}, onDismiss = {}, whispered = true, onWhisper = {})
    }

    /** The app icon as launchers cut it (rounded square, circle), its themed one-colour version, and the notification icon. */
    @Test
    fun appIcon() = shot("app-icon") {
        Row(
            Modifier.fillMaxSize().background(Color(0xFF6B7280)),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(RoundedCornerShape(24), Color(0xFF1B1D22), R.drawable.ic_launcher_foreground)
            IconTile(CircleShape, Color(0xFF1B1D22), R.drawable.ic_launcher_foreground)
            IconTile(CircleShape, Color(0xFFD7E3FF), R.drawable.ic_launcher_monochrome, tint = Color(0xFF1B3A7A))
            Image(painterResource(R.drawable.ic_notification), null, Modifier.size(32.dp), colorFilter = ColorFilter.tint(Color.White))
        }
    }

    /** Channel banners in their rows (as the channel list measures them): a wide one, a tall one, and a spacer's. */
    @Test
    fun channelBanners() = shot("channel-banners") {
        Column(
            Modifier.fillMaxSize().background(io.github.korppujauho.pocketts.ui.Ts.panel).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for ((name, picture, align) in listOf(
                Triple("Wide banner", stripes(500, 60), null),
                Triple("Tall banner", stripes(120, 200), null),
                Triple("AFK", stripes(400, 48), ServerModel.Spacer.Align.CENTER),
            )) {
                Box(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min).background(io.github.korppujauho.pocketts.ui.Ts.card)) {
                    BannerPicture(picture, align)
                    androidx.compose.material3.Text(name, color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp))
                }
            }
        }
    }

    // Coloured diagonal stripes, so stretching or a gap would show
    private fun stripes(w: Int, h: Int): androidx.compose.ui.graphics.painter.Painter {
        val bitmap = androidx.compose.ui.graphics.ImageBitmap(w, h)
        val canvas = androidx.compose.ui.graphics.Canvas(bitmap)
        val paint = androidx.compose.ui.graphics.Paint()
        for (i in -h until w step 20) {
            paint.color = if ((i / 20) % 2 == 0) Color(0xFF3B82F6) else Color(0xFF22C55E)
            paint.strokeWidth = 10f
            canvas.drawLine(androidx.compose.ui.geometry.Offset(i.toFloat(), h.toFloat()), androidx.compose.ui.geometry.Offset((i + h).toFloat(), 0f), paint)
        }
        return androidx.compose.ui.graphics.painter.BitmapPainter(bitmap)
    }

    // A launcher shows the middle 72 of an adaptive icon's 108 dp: drawn at 108 * 4/3 of the tile and cut to it
    @Composable
    private fun IconTile(shape: androidx.compose.ui.graphics.Shape, background: Color, icon: Int, tint: Color? = null) {
        Box(Modifier.size(84.dp).clip(shape).background(background), contentAlignment = Alignment.Center) {
            Image(
                painterResource(icon), null, Modifier.requiredSize(126.dp),
                colorFilter = tint?.let { ColorFilter.tint(it) },
            )
        }
    }

    /** Settings' search: "sound" found on the Playback and Capture tabs, by name or by explanation. */
    @Test
    fun settingsSearch() = shot("settings-search") {
        SettingsContent(VoiceSettings(), Example.noSettings, {}, modifier = Modifier.fillMaxSize(), startSearch = "sound")
    }

    @Test
    fun settings() = shot("settings-capture") {
        SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 2, modifier = Modifier.fillMaxSize())
    }

    @Test
    fun settingsGeneral() = shot("settings-general") {
        SettingsContent(VoiceSettings(), Example.withIdentities, {}, startTab = 0, modifier = Modifier.fillMaxSize())
    }

    /** Settings › General's identities opened (folded at first). */
    @Test
    fun identitiesOpen() = shot("settings-identities") {
        androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(io.github.korppujauho.pocketts.ui.Ts.panel).padding(16.dp)) {
            io.github.korppujauho.pocketts.ui.IdentityList(Example.identities, open = true, onToggle = {}, onOpen = {}, onNew = {})
        }
    }

    @Test
    fun identityPopup() = popup("popup-identity") {
        io.github.korppujauho.pocketts.ui.IdentityDialog(Example.identities[1], Example.identities, Example.withIdentities) {}
    }

    @Test
    fun newIdentityPopup() = popup("popup-identity-new") {
        io.github.korppujauho.pocketts.ui.NewIdentityDialog(Example.withIdentities) {}
    }

    @Test
    fun connectIdentities() = shot("connect-identities") {
        ConnectScreen("Jamie", "ts.example.com", "", emptyList(), null, Example.noConnect, settingsActions = Example.withIdentities)
    }

    @Test
    fun settingsPlayback() = shot("settings-playback") {
        SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 1, modifier = Modifier.fillMaxSize())
    }

    @Test
    @Config(qualifiers = "w411dp-h1500dp-xxhdpi")
    fun settingsSoundPack() = shot("settings-sound-pack") {
        val withPack = object : SettingsActions by Example.noSettings {
            override fun soundPack() = io.github.korppujauho.pocketts.ui.SoundPackInfo("Radio Pack: Night Shift Edition", 34, 39, UiSounds.Cue.entries.take(34).toSet())
        }
        SettingsContent(VoiceSettings(soundPack = true), withPack, {}, startTab = 1, modifier = Modifier.fillMaxSize())
    }

    /** Sound notifications' events, People in your channel opened: one switched off, two the pack has no sound for. */
    @Test
    @Config(qualifiers = "w411dp-h1100dp-xxhdpi")
    fun settingsSoundEvents() = shot("settings-sound-events") {
        val cues = UiSounds.Cue.entries.toSet() - UiSounds.Cue.SOMEONE_KICKED_SERVER - UiSounds.Cue.SOMEONE_BANNED -
            UiSounds.Cue.CHANNEL_MOVED - UiSounds.Cue.CHANNEL_EDITED - UiSounds.Cue.STREAM_STARTED
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxSize().background(io.github.korppujauho.pocketts.ui.Ts.panel).padding(16.dp),
        ) {
            io.github.korppujauho.pocketts.ui.EventSounds(
                VoiceSettings(soundPack = true, mutedSounds = setOf("SOMEONE_LEFT", "MESSAGE_OUT")),
                io.github.korppujauho.pocketts.ui.SoundPackInfo("Radio Pack", cues.size, 39, cues), {}, open = setOf(1),
            )
        }
    }

    // An example version, so a release doesn't change the pictures
    private val about = io.github.korppujauho.pocketts.ui.AboutApp("1.2.3", "Google Play")

    @Test
    fun settingsAdvanced() = shot("settings-advanced") {
        SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 4, modifier = Modifier.fillMaxSize(), about = about)
    }

    @Test
    fun termsPopup() {
        compose.setContent {
            PocketTsTheme { SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 4, modifier = Modifier.fillMaxSize(), about = about) }
        }
        compose.onNodeWithText("Terms for modified versions").performClick()
        compose.waitForIdle()
        com.github.takahirom.roborazzi.captureScreenRoboImage("${roborazziSystemPropertyOutputDirectory()}/popup-terms.png")
    }

    @Test
    fun whatsNewPopup() = popup("popup-whats-new") {
        val changes = WhatsNew.parse("""
            |- **No crash when a headset disconnects:** with voices playing as a phone call, the app could close itself just
            |  as a headset disconnected. The voices now move to the loudspeaker or the earpiece.
            |- **Movable talk button:** the floating push-to-talk button can be dragged to either side and any height, and
            |  stays there. Holding it talks as before.
        """.trimMargin())
        io.github.korppujauho.pocketts.ui.WhatsNewDialog(about.version, changes) {}
    }

    @Test
    fun settingsUi() = shot("settings-ui") {
        SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 3, modifier = Modifier.fillMaxSize())
    }

    /** Settings › UI › Theme: Light, and the screens in it. */
    private fun light(name: String, content: @Composable () -> Unit) =
        captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/$name.png") {
            PocketTsTheme(io.github.korppujauho.pocketts.ui.TsColors.Light) { content() }
        }

    @Test
    fun lightServer() = light("light-server") { ServerScreen(Example.state(), Example.noActions, voices = Example.voices()) }

    @Test
    fun lightChat() = light("light-chat") { ServerScreen(Example.chatState(), Example.noActions, voices = Example.voices(), startView = View.CHAT) }

    @Test
    fun lightConnect() = light("light-connect") {
        ConnectScreen(
            "Jamie", "ts.example.com", "", listOf(
                Favorite("ts.example.com", "Friends", auto = true),
                Favorite("voice.example.org:9988"),
                Favorite("192.0.2.10:9987", "Test server", folder = "Work"),
            ), null, Example.noConnect, settingsActions = Example.noSettings,
        )
    }

    @Test
    fun lightSettingsUi() = light("light-settings-ui") {
        SettingsContent(VoiceSettings(theme = "light"), Example.noSettings, {}, startTab = 3, modifier = Modifier.fillMaxSize())
    }

    private fun stripes(): android.graphics.Bitmap =
        android.graphics.Bitmap.createBitmap(300, 400, android.graphics.Bitmap.Config.ARGB_8888).apply {
            val c = android.graphics.Canvas(this)
            val paint = android.graphics.Paint()
            for (y in 0 until 400 step 20) {
                paint.color = android.graphics.Color.HSVToColor(floatArrayOf(y * 0.9f, 0.5f, 0.85f))
                c.drawRect(0f, y.toFloat(), 300f, y + 20f, paint)
            }
        }

    /** Placing a background picture, in Light: the placing screen is dark in every theme, so its words read. */
    @Test
    fun cropperInLight() {
        val picture = stripes()
        compose.setContent {
            PocketTsTheme(io.github.korppujauho.pocketts.ui.TsColors.Light) {
                io.github.korppujauho.pocketts.ui.BackgroundCropper(picture, 411f / 891f, onCancel = {}) {}
            }
        }
        compose.waitForIdle()
        com.github.takahirom.roborazzi.captureScreenRoboImage("${roborazziSystemPropertyOutputDirectory()}/light-background-place.png")
    }

    /** A background picture: Settings stays solid over it, with the preview of how much of it shows. */
    @Test
    fun settingsWithPicture() {
        val picture = stripes().asImageBitmap()
        val withPicture = object : SettingsActions by Example.noSettings {
            override fun wallpaperOn() = true
            override fun wallpaperPicture() = picture
        }
        captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/settings-background.png") {
            PocketTsTheme(io.github.korppujauho.pocketts.ui.TsColors.Dark.overPicture(0.2f), picture = picture, solid = io.github.korppujauho.pocketts.ui.TsColors.Dark) {
                SettingsContent(VoiceSettings(pictureShow = 20), withPicture, {}, startTab = 3, modifier = Modifier.fillMaxSize().padding(8.dp))
            }
        }
    }

    /** The channel list over a picture, at Picture shows through's More end. */
    @Test
    fun pictureShowsMore() {
        val picture = stripes().asImageBitmap()
        captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/background-more.png") {
            PocketTsTheme(io.github.korppujauho.pocketts.ui.TsColors.Dark.overPicture(0.3f), picture = picture) {
                ServerScreen(Example.state(), Example.noActions, voices = Example.voices())
            }
        }
    }

    /** The same at its Less end: the boxes solid, the picture in the gaps as clear as ever. */
    @Test
    fun pictureShowsLess() {
        val picture = stripes().asImageBitmap()
        captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/background-less.png") {
            PocketTsTheme(io.github.korppujauho.pocketts.ui.TsColors.Dark.overPicture(0f), picture = picture) {
                ServerScreen(Example.state(), Example.noActions, voices = Example.voices())
            }
        }
    }

    /** Settings › UI › Size at 85 %: more of the channel list in view. */
    @Test
    fun smallerSize() = captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/size-85.png") {
        PocketTsTheme(scale = 0.85f) { ServerScreen(Example.state(), Example.noActions, voices = Example.voices()) }
    }

    @Test
    fun serverConnecting() = shot("server-connecting") {
        ServerScreen(Session.UiState(phase = Session.Phase.CONNECTING, address = "ts.example.com", reconnecting = 2), Example.noActions, voices = Example.voices())
    }
}

/** An example server like the one in WebTS's screenshots. */
object Example {
    val noActions = object : ServerActions {
        override fun join(channel: ServerModel.Channel, password: String, remember: Boolean, quiet: Boolean) {}
        override fun disconnect() {}
        override fun toggleMic() {}
        override fun toggleSound() {}
        override fun openSettings() {}
        override fun send(key: Chat.Key, text: String) {}
        override fun openPrivate(person: ServerModel.Client) {}
        override fun closePrivate(uid: String) {}
        override fun poke(person: ServerModel.Client, text: String) {}
        override fun dismissPoke(id: Long) {}
        override fun setVolume(person: ServerModel.Client, volume: Float) {}
        override fun viewing(key: Chat.Key?) {}
        override fun setPtt(held: Boolean) {}
        override fun sendPictures(uris: List<android.net.Uri>, text: String) {}
        override fun setAway(away: Boolean, message: String) {}
        override fun switchTo(f: Favorite) {}
        override fun addFavorite(f: Favorite) {}
        override fun watch(person: ServerModel.Client) {}
        override fun stopWatching() {}
        override fun shareCamera(front: Boolean, quality: Int, sound: Boolean) {}
        override fun shareScreen(sound: Boolean) {}
        override fun stopShare() {}
        override fun flipCamera() {}
    }

    val noConnect = object : ConnectActions {
        override fun connect(address: String, nickname: String, password: String, remember: Boolean, favorite: Boolean, identity: String) {}
        override fun connectFavorite(f: Favorite) {}
        override fun saveFavorite(old: Favorite?, new: Favorite) {}
        override fun removeFavorite(f: Favorite) {}
        override fun toggleAuto(f: Favorite) {}
    }

    /** Two identities: the default one with favourites and a raised security level, and a new one. */
    val identities = listOf(
        io.github.korppujauho.pocketts.ui.IdentityInfo("main", "Main", "Jamie", isDefault = true, level = 24, favourites = 2),
        io.github.korppujauho.pocketts.ui.IdentityInfo("clan", "Clan", "Jamie|TAG", isDefault = false, level = 8),
    )

    val noSettings = object : SettingsActions {
        override fun save(voice: VoiceSettings) {}
        override fun micLevel() = 0.022f to true
        override fun micTest(on: Boolean) {}
        override fun playTestSound() {}
        override fun audioInUse() = AudioInUse(
            call = true,
            playback = AudioInUse.Device(android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, "Phone"),
            microphone = AudioInUse.Device(android.media.AudioDeviceInfo.TYPE_BUILTIN_MIC, "Phone"),
        )
    }

    val withIdentities = object : SettingsActions by noSettings {
        override fun identities() = identities
    }

    /** An admin's view of a server's groups: theirs to give, and the default one, which isn't. */
    val groupChoices = listOf(
        ServerModel.GroupChoice(ServerModel.Group(6, "Server Admin", 300, 0), canAdd = true, canRemove = true),
        ServerModel.GroupChoice(ServerModel.Group(9, "Moderator", 200, 0), canAdd = true, canRemove = true),
        ServerModel.GroupChoice(ServerModel.Group(7, "Member", 100, 0), canAdd = true, canRemove = true),
        ServerModel.GroupChoice(ServerModel.Group(8, "Guest", 0, 0), canAdd = false, canRemove = false),
    )

    /** The channel groups in the channel someone is in, with an admin's powers there. */
    val channelGroups = io.github.korppujauho.pocketts.ui.ChannelGroups(
        "Default Channel",
        listOf(
            ServerModel.Group(5, "Channel Admin", 100, 0, neededAddPower = 50, neededRemovePower = 50),
            ServerModel.Group(6, "Operator", 200, 0, neededAddPower = 30, neededRemovePower = 30),
            ServerModel.Group(7, "Voice", 600, 0, neededAddPower = 25, neededRemovePower = 25),
            ServerModel.Group(8, "Guest", 0, 0),
        ),
        ServerModel.GroupPowers(add = 75, remove = 75),
    )

    fun model(): ServerModel {
        val m = ServerModel()
        fun cmd(s: String) = m.apply(Commands.parse(s))
        cmd("initserver virtualserver_name=TeamSpeak\\s6\\sServer aclid=3")
        cmd(
            "channellist cid=1 cpid=0 channel_order=0 channel_name=Default\\sChannel channel_flag_default=1" +
                "|cid=9 cpid=0 channel_order=1 channel_name=[cspacer]Lobbies channel_flag_permanent=1" +
                "|cid=2 cpid=0 channel_order=9 channel_name=Gaming" +
                "|cid=6 cpid=2 channel_order=0 channel_name=Squad\\s1" +
                "|cid=7 cpid=2 channel_order=6 channel_name=Squad\\s2 channel_flag_password=1" +
                "|cid=10 cpid=0 channel_order=2 channel_name=[*spacer1]-=" +
                "|cid=3 cpid=0 channel_order=10 channel_name=Music channel_needed_talk_power=50" +
                "|cid=4 cpid=0 channel_order=3 channel_name=Study\\sroom" +
                "|cid=11 cpid=0 channel_order=4 channel_name=[spacer2]---" +
                "|cid=5 cpid=0 channel_order=11 channel_name=AFK channel_needed_talk_power=99",
        )
        cmd("notifyservergrouplist sgid=6 name=Admin iconid=100 sortid=1|sgid=8 name=Guest iconid=0 sortid=9")
        fun person(id: Int, cid: Int, nick: String, extra: String = "") =
            cmd("notifycliententerview ctid=$cid clid=$id client_nickname=$nick client_type=0 client_talk_power=75 $extra")
        person(1, 1, "Lee")
        person(2, 1, "Noa", "client_input_muted=1")
        person(3, 1, "Jamie")
        person(4, 1, "Riley", "client_is_streaming=1")
        person(5, 2, "Alex", "client_servergroups=6 client_is_streaming=1")
        person(8, 6, "Sam", "client_output_muted=1")
        person(9, 6, "Robin")
        person(10, 3, "Kai", "client_talk_power=0 client_servergroups=6")
        person(11, 4, "Mia", "client_servergroups=6")
        person(12, 5, "Quinn", "client_away=1 client_talk_power=0 client_servergroups=6")
        return m
    }

    const val T0 = 1_760_000_000_000L // a fixed time for the example lines

    fun chatState(): Session.UiState {
        val m = model()
        val chat = Chat()
        var t = T0
        chat.now = { t.also { t += 45_000 } }
        // A line from yesterday, kept in the chat history
        chat.restore(mapOf(Chat.Key.Channel(1) to listOf(Chat.Entry(0, T0 - 86_400_000L, senderName = "Noa", text = "Good game yesterday, everyone!"))))
        fun feed(s: String) { val c = Commands.parse(s); chat.handle(c, m); m.apply(c) }
        fun say(id: Int, name: String, msg: String) =
            feed(Commands.build("notifytextmessage", "targetmode" to 2, "msg" to msg, "invokerid" to id, "invokername" to name))
        say(4, "Riley", "Anyone up for a match later tonight?")
        say(3, "Jamie", "Count me in, after 8 pm")
        feed("notifyclientmoved ctid=1 reasonid=0 clid=5")
        say(4, "Riley", "Nice! I will set up a **lobby** at 8: https://example.com/lobby")
        feed(Commands.build("notifyclientleftview", "cfid" to 1, "ctid" to 0, "reasonid" to 8, "reasonmsg" to "see you", "clid" to 2))
        feed("notifytextmessage targetmode=1 msg=Psst invokerid=9 invokername=Robin invokeruid=robin=")
        val s = state()
        return s.copy(
            tree = m.tree(),
            chat = chat.keys().associateWith { chat.entries(it) },
            privateTabs = chat.privateNames.map { (uid, name) -> Session.PrivateTab(uid, name) },
            unread = setOf(Chat.Key.Private("robin=")),
        )
    }

    /** Who is talking in the examples (only your own channel's talking can be seen). */
    fun voices(talking: Set<Int> = setOf(1, 4), whispering: Set<Int> = emptySet()) =
        androidx.compose.runtime.mutableStateOf(Session.Voices(talking, whispering))

    fun state(): Session.UiState {
        val m = model()
        return Session.UiState(
            phase = Session.Phase.CONNECTED,
            address = "ts.example.com",
            serverName = m.serverName,
            tree = m.tree(),
            ownId = 3,
            ownChannel = 1,
            cannotTalk = m.clients.values.filter { !m.canTalk(it) }.map { it.id }.toSet(),
            micAllowed = true,
            badges = m.clients.values.associate { it.id to m.badges(it) },
        )
    }
}
