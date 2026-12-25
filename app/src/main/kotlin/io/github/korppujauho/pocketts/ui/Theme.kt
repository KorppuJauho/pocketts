package io.github.korppujauho.pocketts.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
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
private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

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
    val search: Color = Color(0xFFFACC15), // what a search found, marked in a name (as browsers mark found text)
    val onSearch: Color = Color(0xFF1C1917), // the marked letters, dark on the yellow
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
     *
     * [show] is Settings › UI › Picture shows through, 0 - 1: at 0.5 (the default) the look is as it always was; less
     * darkens the gaps more and makes the boxes nearly solid, more lets the gaps show the picture nearly clear while
     * the boxes stay at least 60 % solid, so their text still reads over a busy picture.
     */
    fun overPicture(show: Float = 0.5f): TsColors {
        val s = show.coerceIn(0f, 1f)
        // Each surface at the default as before; towards Less a little more solid, towards More more see-through
        fun box(c: Color, at: Float) = c.copy(
            alpha = if (s <= 0.5f) lerp(minOf(1f, at + 0.1f), at, s * 2) else lerp(at, maxOf(0.6f, at - 0.2f), (s - 0.5f) * 2),
        )
        val gaps = if (s <= 0.5f) lerp(0.85f, 0.6f, s * 2) else lerp(0.6f, 0.3f, (s - 0.5f) * 2)
        return copy(
            // A light theme's text is dark: the picture is made lighter under it instead
            page = (if (light) Color.White else Color.Black).copy(alpha = gaps),
            header = box(header, 0.86f),
            panel = box(panel, 0.86f),
            card = box(card, 0.8f),
            button = box(button, 0.9f),
            input = box(input, 0.92f),
            lifted = box(lifted, 0.92f),
            avatar = box(avatar, 0.9f),
            errorBg = box(errorBg, 0.9f),
            separator = box(separator, 0.85f),
        )
    }

    companion object {
        /** Today's look, WebTS's colours: the default. */
        val Dark = TsColors()

        /**
         * Light: the same screens in light greys and white. The colours that mean something (talking, muted, you,
         * whispering, sharing) keep their meaning, a shade darker, so they still read on white.
         */
        val Light = TsColors(
            page = Color(0xFFF2F3F5), header = Color(0xFFFFFFFF), panel = Color(0xFFFFFFFF), card = Color(0xFFEBEDF0),
            button = Color(0xFFFFFFFF), buttonBorder = Color(0x26000000), hairline = Color(0x12000000), row = Color(0x06000000),
            input = Color(0xFFEBEDF0), subtle = Color(0x05000000), groupBorder = Color(0x14000000), line = Color(0x17000000),
            boxBorder = Color(0x24000000), selected = Color(0x14000000), pill = Color(0x0F000000), separator = Color(0xFFE1E3E6),
            lifted = Color(0xFFE3E8F0), avatar = Color(0xFFD5D8DD),
            text = Color(0xFF2E3338), title = Color(0xFF060607), bright = Color(0xFF060607), username = Color(0xFF313338),
            muted = Color(0xFF5C5E66), faint = Color(0xFF5E6470), event = Color(0xFF5C5E66), spacer = Color(0xFF4E5058),
            spacerRepeat = Color(0xFF63656E), spacerLine = Color(0x806D6F78), tab = Color(0xFF5C5E66), placeholder = Color(0xFF63656E),
            onFill = Color.White, typed = Color(0xFF060607), redText = Color(0xFFC62828), errorBg = Color(0xFFFDECEC), errorText = Color(0xFF8A1C1C),
            brand = Color(0xFF0369A1), accent = Color(0xFF1D4ED8), accentFill = Color(0xFF2563EB), talking = Color(0xFF0369A1),
            sender = Color(0xFF1D4ED8), red = Color(0xFFDC2626), redButton = Color(0xFFDA373C), green = Color(0xFF15803D),
            amber = Color(0xFF92400E), lit = Color(0xFF92400E), afk = Color(0xFF854D0E), afkBg = Color(0x29EAB308), afkBorder = Color(0x66CA8A04),
            you = Color(0xFF9333EA), youBorder = Color(0xFFA855F7), whisper = Color(0xFF92400E), meterOff = Color(0xFF94A3B8),
            talkButton = Color(0xE6FFFFFF), talkButtonBorder = Color(0x33000000), talkHeld = Color(0xEB0E7490), talkHeldIcon = Color.White,
            share = Color(0xFF15803D), shareText = Color(0xFF166534), watch = Color(0xFF15803D),
            pop = PopColors(top = Color(0xFFFFFFFF), bottom = Color(0xFFF7F8FA), edge = Color(0x1F000000), field = Color(0x0A000000), handle = Color(0x40000000)),
            light = true,
        )

        /** The colours of the theme chosen in Settings › UI ([VoiceSettings.theme]); Automatic follows the phone's dark mode. */
        fun of(theme: String, phoneDark: Boolean): TsColors = when (theme) {
            THEME_LIGHT -> Light
            THEME_AUTO -> if (phoneDark) Dark else Light
            else -> Dark
        }

        const val THEME_DARK = "dark"
        const val THEME_LIGHT = "light"
        const val THEME_AUTO = "auto"
    }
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

/** The theme's colours without the background picture's see-through ([TsColors.overPicture]): for popups. */
val LocalSolidColors = staticCompositionLocalOf { TsColors() }

/**
 * [content] in the theme's solid colours. Popups and windows (Settings, the file browser, menus) sit over the screens,
 * not over the picture: see-through, they'd show the screens' clutter behind them.
 */
@Composable
fun Solid(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalTsColors provides LocalSolidColors.current, content = content)

/** Settings › UI › Size, as [PocketTsTheme] was given it (1 = Android's own size). */
val LocalUiScale = staticCompositionLocalOf { 1f }

/**
 * What's drawn in [content] doesn't get smaller than Android's own size when Settings › UI › Size is below 100 %; it
 * still grows above it. For the header: its buttons are small already, and tapped often.
 */
@Composable
fun NotSmaller(content: @Composable () -> Unit) {
    val scale = LocalUiScale.current
    if (scale >= 1f) {
        content()
    } else {
        val d = androidx.compose.ui.platform.LocalDensity.current
        CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density / scale, d.fontScale),
            content = content,
        )
    }
}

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
    /** The person's background picture, when there is one: it's drawn behind the screens, under [colors]' page.
     *  It arrives decoded (an [androidx.compose.ui.graphics.ImageBitmap]), not as a file: the screens draw what they
     *  were given, so a new picture shows at once, with no image loader's caches in between. */
    picture: androidx.compose.ui.graphics.ImageBitmap? = null,
    /** The colours popups use ([Solid]): [colors] without the picture's see-through. */
    solid: TsColors = colors,
    /** Settings › UI › Size: everything drawn this much larger or smaller (1 = as Android has it), text and spacing together. */
    scale: Float = 1f,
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
    // The size: every dp and sp is so many pixels more or fewer. The screen's size in dp changes the other way, so
    // what's laid out by the screen's size (a short screen, a stream's window) still fits it
    val density = androidx.compose.ui.platform.LocalDensity.current
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val scaled = if (scale == 1f) null else remember(density, configuration, scale) {
        androidx.compose.ui.unit.Density(density.density * scale, density.fontScale) to
            android.content.res.Configuration(configuration).apply {
                screenWidthDp = (configuration.screenWidthDp / scale).toInt()
                screenHeightDp = (configuration.screenHeightDp / scale).toInt()
                smallestScreenWidthDp = (configuration.smallestScreenWidthDp / scale).toInt()
                densityDpi = (configuration.densityDpi * scale).toInt()
            }
    }
    CompositionLocalProvider(
        LocalTsColors provides colors, LocalSolidColors provides solid, LocalTsShapes provides shapes, LocalUiScale provides scale,
        androidx.compose.ui.platform.LocalDensity provides (scaled?.first ?: density),
        androidx.compose.ui.platform.LocalConfiguration provides (scaled?.second ?: configuration),
    ) {
        MaterialTheme(colorScheme = scheme) {
            // One place for the content, with a picture or without: in two, a picture chosen or removed would make every
            // screen anew, closing Settings where it was just chosen
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                // The picture fills the screen (cropped, not stretched); the page's colour darkens it, so the text in
                // the gaps and on the see-through boxes reads
                if (picture != null) androidx.compose.foundation.Image(
                    picture, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Surface(Modifier.fillMaxSize(), color = colors.page, content = content)
            }
        }
    }
}
