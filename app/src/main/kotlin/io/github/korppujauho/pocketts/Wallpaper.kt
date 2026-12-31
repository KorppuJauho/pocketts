// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

/**
 * The picture behind the screens (Settings › UI): a picture from the phone, the part of it the person chose, kept in
 * the app's own files.
 */
object Wallpaper {
    private const val NAME = "background.jpg"

    /** The longest side a picture is read at: sharp on any phone's screen, and small enough to hold in memory. */
    const val MAX_SIDE = 2048

    /**
     * The longest side a background needs: the screen's own (either way round, as it turns), and never more than
     * [MAX_SIDE]. A small screen, like a radio's, keeps only what it can show.
     */
    fun screenSide(): Int {
        val m = android.content.res.Resources.getSystem().displayMetrics
        return maxOf(m.widthPixels, m.heightPixels).takeIf { it > 0 }?.coerceAtMost(MAX_SIDE) ?: MAX_SIDE
    }

    /** [width] × [height] made smaller to fit [longest] on its longer side (never bigger), each at least 1. */
    fun fitted(width: Int, height: Int, longest: Int): Pair<Int, Int> {
        val scale = minOf(1.0, longest.toDouble() / maxOf(width, height, 1))
        return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
    }

    /** The kept picture, at most [longest] on its longer side; null when there's none or it can't be read. Blocking. */
    fun load(context: Context, longest: Int = screenSide()): Bitmap? {
        val f = file(context) ?: return null
        return try {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(f)) { decoder, info, _ ->
                val (w, h) = fitted(info.size.width, info.size.height, longest)
                if (w < info.size.width) decoder.setTargetSize(w, h)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } catch (e: Exception) {
            AppLog.log("The background picture couldn't be read: ${e.javaClass.simpleName}")
            null
        }
    }

    /** The part of a picture the frame shows, in the picture's own pixels. */
    data class Crop(val left: Float, val top: Float, val width: Float, val height: Float)

    /** The picture, when there is one. */
    fun file(context: Context): File? = File(context.filesDir, NAME).takeIf { it.isFile && it.length() > 0 }

    /**
     * [uri]'s picture, made smaller ([MAX_SIDE]); null when it can't be read as a picture (a broken file, a video, a
     * cloud picture that's gone). Blocking: it's read off the screen's thread.
     */
    fun read(context: Context, uri: Uri): Bitmap? = try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val w = info.size.width
            val h = info.size.height
            val scale = minOf(1.0, MAX_SIDE.toDouble() / maxOf(w, h))
            if (scale < 1.0) decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
            // The screen draws in plain sRGB: a photo's wide colours are turned into it rather than carried along
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        }
    } catch (e: Exception) {
        AppLog.log("The picture couldn't be read: ${e.javaClass.simpleName}")
        null
    }

    /** Keeps [picture] as the background; false when it can't be written. Blocking. */
    fun save(context: Context, picture: Bitmap): Boolean = try {
        val file = File(context.filesDir, NAME)
        val written = try {
            file.outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        } finally {
            picture.recycle()
        }
        if (!written) throw IOException("the picture wasn't written")
        AppLog.log("A background picture was set (${file.length() / 1024} KB)")
        true
    } catch (e: Exception) {
        AppLog.log("The background picture couldn't be kept: ${e.javaClass.simpleName}")
        false
    }

    /** Back to no picture. */
    fun clear(context: Context) {
        File(context.filesDir, NAME).delete()
        AppLog.log("The background picture was removed")
    }

    /**
     * The frame's part of a picture: a frame at [left, top] of [width] × [height] over a picture shown at
     * [dispW] × [dispH], as the picture's own pixels. The frame is held inside its room and the part inside the
     * picture, so it's always a real part of it.
     */
    fun cropFromDisplay(imageW: Int, imageH: Int, dispW: Float, dispH: Float, left: Float, top: Float, width: Float, height: Float): Crop {
        val shownW = width.coerceIn(0f, dispW)
        val shownH = height.coerceIn(0f, dispH)
        val shownLeft = left.coerceIn(0f, (dispW - shownW).coerceAtLeast(0f))
        val shownTop = top.coerceIn(0f, (dispH - shownH).coerceAtLeast(0f))
        // The picture is drawn bigger or smaller than itself by dispW / imageW: the frame back into the picture's pixels
        val toImage = if (imageW <= 0 || dispW <= 0f || imageH <= 0 || dispH <= 0f) 1f else imageW.toFloat() / dispW
        val toImageY = if (imageH <= 0 || dispH <= 0f) 1f else imageH.toFloat() / dispH
        val w = (shownW * toImage).coerceIn(1f, imageW.toFloat())
        val h = (shownH * toImageY).coerceIn(1f, imageH.toFloat())
        val leftPix = (shownLeft * toImage).coerceIn(0f, (imageW - w).coerceAtLeast(0f))
        val topPix = (shownTop * toImageY).coerceIn(0f, (imageH - h).coerceAtLeast(0f))
        return Crop(leftPix, topPix, w, h)
    }

    /** [picture]'s [crop], as a picture of [outW] × [outH]. */
    fun cut(picture: Bitmap, crop: Crop, outW: Int, outH: Int): Bitmap {
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val src = Rect(
            crop.left.roundToInt().coerceIn(0, picture.width - 1),
            crop.top.roundToInt().coerceIn(0, picture.height - 1),
            (crop.left + crop.width).roundToInt().coerceIn(1, picture.width),
            (crop.top + crop.height).roundToInt().coerceIn(1, picture.height),
        )
        Canvas(out).drawBitmap(
            picture,
            src,
            RectF(0f, 0f, outW.toFloat(), outH.toFloat()),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        return out
    }
}
