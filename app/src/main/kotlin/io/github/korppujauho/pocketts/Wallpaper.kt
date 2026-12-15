package io.github.korppujauho.pocketts

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Paint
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
     * The picture on the phone, and a [version] that changes whenever it's replaced: the same file name is used for
     * every picture, so the screens and Coil's caches would otherwise keep showing the one before.
     */
    data class Background(val file: File, val version: Long)

    /** The part of a picture its frame shows, in the picture's own pixels. */
    data class Crop(val left: Float, val top: Float, val width: Float, val height: Float)

    /** The picture, when there is one. */
    fun background(context: Context): Background? {
        val file = File(context.filesDir, NAME)
        return if (file.isFile && file.length() > 0) Background(file, file.lastModified()) else null
    }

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
     * The part of a picture the frame shows: the picture is drawn [scale] times its own size, its middle in the
     * frame's middle and moved by [offsetX] and [offsetY] (pixels). Kept inside the picture, so the frame is never
     * empty.
     */
    fun crop(imageW: Int, imageH: Int, frameW: Float, frameH: Float, scale: Float, offsetX: Float, offsetY: Float): Crop {
        val width = (frameW / scale).coerceAtMost(imageW.toFloat())
        val height = (frameH / scale).coerceAtMost(imageH.toFloat())
        val left = (((imageW * scale - frameW) / 2 - offsetX) / scale).coerceIn(0f, (imageW - width).coerceAtLeast(0f))
        val top = (((imageH * scale - frameH) / 2 - offsetY) / scale).coerceIn(0f, (imageH - height).coerceAtLeast(0f))
        return Crop(left, top, width, height)
    }

    /** [picture]'s [crop], as a picture of [outW] × [outH]. */
    fun cut(picture: Bitmap, crop: Crop, outW: Int, outH: Int): Bitmap {
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val src = android.graphics.Rect(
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
