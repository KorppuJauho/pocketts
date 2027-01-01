package io.github.korppujauho.pocketts

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** What was logged just before the log is shared, or before a crash closes the app, is in it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DebugLogLastLineTest {
    private val app = RuntimeEnvironment.getApplication()

    @Test
    fun theLastLineIsWrittenByAFlush() {
        val log = DebugLog(app)
        try {
            val file = File(app.noBackupFilesDir, "debug-log/log.txt")
            val missing = (1..500).count { n ->
                log.add("line $n")
                log.flush()
                !file.exists() || file.readLines().lastOrNull() != "line $n"
            }
            assertEquals("lines missing right after a flush", 0, missing)
        } finally {
            log.stop()
            DebugLog.delete(app)
        }
    }
}
