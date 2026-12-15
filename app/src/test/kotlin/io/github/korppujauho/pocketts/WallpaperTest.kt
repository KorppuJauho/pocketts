package io.github.korppujauho.pocketts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** The part of a picture the frame shows, and what tells a new background picture from the one before it. */
class WallpaperTest {
    // A 2000 × 1000 picture covering a 1080 × 2400 frame: it's drawn 2.4 times its size, and the frame takes the
    // 450 × 1000 part in its middle
    private val frame = Wallpaper.crop(2000, 1000, 1080f, 2400f, scale = 2.4f, offsetX = 0f, offsetY = 0f)

    @Test
    fun theMiddleOfThePicture() {
        assertEquals(450f, frame.width, 0.01f)
        assertEquals(1000f, frame.height, 0.01f)
        assertEquals(775f, frame.left, 0.01f)
        assertEquals(0f, frame.top, 0.01f)
    }

    @Test
    fun movedToItsEdgeTheFrameStopsAtTheEdge() {
        // Dragged to the right, the picture shows its left part; dragged further, the frame stays on the picture
        val right = Wallpaper.crop(2000, 1000, 1080f, 2400f, scale = 2.4f, offsetX = 5000f, offsetY = 0f)
        assertEquals(0f, right.left, 0.01f)
        val left = Wallpaper.crop(2000, 1000, 1080f, 2400f, scale = 2.4f, offsetX = -5000f, offsetY = 0f)
        assertEquals(1550f, left.left, 0.01f)
    }

    @Test
    fun zoomedInTheFrameTakesLess() {
        val closer = Wallpaper.crop(2000, 1000, 1080f, 2400f, scale = 4.8f, offsetX = 0f, offsetY = 0f)
        assertEquals(225f, closer.width, 0.01f)
        assertEquals(500f, closer.height, 0.01f)
        // Still in the middle of the picture
        assertEquals(887.5f, closer.left, 0.01f)
        assertEquals(250f, closer.top, 0.01f)
    }

    @Test
    fun aNewPictureIsNotTheOneBefore() {
        // Same file, new picture: the version is what makes the screens draw it again
        val file = java.io.File("/no/such/background.jpg")
        assertNotEquals(Wallpaper.Background(file, 1L), Wallpaper.Background(file, 2L))
        assertEquals(Wallpaper.Background(file, 2L), Wallpaper.Background(file, 2L))
    }
}
