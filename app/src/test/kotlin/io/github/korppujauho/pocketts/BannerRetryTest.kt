package io.github.korppujauho.pocketts

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import androidx.compose.ui.test.junit4.createComposeRule
import coil3.ImageLoader
import coil3.Uri
import coil3.asImage
import coil3.compose.AsyncImagePainter
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.request.Options
import io.github.korppujauho.pocketts.ui.WEB_RETRY_MS
import io.github.korppujauho.pocketts.ui.rememberBannerPainter
import io.github.korppujauho.pocketts.ui.webFailure
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import org.robolectric.shadows.ShadowLooper

/** A web banner whose host times out the first time is asked again a little later, and the failure is logged. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BannerRetryTest {
    @get:Rule
    val compose = createComposeRule()

    private val asked = AtomicInteger()

    /** A web host that answers only from the [goodFrom]th time it's asked (counting from 1). */
    private fun host(goodFrom: Int) = ImageLoader.Builder(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        .components {
            add(Fetcher.Factory<Uri> { _, _: Options, _ ->
                Fetcher {
                    if (asked.incrementAndGet() < goodFrom) throw java.net.SocketTimeoutException("timeout")
                    ImageFetchResult(ColorDrawable(Color.RED).asImage(), isSampled = false, dataSource = DataSource.NETWORK) as FetchResult
                }
            })
        }
        .build()

    // Short waits here (the app's are seconds); the picture's result comes back through the main thread
    private val waits = longArrayOf(20, 20, 20)

    private fun open(loader: ImageLoader): () -> AsyncImagePainter.State {
        var painter: AsyncImagePainter? = null
        compose.setContent { painter = rememberBannerPainter("https://pictures.example.com/banner.gif", "A channel banner", loader, waits) }
        return { painter!!.state.value }
    }

    private fun until(condition: () -> Boolean) = compose.waitUntil(5_000) {
        ShadowLooper.idleMainLooper()
        condition()
    }

    @Test
    fun aTimedOutBannerIsAskedAgain() {
        val state = open(host(goodFrom = 2))
        until { state() is AsyncImagePainter.State.Success }
        assertEquals(2, asked.get())
        val logged = ShadowLog.getLogs().map { it.msg }
        assertTrue(logged.toString(), logged.any { "couldn't be loaded (try 1): timed out, trying again in 1 s" in it })
        // Not the address: only its host, marked as a server's (hidden when the log is shared)
        assertTrue(logged.none { "banner.gif" in it })
    }

    @Test
    fun givenUpAfterTheLastWait() {
        val state = open(host(goodFrom = Int.MAX_VALUE))
        until { asked.get() == waits.size + 1 && state() is AsyncImagePainter.State.Error }
        until { ShadowLog.getLogs().any { "(try ${waits.size + 1}): timed out, given up" in it.msg } }
        // Left alone after that
        Thread.sleep(200)
        ShadowLooper.idleMainLooper()
        compose.waitForIdle()
        assertEquals(waits.size + 1, asked.get())
    }

    @Test
    fun theAppWaitsLongerEachTime() {
        assertEquals(listOf(5_000L, 15_000L, 45_000L), WEB_RETRY_MS.toList())
    }

    @Test
    fun failuresAreNamedWithoutTheirText() {
        assertEquals("timed out", webFailure(java.net.SocketTimeoutException("https://example.com/x")))
        assertEquals("no such host", webFailure(java.net.UnknownHostException("pictures.example.com")))
        assertEquals("refused the connection", webFailure(java.net.ConnectException("example.com/203.0.113.7")))
        assertEquals("IllegalStateException", webFailure(IllegalStateException("example.com")))
    }
}
