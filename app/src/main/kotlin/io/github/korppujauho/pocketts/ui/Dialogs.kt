// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts.ui

import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.korppujauho.pocketts.R
import io.github.korppujauho.pocketts.Session
import androidx.compose.ui.res.stringResource
import io.github.korppujauho.pocketts.proto.Chat
import io.github.korppujauho.pocketts.proto.ServerModel
import java.util.Date
import kotlin.math.roundToInt

/** WebTS's person menu: who it is, how loud they are for you, poke, chat, whisper (on the list or off); for admins also move, kick and ban. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonSheet(
    person: ServerModel.Client,
    server: String,
    isSelf: Boolean,
    volume: Float,
    onVolume: (Float) -> Unit,
    onPoke: () -> Unit,
    onChat: () -> Unit,
    onDismiss: () -> Unit,
    away: Boolean = false,
    awayMessage: String = "",
    onAway: (Boolean, String) -> Unit = { _, _ -> },
    admin: Boolean = false,
    onMove: () -> Unit = {},
    onKick: () -> Unit = {},
    onBan: () -> Unit = {},
    onGroups: (() -> Unit)? = null,
    whispered: Boolean = false,
    onWhisper: (() -> Unit)? = null,
) = Solid {
    // Solid over a background picture: the sheet is over the screens, not the picture
    ModalBottomSheet(
        onDismissRequest = onDismiss, containerColor = Pop.bottom,
        shape = TsShape.top(28.dp), dragHandle = { SheetHandle() },
        // Open all the way (with the admin row it's taller than half the screen)
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        // Above the phone's navigation buttons, and scrolling on a short screen
        Column(
            Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).navigationBarsPadding()
                .padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Who: the picture with a ring, the name, the description and whether they're away
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.border(2.dp, if (isSelf) Ts.youBorder else Ts.accent.copy(alpha = 0.6f), CircleShape).padding(4.dp)) {
                    PersonAvatar(person, server, 68)
                }
                Spacer(Modifier.size(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(person.nickname, color = Ts.bright, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, maxLines = 2)
                    if (person.description.isNotEmpty()) Text(person.description, color = Ts.muted, fontSize = 14.sp, maxLines = 3)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isSelf) Chip(stringResource(R.string.person_you), Ts.you)
                        if (person.away) Chip(if (person.awayMessage.isNotEmpty()) stringResource(R.string.person_away_message, person.awayMessage) else stringResource(R.string.person_away), Ts.afk)
                    }
                }
            }
            if (isSelf) {
                // Away, as the TeamSpeak app sets it: others see AFK and the message
                var msg by remember { mutableStateOf(awayMessage) }
                PopCard {
                    Text(stringResource(R.string.person_away), color = Ts.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    TsField(msg, { msg = it.take(80) }, stringResource(R.string.away_message_field))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (away) {
                        PillButton(stringResource(R.string.away_back), modifier = Modifier.weight(1f)) { onAway(false, ""); onDismiss() }
                        PillButton(stringResource(R.string.away_update), PillKind.PRIMARY, modifier = Modifier.weight(1f)) { onAway(true, msg.trim()); onDismiss() }
                    } else {
                        PillButton(stringResource(R.string.away_set), PillKind.PRIMARY, modifier = Modifier.weight(1f)) { onAway(true, msg.trim()); onDismiss() }
                    }
                }
                // One's own groups, with the same powers as anyone's
                if (admin && onGroups != null) {
                    Text(stringResource(R.string.admin_row), color = Ts.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
                    ActionCard { ActionRow(androidx.compose.material.icons.Icons.Rounded.Groups, stringResource(R.string.admin_groups), true, more = true, onClick = onGroups) }
                }
                return@Column
            }
            var v by remember { mutableFloatStateOf(volume) }
            PopCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.person_volume), color = Ts.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    ValueBadge("${(v * 100).roundToInt()}%")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.VolumeDown, contentDescription = null, tint = Ts.muted, modifier = Modifier.size(20.dp))
                    Slider(
                        value = v, onValueChange = { v = (it * 20).roundToInt() / 20f }, onValueChangeFinished = { onVolume(v) },
                        valueRange = 0f..2f, modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                        colors = SliderDefaults.colors(thumbColor = Ts.accent, activeTrackColor = Ts.accent, inactiveTrackColor = Ts.card),
                    )
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = Ts.muted, modifier = Modifier.size(20.dp))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile(androidx.compose.material.icons.Icons.Rounded.NotificationsActive, stringResource(R.string.poke), Modifier.weight(1f), onClick = onPoke)
                ActionTile(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.Chat, stringResource(R.string.chat), Modifier.weight(1f), onClick = onChat)
                if (onWhisper != null) {
                    ActionTile(
                        androidx.compose.material.icons.Icons.Filled.Hearing, stringResource(R.string.whisper), Modifier.weight(1f),
                        tint = Ts.whisper, selected = whispered, onClick = onWhisper,
                    )
                }
            }
            if (admin) AdminTiles(onMove, onKick, onBan, onGroups)
        }
    }
}

/** A small rounded label in its colour. */
@Composable
private fun Chip(text: String, color: Color) {
    Text(
        text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = Modifier.clip(TsShape.corner(8.dp)).background(color.copy(alpha = 0.14f)).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun ValueBadge(text: String) {
    Text(
        ltr(text), color = Ts.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(TsShape.corner(8.dp)).background(Ts.accent.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/**
 * A value that reads left to right (a number with its unit, a count like 3 / 10), kept so within right-to-left text:
 * there it would read "10 / 3" or "s 0.6". Unicode's left-to-right isolate around it, which shows nothing.
 */
fun ltr(text: String) = "\u2066$text\u2069"

/** Writing a poke. */
@Composable
fun PokeDialog(person: ServerModel.Client, onSend: (String) -> Unit, onDismiss: () -> Unit) {
    var msg by remember { mutableStateOf("") }
    TsDialog(
        onDismiss = onDismiss, title = stringResource(R.string.poke_title, person.nickname), icon = androidx.compose.material.icons.Icons.Rounded.NotificationsActive,
        subtitle = stringResource(R.string.poke_subtitle),
        buttons = {
            PillButton(stringResource(R.string.cancel), onClick = onDismiss)
            PillButton(stringResource(R.string.poke), PillKind.PRIMARY) { onSend(msg) }
        },
    ) {
        TsField(msg, { msg = it.take(100) }, stringResource(R.string.poke_message_field))
    }
}

/** Pokes received: a card each until dismissed, the newest last. */
@Composable
fun PokeCards(pokes: List<Chat.Poke>, onDismiss: (Long) -> Unit, modifier: Modifier = Modifier) = Solid {
    // Solid over a background picture: the cards are over the screens, not the picture
    if (pokes.isEmpty()) return@Solid
    val context = LocalContext.current
    val timeFormat = remember { android.text.format.DateFormat.getTimeFormat(context) }
    Column(modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (p in pokes) {
            Column(
                Modifier.fillMaxWidth().clip(TsShape.corner(10.dp)).background(Ts.card)
                    .border(1.dp, Ts.accent.copy(alpha = 0.6f), TsShape.corner(10.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(stringResource(R.string.poked_you, p.fromName), color = Ts.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                if (p.text.isNotEmpty()) Text(formatted(p.text, Ts.talking), color = Ts.text, fontSize = 14.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(timeFormat.format(Date(p.time)), color = Ts.faint, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    SecondaryButton(stringResource(R.string.dismiss)) { onDismiss(p.id) }
                }
            }
        }
    }
}

/** The server's info, like the desktop app: welcome message, users, channels, age, website, version. */
@Composable
fun ServerInfoDialog(state: Session.UiState, onDismiss: () -> Unit, onPrivilegeKey: () -> Unit = {}) {
    val v = state.server
    val uri = LocalUriHandler.current
    TsDialog(
        onDismiss = onDismiss, title = state.serverName.ifEmpty { stringResource(R.string.info_title) }, icon = androidx.compose.material.icons.Icons.Rounded.Dns,
        subtitle = state.address,
        buttons = {
            PillButton(stringResource(R.string.close), PillKind.PRIMARY, onClick = onDismiss)
        },
    ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // The server's banner: a web address, or a picture in the server's own files (as channel banners)
                val bannerUrl = v["virtualserver_hostbanner_gfx_url"].orEmpty().trim()
                val banner: Any? = when {
                    bannerUrl.startsWith("https://", ignoreCase = true) -> bannerUrl
                    bannerUrl.startsWith("ts3image://", ignoreCase = true) ->
                        io.github.korppujauho.pocketts.proto.Pictures.channelPicture(bannerUrl)?.let { io.github.korppujauho.pocketts.TsFile.picture(state.serverKey, it) }
                    else -> null
                }
                if (banner != null) {
                    val link = v["virtualserver_hostbanner_url"].orEmpty().takeIf { it.startsWith("https://", ignoreCase = true) }
                    androidx.compose.foundation.Image(
                        rememberBannerPainter(banner, "The server's banner"), contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp).clip(TsShape.corner(10.dp))
                            .then(if (link != null) Modifier.clickable { uri.openUri(link) } else Modifier),
                    )
                }
                val welcome = v["virtualserver_welcomemessage"].orEmpty().trim()
                if (welcome.isNotEmpty()) InfoBox { Text(formatted(welcome, Ts.talking), color = Ts.text, fontSize = 14.sp) }
                val max = v["virtualserver_maxclients"]?.toIntOrNull() ?: 0
                val res = androidx.compose.ui.platform.LocalResources.current
                val stats = buildList {
                    add(res.getString(R.string.info_users) to if (max > 0) ltr("${state.clientCount} / $max") else "${state.clientCount}")
                    add(res.getString(R.string.info_channels) to "${state.channelCount}")
                    v["virtualserver_uptime"]?.toLongOrNull()?.let {
                        val since = v["received_at"]?.toLongOrNull()?.let { at -> System.currentTimeMillis() - at } ?: 0
                        add(res.getString(R.string.info_uptime) to span(res, it * 1000 + since))
                    }
                    v["virtualserver_created"]?.toLongOrNull()?.takeIf { it > 0 }?.let {
                        // The month it was made ("Oct 2025"), in the phone's language: short enough for its cell
                        val locale = res.configuration.locales[0]
                        val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMyyyy")
                        add(res.getString(R.string.info_created) to java.text.SimpleDateFormat(pattern, locale).format(java.util.Date(it * 1000)))
                    }
                }
                // The numbers side by side in one box, each over what it is
                Row(
                    Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min).clip(TsShape.corner(14.dp)).background(Pop.field)
                        .border(1.dp, Ts.groupBorder, TsShape.corner(14.dp)),
                ) {
                    stats.forEachIndexed { i, (k, value) ->
                        if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(Ts.hairline))
                        Column(
                            Modifier.weight(1f).semantics(mergeDescendants = true) {}.padding(horizontal = 4.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            Text(value, color = Ts.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, lineHeight = 18.sp)
                            Text(k, color = Ts.muted, fontSize = 11.5.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 1)
                        }
                    }
                }
                // What can be done: the server's website, and a privilege key from its admin
                val site = v["virtualserver_hostbutton_url"].orEmpty()
                val web = site.startsWith("http://") || site.startsWith("https://")
                ActionCard {
                    if (web) ActionRow(
                        androidx.compose.material.icons.Icons.Rounded.Public, v["virtualserver_hostbutton_tooltip"].orEmpty().ifEmpty { site }, true,
                        detail = site.takeIf { v["virtualserver_hostbutton_tooltip"].orEmpty().isNotEmpty() },
                        trailing = {
                            androidx.compose.material3.Icon(
                                androidx.compose.material.icons.Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = Ts.muted, modifier = Modifier.size(18.dp),
                            )
                        },
                    ) { uri.openUri(site) }
                    ActionRow(androidx.compose.material.icons.Icons.Rounded.Key, stringResource(R.string.key_button), !web, more = true, onClick = onPrivilegeKey)
                }
                val version = listOf(
                    v["virtualserver_version"].orEmpty().replace(Regex("""\s*\[Build:[^\]]*]""", RegexOption.IGNORE_CASE), ""),
                    v["virtualserver_platform"].orEmpty(),
                ).filter { it.isNotEmpty() }.joinToString(" • ")
                if (version.isNotEmpty()) Text(version, color = Ts.muted, fontSize = 12.sp)
            }
    }
}

/**
 * A channel's info (holding it in the list): its topic, who and how many are in it, its type, voice and password, and
 * its description (asked of the server when this opens). Join, and with the admin functions on, Edit (its settings)
 * and Arrange (the channel edit mode).
 */
@Composable
fun ChannelInfoDialog(
    ch: io.github.korppujauho.pocketts.proto.ServerModel.Channel,
    people: Int,
    here: Boolean,
    onJoin: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    onArrange: (() -> Unit)?,
    onDismiss: () -> Unit,
    onFiles: (() -> Unit)? = null,
    whispered: Boolean = false,
    onWhisper: (() -> Unit)? = null,
    onNewBelow: (() -> Unit)? = null,
) {
    // The description comes a moment after asking; empty after that, there's none
    var waited by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(ch.id) {
        kotlinx.coroutines.delay(2000)
        waited = true
    }
    val res = androidx.compose.ui.platform.LocalResources.current
    TsDialog(
        onDismiss = onDismiss, title = ch.displayName.ifEmpty { ch.name }, icon = androidx.compose.material.icons.Icons.Rounded.Forum,
        subtitle = ch.topic.trim().ifEmpty { null },
        buttons = {
            PillButton(stringResource(R.string.close), if (onJoin == null) PillKind.PRIMARY else PillKind.SECONDARY, onClick = onDismiss)
            if (onJoin != null) PillButton(stringResource(R.string.join), PillKind.PRIMARY, onClick = onJoin)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (here) Text(stringResource(R.string.channel_info_here), color = Ts.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            // What it is, in short chips: people, type, voice, talk power, password, default
            val kind = stringResource(
                when {
                    ch.permanent -> R.string.channel_kind_permanent
                    ch.semiPermanent -> R.string.channel_kind_semi
                    else -> R.string.channel_kind_temporary
                },
            )
            val voice = stringResource(if (ch.codec == 5) R.string.channel_codec_music else R.string.channel_codec_voice) + " · " +
                stringResource(R.string.channel_quality, ch.codecQuality)
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoChip(
                    if (ch.maxClients >= 0) ltr("$people / ${ch.maxClients}") else "$people",
                    androidx.compose.material.icons.Icons.Rounded.Person, stringResource(R.string.info_users),
                )
                InfoChip(kind)
                InfoChip(voice)
                if (ch.neededTalkPower > 0) InfoChip(stringResource(R.string.channel_info_talk_power) + ": ${ch.neededTalkPower}")
                if (ch.hasPassword) InfoChip(null, androidx.compose.material.icons.Icons.Rounded.Lock, stringResource(R.string.channel_password_subtitle))
                if (ch.isDefault) InfoChip(stringResource(R.string.channel_info_default))
            }
            // The description as it is, without a heading: the window is about this channel
            val description = ch.description.trim()
            InfoBox {
                when {
                    description.isNotEmpty() -> Text(formatted(description, Ts.talking), color = Ts.text, fontSize = 14.sp)
                    waited -> Text(stringResource(R.string.channel_info_no_description), color = Ts.faint, fontSize = 14.sp)
                    else -> Text(stringResource(R.string.channel_info_loading), color = Ts.faint, fontSize = 14.sp)
                }
            }
            // What can be done, one row each, as the Groups window's rows; the admin ones in a box of their own
            val actions = buildList<@Composable (Boolean) -> Unit> {
                if (onFiles != null) add { first -> ActionRow(androidx.compose.material.icons.Icons.Rounded.Folder, stringResource(R.string.files_title), first, more = true, onClick = onFiles) }
                if (onWhisper != null) add { first ->
                    // Everyone in it hears a whisper (not its sub-channels)
                    ActionRow(
                        androidx.compose.material.icons.Icons.Filled.Hearing,
                        stringResource(if (whispered) R.string.whisper_channel_off else R.string.whisper_channel), first,
                        tint = if (whispered) Ts.whisper else Ts.accent, onClick = onWhisper,
                    )
                }
                if (onNewBelow != null) add { first -> ActionRow(androidx.compose.material.icons.Icons.Rounded.Add, stringResource(R.string.channel_new_below), first, more = true, onClick = onNewBelow) }
            }
            if (actions.isNotEmpty()) ActionCard { actions.forEachIndexed { i, row -> row(i == 0) } }
            if (onEdit != null || onArrange != null) {
                Text(
                    stringResource(R.string.admin_row), color = Ts.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                )
                ActionCard {
                    if (onEdit != null) ActionRow(androidx.compose.material.icons.Icons.Rounded.Edit, stringResource(R.string.edit), true, more = true, onClick = onEdit)
                    if (onArrange != null) ActionRow(
                        androidx.compose.material.icons.Icons.Rounded.SwapVert, stringResource(R.string.channel_info_arrange), onEdit == null, more = true, onClick = onArrange,
                    )
                }
            }
        }
    }
}

/** A small fact about a channel: [text], an [icon], or both ([label]: what a screen reader says for an icon alone). */
@Composable
internal fun InfoChip(text: String?, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, label: String? = null) {
    Row(
        Modifier.clip(TsShape.pill).background(Pop.field).border(1.dp, Ts.groupBorder, TsShape.pill)
            .then(if (label != null) Modifier.semantics(mergeDescendants = true) { contentDescription = listOfNotNull(label, text).joinToString(": ") } else Modifier)
            .heightIn(min = 30.dp).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) androidx.compose.material3.Icon(icon, contentDescription = null, tint = Ts.muted, modifier = Modifier.size(14.dp))
        if (text != null) Text(text, color = Ts.text, fontSize = 13.sp)
    }
}

/** A box of action rows, as the Groups window's boxes. */
@Composable
internal fun ActionCard(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().clip(TsShape.corner(16.dp)).background(Pop.field).border(1.dp, Ts.groupBorder, TsShape.corner(16.dp)),
    content = content,
)

/**
 * One action: its icon, its name ([detail] under it), [trailing] at its end, and an arrow when it opens something of
 * its own ([more]).
 */
@Composable
internal fun ActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, first: Boolean, more: Boolean = false, tint: Color = Ts.accent,
    detail: String? = null, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit,
) {
    if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(Ts.hairline))
    Row(
        Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(start = 14.dp, end = 10.dp).heightIn(min = 50.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(28.dp).clip(TsShape.corner(8.dp)).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(text, color = Ts.text, fontSize = 15.sp)
            if (detail != null) Text(detail, color = Ts.muted, fontSize = 12.5.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        trailing?.invoke()
        if (more) androidx.compose.material3.Icon(
            androidx.compose.material.icons.Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Ts.muted, modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun InfoBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().clip(TsShape.corner(14.dp)).background(Pop.field).padding(horizontal = 14.dp, vertical = 10.dp)) {
        content()
    }
}

/** "5 minutes", "3 hours", "12 days", "4 months", "2 years", in the phone's language. */
fun span(res: android.content.res.Resources, ms: Long): String {
    fun n(id: Int, count: Long) = res.getQuantityString(id, count.toInt(), count.toInt())
    val min = maxOf(0, ms / 60000)
    if (min < 60) return n(R.plurals.span_minutes, min)
    val hours = min / 60
    if (hours < 24) return n(R.plurals.span_hours, hours)
    val days = hours / 24
    if (days < 60) return n(R.plurals.span_days, days)
    val months = (days / 30.44).toLong()
    if (months < 24) return n(R.plurals.span_months, months)
    return n(R.plurals.span_years, (days / 365.25).toLong())
}

/**
 * A TeamSpeak link opened (from a web page or another app): it connects only when the person says so. The server's
 * address and the channel are shown; a privilege key in the link (it gives that server's rights, such as admin) is
 * used only when ticked here.
 */
@Composable
fun LinkDialog(
    link: io.github.korppujauho.pocketts.proto.JoinLink,
    nickname: String,
    leaving: String?, // the server we're on now, when connected (it's left first)
    onConnect: (useKey: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var useKey by remember { mutableStateOf(false) }
    TsDialog(
        // An invite names its server: the name in the title, and the address below
        onDismiss = onDismiss, title = stringResource(R.string.link_title, link.serverName.ifEmpty { link.address }),
        icon = androidx.compose.material.icons.Icons.Rounded.Dns,
        subtitle = stringResource(if (link.serverName.isNotEmpty()) R.string.link_subtitle_invite else R.string.link_subtitle),
        buttons = {
            PillButton(stringResource(R.string.cancel), onClick = onDismiss)
            PillButton(stringResource(R.string.connect), PillKind.PRIMARY) { onConnect(useKey && link.token.isNotEmpty()) }
        },
    ) {
        PopCard {
            if (link.serverName.isNotEmpty()) InfoLine(stringResource(R.string.link_address), link.address)
            val channel = link.channelName.ifEmpty { link.channel.removePrefix("/").replace("/", " › ") }
            if (channel.isNotEmpty()) InfoLine(stringResource(R.string.link_channel), channel)
            InfoLine(stringResource(R.string.nickname), nickname)
            if (link.password.isNotEmpty()) InfoLine(stringResource(R.string.link_password), stringResource(R.string.link_password_given))
        }
        if (leaving != null) Text(stringResource(R.string.link_leaving, leaving), color = Ts.text, fontSize = 14.sp)
        if (link.token.isNotEmpty()) {
            CheckRow(stringResource(R.string.link_use_key), useKey) { useKey = it }
            Text(stringResource(R.string.link_use_key_desc), color = Ts.muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Ts.muted, fontSize = 14.sp, modifier = Modifier.padding(end = 12.dp))
        Text(value, color = Ts.text, fontSize = 14.sp, textAlign = TextAlign.End, modifier = Modifier.weight(1f), maxLines = 2)
    }
}

/** Using a privilege key the server's admin gave: pasted in, used once. */
@Composable
fun PrivilegeKeyDialog(onUse: (String) -> Unit, onDismiss: () -> Unit) {
    var key by remember { mutableStateOf("") }
    TsDialog(
        onDismiss = onDismiss, title = stringResource(R.string.key_title), icon = androidx.compose.material.icons.Icons.Rounded.Key,
        subtitle = stringResource(R.string.key_subtitle),
        buttons = {
            PillButton(stringResource(R.string.cancel), onClick = onDismiss)
            PillButton(stringResource(R.string.key_use), PillKind.PRIMARY, enabled = key.isNotBlank()) { onUse(key.trim()) }
        },
    ) {
        TsField(key, { key = it.take(200) }, stringResource(R.string.key_field), imeAction = androidx.compose.ui.text.input.ImeAction.Done)
        Text(stringResource(R.string.key_desc), color = Ts.muted, fontSize = 13.sp)
    }
}

/** The whisper list: everyone and every channel on it, each with a cross to take it off, and Clear for all. */
@Composable
fun WhisperListDialog(entries: List<Pair<String, () -> Unit>>, onClear: () -> Unit, onDismiss: () -> Unit) {
    TsDialog(
        onDismiss = onDismiss, title = stringResource(R.string.whisper_list_title), icon = androidx.compose.material.icons.Icons.Filled.Hearing,
        subtitle = stringResource(R.string.whisper_list_subtitle), tint = Ts.whisper,
        buttons = {
            PillButton(stringResource(R.string.whisper_clear), PillKind.DANGER_TEXT) { onClear(); onDismiss() }
            PillButton(stringResource(R.string.close), PillKind.PRIMARY, onClick = onDismiss)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((name, remove) in entries) {
                Row(
                    Modifier.fillMaxWidth().clip(TsShape.corner(14.dp)).background(Pop.field).padding(start = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, color = Ts.text, fontSize = 15.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Box(Modifier.size(44.dp).clickable(onClick = remove), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.Icon(
                            androidx.compose.material.icons.Icons.Rounded.Close, contentDescription = stringResource(R.string.whisper_remove),
                            tint = Ts.muted, modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
