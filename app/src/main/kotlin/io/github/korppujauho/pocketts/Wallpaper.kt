package io.github.korppujauho.pocketts

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.File
import java.io.IOException

/**
 * The picture behind the screens (Settings › UI): a picture from the phone, kept in the app's own files. It's made
 * smaller than the photo it came from, so it's cheap to draw behind everything and stays on this phone.
 */
object Wallpaper {
    private const val NAME = "background.jpg"

    /** The longest side it's kept at: sharp on any phone's screen, and about 16 MB as a picture drawn at full size. */
    const val MAX_SIDE = 2048

    /** The picture, when there is one. */
    fun file(context: Context): File? = File(context.filesDir, NAME).takeIf { it.isFile && it.length() > 0 }

    /**
     * Keeps [uri]'s picture as the background, made smaller ([MAX_SIDE]); true when it's kept. False when it can't be
     * read as a picture (a broken file, a video, a cloud picture that's gone).
     */
    fun save(context: Context, uri: Uri): Boolean = try {
        val picture = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val w = info.size.width
            val h = info.size.height
            val scale = minOf(1.0, MAX_SIDE.toDouble() / maxOf(w, h))
            if (scale < 1.0) decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
            // The screen draws in plain sRGB: a photo's wide colours are turned into it rather than carried along
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        }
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
        AppLog.log("The background picture couldn't be used: ${e.javaClass.simpleName}")
        false
    }

    /** Back to no picture. */
    fun clear(context: Context) {
        File(context.filesDir, NAME).delete()
        AppLog.log("The background picture was removed")
    }
}
