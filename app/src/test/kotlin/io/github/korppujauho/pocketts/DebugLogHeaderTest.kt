package io.github.korppujauho.pocketts

import android.os.Build
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** A shared debug log says which version and phone it's from, also when the lines that said so are gone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DebugLogHeaderTest {
    private val app = RuntimeEnvironment.getApplication()

    private fun shared() = File(app.cacheDir, "shared/PocketTS-debug-log.txt").readLines()

    @After
    fun off() = AppLog.setDebugLog(app, false, VoiceSettings())

    @Test
    fun aLogEmptiedBeforeStillSaysTheVersion() {
        AppLog.setDebugLog(app, true, VoiceSettings())
        AppLog.clearDebugLog(app)
        AppLog.log("Something happened")
        AppLog.shareDebugLog(app)
        val lines = shared()
        assertEquals("PocketTS ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), Test build", lines[0])
        assertEquals(app.packageName, lines[1])
        assertEquals("${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}", lines[2])
        assertEquals("", lines[3])
        assertEquals("only the log's own line follows: $lines", 5, lines.size)
        assertEquals(true, lines[4].endsWith("Something happened"))
    }

    @Test
    fun anEmptyLogIsntShared() {
        AppLog.setDebugLog(app, true, VoiceSettings())
        AppLog.clearDebugLog(app)
        assertNull(AppLog.shareDebugLog(app))
    }
}
