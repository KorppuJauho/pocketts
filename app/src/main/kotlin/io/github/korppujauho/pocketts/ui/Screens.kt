// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import io.github.korppujauho.pocketts.R

/**
 * How far the round buttons' icons are turned (degrees, clockwise): while you share the camera with the screen
 * locked upright and hold the phone sideways, they turn to stay upright to you, as in a camera app. The buttons stay
 * where they are.
 */
val LocalIconTurn = androidx.compose.runtime.compositionLocalOf { 0f }

/** An icon kept upright to you (see [LocalIconTurn]). */
fun Modifier.upright(): Modifier = composed { rotate(LocalIconTurn.current) }

/**
 * Below this height (dp) the screen is short: a phone turned sideways, or a network radio's landscape screen. The
 * server screen, the connect screen and Settings then put their controls at the side or in one row instead of above,
 * so their contents keep most of the height.
 */
internal const val SHORT_SCREEN_DP = 480

@Composable
internal fun isShortScreen() = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < SHORT_SCREEN_DP

/**
 * WebTS's header: the logo and name on the left, an action on the right. Never smaller than Android's size
 * ([NotSmaller]). [atBottom]: at the screen's bottom, its line above it.
 */
@Composable
fun AppHeader(atBottom: Boolean = false, right: @Composable () -> Unit = {}) = NotSmaller {
    if (atBottom) HeaderLine()
    Row(
        Modifier.fillMaxWidth().height(44.dp).background(Ts.header).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The app icon's drawing (its middle part: the 108 dp canvas has room around it for launchers' shapes); a
        // light theme's has a dark headset
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(
                    if (Ts.light) io.github.korppujauho.pocketts.R.drawable.ic_logo_light else io.github.korppujauho.pocketts.R.drawable.ic_launcher_foreground,
                ),
                contentDescription = null, modifier = Modifier.requiredSize(58.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.app_name), color = Ts.bright, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
        right()
    }
    if (!atBottom) HeaderLine()
}

/**
 * Over a background picture, the header's colour goes on behind the phone's status bar (with the header [atBottom],
 * behind the navigation bar): else a strip of the clear picture is left between the header and the screen's edge.
 * Without a picture there's the page's plain colour, as ever. For the whole screen, before its insets' padding.
 */
@Composable
internal fun Modifier.headerBehindBars(atBottom: Boolean): Modifier {
    if (Ts.page.alpha == 1f) return this
    val color = Ts.header
    val insets = WindowInsets.safeDrawing
    return drawBehind {
        val bar = (if (atBottom) insets.getBottom(this) else insets.getTop(this)).toFloat()
        drawRect(color, Offset(0f, if (atBottom) size.height - bar else 0f), Size(size.width, bar))
    }
}

/** The line between the header and the rest. */
@Composable
internal fun HeaderLine() = Box(Modifier.fillMaxWidth().height(1.dp).background(Ts.hairline))

/** The settings gear in the header's corner. */
@Composable
fun SettingsGear(onClick: () -> Unit) {
    HeaderButton(Icons.Filled.Settings, stringResource(R.string.settings), onClick = onClick)
}

/** A small icon button for the header. */
@Composable
fun HeaderButton(icon: ImageVector, label: String, tint: Color = Ts.text, onClick: () -> Unit) {
    androidx.compose.material3.IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/**
 * A warning (a refused password, a share that couldn't start): on a background of its own, closed with its button
 * or by itself after a few seconds.
 */
@Composable
fun WarningBanner(text: String, onDismiss: () -> Unit, modifier: Modifier = Modifier, inset: androidx.compose.ui.unit.Dp = 15.dp) = Solid {
    // Solid over a background picture: the banner is over the screens, not the picture
    // Longer while a screen reader is on (as long as Android's own setting for that asks)
    val accessibility = androidx.compose.ui.platform.LocalAccessibilityManager.current
    androidx.compose.runtime.LaunchedEffect(text) {
        kotlinx.coroutines.delay(accessibility?.calculateRecommendedTimeoutMillis(6000, containsIcons = true, containsText = true, containsControls = true) ?: 6000)
        onDismiss()
    }
    val shape = TsShape.corner(10.dp)
    Row(
        modifier.fillMaxWidth().padding(horizontal = inset).shadow(8.dp, shape).clip(shape).background(Ts.errorBg)
            .border(1.dp, Ts.red.copy(alpha = 0.6f), shape).semantics { liveRegion = LiveRegionMode.Polite }
            .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = Ts.redText, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, color = Ts.errorText, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
        androidx.compose.material3.IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close), tint = Ts.errorText, modifier = Modifier.size(20.dp))
        }
    }
}

/** A round control button; red when [off] (read out as off, or on with [onOff]). */
@Composable
fun ControlButton(
    icon: ImageVector, label: String, off: Boolean = false, enabled: Boolean = true, onOff: Boolean = false,
    size: androidx.compose.ui.unit.Dp = 48.dp, tint: Color = Ts.text, onClick: () -> Unit,
) {
    val bg = if (off) Ts.redButton else Ts.button
    val state = if (off) stringResource(R.string.a11y_off) else if (onOff) stringResource(R.string.a11y_on) else null
    Box(
        Modifier.size(size).clip(TsShape.button).background(bg)
            .border(1.dp, if (off) Ts.redButton else Ts.buttonBorder, TsShape.button)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (state != null) Modifier.semantics { stateDescription = state } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = if (off) Ts.onFill else tint.copy(alpha = if (enabled) 1f else 0.4f), modifier = Modifier.upright())
    }
}

/**
 * Calls [onHold] with true while pressed, false when let go (push-to-talk). A screen reader (TalkBack) can't hold a
 * button down, so through it a tap starts and the next one stops.
 */
@Composable
fun Modifier.holdToTalk(
    held: Boolean, label: String, whisper: Boolean = false,
    // In place of the plain press and release (the movable button's own, which also moves it)
    touch: Modifier? = null,
    onHold: (Boolean) -> Unit,
): Modifier {
    val action = stringResource(
        if (whisper) (if (held) R.string.a11y_whisper_stop else R.string.a11y_whisper_start)
        else (if (held) R.string.a11y_talk_stop else R.string.a11y_talk_start)
    )
    return semantics {
        role = Role.Button
        contentDescription = label
        onClick(action) { onHold(!held); true }
    }.then(touch ?: Modifier.pressToTalk(onHold))
}

private fun Modifier.pressToTalk(onHold: (Boolean) -> Unit): Modifier = pointerInput(Unit) {
    detectTapGestures(onPress = {
        onHold(true)
        try {
            tryAwaitRelease()
        } finally {
            onHold(false)
        }
    })
}

/** WebTS's "Hold to talk" button (in the controls bar in push-to-talk mode). */
@Composable
fun PttButton(held: Boolean, size: androidx.compose.ui.unit.Dp = 48.dp, onHold: (Boolean) -> Unit) {
    val color = if (held) Ts.talking else Ts.text
    Box(
        Modifier.size(size).clip(TsShape.button).background(if (held) Ts.talking.copy(alpha = 0.2f) else Ts.button)
            .border(1.dp, if (held) Ts.talking else Ts.buttonBorder, TsShape.button).holdToTalk(held, stringResource(R.string.hold_to_talk), onHold = onHold),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = color, modifier = Modifier.upright())
    }
}

/** Hold to whisper (in the controls bar while the whisper list has someone): only the list hears you. */
@Composable
fun WhisperButton(held: Boolean, size: androidx.compose.ui.unit.Dp = 48.dp, onHold: (Boolean) -> Unit) {
    Box(
        Modifier.size(size).clip(TsShape.button).background(if (held) Ts.whisper.copy(alpha = 0.25f) else Ts.button)
            .border(1.dp, if (held) Ts.whisper else Ts.whisper.copy(alpha = 0.5f), TsShape.button)
            .holdToTalk(held, stringResource(R.string.hold_to_whisper), whisper = true, onHold = onHold),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.Hearing, contentDescription = null, tint = Ts.whisper, modifier = Modifier.upright())
    }
}

/**
 * Whispering, under the controls bar: who whispers to you now, and who your whisper list is (tap it to change the list,
 * the cross clears it). Nothing when neither.
 */
@Composable
fun WhisperStrip(incoming: () -> List<String>, list: List<String>, onList: () -> Unit, onClear: () -> Unit) {
    // [incoming] read here, so whispers coming and going redraw this strip only
    val whisperers = incoming()
    if (whisperers.isEmpty() && list.isEmpty()) return
    Column(
        Modifier.fillMaxWidth().clip(TsShape.corner(12.dp)).background(Ts.whisper.copy(alpha = 0.1f))
            .border(1.dp, Ts.whisper.copy(alpha = 0.35f), TsShape.corner(12.dp)),
    ) {
        for (name in whisperers) {
            Text(
                stringResource(R.string.whispering_to_you, name), color = Ts.whisper, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
        if (list.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onList), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Hearing, contentDescription = null, tint = Ts.whisper, modifier = Modifier.padding(start = 14.dp).size(18.dp))
                Text(
                    stringResource(R.string.whisper_list_line, list.joinToString(", ")), color = Ts.text, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 10.dp),
                )
                Box(Modifier.size(44.dp).clickable(role = Role.Button, onClick = onClear), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.whisper_clear), tint = Ts.muted, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/** The floating push-to-talk button: round, at the bottom right, bigger while held ([small]: over a full-screen stream). */
@Composable
fun FloatingPtt(held: Boolean, onHold: (Boolean) -> Unit, modifier: Modifier = Modifier, small: Boolean = false, touch: Modifier? = null) {
    val size = (if (small) 48.dp else 60.dp) + if (held) 6.dp else 0.dp
    Box(
        modifier.size(size).shadow(10.dp, TsShape.button).clip(TsShape.button)
            .background(if (held) Ts.talkHeld else Ts.talkButton)
            .border(1.dp, if (held) Ts.talking else Ts.talkButtonBorder, TsShape.button)
            .holdToTalk(held, stringResource(R.string.hold_to_talk), touch = touch, onHold = onHold),
        contentAlignment = Alignment.Center,
    ) {
        // The same icon as the push-to-talk button in the bar: the microphone there means muting
        Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = if (held) Ts.talkHeldIcon else Ts.text, modifier = Modifier.size(if (small) 22.dp else 28.dp).upright())
    }
}

/** The bar with the microphone, sound and share buttons (and "Hold to whisper" with a whisper list, "Hold to talk" in push-to-talk mode). */
@Composable
fun ControlsBar(
    micOff: Boolean, soundOff: Boolean, onMic: () -> Unit, onSound: () -> Unit,
    ptt: (@Composable () -> Unit)? = null,
    sharing: Boolean = false,
    onShare: (() -> Unit)? = null,
    whisper: (@Composable () -> Unit)? = null,
) = androidx.compose.runtime.CompositionLocalProvider(
    // Left to right in every language: push-to-talk stays at the right end, under a right thumb, also in Arabic and Persian
    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
) {
    Row(
        Modifier.fillMaxWidth().clip(TsShape.corner(12.dp)).background(Ts.card)
            .border(1.dp, Ts.hairline, TsShape.corner(12.dp)).padding(12.dp),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        ControlButton(if (micOff) Icons.Filled.MicOff else Icons.Filled.Mic, stringResource(R.string.microphone), off = micOff, onOff = true, onClick = onMic)
        ControlButton(
            if (soundOff) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
            stringResource(R.string.sound), off = soundOff, onOff = true, onClick = onSound,
        )
        if (onShare != null) {
            val shareState = stringResource(if (sharing) R.string.a11y_on else R.string.a11y_off)
            Box(
                Modifier.size(48.dp).clip(TsShape.button).background(if (sharing) Ts.share else Ts.button)
                    .border(1.dp, if (sharing) Ts.share else Ts.buttonBorder, TsShape.button).clickable(role = Role.Button, onClick = onShare)
                    .semantics { stateDescription = shareState },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.ScreenShare, contentDescription = stringResource(R.string.share), tint = if (sharing) Ts.onFill else Ts.text, modifier = Modifier.upright())
            }
        }
        whisper?.invoke()
        // Push-to-talk last: on the right, where a thumb reaches it most easily
        ptt?.invoke()
    }
}

/** A WebTS box: a header strip and the contents below it ([compact]: a lower strip, on a short screen). */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    header: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.clip(TsShape.corner(12.dp)).background(Ts.panel)
            .border(1.dp, Ts.hairline, TsShape.corner(12.dp)),
    ) {
        Row(
            Modifier.fillMaxWidth().background(Ts.card).padding(horizontal = if (compact) 12.dp else 16.dp, vertical = if (compact) 8.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            header()
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Ts.separator))
        content()
    }
}

@Composable
fun Loading(text: String) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = Ts.accent)
        Spacer(Modifier.height(16.dp))
        Text(text, color = Ts.muted, fontSize = 14.sp)
    }
}

@Composable
fun TsField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    password: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    singleLine: Boolean = true,
    readOnly: Boolean = false, // shows a choice made elsewhere (a list the caller opens), in the fields' look
    trailing: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = singleLine, readOnly = readOnly, trailingIcon = trailing,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = Ts.faint) } },
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboard, imeAction = imeAction),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Ts.card, unfocusedContainerColor = Ts.card,
            focusedBorderColor = Ts.accent, unfocusedBorderColor = Ts.line,
            focusedTextColor = Ts.bright, unfocusedTextColor = Ts.bright,
            focusedLabelColor = Ts.accent, unfocusedLabelColor = Ts.muted, cursorColor = Ts.accent,
        ),
        shape = TsShape.corner(12.dp),
        modifier = modifier.fillMaxWidth(),
    )
}

/** WebTS's blue main button. */
@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(TsShape.corner(8.dp)).background(if (enabled) Ts.accentFill else Ts.accentFill.copy(alpha = 0.4f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Ts.onFill.copy(alpha = if (enabled) 1f else 0.6f), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(TsShape.corner(6.dp)).background(Ts.card)
            .border(1.dp, Ts.boxBorder, TsShape.corner(6.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Ts.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

/** The server name in the panel header: tapping it opens the server info. */
@Composable
fun ServerName(name: String, onClick: () -> Unit) {
    Text(
        name, color = Ts.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.clickable(onClick = onClick),
    )
}
