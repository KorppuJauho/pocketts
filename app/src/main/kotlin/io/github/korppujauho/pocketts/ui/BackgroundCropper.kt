package io.github.korppujauho.pocketts.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.korppujauho.pocketts.R
import io.github.korppujauho.pocketts.Wallpaper
import kotlin.math.roundToInt

/**
 * Choosing the part of a picture that the screens show (Settings › UI): a frame of the phone screen's shape over the
 * picture, dragged to move the picture under it and pinched to zoom. The part inside the frame is what every screen
 * gets as its background.
 */
@Composable
fun BackgroundCropper(
    picture: android.graphics.Bitmap,
    /** The frame's shape: the screen's width against its height, as it is now. */
    aspect: Float,
    onCancel: () -> Unit,
    /** The chosen part, made into a picture of its own. */
    onUse: (android.graphics.Bitmap) -> Unit,
) {
    val image = remember(picture) { picture.asImageBitmap() }
    val imageW = picture.width.toFloat()
    val imageH = picture.height.toFloat()
    // Kept out here: the buttons under the frame need them when the part is used
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var frame by remember { mutableStateOf(Size.Zero) }
    var covering by remember { mutableFloatStateOf(1f) }

    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(Color(0xF2101214))
                .windowInsetsPadding(WindowInsets.safeDrawing).padding(14.dp)
        ) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.background_place_title), color = Ts.bright,
                    fontWeight = FontWeight.SemiBold, fontSize = 18.sp,
                )
                Desc(stringResource(R.string.background_place_desc))
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    val density = LocalDensity.current
                    val roomW = with(density) { maxWidth.toPx() }
                    val roomH = with(density) { maxHeight.toPx() }
                    // The frame is as big as the room allows, in the screen's shape
                    val frameW = when {
                        roomW <= 0f || roomH <= 0f || aspect <= 0f -> 0f
                        roomW / roomH > aspect -> roomH * aspect
                        else -> roomW
                    }
                    val frameH = frameW / aspect
                    // The size at which the picture just covers the frame: scale 1 is that, and zooming goes past it
                    val justCovers = if (imageW <= 0f || imageH <= 0f) 1f else maxOf(frameW / imageW, frameH / imageH)
                    SideEffect {
                        frame = Size(frameW, frameH)
                        covering = justCovers
                    }
                    if (frameW > 0f && frameH > 0f) {
                        val scale = justCovers * zoom
                        Box(
                            Modifier.size(with(density) { frameW.toDp() }, with(density) { frameH.toDp() })
                                .clipToBounds()
                                .border(1.dp, Ts.boxBorder)
                                .pointerInput(justCovers) {
                                    detectTransformGestures { _, pan, gestureZoom, _ ->
                                        val next = (zoom * gestureZoom).coerceIn(1f, 4f)
                                        val s = justCovers * next
                                        // As far as it can be moved without leaving a gap in the frame
                                        val roomX = ((imageW * s - frameW) / 2).coerceAtLeast(0f)
                                        val roomY = ((imageH * s - frameH) / 2).coerceAtLeast(0f)
                                        zoom = next
                                        offset = Offset(
                                            (offset.x + pan.x).coerceIn(-roomX, roomX),
                                            (offset.y + pan.y).coerceIn(-roomY, roomY),
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                image, contentDescription = null,
                                modifier = Modifier
                                    .size(with(density) { (imageW * scale).toDp() }, with(density) { (imageH * scale).toDp() })
                                    .graphicsLayer {
                                        translationX = offset.x
                                        translationY = offset.y
                                    },
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton(stringResource(R.string.cancel), Modifier.weight(1f), onClick = onCancel)
                    PrimaryButton(stringResource(R.string.background_use), modifier = Modifier.weight(1f)) {
                        val crop = Wallpaper.crop(
                            picture.width, picture.height, frame.width, frame.height, covering * zoom, offset.x, offset.y,
                        )
                        onUse(
                            Wallpaper.cut(
                                picture, crop,
                                crop.width.roundToInt().coerceAtLeast(1), crop.height.roundToInt().coerceAtLeast(1),
                            )
                        )
                    }
                }
            }
        }
    }
}
