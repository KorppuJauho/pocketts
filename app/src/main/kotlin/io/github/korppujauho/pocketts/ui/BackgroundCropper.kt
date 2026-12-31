// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.korppujauho.pocketts.R
import io.github.korppujauho.pocketts.Wallpaper
import kotlin.math.roundToInt

/**
 * Choosing the part of a picture that the screens show (Settings › UI), as image croppers do it: the picture is
 * shown whole, and a frame over it is dragged and pulled by its corners; the part outside the frame is dimmed out,
 * so it's clear what the screens get. The frame keeps the screen's shape.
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
    // The picture as shown, and the frame over it, both in the picture's shown pixels
    var shown by remember { mutableStateOf(Size.Zero) }
    var frame by remember { mutableStateOf<android.graphics.RectF?>(null) }

    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // The dialog's own, not the screen's under it: a dialog is drawn in the phone's density, and Settings › UI ›
        // Size changes the screen's. With the screen's here, the frame was measured smaller or larger than the picture
        val density = LocalDensity.current
        // Always dark, as a photo editor is, in any theme: the picture stands out, and the words read on the dark
        androidx.compose.runtime.CompositionLocalProvider(LocalTsColors provides TsColors.Dark) {
        Box(Modifier.fillMaxSize().background(Color(0xF2101214)).windowInsetsPadding(WindowInsets.safeDrawing).padding(14.dp)) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.background_place_title), color = Ts.bright,
                    fontWeight = FontWeight.SemiBold, fontSize = 18.sp,
                )
                Desc(stringResource(R.string.background_place_desc))
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    val roomW = with(density) { maxWidth.toPx() }
                    val roomH = with(density) { maxHeight.toPx() }
                    // The picture whole, as big as the room allows
                    val scale = if (picture.width <= 0 || picture.height <= 0 || roomW <= 0f || roomH <= 0f) 1f
                    else minOf(roomW / picture.width, roomH / picture.height)
                    val dispW = picture.width * scale
                    val dispH = picture.height * scale
                    SideEffect {
                        shown = Size(dispW, dispH)
                    }
                    // A new size (the screen turned): the frame back to the middle, in the screen's shape
                    LaunchedEffect(shown) {
                        val w = if (aspect <= 0f || dispH <= 0f) dispW else (dispH * aspect).coerceAtMost(dispW)
                        val h = if (aspect <= 0f || dispW <= 0f) dispH else (dispW / aspect).coerceAtMost(dispH)
                        frame = android.graphics.RectF((dispW - w) / 2, (dispH - h) / 2, (dispW + w) / 2, (dispH + h) / 2)
                    }

                    if (dispW > 0f && dispH > 0f) {
                        val minSide = (minOf(dispW, dispH) * 0.2f).coerceAtLeast(64f)
                        Box(
                            Modifier.size(with(density) { dispW.toDp() }, with(density) { dispH.toDp() })
                                .pointerInput(dispW, dispH, minSide) {
                                    detectDragGestures { change, drag ->
                                        change.consume()
                                        frame = moved(frame, drag.x, drag.y, dispW, dispH)
                                    }
                                },
                        ) {
                            Image(image, contentDescription = null, modifier = Modifier.fillMaxSize())
                            val r = frame
                            if (r != null) {
                                Canvas(Modifier.fillMaxSize()) {
                                    // The part outside the frame is dimmed out, so what's kept is clear
                                    val g = androidx.compose.ui.geometry.Rect(r.left, r.top, r.right, r.bottom)
                                    // Four bands around it, not a path with a hole: Android 10's drawing filled the hole too
                                    val shade = Color(0x96000000)
                                    drawRect(shade, Offset.Zero, androidx.compose.ui.geometry.Size(dispW, g.top))
                                    drawRect(shade, Offset(0f, g.bottom), androidx.compose.ui.geometry.Size(dispW, dispH - g.bottom))
                                    drawRect(shade, Offset(0f, g.top), androidx.compose.ui.geometry.Size(g.left, g.height))
                                    drawRect(shade, Offset(g.right, g.top), androidx.compose.ui.geometry.Size(dispW - g.right, g.height))
                                    drawRect(
                                        Color.White,
                                        topLeft = Offset(g.left, g.top),
                                        size = androidx.compose.ui.geometry.Size(g.width, g.height),
                                        style = Stroke(2.dp.toPx()),
                                    )
                                    // Thirds' guide lines, as image croppers draw them
                                    for (third in 1..2) {
                                        drawLine(Color(0x66FFFFFF), Offset(g.left + g.width * third / 3, g.top), Offset(g.left + g.width * third / 3, g.bottom), 1.dp.toPx())
                                        drawLine(Color(0x66FFFFFF), Offset(g.left, g.top + g.height * third / 3), Offset(g.right, g.top + g.height * third / 3), 1.dp.toPx())
                                    }
                                }
                                // A corner to pull in each corner of the frame; the shape stays the screen's
                                val handle = with(density) { 22.dp.toPx() }
                                for (corner in Corners.entries) {
                                    val at = when (corner) {
                                        Corners.TopLeft -> Offset(r.left, r.top)
                                        Corners.TopRight -> Offset(r.right, r.top)
                                        Corners.BottomLeft -> Offset(r.left, r.bottom)
                                        Corners.BottomRight -> Offset(r.right, r.bottom)
                                    }
                                    Box(
                                        Modifier
                                            .offset {
                                                IntOffset((at.x - handle / 2).roundToInt(), (at.y - handle / 2).roundToInt())
                                            }
                                            .size(with(density) { handle.toDp() })
                                            .pointerInput(corner, dispW, dispH, minSide, aspect) {
                                                detectDragGestures { change, drag ->
                                                    change.consume()
                                                    frame = resized(frame, corner, drag.x, drag.y, dispW, dispH, aspect, minSide)
                                                }
                                            },
                                    ) {
                                        Canvas(Modifier.fillMaxSize()) { drawRect(Color.White, alpha = 0.9f) }
                                    }
                                }
                            }
                        }
                    }
                }
                // Both buttons as tall as each other
                Row(
                    Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SecondaryButton(stringResource(R.string.cancel), Modifier.weight(1f).fillMaxHeight(), onClick = onCancel)
                    PrimaryButton(stringResource(R.string.background_use), modifier = Modifier.weight(1f).fillMaxHeight()) {
                        val r = frame
                        if (r != null && shown.width > 0f && shown.height > 0f) {
                            val crop = Wallpaper.cropFromDisplay(
                                picture.width, picture.height, shown.width, shown.height, r.left, r.top, r.width(), r.height(),
                            )
                            // Kept no bigger than the screen can show: a small screen needn't store (or hold) more
                            val (w, h) = Wallpaper.fitted(crop.width.roundToInt(), crop.height.roundToInt(), Wallpaper.screenSide())
                            onUse(Wallpaper.cut(picture, crop, w, h))
                        }
                    }
                }
            }
        }
        }
    }
}

/** The frame's corners: each one pulled, the one across stays put. */
private enum class Corners { TopLeft, TopRight, BottomLeft, BottomRight }

/** [frame] moved by [dx] and [dy], held inside the picture of [dispW] × [dispH]. */
private fun moved(frame: android.graphics.RectF?, dx: Float, dy: Float, dispW: Float, dispH: Float): android.graphics.RectF? {
    val r = frame ?: return null
    val left = (r.left + dx).coerceIn(0f, (dispW - r.width()).coerceAtLeast(0f))
    val top = (r.top + dy).coerceIn(0f, (dispH - r.height()).coerceAtLeast(0f))
    return android.graphics.RectF(left, top, left + r.width(), top + r.height())
}

/**
 * [frame]'s [corner] pulled by [dx] and [dy]: the frame grows or shrinks, keeping [aspect] (the screen's shape) and
 * the corner across fixed, and stays on the picture of [dispW] × [dispH], never smaller than [minSide].
 */
private fun resized(
    frame: android.graphics.RectF?, corner: Corners, dx: Float, dy: Float,
    dispW: Float, dispH: Float, aspect: Float, minSide: Float,
): android.graphics.RectF? {
    val r = frame ?: return null
    val fixedLeft = if (corner == Corners.TopLeft || corner == Corners.BottomLeft) r.right else r.left
    val fixedTop = if (corner == Corners.TopLeft || corner == Corners.TopRight) r.bottom else r.top
    // How far from the fixed corner the frame may reach, in the screen's shape
    val roomToRight = dispW - fixedLeft
    val roomDown = dispH - fixedTop
    val maxW = when (corner) {
        Corners.TopRight, Corners.BottomRight -> minOf(roomToRight, roomDown * aspect)
        Corners.TopLeft, Corners.BottomLeft -> minOf(fixedLeft, roomDown * aspect)
    }
    // Pulling outwards (or inwards) by the bigger of the two directions, so the corner follows its finger
    val towards = if (corner == Corners.TopLeft || corner == Corners.BottomLeft) -dx else dx
    val towardsY = if (corner == Corners.TopLeft || corner == Corners.TopRight) -dy else dy
    val wanted = maxOf(r.width() + towards, (r.height() + towardsY) * aspect)
    val w = wanted.coerceIn(minSide, maxW.coerceAtLeast(minSide))
    val h = w / aspect
    val left = if (corner == Corners.TopLeft || corner == Corners.BottomLeft) fixedLeft - w else fixedLeft
    val top = if (corner == Corners.TopLeft || corner == Corners.TopRight) fixedTop - h else fixedTop
    return android.graphics.RectF(left, top, left + w, top + h)
}
