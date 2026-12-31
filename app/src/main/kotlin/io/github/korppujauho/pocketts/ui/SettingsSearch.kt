// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts.ui

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.korppujauho.pocketts.R
import kotlinx.coroutines.delay

/*
 * Searching Settings: every setting's name and explanation, in the app's language, found from any tab. Picking one
 * opens its tab, scrolls to it and flashes it once.
 */

/** A setting that can be searched for: its [tab] (0 General … 4 Advanced), [title], and the explanation if it has one. */
data class SettingEntry(val tab: Int, @StringRes val title: Int, @StringRes val desc: Int? = null)

/**
 * Every setting, tab by tab, in the order the tabs show them. A new setting needs a line here; SettingsIndexTest
 * checks SettingsDialog.kt's settings are all in it. Some explanations are here only for searching: Settings no
 * longer shows them (the profile picture's, the push-to-talk buttons', muting during calls, keeping the screen on,
 * sound notifications, theme, size and buttons), but their words still find the setting.
 */
internal val SETTINGS_INDEX = listOf(
    // General
    SettingEntry(0, R.string.identities_title, R.string.identities_desc),
    SettingEntry(0, R.string.avatar_title, R.string.avatar_desc),
    SettingEntry(0, R.string.settings_section_talking),
    SettingEntry(0, R.string.general_floating_ptt, R.string.general_floating_ptt_desc),
    SettingEntry(0, R.string.general_overlay_ptt, R.string.general_overlay_ptt_desc),
    SettingEntry(0, R.string.talk_button, R.string.talk_button_desc),
    SettingEntry(0, R.string.general_headset_ptt, R.string.general_headset_ptt_desc),
    SettingEntry(0, R.string.settings_section_phone),
    SettingEntry(0, R.string.general_call_mute, R.string.general_call_mute_desc),
    SettingEntry(0, R.string.general_screen_on, R.string.general_screen_on_desc),
    SettingEntry(0, R.string.view_channels),
    SettingEntry(0, R.string.general_spacers, R.string.general_spacers_desc),
    SettingEntry(0, R.string.settings_section_updates),
    SettingEntry(0, R.string.general_updates, R.string.general_updates_desc),
    SettingEntry(0, R.string.settings_section_admin),
    SettingEntry(0, R.string.ui_admin, R.string.ui_admin_desc),
    SettingEntry(0, R.string.history_title, R.string.history_desc),
    // Playback
    SettingEntry(1, R.string.settings_section_voices),
    SettingEntry(1, R.string.play_as),
    SettingEntry(1, R.string.audio_in_use),
    SettingEntry(1, R.string.playback_headset, R.string.playback_headset_desc),
    SettingEntry(1, R.string.playback_voice_volume),
    SettingEntry(1, R.string.sound_notifications, R.string.playback_event_sounds_desc),
    SettingEntry(1, R.string.sound_pack_title, R.string.sound_pack_desc),
    SettingEntry(1, R.string.playback_sound_volume),
    // Capture
    SettingEntry(2, R.string.audio_microphone),
    SettingEntry(2, R.string.capture_mic_volume),
    SettingEntry(2, R.string.capture_activation),
    SettingEntry(2, R.string.capture_level),
    SettingEntry(2, R.string.capture_vad_level, R.string.capture_vad_level_desc),
    SettingEntry(2, R.string.capture_vad_delay),
    SettingEntry(2, R.string.capture_processing),
    SettingEntry(2, R.string.capture_noise),
    SettingEntry(2, R.string.capture_ai_noise, R.string.capture_ai_noise_desc),
    SettingEntry(2, R.string.capture_agc),
    // UI
    SettingEntry(3, R.string.settings_section_look),
    SettingEntry(3, R.string.ui_theme, R.string.ui_theme_desc),
    SettingEntry(3, R.string.ui_size, R.string.ui_size_desc),
    SettingEntry(3, R.string.background_title, R.string.background_desc),
    SettingEntry(3, R.string.ui_buttons, R.string.ui_buttons_desc),
    SettingEntry(3, R.string.ui_language),
    // Advanced
    SettingEntry(4, R.string.about_title, R.string.about_text),
    SettingEntry(4, R.string.debug_log_title),
    SettingEntry(4, R.string.debug_log, R.string.debug_log_desc),
    SettingEntry(4, R.string.passwords_title, R.string.passwords_desc),
    SettingEntry(4, R.string.relay_title, R.string.relay_desc),
    SettingEntry(4, R.string.relay_only),
)

/** The setting picked from the search ([title] as shown), to be scrolled to and flashed; [token] makes each pick new. */
data class SettingFocus(val title: String, val token: Int)

val LocalSettingFocus = compositionLocalOf<SettingFocus?> { null }

/**
 * The setting named [title]: when it's the one picked from the search, it's scrolled into view and flashes once, the
 * way a found match is marked.
 */
@Composable
fun Modifier.settingTarget(title: String?): Modifier {
    val focus = LocalSettingFocus.current
    if (title == null || focus?.title != title) return this
    val requester = remember { BringIntoViewRequester() }
    val glow = remember(focus.token) { Animatable(1f) }
    LaunchedEffect(focus.token) {
        delay(60) // the tab's settings laid out first
        requester.bringIntoView()
        glow.animateTo(0f, tween(1500))
    }
    val tint = Ts.search
    return bringIntoViewRequester(requester).clip(TsShape.corner(6.dp)).background(tint.copy(alpha = 0.4f * glow.value))
}

/** Settings' search field, in the title's place: focused with the keyboard, ✕ to close it. */
@Composable
fun SettingsSearchField(query: String, onQuery: (String) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = Ts.muted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            val hint = stringResource(R.string.settings_search)
            if (query.isEmpty()) Text(hint, color = Ts.faint, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            androidx.compose.foundation.text.BasicTextField(
                query, onQuery, singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Ts.bright, fontSize = 15.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Ts.accent),
                modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = hint },
            )
        }
        Icon(
            Icons.Filled.Close, contentDescription = stringResource(R.string.search_close), tint = Ts.muted,
            modifier = Modifier.clip(TsShape.corner(6.dp)).clickable(role = Role.Button, onClick = onClose).padding(4.dp),
        )
    }
}

/** The settings whose name or explanation holds [query], each with its tab's name; tapping one picks it. */
@Composable
fun SettingsResults(query: String, tabs: List<String>, onPick: (SettingEntry) -> Unit) {
    val res = androidx.compose.ui.platform.LocalResources.current
    val found = remember(query, res) {
        SETTINGS_INDEX.filter { e ->
            matchRanges(res.getString(e.title), query).isNotEmpty() ||
                (e.desc != null && matchRanges(res.getString(e.desc), query).isNotEmpty())
        }
    }
    if (found.isEmpty()) {
        Text(stringResource(R.string.settings_search_none), color = Ts.muted, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (e in found) {
            val title = stringResource(e.title)
            val desc = e.desc?.let { stringResource(it) }
            Column(
                Modifier.fillMaxWidth().clip(TsShape.corner(8.dp)).background(Ts.card)
                    .clickable(role = Role.Button) { onPick(e) }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(highlighted(title, query), color = Ts.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(tabs.getOrElse(e.tab) { "" }, color = Ts.muted, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
                }
                // The explanation when that's where it was found, so it's clear why the setting is listed
                if (desc != null && matchRanges(title, query).isEmpty()) {
                    Text(highlighted(desc, query), color = Ts.muted, fontSize = 12.5.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
