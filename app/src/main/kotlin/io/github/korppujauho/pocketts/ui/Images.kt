// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts.ui

import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import io.github.korppujauho.pocketts.SavedPictures
import io.github.korppujauho.pocketts.R
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import coil3.compose.AsyncImage
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.size.Precision
import io.github.korppujauho.pocketts.AppLog
import io.github.korppujauho.pocketts.TsFile
import io.github.korppujauho.pocketts.proto.LogPrivacy
import kotlinx.coroutines.delay
import io.github.korppujauho.pocketts.proto.ServerModel

/**
 * A person's picture as the TeamSpeak app shows it: their avatar on the server, else their myTeamSpeak picture, over
 * a grey default figure (which stays for people without one, or while it loads).
 */
@Composable
fun PersonAvatar(person: ServerModel.Client?, server: String, size: Int = 24, talking: Boolean = false, ring: Color = Ts.green) {
    val border = if (talking) Modifier.border(2.dp, ring, CircleShape) else Modifier
    Box(
        Modifier.size(size.dp).then(border).clip(CircleShape).background(Ts.avatar),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Icon(Icons.Filled.Person, contentDescription = null, tint = Ts.placeholder, modifier = Modifier.size((size * 0.95).dp))
        val model: Any? = person?.let {
            TsFile.avatar(server, it.uid, it.avatarName, it.avatar) ?: it.myTeamSpeakAvatar.ifEmpty { null }
        }
        if (model != null) {
            AsyncImage(model, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

/** TeamSpeak's built-in group icons (under 1000), drawn as WebTS does: shields by colour. */
private val BUILTIN = mapOf(100L to Color(0xFF22C55E), 200L to Color(0xFF3B82F6), 300L to Color(0xFFEF4444), 500L to Color(0xFF94A3B8), 600L to Color(0xFFEAB308))

/** An icon from the server (a group's, a channel's, a person's, the server's). */
@Composable
fun TsIcon(id: Long, server: String, size: Dp = 16.dp) {
    if (id <= 0) return
    if (id < 1000) {
        BUILTIN[id]?.let { Icon(Icons.Filled.Shield, contentDescription = null, tint = it, modifier = Modifier.size(size)) }
        return
    }
    val file = TsFile.icon(server, id) ?: return
    // One that can't be shown takes no room (no empty gap among a person's badges)
    var failed by remember(id, server) { mutableStateOf(false) }
    if (failed) return
    AsyncImage(file, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(size), onError = { failed = true })
}

/** How long to wait before asking a web picture again: a slow image host's first answer often times out. */
internal val WEB_RETRY_MS = longArrayOf(5_000, 15_000, 45_000)

/** Why a web picture failed, for the debug log: the kind of failure only (an error's text may hold the address). */
internal fun webFailure(t: Throwable): String = when (t) {
    is java.net.SocketTimeoutException, is java.io.InterruptedIOException -> "timed out"
    is java.net.UnknownHostException -> "no such host"
    is java.net.ConnectException -> "refused the connection"
    is coil3.network.HttpException -> "answered HTTP ${t.response.code}"
    else -> t.javaClass.simpleName
}

/**
 * A banner's painter, loaded at its own size. A web picture ([model] an address) that fails is asked again after
 * [waits], then left alone; each failure goes to the debug log as [what] (the host marked as a server's).
 */
@Composable
internal fun rememberBannerPainter(
    model: Any,
    what: String,
    imageLoader: coil3.ImageLoader = coil3.SingletonImageLoader.get(LocalContext.current),
    waits: LongArray = WEB_RETRY_MS,
): coil3.compose.AsyncImagePainter {
    val context = LocalContext.current
    var attempt by remember(model) { mutableIntStateOf(0) }
    // At its own size: loaded whole (not to the size it's drawn at, which waits for a drawing). Each try has to differ
    // from the one before (an equal request isn't loaded again), so a retry carries its number
    val request = remember(model, attempt) {
        ImageRequest.Builder(context).data(model).size(coil3.size.Size.ORIGINAL)
            .apply { if (attempt > 0) memoryCacheKeyExtra("try", attempt.toString()) }
            .build()
    }
    val painter = coil3.compose.rememberAsyncImagePainter(request, imageLoader)
    val state by painter.state.collectAsState()
    LaunchedEffect(state) {
        val error = state as? coil3.compose.AsyncImagePainter.State.Error ?: return@LaunchedEffect
        val url = model as? String ?: return@LaunchedEffect
        val host = runCatching { java.net.URI(url).host }.getOrNull()
        val wait = waits.getOrNull(attempt)
        AppLog.log(
            "$what from ${LogPrivacy.server(host)} couldn't be loaded (try ${attempt + 1}): ${webFailure(error.result.throwable)}" +
                if (wait != null) ", trying again in ${(wait + 999) / 1000} s" else ", given up",
        )
        if (wait == null) return@LaunchedEffect
        delay(wait)
        attempt++
    }
    return painter
}

/**
 * A picture on the whole screen: pinch to zoom, tap to close. The whole picture (up to 4096 px a side), not the
 * smaller one the chat shows, which [shown] (its memory cache key) shows until this one has loaded.
 */
@Composable
fun PictureViewer(model: Any, shown: MemoryCache.Key? = null, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val request = remember(model, shown) {
        ImageRequest.Builder(context).data(model).size(4096).precision(Precision.INEXACT).placeholderMemoryCacheKey(shown).build()
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(Color(0xF2000000))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 6f)
                        offset = if (scale == 1f) Offset.Zero else offset + pan
                    }
                }
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                request, contentDescription = null, contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y
                },
            )
            Row(Modifier.align(Alignment.TopEnd).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Save and share wait for the picture itself (it may still be downloading)
                val scope = rememberCoroutineScope()
                var busy by remember { mutableStateOf(false) }
                fun withPicture(done: String?, use: (SavedPictures.Picture) -> Unit) {
                    if (busy) return
                    busy = true
                    scope.launch {
                        val result = runCatching { withContext(Dispatchers.IO) { SavedPictures.load(context, model) } }
                        busy = false
                        val message = result.mapCatching { use(it); done }.getOrElse { resources.getString(R.string.picture_failed, it.message) }
                        if (message != null) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                }
                ViewerButton(Icons.Filled.Download, stringResource(R.string.picture_save), busy) {
                    withPicture(resources.getString(R.string.picture_saved, "Pictures/${SavedPictures.FOLDER}")) { SavedPictures.saveToGallery(context, it) }
                }
                ViewerButton(Icons.Filled.Share, stringResource(R.string.share), busy) {
                    withPicture(null) { SavedPictures.share(context, it) }
                }
                ViewerButton(Icons.Filled.Close, stringResource(R.string.close), false, onDismiss)
            }
        }
    }
}

@Composable
private fun ViewerButton(icon: ImageVector, description: String, busy: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(Color(0x66000000)).clickable(enabled = !busy, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = if (busy) Color(0x80FFFFFF) else Color.White, modifier = Modifier.size(24.dp))
    }
}
