// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts.ui

import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.outlined.Info
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.korppujauho.pocketts.VoiceSettings
import io.github.korppujauho.pocketts.VoiceSettings.Activation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import io.github.korppujauho.pocketts.R
import io.github.korppujauho.pocketts.UiSounds
import io.github.korppujauho.pocketts.UiSounds.Cue

/** What the settings window needs besides the settings themselves. */
interface SettingsActions {
    fun save(voice: VoiceSettings)
    /** The microphone's level (RMS 0 - 1) and whether it counts as "on". */
    fun micLevel(): Pair<Float, Boolean>
    fun micTest(on: Boolean)
    fun playTestSound()
    /** What plays and records right now, as Android reports it (null when not connected). */
    fun audioInUse(): io.github.korppujauho.pocketts.AudioInUse? = null
    fun setAvatar(uri: android.net.Uri) {}
    fun removeAvatar() {}

    /** The person's own picture behind the screens (Settings › UI). */
    fun wallpaperOn(): Boolean = false
    /** The background picture as it's drawn, for Settings' preview of how much of it shows. */
    fun wallpaperPicture(): androidx.compose.ui.graphics.ImageBitmap? = null
    /** The picture at [uri], for choosing the part that shows; null when it can't be read. */
    fun readPicture(uri: android.net.Uri, done: (android.graphics.Bitmap?) -> Unit) {}
    /** Keeps the chosen part as the background; [done] says whether it was kept. */
    fun setWallpaper(picture: android.graphics.Bitmap, done: (Boolean) -> Unit) {}
    fun removeWallpaper() {}
    /** The identities kept on this phone. */
    fun identities(): List<IdentityInfo> = emptyList()
    /** An identity's name and nickname changed (connected with it, the server hears the new nickname). */
    fun editIdentity(key: String, name: String, nickname: String) {}
    fun makeDefaultIdentity(key: String) {}
    /** Whether the identities box was left open, remembered for the next time. */
    fun identitiesOpen(): Boolean = false
    fun setIdentitiesOpen(open: Boolean) {}
    /** A new identity, made now or taken from [text] (exported by a TeamSpeak app); null when it worked, else why not. */
    fun newIdentity(name: String, nickname: String, text: String?): String? = null
    /** The same from a file a TeamSpeak app saved (its .ini export). */
    fun newIdentityFile(name: String, nickname: String, uri: android.net.Uri): String? = null
    /** Saves an identity into the file the person chose (TeamSpeak's .ini format); null when it worked, else why not. */
    fun exportIdentity(key: String, uri: android.net.Uri): String? = null
    /** Deletes an identity (its favourites then use the default one); the last one is let go of, and made again at the next connect. */
    fun deleteIdentity(key: String) {}
    /** The sound pack imported (null when none). */
    fun soundPack(): SoundPackInfo? = null
    /** Imports a sound pack from a folder (a tree from the folder picker) or a .zip; null when it worked, else why not. */
    fun importSoundPack(uri: android.net.Uri, folder: Boolean): String? = null
    fun removeSoundPack() {}
    /** Forgets every server's chat history, and the lines on screen. */
    fun clearChatHistory() {}
    /** Forgets every remembered channel password. */
    fun forgetChannelPasswords() {}
    /** The app's language as a tag ("" for the phone's), and switching it (the screen is made again). */
    fun language(): String = ""
    fun setLanguage(tag: String) {}
}

/** An imported sound pack: its name, how many of the [of] events have a sound, and which ([cues]). */
data class SoundPackInfo(val name: String, val events: Int, val of: Int, val cues: Set<Cue> = emptySet())

/** Who we are on the server, for the profile picture in Settings. */
data class SelfInfo(val person: io.github.korppujauho.pocketts.proto.ServerModel.Client?, val server: String, val avatarStatus: String?)

/**
 * WebTS's Settings: General, Playback, Capture, UI and Advanced. A change is kept and used as it's made (a moment
 * after, so a slider being dragged or choices tapped through quickly are kept once), except the language, which has
 * its own Apply: it makes the screen again.
 */
@Composable
fun SettingsDialog(
    voice: VoiceSettings,
    actions: SettingsActions,
    onDismiss: () -> Unit,
    startTab: Int = 0,
    self: SelfInfo? = null,
) {
    // Settings › UI › Size changes the density, and Compose makes a dialog anew for a new density: the tab open (UI,
    // where the size is changed) would be lost. So the dialog itself is given the phone's own density, which doesn't
    // change, and what's in it the size's
    val sized = LocalDensity.current
    val view = androidx.compose.ui.platform.LocalView.current
    val own = androidx.compose.ui.unit.Density(view.resources.displayMetrics.density, sized.fontScale)
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides own) {
        Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides sized) {
                // Nearly the whole screen: more settings in view, less scrolling
                SettingsContent(
                    voice, actions, onDismiss, startTab,
                    Modifier.fillMaxSize().windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing).padding(8.dp), self,
                )
            }
        }
    }
}

@Composable
fun SettingsContent(
    voice: VoiceSettings,
    actions: SettingsActions,
    onDismiss: () -> Unit,
    startTab: Int = 0,
    modifier: Modifier = Modifier,
    self: SelfInfo? = null,
    startSearch: String? = null, // the search open with this typed (screenshots)
    about: AboutApp = AboutApp(),
) = Solid {
    // Solid over a background picture: Settings is over the screens, not the picture
    var tab by rememberSaveable { mutableStateOf(startTab) }
    var v by remember { mutableStateOf(voice) }
    var saved by remember { mutableStateOf(voice) }
    // The relay's fields, as typed: kept when one is left (or Settings closes), not after every letter
    var relay by remember { mutableStateOf(Relay(voice.turnUrl, voice.turnUser, voice.turnPassword)) }
    val savedLanguage = remember { actions.language() }
    var language by rememberSaveable { mutableStateOf(savedLanguage) }

    // Kept a moment after the last change: a slider settles, quick taps through choices restart the audio once
    LaunchedEffect(v) {
        if (v == saved) return@LaunchedEffect
        delay(SAVE_AFTER_MS)
        actions.save(v)
        saved = v
    }
    // Closed before that, or with a relay field still being typed in: kept now
    val latest by androidx.compose.runtime.rememberUpdatedState(relay.into(v))
    val lastSaved by androidx.compose.runtime.rememberUpdatedState(saved)
    DisposableEffect(Unit) {
        onDispose { if (latest != lastSaved) actions.save(latest) }
    }

    // While the settings are open the microphone is measured, nothing is sent
    DisposableEffect(Unit) {
        actions.micTest(true)
        onDispose { actions.micTest(false) }
    }

    val tabs = listOf(R.string.settings_general, R.string.settings_playback, R.string.settings_capture, R.string.settings_ui, R.string.advanced)
        .map { stringResource(it) }
    // Searching every tab's settings (the magnifier): the results take the tab's place while something is typed, and
    // picking one opens its tab at it
    var searching by rememberSaveable { mutableStateOf(startSearch != null) }
    var query by rememberSaveable { mutableStateOf(startSearch.orEmpty()) }
    var focus by remember { mutableStateOf<SettingFocus?>(null) }
    var picks by remember { mutableStateOf(0) }
    fun closeSearch() {
        searching = false
        query = ""
    }
    androidx.activity.compose.BackHandler(searching) { closeSearch() }
    val res = androidx.compose.ui.platform.LocalResources.current
    val pick = { e: SettingEntry ->
        tab = e.tab
        picks++
        focus = SettingFocus(res.getString(e.title), picks)
        closeSearch()
    }
    // Each tab opens at its top, not as far down as the last one was scrolled
    val tabScroll = androidx.compose.runtime.key(tab) { rememberScrollState() }
    val showTab = { i: Int ->
        tab = i
        focus = null
        closeSearch()
    }
    // Results in view: no tab is the one shown
    val finding = searching && query.isNotBlank()
    val body = @Composable {
        if (finding) SettingsResults(query, tabs, pick)
        else androidx.compose.runtime.CompositionLocalProvider(LocalSettingFocus provides focus) {
            TabContents(tab, v, voice, actions, self, relay, language, savedLanguage, onDismiss, { v = it }, { relay = it }, { language = it }, about)
        }
    }
    val searchButton = @Composable {
        androidx.compose.material3.Icon(
            androidx.compose.material.icons.Icons.Filled.Search, contentDescription = stringResource(R.string.settings_search), tint = Ts.muted,
            modifier = Modifier.clip(TsShape.corner(6.dp)).clickable(role = androidx.compose.ui.semantics.Role.Button) {
                searching = true
                focus = null
            }.padding(4.dp),
        )
    }
    val searchField = @Composable { m: Modifier -> SettingsSearchField(query, { query = it }, { closeSearch() }, m) }
    val title = @Composable { m: Modifier ->
        Text(stringResource(R.string.settings), color = Ts.bright, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, maxLines = 1, modifier = m)
    }
    val close = @Composable {
        androidx.compose.material3.Icon(
            androidx.compose.material.icons.Icons.Filled.Close, contentDescription = stringResource(R.string.close), tint = Ts.muted,
            modifier = Modifier.clip(TsShape.corner(6.dp)).clickable(onClick = onDismiss).padding(4.dp),
        )
    }
    // A short screen (a phone turned sideways, a radio's): the title and the tabs in a column on the left, so the
    // settings keep the height
    if (isShortScreen()) Row(modifier.clip(TsShape.corner(12.dp)).background(Ts.panel)) {
        Column(Modifier.width(132.dp).fillMaxHeight().background(Ts.card).verticalScroll(rememberScrollState()).padding(bottom = 6.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                title(Modifier.weight(1f))
                close()
            }
            // The column is too narrow for a third thing beside the title: the search is a row of its own, over the tabs
            Row(
                Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button) { searching = true; focus = null }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.Icon(
                    androidx.compose.material.icons.Icons.Filled.Search, contentDescription = null, tint = Ts.muted, modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.search), color = Ts.tab, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1,
                    modifier = Modifier.semantics { contentDescription = res.getString(R.string.settings_search) },
                )
            }
            tabs.forEachIndexed { i, name ->
                val active = i == tab && !finding
                val accent = Ts.accent
                Text(
                    name, color = if (active) Ts.bright else Ts.tab, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().selectable(selected = active, role = androidx.compose.ui.semantics.Role.Tab) { showTab(i) }
                        .background(if (active) Ts.selected else Color.Transparent)
                        .drawBehind { if (active) drawLine(accent, Offset(0f, 0f), Offset(0f, size.height), 2.dp.toPx()) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }
        Column(
            Modifier.weight(1f).fillMaxHeight().verticalScroll(tabScroll).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // The side column is too narrow for the field: it goes over the settings
            if (searching) searchField(Modifier.fillMaxWidth())
            body()
        }
    } else Column(
        modifier.clip(TsShape.corner(12.dp)).background(Ts.panel),
    ) {
        Row(Modifier.fillMaxWidth().background(Ts.card).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (searching) searchField(Modifier.weight(1f)) else {
                title(Modifier.weight(1f))
                searchButton()
                Spacer(Modifier.width(8.dp))
                close()
            }
        }
        // Scrolls sideways if a narrow screen can't fit them all
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp).padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            tabs.forEachIndexed { i, name ->
                val active = i == tab && !finding
                val accent = Ts.accent
                Text(
                    name, color = if (active) Ts.bright else Ts.tab, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                    maxLines = 1, softWrap = false,
                    modifier = Modifier.selectable(selected = active, role = androidx.compose.ui.semantics.Role.Tab) { showTab(i) }
                        .drawBehind { if (active) drawLine(accent, Offset(0f, size.height), Offset(size.width, size.height), 2.dp.toPx()) }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Ts.card))
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(tabScroll).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) { body() }
    }
}

/** The chosen tab's settings. */
@Composable
private fun TabContents(
    tab: Int, v: VoiceSettings, voice: VoiceSettings, actions: SettingsActions, self: SelfInfo?,
    relay: Relay, language: String, savedLanguage: String, onDismiss: () -> Unit,
    onChange: (VoiceSettings) -> Unit, onRelay: (Relay) -> Unit, onLanguage: (String) -> Unit, about: AboutApp,
) {
    when (tab) {
        0 -> {
            Identities(actions)
            if (self != null) ProfilePicture(self, actions)
            General(v, onChange)
            ChatHistory(actions)
        }
        1 -> Playback(v, voice, actions, onChange)
        2 -> Capture(v, actions, onChange)
        3 -> Ui(v, actions, onChange) {
            Language(language, applied = savedLanguage, onChange = onLanguage) {
                onDismiss()
                // The screen is made again in the new language
                actions.setLanguage(language)
            }
        }
        else -> {
            About(about)
            DebugLog(v, onChange)
            ChannelPasswordsGroup(actions)
            // Last: few need a relay, and it's the hardest to fill in
            VideoConnection(v, relay, onRelay, { onChange(relay.into(v)) }, onChange)
        }
    }
}

/** How long after the last change it's kept. */
private const val SAVE_AFTER_MS = 400L

/** The relay server's fields while they're being typed in. */
private data class Relay(val url: String, val user: String, val password: String) {
    fun into(v: VoiceSettings) = v.copy(turnUrl = url, turnUser = user, turnPassword = password)
}

/** A section's rows, each a part of its box with a line between them; a row left out (a condition) leaves no line. */
private class SectionRows {
    val rows = ArrayList<@Composable () -> Unit>()

    fun row(content: @Composable () -> Unit) {
        rows += content
    }
}

/**
 * A section of a tab: its icon and name in the accent colour, what it's about behind an ⓘ ([info]), something at the
 * heading's end ([trailing], such as a switch for the whole section), and its rows in one box. Search finds it by
 * its name.
 */
@Composable
private fun Section(
    title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, info: String? = null,
    trailing: (@Composable () -> Unit)? = null, build: SectionRows.() -> Unit,
) {
    val rows = SectionRows().apply(build).rows
    var about by rememberSaveable(title) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().settingTarget(title), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 32.dp).padding(start = 4.dp).semantics { heading() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Icon(icon, contentDescription = null, tint = Ts.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                title, color = Ts.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (info != null) InfoButton(title, about) { about = !about }
            Spacer(Modifier.weight(1f))
            trailing?.invoke()
        }
        if (info != null && about) Box(Modifier.padding(horizontal = 4.dp)) { Desc(info) }
        if (rows.isNotEmpty()) Column(
            Modifier.fillMaxWidth().clip(TsShape.corner(14.dp)).background(Pop.field).border(1.dp, Ts.groupBorder, TsShape.corner(14.dp)),
        ) {
            rows.forEachIndexed { i, content ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Ts.line))
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    content()
                }
            }
        }
    }
}

/** A switch in the settings' colours. */
@Composable
private fun TsSwitch(checked: Boolean, enabled: Boolean = true, onChange: ((Boolean) -> Unit)? = null) {
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalMinimumInteractiveComponentSize provides 0.dp) {
        androidx.compose.material3.Switch(
            checked, onChange, enabled = enabled,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = Ts.accent, checkedBorderColor = Ts.accent,
                uncheckedThumbColor = Ts.muted, uncheckedTrackColor = Ts.card, uncheckedBorderColor = Ts.line,
            ),
        )
    }
}

/**
 * A setting that's on or off: its name (and ⓘ, [info]) and a switch at the row's end; a tap anywhere on the row
 * switches it. [note] is always in view under it.
 */
@Composable
private fun Toggle(
    text: String, checked: Boolean, enabled: Boolean = true, info: String? = null, note: String? = null, onChange: (Boolean) -> Unit,
) {
    var about by rememberSaveable(text) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().settingTarget(text), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 36.dp)
                .toggleable(checked, enabled = enabled, role = androidx.compose.ui.semantics.Role.Switch) { onChange(it) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(text, color = if (enabled) Ts.text else Ts.muted, fontSize = 14.5.sp, modifier = Modifier.weight(1f, fill = false))
                if (info != null) InfoButton(text, about) { about = !about }
            }
            Spacer(Modifier.width(10.dp))
            TsSwitch(checked, enabled)
        }
        if (info != null && about) Desc(info)
        if (note != null) Desc(note)
    }
}

/**
 * A group of settings under its [label]. What it's about is behind an ⓘ at the label's end ([info]), or always in view
 * under the label ([note]) where a tab has room for it.
 */
@Composable
private fun Group(
    label: String? = null, badge: String? = null, info: String? = null, note: String? = null, content: @Composable ColumnScope.() -> Unit,
) {
    var about by rememberSaveable(label) { mutableStateOf(false) }
    Column(Modifier.settingTarget(label), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (label != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, color = Ts.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            if (badge != null) ValueBadge(badge)
            if (info != null) {
                Spacer(Modifier.weight(1f))
                InfoButton(label, about) { about = !about }
            }
        }
        if (info != null && about) Desc(info)
        if (note != null) Desc(note)
        content()
    }
}

/**
 * A setting's ⓘ: its explanation is put away until this is tapped, so a tab reads as a list of settings. Tapped again,
 * it's put away again.
 */
@Composable
private fun InfoButton(setting: String, open: Boolean, onToggle: () -> Unit) {
    val state = stringResource(if (open) R.string.a11y_on else R.string.a11y_off)
    Box(
        Modifier.size(32.dp).clip(CircleShape).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onToggle)
            .semantics { stateDescription = state },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(
            androidx.compose.material.icons.Icons.Outlined.Info, contentDescription = stringResource(R.string.a11y_about, setting),
            tint = if (open) Ts.accent else Ts.muted, modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun Desc(text: String) = Text(text, color = Ts.muted, fontSize = 12.5.sp, lineHeight = 16.sp)

@Composable
internal fun Check(
    text: String, checked: Boolean, enabled: Boolean = true, info: String? = null, note: String? = null, onChange: (Boolean) -> Unit,
) {
    var about by rememberSaveable(text) { mutableStateOf(false) }
    Row(Modifier.settingTarget(text), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).clickable(enabled = enabled) { onChange(!checked) }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalMinimumInteractiveComponentSize provides 0.dp) {
                Checkbox(
                    checked, onChange, enabled = enabled,
                    colors = CheckboxDefaults.colors(checkedColor = Ts.accent, uncheckedColor = Ts.muted, disabledCheckedColor = Ts.accent.copy(alpha = 0.5f)),
                )
            }
            Text(text, color = if (enabled) Ts.text else Ts.muted, fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp))
        }
        // What the setting is about, behind its ⓘ
        if (info != null) InfoButton(text, about) { about = !about }
    }
    if (info != null && about) Desc(info)
    if (note != null) Desc(note) // always in view
}

/** The chosen talk button's name: none, the volume buttons, Android's name for it, or its number. */
@Composable
internal fun talkButtonName(code: Int): String = when {
    code == 0 -> stringResource(R.string.talk_button_none)
    io.github.korppujauho.pocketts.TalkKey.isVolume(code) -> stringResource(R.string.talk_button_volume)
    else -> io.github.korppujauho.pocketts.TalkKey.name(code) ?: stringResource(R.string.talk_button_number, code)
}

/**
 * Settings › General's hardware talk button: a checkbox as the other settings have, and the chosen button's name in
 * a pill that opens [TalkButtonPicker]. Unticked, the button is kept for when it's ticked again; ticked with none
 * chosen yet, the picker opens.
 */
@Composable
private fun TalkButtonRow(v: VoiceSettings, onChange: (VoiceSettings) -> Unit) {
    val title = stringResource(R.string.talk_button)
    var about by rememberSaveable(title) { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val toggle = { on: Boolean -> if (on && v.talkKey == 0) picking = true else onChange(v.copy(talkKeyOn = on)) }
    Column(Modifier.fillMaxWidth().settingTarget(title), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 36.dp)
                .toggleable(v.talkKeyOn, role = androidx.compose.ui.semantics.Role.Switch) { toggle(it) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Ts.text, fontSize = 14.5.sp, modifier = Modifier.weight(1f, fill = false))
                InfoButton(title, about) { about = !about }
            }
            Text(
                talkButtonName(v.talkKey), color = if (v.talkKeyOn && v.talkKey != 0) Ts.bright else Ts.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp).clip(TsShape.pill).background(Pop.field)
                    .border(1.dp, Ts.groupBorder, TsShape.pill).clickable(role = androidx.compose.ui.semantics.Role.Button) { picking = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
            TsSwitch(v.talkKeyOn)
        }
        if (about) Desc(stringResource(R.string.talk_button_desc))
        // A radio's PTT key: its broadcasts talk too ([io.github.korppujauho.pocketts.PttBroadcasts]), so say so in view
        if (v.talkKeyOn && v.talkKey == io.github.korppujauho.pocketts.TalkKey.PTT) Desc(stringResource(R.string.talk_button_radio))
    }
    if (picking) TalkButtonPicker(
        v.talkKey,
        // A button chosen turns it on; cleared, it goes off
        onUse = { onChange(v.copy(talkKey = it, talkKeyOn = it != 0)); picking = false },
        onHeadset = { onChange(v.copy(headsetPtt = true)) },
        onDismiss = { picking = false },
    )
}

/**
 * Choosing the talk button: the next button pressed is shown, and Use keeps it. Back closes, as everywhere. A
 * headphones' button turns the headset option on instead, which works with the screen off too.
 */
@Composable
internal fun TalkButtonPicker(current: Int, onUse: (Int) -> Unit, onHeadset: () -> Unit, onDismiss: () -> Unit) {
    var pressed by remember { mutableStateOf(0) }
    var headset by remember { mutableStateOf(false) }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    TsDialog(
        onDismiss = onDismiss, title = stringResource(R.string.talk_button), icon = androidx.compose.material.icons.Icons.Rounded.SettingsRemote,
        subtitle = stringResource(R.string.talk_button_press),
        buttons = {
            if (current != 0) PillButton(stringResource(R.string.talk_button_clear), PillKind.DANGER_TEXT) { onUse(0) }
            PillButton(stringResource(R.string.cancel)) { onDismiss() }
            PillButton(stringResource(R.string.talk_button_use), PillKind.PRIMARY, enabled = pressed != 0) { onUse(pressed) }
        },
    ) {
        Box(
            Modifier.fillMaxWidth().clip(TsShape.corner(16.dp)).background(Pop.field).border(1.dp, Ts.groupBorder, TsShape.corner(16.dp))
                .focusRequester(focus).focusable()
                .onPreviewKeyEvent { e ->
                    val k = e.nativeKeyEvent
                    if (k.keyCode == android.view.KeyEvent.KEYCODE_BACK) return@onPreviewKeyEvent false
                    if (k.action == android.view.KeyEvent.ACTION_DOWN && k.repeatCount == 0) {
                        when {
                            k.keyCode in io.github.korppujauho.pocketts.TalkKey.HEADSET -> { headset = true; onHeadset() }
                            io.github.korppujauho.pocketts.TalkKey.canBe(k.keyCode, k.isPrintingKey) -> {
                                headset = false
                                pressed = io.github.korppujauho.pocketts.TalkKey.choose(k.keyCode)
                            }
                        }
                    }
                    true // every other button stays here: the volume ones don't change the volume meanwhile
                }
                .padding(vertical = 20.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            // In the popup's own window, which has the keys while it's open
            LaunchedEffect(Unit) { focus.requestFocus() }
            if (pressed != 0) Text(talkButtonName(pressed), color = Ts.bright, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            else Text(stringResource(R.string.talk_button_waiting), color = Ts.muted, fontSize = 14.sp)
        }
        if (headset) Desc(stringResource(R.string.talk_button_headset))
    }
}

@Composable
internal fun Radio(text: String, selected: Boolean, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalMinimumInteractiveComponentSize provides 0.dp) {
            RadioButton(selected, onClick, colors = RadioButtonDefaults.colors(selectedColor = Ts.accent, unselectedColor = Ts.muted))
        }
        Text(text, color = Ts.text, fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp).then(if (trailing != null) Modifier.weight(1f) else Modifier))
        trailing?.invoke()
    }
}

/**
 * A small picture of a screen with the buttons in [place]: the header grey, the buttons in the accent colour (a header
 * with the buttons in it is all accent), the channels and chat the space between.
 */
@Composable
private fun LayoutSketch(place: VoiceSettings.Buttons) {
    val shape = TsShape.corner(4.dp)
    @Composable
    fun bar(buttons: Boolean) = Box(
        Modifier.fillMaxWidth().height(5.dp).clip(TsShape.corner(1.5.dp)).background(if (buttons) Ts.accent else Ts.muted.copy(alpha = 0.5f)),
    )
    Column(
        Modifier.size(22.dp, 36.dp).border(1.dp, Ts.muted, shape).padding(3.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val view = @Composable { Box(Modifier.fillMaxWidth().weight(1f).border(0.5.dp, Ts.muted.copy(alpha = 0.4f), TsShape.corner(1.5.dp))) }
        when (place) {
            VoiceSettings.Buttons.UNDER_HEADER -> { bar(false); bar(true); view() }
            VoiceSettings.Buttons.BOTTOM -> { bar(false); view(); bar(true) }
            VoiceSettings.Buttons.HEADER -> { bar(true); view() }
            VoiceSettings.Buttons.ALL_BOTTOM -> { view(); bar(true) }
        }
    }
}

@Composable
internal fun TsSlider(value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, onChange: (Float) -> Unit) {
    Slider(
        value, onChange, valueRange = range, // no tick marks; values are rounded by the caller
        modifier = Modifier.height(32.dp),
        colors = SliderDefaults.colors(thumbColor = Ts.accent, activeTrackColor = Ts.accent, inactiveTrackColor = Ts.card),
    )
}

@Composable
private fun RangeEnds(left: String, right: String) {
    Row(Modifier.fillMaxWidth().offset(y = (-6).dp)) {
        Text(left, color = Ts.muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(right, color = Ts.muted, fontSize = 12.sp)
    }
}

/** WebTS's profile picture: the picture as others see it, Change… and Remove. */
@Composable
private fun ProfilePicture(self: SelfInfo, actions: SettingsActions) {
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) actions.setAvatar(uri) }
    Section(stringResource(R.string.avatar_title), Icons.Rounded.AccountCircle) {
        row {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PersonAvatar(self.person, self.server, 72)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(stringResource(R.string.avatar_change)) {
                        pick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    if (self.person?.avatar?.isNotEmpty() == true) SecondaryButton(stringResource(R.string.remove)) { actions.removeAvatar() }
                }
            }
            self.avatarStatus?.let { Desc(it) }
        }
    }
}

/** Who the person is to servers: the identities, the default one starred; one opens with a tap, and New identity adds one. */
@Composable
private fun Identities(actions: SettingsActions) {
    var list by remember { mutableStateOf(actions.identities()) }
    var open by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    // Folded until opened (most people have one identity and seldom change it); left open, it's open the next time
    var unfolded by rememberSaveable { mutableStateOf(actions.identitiesOpen()) }
    var about by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(R.string.identities_title)
    Column(Modifier.settingTarget(title), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        IdentityList(list, unfolded, { unfolded = !unfolded; actions.setIdentitiesOpen(unfolded) }, { open = it.key }, { adding = true }) {
            InfoButton(title, about) { about = !about }
        }
        if (about) Desc(stringResource(R.string.identities_desc))
    }
    open?.let { key ->
        list.firstOrNull { it.key == key }?.let { e ->
            IdentityDialog(e, list, actions) {
                open = null
                list = actions.identities()
            }
        }
    }
    if (adding) NewIdentityDialog(actions) {
        adding = false
        list = actions.identities()
    }
}

@Composable
private fun ChannelPasswordsGroup(actions: SettingsActions) {
    var forgotten by remember { mutableStateOf(false) }
    Section(stringResource(R.string.passwords_title), Icons.Rounded.Key) {
        row {
            Desc(stringResource(R.string.passwords_desc))
            SecondaryButton(stringResource(R.string.passwords_forget)) {
                actions.forgetChannelPasswords()
                forgotten = true
            }
            if (forgotten) Desc(stringResource(R.string.passwords_forgotten))
        }
    }
}

@Composable
private fun ChatHistory(actions: SettingsActions) {
    var asking by remember { mutableStateOf(false) }
    var cleared by remember { mutableStateOf(false) }
    val rules = io.github.korppujauho.pocketts.proto.ChatHistory
    Section(
        stringResource(R.string.history_title), Icons.Rounded.History,
        info = stringResource(
            R.string.history_desc,
            androidx.compose.ui.res.pluralStringResource(R.plurals.history_days, rules.DAYS, rules.DAYS),
            androidx.compose.ui.res.pluralStringResource(R.plurals.history_lines, rules.LINES, rules.LINES),
        ),
    ) {
        row {
            SecondaryButton(stringResource(R.string.history_clear)) { asking = true }
            if (cleared) Desc(stringResource(R.string.history_cleared))
        }
    }
    if (asking) {
        TsDialog(
            onDismiss = { asking = false }, title = stringResource(R.string.history_clear_title), icon = androidx.compose.material.icons.Icons.Rounded.DeleteOutline, tint = Ts.red,
            buttons = {
                PillButton(stringResource(R.string.cancel)) { asking = false }
                PillButton(stringResource(R.string.history_clear_button), PillKind.DANGER) {
                    actions.clearChatHistory()
                    cleared = true
                    asking = false
                }
            },
        ) {
            Desc(stringResource(R.string.history_clear_desc))
        }
    }
}

@Composable
private fun General(v: VoiceSettings, onChange: (VoiceSettings) -> Unit) {
    Section(stringResource(R.string.settings_section_talking), Icons.Rounded.RecordVoiceOver) {
        row {
            Toggle(stringResource(R.string.general_floating_ptt), v.floatingPtt) { onChange(v.copy(floatingPtt = it)) }
        }
        row {
            Toggle(stringResource(R.string.general_overlay_ptt), v.overlayPtt) { onChange(v.copy(overlayPtt = it)) }
        }
        row { TalkButtonRow(v, onChange) }
        row {
            Toggle(stringResource(R.string.general_headset_ptt), v.headsetPtt, info = stringResource(R.string.general_headset_ptt_desc)) { onChange(v.copy(headsetPtt = it)) }
        }
    }
    Section(stringResource(R.string.settings_section_phone), Icons.Rounded.PhoneAndroid) {
        row {
            Toggle(stringResource(R.string.general_call_mute), v.muteOnCalls) { onChange(v.copy(muteOnCalls = it)) }
        }
        row { Toggle(stringResource(R.string.general_screen_on), v.keepScreenOn) { onChange(v.copy(keepScreenOn = it)) } }
    }
    Section(stringResource(R.string.view_channels), Icons.Rounded.AccountTree) {
        row {
            Toggle(stringResource(R.string.general_spacers), v.joinSpacers, info = stringResource(R.string.general_spacers_desc)) { onChange(v.copy(joinSpacers = it)) }
        }
    }
    if (io.github.korppujauho.pocketts.UpdateCheck.enabled) Section(stringResource(R.string.settings_section_updates), Icons.Rounded.SystemUpdate) {
        row {
            Toggle(stringResource(R.string.general_updates), v.checkUpdates, info = stringResource(R.string.general_updates_desc)) { onChange(v.copy(checkUpdates = it)) }
        }
    }
    // Here rather than with the looks: it changes what a person's menu offers, and server admins look for it here
    Section(stringResource(R.string.settings_section_admin), Icons.Rounded.AdminPanelSettings) {
        row {
            Toggle(stringResource(R.string.ui_admin), v.adminTools, info = stringResource(R.string.ui_admin_desc)) { onChange(v.copy(adminTools = it)) }
        }
    }
}

/**
 * Settings › UI's picture behind the screens: Choose opens the phone's pictures and then [BackgroundCropper] for the
 * part that shows, Remove goes back to the plain background. The picture is kept on the phone, made smaller
 * ([io.github.korppujauho.pocketts.Wallpaper]), and the colours let it show through the boxes.
 */
@Composable
private fun Background(v: VoiceSettings, actions: SettingsActions, onChange: (VoiceSettings) -> Unit) {
    var shown by remember { mutableStateOf(actions.wallpaperOn()) }
    var failed by remember { mutableStateOf(false) }
    var reading by remember { mutableStateOf(false) }
    // The picture being looked through: the phone's own picture, until the part that shows is chosen
    var placing by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val aspect = if (configuration.screenHeightDp <= 0) {
        1f
    } else {
        configuration.screenWidthDp.toFloat() / configuration.screenHeightDp
    }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            failed = false
            reading = true
            actions.readPicture(uri) { picture ->
                reading = false
                if (picture == null) failed = true else placing = picture
            }
        }
    }
    Group(stringResource(R.string.background_title), info = stringResource(R.string.background_desc)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(stringResource(R.string.background_choose)) {
                failed = false
                pick.launch(
                    androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
            // Only when there's one to remove
            if (shown) SecondaryButton(stringResource(R.string.remove)) {
                actions.removeWallpaper()
                shown = false
                failed = false
            }
        }
        if (reading) Desc(stringResource(R.string.background_reading))
        if (failed) Desc(stringResource(R.string.background_failed))
        if (shown) PictureShows(v, actions.wallpaperPicture(), onChange)
    }
    placing?.let { picture ->
        BackgroundCropper(
            picture, aspect,
            onCancel = { placing = null },
        ) { part ->
            placing = null
            reading = true
            actions.setWallpaper(part) { kept ->
                reading = false
                shown = kept
                failed = !kept
            }
        }
    }
}

/** How the app looks. */
@Composable
private fun Ui(
    v: VoiceSettings, actions: SettingsActions, onChange: (VoiceSettings) -> Unit, language: @Composable () -> Unit,
) {
    Section(stringResource(R.string.settings_section_look), Icons.Rounded.Palette) {
        row { ThemeChoice(v, onChange) }
        row { SizeChoice(v, onChange) }
        row { Background(v, actions, onChange) }
    }
    Section(stringResource(R.string.ui_buttons), Icons.Rounded.Dashboard) {
        row {
            for ((place, name) in listOf(
                VoiceSettings.Buttons.UNDER_HEADER to R.string.ui_buttons_under_header,
                VoiceSettings.Buttons.BOTTOM to R.string.ui_buttons_bottom,
                VoiceSettings.Buttons.HEADER to R.string.ui_buttons_header,
                VoiceSettings.Buttons.ALL_BOTTOM to R.string.ui_buttons_all_bottom,
            )) {
                Radio(stringResource(name), v.buttons == place, trailing = { LayoutSketch(place) }) { onChange(v.copy(buttons = place)) }
            }
        }
    }
    Section(stringResource(R.string.ui_language), Icons.Rounded.Language) {
        row { language() }
    }
}

/**
 * Settings › UI › Background picture › Picture shows through: how see-through the screens' boxes are. Settings
 * itself stays solid, so a small preview shows it as it's dragged: the picture, and a box over it.
 */
@Composable
private fun PictureShows(v: VoiceSettings, picture: androidx.compose.ui.graphics.ImageBitmap?, onChange: (VoiceSettings) -> Unit) {
    val c = LocalSolidColors.current.overPicture(v.pictureShow / 100f)
    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.background_show), color = Ts.text, fontSize = 14.sp)
        ValueBadge("${v.pictureShow}%")
    }
    Box(
        Modifier.fillMaxWidth().height(110.dp).clip(TsShape.corner(10.dp)).border(1.dp, Ts.line, TsShape.corner(10.dp))
            .clearAndSetSemantics {},
    ) {
        if (picture != null) {
            androidx.compose.foundation.Image(
                picture, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize(),
            )
        }
        // A channel's box, as the list draws it
        Column(
            Modifier.align(Alignment.Center).fillMaxWidth(0.78f).clip(TsShape.corner(8.dp)).background(c.panel),
        ) {
            Row(Modifier.fillMaxWidth().background(c.card).padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.view_channels), color = c.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            for ((talking, width) in listOf(true to 0.55f, false to 0.4f)) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(if (talking) c.talking else c.avatar))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.fillMaxWidth(width).height(6.dp).clip(TsShape.corner(3.dp)).background(if (talking) c.talking else c.text))
                }
            }
        }
    }
    TsSlider(v.pictureShow.toFloat(), 0f..TsColors.MOST_THROUGH * 100, 5) { onChange(v.copy(pictureShow = (it / 5).roundToInt() * 5)) }
    RangeEnds(stringResource(R.string.background_show_less), stringResource(R.string.background_show_more))
}

/**
 * Settings › UI › Theme: Dark (today's look), Light, or Automatic (as the phone's dark mode). Each choice is a small
 * picture of its colours, so it can be seen before it's chosen; the app changes as it's kept, a moment after.
 */
@Composable
private fun ThemeChoice(v: VoiceSettings, onChange: (VoiceSettings) -> Unit) {
    Group(stringResource(R.string.ui_theme)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for ((id, name) in listOf(
                TsColors.THEME_DARK to R.string.ui_theme_dark,
                TsColors.THEME_LIGHT to R.string.ui_theme_light,
                TsColors.THEME_AUTO to R.string.ui_theme_auto,
            )) {
                ThemeCard(id, stringResource(name), selected = v.theme == id, Modifier.weight(1f)) { onChange(v.copy(theme = id)) }
            }
        }
    }
}

/** One theme as a small screen: its header, a box with two lines of text and its accent. Automatic is half of each. */
@Composable
private fun ThemeCard(id: String, name: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val accent = Ts.accent
    Column(
        modifier.clip(TsShape.corner(10.dp))
            .selectable(selected = selected, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onClick)
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(64.dp).clip(TsShape.corner(8.dp))
                .border(if (selected) 2.dp else 1.dp, if (selected) accent else Ts.line, TsShape.corner(8.dp)),
        ) {
            if (id == TsColors.THEME_AUTO) {
                Row(Modifier.fillMaxSize()) {
                    ThemeSample(TsColors.Dark, Modifier.weight(1f).fillMaxHeight())
                    ThemeSample(TsColors.Light, Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                ThemeSample(if (id == TsColors.THEME_LIGHT) TsColors.Light else TsColors.Dark, Modifier.fillMaxSize())
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selected) {
                androidx.compose.material3.Icon(
                    Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                name, color = if (selected) Ts.bright else Ts.text, fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1,
            )
        }
    }
}

@Composable
private fun ThemeSample(c: TsColors, modifier: Modifier) {
    Column(modifier.background(c.page)) {
        Box(Modifier.fillMaxWidth().height(12.dp).background(c.header))
        Column(
            Modifier.padding(6.dp).fillMaxWidth().clip(TsShape.corner(4.dp)).background(c.panel).padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(c.talking))
                Spacer(Modifier.width(4.dp))
                Box(Modifier.fillMaxWidth(0.7f).height(4.dp).clip(TsShape.corner(2.dp)).background(c.text))
            }
            Box(Modifier.fillMaxWidth(0.5f).height(4.dp).clip(TsShape.corner(2.dp)).background(c.muted))
            Box(Modifier.fillMaxWidth(0.35f).height(6.dp).clip(TsShape.corner(3.dp)).background(c.accentFill))
        }
    }
}

/** Settings › UI › Size: the whole app larger or smaller, text and spacing together, on top of the phone's own size. */
@Composable
private fun SizeChoice(v: VoiceSettings, onChange: (VoiceSettings) -> Unit) {
    val steps = VoiceSettings.UI_SCALES
    Group(stringResource(R.string.ui_size), "${v.uiScale}%") {
        TsSlider(v.uiScale.toFloat(), steps.first.toFloat()..steps.last.toFloat(), (steps.last - steps.first) / steps.step - 1) {
            onChange(v.copy(uiScale = (it / steps.step).roundToInt() * steps.step))
        }
        RangeEnds(stringResource(R.string.ui_size_smaller), stringResource(R.string.ui_size_larger))
    }
}

/**
 * The app's language: the phone's, or one of the translations by its own name. One row showing the chosen one; a tap
 * opens the list (it scrolls when there are many).
 */
@Composable
private fun Language(tag: String, applied: String, onChange: (String) -> Unit, onApply: () -> Unit) {
    val choices = listOf("" to stringResource(R.string.ui_language_phone)) + io.github.korppujauho.pocketts.AppLanguage.choices
    val chosen = choices.firstOrNull { it.first == tag }?.second ?: choices.first().second
    var open by remember { mutableStateOf(false) }
    // Its section is named Language: no name of its own here
    Group {
        Box {
            Row(
                Modifier.fillMaxWidth().clip(TsShape.corner(12.dp)).background(Ts.card)
                    .border(1.dp, Ts.line, TsShape.corner(12.dp))
                    .clickable(role = androidx.compose.ui.semantics.Role.DropdownList) { open = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(chosen, color = Ts.bright, fontSize = 15.sp, modifier = Modifier.weight(1f))
                androidx.compose.material3.Icon(
                    androidx.compose.material.icons.Icons.Rounded.ExpandMore, contentDescription = null, tint = Ts.muted,
                )
            }
            androidx.compose.material3.DropdownMenu(open, onDismissRequest = { open = false }, containerColor = Ts.card) {
                for ((t, name) in choices) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(name, color = if (t == tag) Ts.bright else Ts.text, fontWeight = if (t == tag) FontWeight.SemiBold else null) },
                        trailingIcon = if (t == tag) {
                            { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Check, contentDescription = null, tint = Ts.accent) }
                        } else null,
                        onClick = {
                            open = false
                            onChange(t)
                        },
                    )
                }
            }
        }
        // Chosen but not in use yet: the screen is made again when it is, so it waits for Apply
        if (tag != applied) PrimaryButton(stringResource(R.string.ui_language_apply), onClick = onApply)
    }
}

/** [relay]: the relay's fields as typed, kept ([onRelayDone]) when one is left; a half-typed address isn't used. */
@Composable
private fun VideoConnection(
    v: VoiceSettings, relay: Relay, onRelay: (Relay) -> Unit, onRelayDone: () -> Unit, onChange: (VoiceSettings) -> Unit,
) {
    val left = Modifier.onFocusChanged { if (!it.isFocused) onRelayDone() }
    Section(stringResource(R.string.relay_title), Icons.Rounded.Router, info = stringResource(R.string.relay_desc)) {
        row {
            TsField(relay.url, { onRelay(relay.copy(url = it)) }, stringResource(R.string.relay_address), left, placeholder = "turn:relay.example.com:3478")
            TsField(relay.user, { onRelay(relay.copy(user = it)) }, stringResource(R.string.relay_user), left)
            TsField(relay.password, { onRelay(relay.copy(password = it)) }, stringResource(R.string.relay_password), left, password = true)
        }
        row { Toggle(stringResource(R.string.relay_only), v.relayOnly) { onChange(v.copy(relayOnly = it)) } }
    }
    Box(Modifier.padding(horizontal = 4.dp)) { Desc(stringResource(R.string.advanced_file_port)) }
}

/** Turning the debug log off asks first: that deletes it. */
@Composable
private fun DebugLog(v: VoiceSettings, onChange: (VoiceSettings) -> Unit) {
    var asking by remember { mutableStateOf(false) }
    if (asking) {
        TsDialog(
            onDismiss = { asking = false }, title = stringResource(R.string.debug_log_off_title),
            icon = androidx.compose.material.icons.Icons.Rounded.DeleteOutline, tint = Ts.red,
            buttons = {
                PillButton(stringResource(R.string.cancel)) { asking = false }
                PillButton(stringResource(R.string.debug_log_off), PillKind.DANGER) {
                    asking = false
                    onChange(v.copy(debugLog = false))
                }
            },
        ) {
            Desc(stringResource(R.string.debug_log_off_desc))
        }
    }
    // For bug reports: kept on the phone, without names or addresses (see AppLog); the app never sends it
    Section(stringResource(R.string.debug_log_title), Icons.Rounded.BugReport) { row {
        Toggle(stringResource(R.string.debug_log), v.debugLog, info = stringResource(R.string.debug_log_desc)) {
            if (it) onChange(v.copy(debugLog = true)) else asking = true
        }
        if (v.debugLog) {
            val context = androidx.compose.ui.platform.LocalContext.current
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(stringResource(R.string.debug_log_share), modifier = Modifier.weight(1f)) {
                    val uri = io.github.korppujauho.pocketts.AppLog.shareDebugLog(context)
                    if (uri == null) {
                        android.widget.Toast.makeText(context, R.string.debug_log_empty, android.widget.Toast.LENGTH_SHORT).show()
                    } else {
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(android.content.Intent.EXTRA_STREAM, uri).putExtra(android.content.Intent.EXTRA_SUBJECT, "PocketTS debug log")
                            .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        context.startActivity(android.content.Intent.createChooser(send, null))
                    }
                }
                PillButton(stringResource(R.string.debug_log_delete), PillKind.DANGER_TEXT, modifier = Modifier.weight(1f)) {
                    io.github.korppujauho.pocketts.AppLog.clearDebugLog(context)
                    android.widget.Toast.makeText(context, R.string.debug_log_deleted, android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            // Test builds only: a crash on purpose, to see it in the debug log (the host name in it must come out)
            if (io.github.korppujauho.pocketts.BuildConfig.DEBUG) {
                PillButton("Crash the app (test build)", PillKind.DANGER_TEXT, modifier = Modifier.fillMaxWidth()) {
                    throw IllegalStateException("A crash on purpose, from voice.example.org")
                }
            }
        }
    } }
}

/** Which version Settings › Advanced › About shows: the installed one, or an example (screenshots). */
data class AboutApp(
    val version: String = io.github.korppujauho.pocketts.BuildConfig.VERSION_NAME,
    val from: String = io.github.korppujauho.pocketts.AppVersion.from,
)

// The changelog's page and not the releases: those offer the APK, which Google Play's version shouldn't lead to
private const val CHANGELOG = "https://github.com/KorppuJauho/pocketts/blob/main/CHANGELOG.md"
private const val SOURCE_CODE = "https://github.com/KorppuJauho/pocketts"

/**
 * Which PocketTS this is and where it's from (for a bug report), its license, what changed in it, and its source code.
 * The license lines are the notices the GPL asks a changed version to go on showing.
 */
@Composable
private fun About(app: AboutApp) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val changes = remember { io.github.korppujauho.pocketts.WhatsNew.load(context) }
    var license by remember { mutableStateOf(false) }
    var terms by remember { mutableStateOf(false) }
    var news by remember { mutableStateOf(false) }
    Section(stringResource(R.string.about_title), androidx.compose.material.icons.Icons.Outlined.Info) { row {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${stringResource(R.string.app_name)} ${app.version}", color = Ts.bright, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                modifier = Modifier.weight(1f),
            )
            Text(app.from, color = Ts.muted, fontSize = 12.5.sp)
        }
        Desc(stringResource(R.string.about_text))
        Desc(stringResource(R.string.about_copyright))
        Text(
            stringResource(R.string.about_license), color = Ts.accent, fontSize = 12.5.sp,
            modifier = Modifier.clickable { license = true }.padding(vertical = 2.dp),
        )
        Text(
            stringResource(R.string.about_terms), color = Ts.accent, fontSize = 12.5.sp,
            modifier = Modifier.clickable { terms = true }.padding(vertical = 2.dp),
        )
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (changes.isNotEmpty()) PillButton(stringResource(R.string.whats_new), modifier = Modifier.weight(1f)) { news = true }
            PillButton(stringResource(R.string.source_code), modifier = Modifier.weight(1f)) { uri.openUri(SOURCE_CODE) }
        }
    } }
    if (license) LicenseDialog("licenses/pocketts.txt", stringResource(R.string.app_name)) { license = false }
    if (terms) LicenseDialog("licenses/pocketts-terms.txt", stringResource(R.string.about_terms)) { terms = false }
    if (news) WhatsNewDialog(app.version, changes) { news = false }
}

/** What changed in this version (in English, as the changelog is), and the way to the whole changelog. */
@Composable
internal fun WhatsNewDialog(version: String, changes: List<io.github.korppujauho.pocketts.WhatsNew.Change>, onDismiss: () -> Unit) {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    TsDialog(
        onDismiss = onDismiss, title = stringResource(R.string.whats_new), icon = Icons.Rounded.NewReleases,
        subtitle = "${stringResource(R.string.app_name)} $version",
        buttons = {
            PillButton(stringResource(R.string.full_changelog)) { uri.openUri(CHANGELOG) }
            PillButton(stringResource(R.string.close), PillKind.PRIMARY, onClick = onDismiss)
        },
    ) {
        for (c in changes) Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (c.title.isNotEmpty()) Text(c.title, color = Ts.bright, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(c.text, color = Ts.muted, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

/** A two-way choice in one row, as the server screen's Channels/Chat switch. */
@Composable
internal fun Segmented(options: List<String>, selected: Int, oneLine: Boolean = false, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(TsShape.corner(10.dp)).background(Ts.card)
            .border(1.dp, Ts.hairline, TsShape.corner(10.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                Modifier.weight(1f).clip(TsShape.corner(7.dp)).background(if (active) Ts.selected else Color.Transparent)
                    .selectable(selected = active, role = androidx.compose.ui.semantics.Role.RadioButton) { onSelect(i) }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                // [oneLine]: a name of any length (a sound pack's) shortened to fit, rather than wrapped
                Text(
                    label, color = if (active) Ts.bright else Ts.tab, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = if (oneLine) 1 else Int.MAX_VALUE, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun Playback(v: VoiceSettings, saved: VoiceSettings, actions: SettingsActions, onChange: (VoiceSettings) -> Unit) {
    Section(stringResource(R.string.settings_section_voices), Icons.AutoMirrored.Rounded.VolumeUp) {
        row { PlayAs(v, onChange) }
        row { AudioInUseGroup(v, saved, actions) }
        row {
            Toggle(stringResource(R.string.playback_headset), v.useHeadset, info = stringResource(R.string.playback_headset_desc)) { onChange(v.copy(useHeadset = it)) }
        }
        row {
            Group(
                stringResource(R.string.playback_voice_volume), "${if (v.voiceVolumeDb > 0) "+" else ""}${v.voiceVolumeDb} dB",
                info = stringResource(if (v.callAudio) R.string.playback_call_volume else R.string.playback_media_volume),
            ) {
                TsSlider(v.voiceVolumeDb.toFloat(), -20f..12f, 31) { onChange(v.copy(voiceVolumeDb = it.roundToInt())) }
                RangeEnds(stringResource(R.string.quiet), stringResource(R.string.loud))
            }
            SecondaryButton(stringResource(R.string.playback_test_sound)) { actions.playTestSound() }
        }
    }
    SoundNotifications(v, actions, onChange)
}

/**
 * The sounds for events, as a section of their own: on or off as a whole in its heading, the tones or a sound pack,
 * their volume, and each event on its own, in categories folded away until opened.
 */
@Composable
private fun SoundNotifications(v: VoiceSettings, actions: SettingsActions, onChange: (VoiceSettings) -> Unit) {
    val title = stringResource(R.string.sound_notifications)
    var pack by remember { mutableStateOf(actions.soundPack()) }
    // On or off as a whole: the switch is in the section's heading, and the rest shows only while it's on
    Section(
        title, Icons.Rounded.NotificationsActive,
        trailing = {
            Box(
                Modifier.toggleable(v.uiSounds, role = androidx.compose.ui.semantics.Role.Switch) { onChange(v.copy(uiSounds = it)) }
                    // Its end lined up with the switches in the boxes under it
                    .semantics { contentDescription = title }.padding(start = 4.dp, top = 4.dp, bottom = 4.dp, end = 15.dp),
            ) { TsSwitch(v.uiSounds) }
        },
    ) {
        if (v.uiSounds) {
            row { SoundPackGroup(v, pack, { pack = it }, actions, onChange) }
            row {
                Group(stringResource(R.string.playback_sound_volume), "${(v.uiSoundVolume * 100).roundToInt()}%") {
                    TsSlider(v.uiSoundVolume, 0f..1f, 19) { onChange(v.copy(uiSoundVolume = (it * 20).roundToInt() / 20f)) }
                    SecondaryButton(stringResource(R.string.playback_play_sound)) { UiSounds.listen(Cue.MESSAGE_IN, v) }
                }
            }
        }
    }
    if (v.uiSounds) EventSounds(v, pack, onChange)
}

/** The events by kind, in the order they're shown (every [Cue] once). */
internal val SOUND_CATEGORIES: List<Pair<Int, List<Cue>>> = listOf(
    R.string.sound_cat_connection to listOf(Cue.CONNECTED, Cue.DISCONNECTED, Cue.CONNECTION_LOST, Cue.KICKED, Cue.KICKED_SERVER, Cue.BANNED),
    R.string.sound_cat_people to listOf(
        Cue.SOMEONE_JOINED, Cue.SOMEONE_CONNECTED, Cue.SOMEONE_LEFT, Cue.SOMEONE_DISCONNECTED, Cue.SOMEONE_LOST_CONNECTION,
        Cue.SOMEONE_KICKED_CHANNEL, Cue.SOMEONE_KICKED_SERVER, Cue.SOMEONE_BANNED,
    ),
    R.string.sound_cat_chat to listOf(Cue.MESSAGE_IN, Cue.MESSAGE_OUT, Cue.POKE, Cue.WHISPER_RECEIVED),
    R.string.sound_cat_status to listOf(Cue.MIC_OFF, Cue.MIC_ON, Cue.SOUND_OFF, Cue.SOUND_ON, Cue.AWAY_ON, Cue.AWAY_OFF),
    R.string.sound_cat_channels to listOf(
        Cue.CHANNEL_SWITCHED, Cue.MOVED, Cue.TALK_POWER_GRANTED, Cue.TALK_POWER_REVOKED, Cue.SERVER_GROUP_ADDED,
        Cue.SERVER_GROUP_REMOVED, Cue.CHANNEL_GROUP_CHANGED, Cue.PERMISSION_REFUSED, Cue.CHANNEL_CREATED, Cue.CHANNEL_DELETED,
        Cue.CHANNEL_EDITED, Cue.YOUR_CHANNEL_EDITED, Cue.CHANNEL_MOVED,
    ),
    R.string.sound_cat_streams to listOf(Cue.STREAM_STARTED, Cue.STREAM_STOPPED),
)

/**
 * Each event on or off, a category to a box as in the Groups window: the category's row opens it with a tap, and its
 * tick turns all of its events on or off (all on: off; otherwise all on). In each event's row, Listen (the round
 * button at the start) plays its sound, also while it's off. An event without a sound right now shows off, greyed,
 * and says why: the tones have none for it, or the pack chosen has none. It plays once it has one, unless switched
 * off. [open]: the categories open at first.
 */
@Composable
internal fun EventSounds(v: VoiceSettings, pack: SoundPackInfo?, onChange: (VoiceSettings) -> Unit, open: Set<Int> = emptySet()) {
    val packCues = pack?.cues
    val usingPack = v.soundPack && packCues != null
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for ((i, category) in SOUND_CATEGORIES.withIndex()) {
            val (titleId, cues) = category
            var opened by rememberSaveable(titleId) { mutableStateOf(i in open) }
            val sounding = cues.filter { UiSounds.hasSound(it, v, packCues) }
            val on = sounding.count { it.name !in v.mutedSounds }
            val title = stringResource(titleId)
            Column(
                Modifier.fillMaxWidth().clip(TsShape.corner(16.dp)).background(Pop.field)
                    .border(1.dp, Ts.groupBorder, TsShape.corner(16.dp)),
            ) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.weight(1f).clickable { opened = !opened }
                            .semantics { if (opened) collapse { opened = false; true } else expand { opened = true; true } }
                            .padding(start = 14.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(28.dp).clip(TsShape.corner(8.dp)).background(Pop.field), contentAlignment = Alignment.Center) {
                            androidx.compose.material3.Icon(
                                Icons.Rounded.ExpandMore, contentDescription = null, tint = Ts.muted,
                                modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = if (opened) 0f else -90f },
                            )
                        }
                        Column {
                            Text(title, color = Ts.bright, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(stringResource(R.string.sounds_on_count, on, cues.size), color = Ts.muted, fontSize = 12.sp)
                        }
                    }
                    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalMinimumInteractiveComponentSize provides 0.dp) {
                        androidx.compose.material3.TriStateCheckbox(
                            when (on) {
                                0 -> androidx.compose.ui.state.ToggleableState.Off
                                sounding.size -> androidx.compose.ui.state.ToggleableState.On
                                else -> androidx.compose.ui.state.ToggleableState.Indeterminate
                            },
                            onClick = {
                                val names = sounding.map { it.name }.toSet()
                                onChange(v.copy(mutedSounds = if (on == sounding.size) v.mutedSounds + names else v.mutedSounds - names))
                            },
                            enabled = sounding.isNotEmpty(),
                            colors = soundCheckColors(),
                            modifier = Modifier.padding(start = 12.dp, end = 18.dp, top = 12.dp, bottom = 12.dp)
                                .semantics { contentDescription = title },
                        )
                    }
                }
                if (opened) for (cue in cues) EventSoundRow(cue, v, cue in sounding, usingPack, onChange)
            }
        }
    }
}

/** An event in its category's box: Listen, its name (and why it has no sound, when it hasn't), and its tick at the end. */
@Composable
private fun EventSoundRow(cue: Cue, v: VoiceSettings, has: Boolean, usingPack: Boolean, onChange: (VoiceSettings) -> Unit) {
    val on = has && cue.name !in v.mutedSounds
    val name = stringResource(cueName(cue))
    Box(Modifier.fillMaxWidth().height(1.dp).background(Ts.hairline))
    Row(
        Modifier.fillMaxWidth()
            .toggleable(on, enabled = has, role = androidx.compose.ui.semantics.Role.Checkbox) {
                onChange(v.copy(mutedSounds = if (it) v.mutedSounds - cue.name else v.mutedSounds + cue.name))
            }
            .padding(start = 14.dp, end = 6.dp).heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val listen = stringResource(R.string.sound_listen)
        Box(
            Modifier.size(28.dp).clip(TsShape.corner(8.dp))
                .background(if (has) Ts.accent.copy(alpha = 0.16f) else Pop.field)
                .then(
                    if (has) Modifier.clickable { UiSounds.listen(cue, v) }
                        .clearAndSetSemantics { contentDescription = "$listen: $name"; role = androidx.compose.ui.semantics.Role.Button }
                    else Modifier.clearAndSetSemantics {}
                ),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Icon(
                Icons.Rounded.PlayArrow, contentDescription = null, tint = if (has) Ts.accent else Ts.faint, modifier = Modifier.size(18.dp),
            )
        }
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(name, color = if (has) Ts.text else Ts.muted, fontSize = 14.sp)
            if (!has) Text(
                stringResource(if (usingPack) R.string.sound_not_in_pack else R.string.sound_pack_only),
                color = Ts.faint, fontSize = 12.sp,
            )
        }
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalMinimumInteractiveComponentSize provides 0.dp) {
            Checkbox(on, null, enabled = has, colors = soundCheckColors(), modifier = Modifier.padding(12.dp))
        }
    }
}

@Composable
private fun soundCheckColors() = CheckboxDefaults.colors(
    checkedColor = Ts.accent, uncheckedColor = Ts.muted, disabledCheckedColor = Ts.accent.copy(alpha = 0.4f), disabledUncheckedColor = Ts.faint,
    disabledIndeterminateColor = Ts.accent.copy(alpha = 0.4f),
)

/** The event's name in the list. */
private fun cueName(cue: Cue): Int = when (cue) {
    Cue.CONNECTED -> R.string.sound_event_connected
    Cue.DISCONNECTED -> R.string.sound_event_disconnected
    Cue.CONNECTION_LOST -> R.string.sound_event_connection_lost
    Cue.KICKED -> R.string.sound_event_kicked
    Cue.KICKED_SERVER -> R.string.sound_event_kicked_server
    Cue.BANNED -> R.string.sound_event_banned
    Cue.CHANNEL_SWITCHED -> R.string.sound_event_channel_switched
    Cue.MOVED -> R.string.sound_event_moved
    Cue.SOMEONE_JOINED -> R.string.sound_event_someone_joined
    Cue.SOMEONE_CONNECTED -> R.string.sound_event_someone_connected
    Cue.SOMEONE_LEFT -> R.string.sound_event_someone_left
    Cue.SOMEONE_DISCONNECTED -> R.string.sound_event_someone_disconnected
    Cue.SOMEONE_LOST_CONNECTION -> R.string.sound_event_someone_lost_connection
    Cue.SOMEONE_KICKED_CHANNEL -> R.string.sound_event_someone_kicked_channel
    Cue.SOMEONE_KICKED_SERVER -> R.string.sound_event_someone_kicked_server
    Cue.SOMEONE_BANNED -> R.string.sound_event_someone_banned
    Cue.MESSAGE_IN -> R.string.sound_event_message_in
    Cue.MESSAGE_OUT -> R.string.sound_event_message_out
    Cue.POKE -> R.string.sound_event_poke
    Cue.WHISPER_RECEIVED -> R.string.sound_event_whisper_received
    Cue.MIC_OFF -> R.string.sound_event_mic_off
    Cue.MIC_ON -> R.string.sound_event_mic_on
    Cue.SOUND_OFF -> R.string.sound_event_sound_off
    Cue.SOUND_ON -> R.string.sound_event_sound_on
    Cue.AWAY_ON -> R.string.sound_event_away_on
    Cue.AWAY_OFF -> R.string.sound_event_away_off
    Cue.STREAM_STARTED -> R.string.sound_event_stream_started
    Cue.STREAM_STOPPED -> R.string.sound_event_stream_stopped
    Cue.TALK_POWER_GRANTED -> R.string.sound_event_talk_power_granted
    Cue.TALK_POWER_REVOKED -> R.string.sound_event_talk_power_revoked
    Cue.SERVER_GROUP_ADDED -> R.string.sound_event_server_group_added
    Cue.SERVER_GROUP_REMOVED -> R.string.sound_event_server_group_removed
    Cue.CHANNEL_GROUP_CHANGED -> R.string.sound_event_channel_group_changed
    Cue.PERMISSION_REFUSED -> R.string.sound_event_permission_refused
    Cue.CHANNEL_CREATED -> R.string.sound_event_channel_created
    Cue.CHANNEL_DELETED -> R.string.sound_event_channel_deleted
    Cue.CHANNEL_EDITED -> R.string.sound_event_channel_edited
    Cue.YOUR_CHANNEL_EDITED -> R.string.sound_event_your_channel_edited
    Cue.CHANNEL_MOVED -> R.string.sound_event_channel_moved
}

/**
 * The tones or the person's own sound pack: Tones | the pack's name once one is imported, how many events it has a
 * sound for, and Import (a folder or a .zip) and Remove. Importing chooses the pack, kept as the other settings are,
 * as the rest.
 */
private const val SOUND_PACK_GUIDE = "https://github.com/KorppuJauho/pocketts/blob/main/docs/SOUND_PACKS.md"

@Composable
private fun SoundPackGroup(
    v: VoiceSettings, pack: SoundPackInfo?, onPack: (SoundPackInfo?) -> Unit, actions: SettingsActions, onChange: (VoiceSettings) -> Unit,
) {
    var choosing by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val importing = stringResource(R.string.sound_pack_importing)
    val res = androidx.compose.ui.platform.LocalResources.current
    val import = { uri: android.net.Uri, folder: Boolean ->
        status = importing
        scope.launch {
            val error = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { actions.importSoundPack(uri, folder) }
            val now = actions.soundPack()
            onPack(now)
            status = error ?: now?.let { res.getString(R.string.sound_pack_imported, it.name) }
            if (error == null) onChange(v.copy(soundPack = true))
        }
        Unit
    }
    val pickFolder = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) import(uri, true) }
    val pickZip = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) import(uri, false) }
    Group(stringResource(R.string.sound_pack_title), info = stringResource(R.string.sound_pack_desc)) {
        pack?.let { p ->
            Segmented(listOf(stringResource(R.string.sound_pack_tones), p.name), if (v.soundPack) 1 else 0, oneLine = true) { onChange(v.copy(soundPack = it == 1)) }
            Desc(stringResource(R.string.sound_pack_events, p.events, p.of))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // One pack at a time: importing another replaces it
            SecondaryButton(stringResource(if (pack == null) R.string.sound_pack_import else R.string.sound_pack_replace)) { choosing = true }
            if (pack != null) SecondaryButton(stringResource(R.string.sound_pack_remove)) { removing = true }
        }
        status?.let { Desc(it) }
        // Where packs are, and how events are named: a page in the project, opened in the browser
        val uri = androidx.compose.ui.platform.LocalUriHandler.current
        Text(
            stringResource(R.string.sound_pack_guide), color = Ts.accent, fontSize = 12.5.sp,
            modifier = Modifier.clickable { uri.openUri(SOUND_PACK_GUIDE) }.padding(vertical = 2.dp),
        )
    }
    // Asked first: the pack's files are deleted, and getting them back means finding and importing it again
    if (removing && pack != null) {
        TsDialog(
            onDismiss = { removing = false }, title = stringResource(R.string.sound_pack_remove_title),
            icon = androidx.compose.material.icons.Icons.Rounded.DeleteOutline, tint = Ts.red,
            buttons = {
                PillButton(stringResource(R.string.cancel)) { removing = false }
                PillButton(stringResource(R.string.sound_pack_remove), PillKind.DANGER) {
                    actions.removeSoundPack()
                    onPack(null)
                    status = null
                    removing = false
                    onChange(v.copy(soundPack = false))
                }
            },
        ) {
            Desc(stringResource(R.string.sound_pack_remove_desc, pack.name))
        }
    }
    if (choosing) {
        TsDialog(
            onDismiss = { choosing = false }, title = stringResource(R.string.sound_pack_import_title),
            icon = androidx.compose.material.icons.Icons.Rounded.LibraryMusic,
            buttons = { PillButton(stringResource(R.string.cancel)) { choosing = false } },
        ) {
            Desc(stringResource(R.string.sound_pack_import_desc))
            PillButton(stringResource(R.string.sound_pack_folder), PillKind.PRIMARY, modifier = Modifier.fillMaxWidth()) {
                choosing = false
                pickFolder.launch(null)
            }
            PillButton(stringResource(R.string.sound_pack_zip), modifier = Modifier.fillMaxWidth()) {
                choosing = false
                // Any file: a .ts3_soundpack (a zip under another name) has no type Android knows
                pickZip.launch(arrayOf("*/*"))
            }
        }
    }
}

/**
 * Voices play as Media, a Phone call (on the loudspeaker, with echo cancellation) or a phone call At your ear (the
 * earpiece): the choice the rest follows, with what each brings and costs in view. Choosing Phone call gives the
 * loudspeaker another try on a phone that played call audio from its earpiece before.
 */
@Composable
private fun PlayAs(v: VoiceSettings, onChange: (VoiceSettings) -> Unit) {
    val selected = when {
        v.earpiece -> 2
        v.callAudio -> 1
        else -> 0
    }
    Group(stringResource(R.string.play_as)) {
        Segmented(
            listOf(stringResource(R.string.play_media), stringResource(R.string.play_call), stringResource(R.string.play_ear)),
            selected,
        ) {
            onChange(
                when (it) {
                    0 -> v.copy(earpiece = false, echoCancellation = false)
                    1 -> v.copy(earpiece = false, echoCancellation = true, speakerRefusedAt = 0)
                    else -> v.copy(earpiece = true)
                }
            )
        }
        val points = when (selected) {
            0 -> listOf(true to R.string.play_media_sound, false to R.string.play_media_echo, false to R.string.play_media_bluetooth)
            1 -> listOf(
                true to R.string.play_call_echo, true to R.string.play_call_bluetooth,
                false to R.string.play_call_quieter, false to R.string.play_call_speakers,
            )
            else -> listOf(true to R.string.play_call_echo, true to R.string.play_ear_screen, false to R.string.play_ear_quieter)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            points.forEach { (good, text) -> ProCon(good, stringResource(text)) }
        }
        // Phone call chosen, and this phone played call audio from its earpiece: media it is, and why
        if (v.speakerRefused && !v.earpiece) Desc(stringResource(R.string.echo_refused))
    }
}

/** A ✓ for what a choice brings, or a ✗ for what it costs. */
@Composable
private fun ProCon(good: Boolean, text: String) {
    // Read out as one line: "Plus: …" or "Minus: …"
    val said = stringResource(if (good) R.string.a11y_pro else R.string.a11y_con, text)
    Row(Modifier.clearAndSetSemantics { contentDescription = said }) {
        androidx.compose.material3.Icon(
            if (good) androidx.compose.material.icons.Icons.Filled.Check else androidx.compose.material.icons.Icons.Filled.Close, null,
            tint = if (good) Ts.green else Ts.red, modifier = Modifier.padding(top = 1.dp, end = 6.dp).size(14.dp),
        )
        Text(text, color = Ts.muted, fontSize = 12.5.sp, lineHeight = 16.sp)
    }
}

/**
 * Audio in use: how the voices play (a phone call or media), through what, and which microphone records, as Android
 * reports it while connected. Only shows; the choice above changes it, a moment after it's made.
 */
@Composable
private fun AudioInUseGroup(v: VoiceSettings, saved: VoiceSettings, actions: SettingsActions) {
    var now by remember { mutableStateOf(actions.audioInUse()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = actions.audioInUse()
            delay(500)
        }
    }
    Group(stringResource(R.string.audio_in_use)) {
        val a = now
        if (a == null) {
            Desc(stringResource(R.string.audio_in_use_idle))
            return@Group
        }
        Column(
            Modifier.fillMaxWidth().clip(TsShape.corner(6.dp)).background(Ts.card).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            InUseRow(stringResource(R.string.audio_mode), stringResource(if (a.call) R.string.audio_mode_call else R.string.audio_mode_media))
            InUseRow(stringResource(R.string.audio_playback), a.playback?.let { playbackName(it) } ?: stringResource(R.string.audio_playback_waiting))
            InUseRow(
                stringResource(R.string.audio_microphone),
                when {
                    a.noMicPermission -> stringResource(R.string.audio_mic_no_permission)
                    a.microphone == null -> stringResource(R.string.audio_mic_none)
                    else -> micName(a.microphone)
                },
            )
        }

    }
}

@Composable
private fun InUseRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, color = Ts.muted, fontSize = 13.5.sp, modifier = Modifier.width(104.dp))
        Text(value, color = Ts.bright, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
    }
}

/** A device the voices play through, in words: the phone's own by what it is, others by their name and kind. */
@Composable
private fun playbackName(d: io.github.korppujauho.pocketts.AudioInUse.Device): String = when (d.type) {
    android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE ->
        stringResource(R.string.playback_output_speaker)
    android.media.AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> stringResource(R.string.playback_output_earpiece)
    android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET, android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES ->
        stringResource(R.string.audio_device_wired)
    else -> otherName(d)
}

/** A microphone in words. */
@Composable
private fun micName(d: io.github.korppujauho.pocketts.AudioInUse.Device): String = when (d.type) {
    android.media.AudioDeviceInfo.TYPE_BUILTIN_MIC -> stringResource(R.string.audio_mic_phone)
    android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET -> stringResource(R.string.audio_mic_wired)
    android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> stringResource(R.string.audio_device_bluetooth, deviceName(d))
    else -> otherName(d)
}

@Composable
private fun otherName(d: io.github.korppujauho.pocketts.AudioInUse.Device): String = when (d.type) {
    // Over Bluetooth's call connection: the sound is call quality
    android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> stringResource(R.string.audio_device_bluetooth_call, deviceName(d))
    android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> stringResource(R.string.audio_device_bluetooth, deviceName(d))
    android.media.AudioDeviceInfo.TYPE_BLE_HEADSET, android.media.AudioDeviceInfo.TYPE_BLE_SPEAKER,
    android.media.AudioDeviceInfo.TYPE_BLE_BROADCAST -> stringResource(R.string.audio_device_bluetooth_le, deviceName(d))
    android.media.AudioDeviceInfo.TYPE_USB_HEADSET, android.media.AudioDeviceInfo.TYPE_USB_DEVICE,
    android.media.AudioDeviceInfo.TYPE_USB_ACCESSORY -> stringResource(R.string.audio_device_usb, deviceName(d))
    android.media.AudioDeviceInfo.TYPE_HEARING_AID -> stringResource(R.string.audio_device_hearing_aid, deviceName(d))
    else -> d.name.ifBlank { stringResource(R.string.audio_device_other, d.type) }
}

@Composable
private fun deviceName(d: io.github.korppujauho.pocketts.AudioInUse.Device): String =
    d.name.ifBlank { stringResource(R.string.audio_device_unnamed) }

@Composable
private fun Capture(v: VoiceSettings, actions: SettingsActions, onChange: (VoiceSettings) -> Unit) {
    Section(stringResource(R.string.audio_microphone), Icons.Rounded.Mic) {
        row {
            Group(stringResource(R.string.capture_mic_volume), "${(v.micVolume * 100).roundToInt()}%") {
                TsSlider(v.micVolume, 0f..3f, 29) { onChange(v.copy(micVolume = (it * 10).roundToInt() / 10f)) }
            }
        }
        row {
            Group(stringResource(R.string.capture_activation)) {
                Radio(stringResource(R.string.capture_vad), v.activation == Activation.VAD) { onChange(v.copy(activation = Activation.VAD)) }
                Radio(stringResource(R.string.capture_ptt), v.activation == Activation.PTT) { onChange(v.copy(activation = Activation.PTT)) }
                Radio(stringResource(R.string.capture_continuous), v.activation == Activation.CONTINUOUS) { onChange(v.copy(activation = Activation.CONTINUOUS)) }
            }
        }
        // Next to the level it's set by
        row {
            Group(stringResource(R.string.capture_level)) {
                LevelMeter(actions, if (v.activation == Activation.VAD) v.vadThreshold else null)
                Desc(stringResource(R.string.capture_level_desc))
            }
        }
        if (v.activation == Activation.VAD) {
            row {
                Group(stringResource(R.string.capture_vad_level), "%.1f%%".format(v.vadThreshold * 100), info = stringResource(R.string.capture_vad_level_desc)) {
                    TsSlider(v.vadThreshold, 0f..0.1f, 99) { onChange(v.copy(vadThreshold = (it * 1000).roundToInt() / 1000f)) }
                }
            }
            row {
                Group(stringResource(R.string.capture_vad_delay), "%.1f s".format(v.vadTailMs / 1000f)) {
                    TsSlider(v.vadTailMs / 1000f, 0.1f..2f, 18) { onChange(v.copy(vadTailMs = (it * 10).roundToInt() * 100)) }
                }
            }
        }
    }
    Section(stringResource(R.string.capture_processing), Icons.Rounded.Tune) {
        row { Toggle(stringResource(R.string.capture_noise), v.noiseSuppression) { onChange(v.copy(noiseSuppression = it)) } }
        row {
            Toggle(stringResource(R.string.capture_ai_noise), v.aiNoiseRemoval, info = stringResource(R.string.capture_ai_noise_desc)) { onChange(v.copy(aiNoiseRemoval = it)) }
            // RNNoise's license (BSD: its notice goes with the app)
            var license by remember { mutableStateOf(false) }
            Text(
                stringResource(R.string.capture_ai_noise_license), color = Ts.accent, fontSize = 12.5.sp,
                modifier = Modifier.clickable { license = true }.padding(vertical = 2.dp),
            )
            if (license) LicenseDialog("licenses/rnnoise.txt", "RNNoise") { license = false }
        }
        row { Toggle(stringResource(R.string.capture_agc), v.autoGainControl) { onChange(v.copy(autoGainControl = it)) } }
    }
}

/** WebTS's level meter: green while "on", with the voice activation threshold as a red line (0 - 10 % RMS). */
@Composable
private fun LevelMeter(actions: SettingsActions, threshold: Float?) {
    var level by remember { mutableFloatStateOf(0f) }
    var on by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            val (l, a) = actions.micLevel()
            level = l
            on = a
            delay(60)
        }
    }
    var width by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    Box(
        Modifier.fillMaxWidth().height(8.dp).clip(TsShape.corner(4.dp)).background(Ts.separator).onSizeChanged { width = it.width },
    ) {
        val fraction = (level / 0.1f).coerceIn(0f, 1f)
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(if (on) Ts.green else Ts.meterOff))
        if (threshold != null && width > 0) {
            val x = with(density) { (width * (threshold / 0.1f).coerceIn(0f, 1f)).toDp() }
            Box(Modifier.offset(x = x).width(2.dp).fillMaxSize().background(Ts.red))
        }
    }
}

/** A library's license, from the app's own files (assets/licenses). */
@Composable
private fun LicenseDialog(asset: String, name: String, onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val text = remember(asset) { runCatching { context.assets.open(asset).bufferedReader().use { it.readText() } }.getOrDefault("") }
    TsDialog(
        onDismiss = onDismiss, title = name,
        buttons = { PillButton(stringResource(R.string.close), PillKind.PRIMARY, onClick = onDismiss) },
    ) {
        Text(
            text, color = Ts.muted, fontSize = 11.sp, lineHeight = 14.sp,
            modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
        )
    }
}
