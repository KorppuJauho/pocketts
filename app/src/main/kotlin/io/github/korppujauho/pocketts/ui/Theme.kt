package io.github.korppujauho.pocketts.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale

/**
 * The app's colours, one set per theme. The defaults are WebTS's, so the app looks like the web client. Screens take
 * every colour from here (as [Ts] and [Pop]), so that another set changes the whole look. Video and pictures keep
 * their own black and white, since they aren't part of the look.
 */
@Immutable
data class TsColors(
    val page: Color = Color(0xFF121212),
    val header: Color = Color(0xFF1A1B1E),
    val panel: Color = Color(0xFF2B2D31), // the channel tree's and the chat's boxes
    val card: Color = Color(0xFF1E1F22), // controls bar, channel boxes, panel headers
    val button: Color = Color(0xFF2B2D31),
    val buttonBorder: Color = Color(0x1AFFFFFF),
    val hairline: Color = Color(0x0DFFFFFF),
    val row: Color = Color(0x08FFFFFF),
    val input: Color = Color(0xFF383A40),
    val subtle: Color = Color(0x05FFFFFF), // the faintest box and edge
    val groupBorder: Color = Color(0x0AFFFFFF), // the edge of a group of rows, in popups and settings
    val line: Color = Color(0x14FFFFFF), // dividers and quiet borders
    val boxBorder: Color = Color(0x1FFFFFFF), // a box that can be held or tapped
    val selected: Color = Color(0x12FFFFFF), // the chosen tab
    val pill: Color = Color(0x0FFFFFFF), // a button that isn't the main one
    val separator: Color = Color(0xFF111214), // the dark line under headers, and a level meter's track
    val lifted: Color = Color(0xFF2A2C31), // a channel being moved
    val avatar: Color = Color(0xFF3F4147), // behind someone without a picture

    val text: Color = Color(0xFFDBDEE1),
    val title: Color = Color(0xFFF2F3F5),
    val bright: Color = Color(0xFFF8FAFC),
    val username: Color = Color(0xFFCBD5E1),
    // Lighter than WebTS's: small text needs at least 4.5 : 1 against the panels and popups to read easily
    val muted: Color = Color(0xFF9AA1AA),
    val faint: Color = Color(0xFF929CAE),
    val event: Color = Color(0xFF949BA4),
    val spacer: Color = Color(0xFFCBD5E1),
    val spacerRepeat: Color = Color(0xFF94A3B8),
    val spacerLine: Color = Color(0x7394A3B8),
    val tab: Color = Color(0xFF94A3B8), // a tab that isn't chosen
    val placeholder: Color = Color(0xFF8E9297), // a text box's hint, and the figure of someone without a picture
    val onFill: Color = Color.White, // text and icons on a filled button
    val typed: Color = Color.White, // what's typed in the chat
    val redText: Color = Color(0xFFF87171), // delete, stop, and errors in text
    val errorBg: Color = Color(0xFF3A1D20),
    val errorText: Color = Color(0xFFFECACA),

    val brand: Color = Color(0xFF00A8FC),
    val accent: Color = Color(0xFF3B82F6),
    val accentFill: Color = Color(0xFF2563EB), // filled buttons: dark enough for their white text to read easily
    val talking: Color = Color(0xFF38BDF8),
    val sender: Color = Color(0xFF93C5FD),
    val red: Color = Color(0xFFEF4444),
    val redButton: Color = Color(0xFFDA373C),
    val green: Color = Color(0xFF22C55E),
    val amber: Color = Color(0xFFF59E0B),
    val lit: Color = Color(0xFFFBBF24), // a camera's light, or its turning, switched on
    val afk: Color = Color(0xFFFDE047),
    val afkBg: Color = Color(0x33EAB308),
    val afkBorder: Color = Color(0x4DEAB308),
    val you: Color = Color(0xFFC084FC),
    val youBorder: Color = Color(0xFFA855F7),
    val whisper: Color = Color(0xFFF59E0B), // whispering: the hold button, the list, and who whispers
    val meterOff: Color = Color(0xFF64748B), // a level meter below the voice activation level

    val talkButton: Color = Color(0xC71E1F22), // the round hold-to-talk button
    val talkButtonBorder: Color = Color(0x24FFFFFF),
    val talkHeld: Color = Color(0xEB0E7490),
    val talkHeldIcon: Color = Color(0xFFE0F2FE),
    val share: Color = Color(0xFF23A559), // sharing a screen or a camera
    val shareText: Color = Color(0xFF4ADE80),
    val watch: Color = Color(0xFF15803D), // dark enough for WATCH's white letters

    val pop: PopColors = PopColors(),
    /** A light theme: Android's own parts (switches, text boxes) and the status bar's icons are drawn for it. */
    val light: Boolean = false,
) {
    /**
     * The same colours with a background picture behind them (Settings › UI). The page becomes the black that darkens
     * the picture, so every gap between the boxes shows it quietly; the boxes keep most of their own colour, a little
     * see-through, so the picture shows through them too and their text still reads easily.
     */
    fun overPicture(): TsColors = copy(
        page = Color.Black.copy(alpha = 0.6f),
        header = header.copy(alpha = 0.86f),
        panel = panel.copy(alpha = 0.86f),
        card = card.copy(alpha = 0.8f),
        button = button.copy(alpha = 0.9f),
        input = input.copy(alpha = 0.92f),
        lifted = lifted.copy(alpha = 0.92f),
        avatar = avatar.copy(alpha = 0.9f),
        errorBg = errorBg.copy(alpha = 0.9f),
        separator = separator.copy(alpha = 0.85f),
    )
}

/**
 * The app's shapes, one set per theme: its corners, its round buttons and its pills. The screens are drawn with
 * today's corner sizes, and a theme turns each into its own ([radius]: square corners turn them all to 0); today's
 * theme keeps them as they are.
 */
@Immutable
class TsShapes(
    private val radius: (androidx.compose.ui.unit.Dp) -> androidx.compose.ui.unit.Dp = { it },
    /** Round controls: the microphone, sound, talk, whisper and share buttons. Pictures of people stay round. */
    val button: androidx.compose.ui.graphics.Shape = androidx.compose.foundation.shape.CircleShape,
    /** Ends fully rounded: pill buttons and labels. */
    val pill: androidx.compose.ui.graphics.Shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
) {
    private val made = HashMap<androidx.compose.ui.unit.Dp, androidx.compose.ui.graphics.Shape>()

    /** The corners the screens draw as [radius], in this theme. */
    fun corner(radius: androidx.compose.ui.unit.Dp): androidx.compose.ui.graphics.Shape =
        made.getOrPut(radius) { androidx.compose.foundation.shape.RoundedCornerShape(this.radius(radius)) }

    /** Only the top corners as [radius] (a sheet rising from the bottom), in this theme. */
    fun top(radius: androidx.compose.ui.unit.Dp): androidx.compose.ui.graphics.Shape =
        androidx.compose.foundation.shape.RoundedCornerShape(topStart = this.radius(radius), topEnd = this.radius(radius))
}

val LocalTsShapes = staticCompositionLocalOf { TsShapes() }

/** The current theme's shapes. */
val TsShape: TsShapes
    @Composable @ReadOnlyComposable get() = LocalTsShapes.current

/** The popups' own colours: a card a little lighter than the page, fading down, with a faint edge. */
@Immutable
data class PopColors(
    val top: Color = Color(0xFF31333A),
    val bottom: Color = Color(0xFF24252A),
    val edge: Color = Color(0x1AFFFFFF),
    val field: Color = Color(0x0DFFFFFF), // boxes inside a popup
    val handle: Color = Color(0x40FFFFFF),
) {
    val background = Brush.verticalGradient(listOf(top, bottom))
}

val LocalTsColors = staticCompositionLocalOf { TsColors() }

/** The current theme's colours. */
val Ts: TsColors
    @Composable @ReadOnlyComposable get() = LocalTsColors.current

/** The current theme's popup colours. */
val Pop: PopColors
    @Composable @ReadOnlyComposable get() = LocalTsColors.current.pop

@Composable
fun PocketTsTheme(
    colors: TsColors = TsColors(),
    shapes: TsShapes = TsShapes(),
    /** The person's background picture, when there is one: it's drawn behind the screens, under [colors]' page. */
    picture: io.github.korppujauho.pocketts.Wallpaper.Background? = null,
    content: @Composable () -> Unit,
) {
    val base = if (colors.light) androidx.compose.material3.lightColorScheme() else darkColorScheme()
    val scheme = base.copy(
        primary = colors.accent,
        onPrimary = colors.onFill,
        secondary = colors.talking,
        background = colors.page,
        onBackground = colors.text,
        surface = colors.panel,
        onSurface = colors.text,
        surfaceVariant = colors.card,
        onSurfaceVariant = colors.muted,
        surfaceContainerHigh = colors.panel,
        surfaceContainer = colors.card,
        outline = colors.buttonBorder,
        error = colors.red,
    )
    // The window under the app (seen before it draws) and the status and navigation bars' icons follow the theme
    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) androidx.compose.runtime.SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        // A picture is under the colours, which are see-through for it: under them is black, so nothing flashes white
        window.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable((if (picture != null) Color.Black else colors.page).toArgb())
        )
        androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = colors.light
            isAppearanceLightNavigationBars = colors.light
        }
    }
    CompositionLocalProvider(LocalTsColors provides colors, LocalTsShapes provides shapes) {
        MaterialTheme(colorScheme = scheme) {
            // Every picture is the same file, so Coil's caches are left out: the one that was there before would show
            val request = androidx.compose.runtime.remember(picture) {
                picture?.let {
                    coil3.request.ImageRequest.Builder(view.context)
                        .data(it.file)
                        .memoryCachePolicy(coil3.request.CachePolicy.DISABLED)
                        .diskCachePolicy(coil3.request.CachePolicy.DISABLED)
                        .build()
                }
            }
            if (request == null) {
                Surface(Modifier.fillMaxSize(), color = colors.page, content = content)
            } else {
                // The picture fills the screen (cropped, not stretched); the page's colour darkens it, so the text in
                // the gaps and on the see-through boxes reads
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                    coil3.compose.AsyncImage(
                        request, contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(Modifier.fillMaxSize(), color = colors.page, content = content)
                }
            }
        }
    }
}
