package io.github.korppujauho.pocketts

import org.junit.Assert.assertEquals
import org.junit.Test

/** The frame over a picture shown whole: where it lands, as the picture's own pixels. */
class WallpaperTest {
    // A 2000 × 1000 picture shown at 1000 × 500: half its size, so one shown pixel is two of the picture's
    private fun crop(left: Float, top: Float, width: Float, height: Float) =
        Wallpaper.cropFromDisplay(2000, 1000, 1000f, 500f, left, top, width, height)

    @Test
    fun aFrameInTheMiddleTakesThePartUnderIt() {
        // A frame at 250, 100 of 300 × 200 shown is at 500, 200 of 600 × 400 in the picture
        val c = crop(250f, 100f, 300f, 200f)
        assertEquals(500f, c.left, 0.01f)
        assertEquals(200f, c.top, 0.01f)
        assertEquals(600f, c.width, 0.01f)
        assertEquals(400f, c.height, 0.01f)
    }

    @Test
    fun aFrameOffThePictureIsHeldInsideIt() {
        // Wider than the picture shown, and started past its edge: it's held inside
        val c = crop(-50f, -50f, 1200f, 700f)
        assertEquals(0f, c.left, 0.01f)
        assertEquals(0f, c.top, 0.01f)
        assertEquals(2000f, c.width, 0.01f)
        assertEquals(1000f, c.height, 0.01f)
    }

    @Test
    fun aFrameIsNeverSmallerThanAPixel() {
        val c = crop(100f, 100f, 0.2f, 0.2f)
        assertEquals(1f, c.width, 0.01f)
        assertEquals(1f, c.height, 0.01f)
    }

    @Test
    fun aTallPictureIsShownAtItsOwnScale() {
        // A 1000 × 2000 picture at 500 × 1000: the frame's height follows the picture's own share, not its width's
        val c = Wallpaper.cropFromDisplay(1000, 2000, 500f, 1000f, 100f, 250f, 200f, 400f)
        assertEquals(200f, c.left, 0.01f)
        assertEquals(500f, c.top, 0.01f)
        assertEquals(400f, c.width, 0.01f)
        assertEquals(800f, c.height, 0.01f)
    }
}
