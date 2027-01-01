// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

/**
 * The debug log (Settings › Advanced › Debug log): the app's log for a bug report, without what identifies anyone
 * (see [io.github.korppujauho.pocketts.proto.LogPrivacy]: [AppLog] gives it lines already cleaned). It's kept in the
 * app's own storage, never backed up: at most about 1 MB in two files, the oldest lines dropping off. Lines are written
 * on a thread of their own, so nothing waits for the storage. The app never sends it: the person shares it ([share]) or
 * deletes it.
 */
class DebugLog(context: Context) {
    private val folder = folder(context).apply { mkdirs() }
    private val now = File(folder, NOW)
    private val before = File(folder, BEFORE)
    private val queue = LinkedBlockingQueue<String>(5000)
    private val news = Semaphore(0) // a line is waiting
    @Volatile private var running = true

    init {
        Thread({
            while (running) {
                if (!news.tryAcquire(1, TimeUnit.SECONDS)) continue
                news.drainPermits()
                flush()
            }
        }, "debug-log").apply { isDaemon = true }.start()
    }

    fun add(line: String) {
        queue.offer(line)
        news.release()
    }

    /**
     * What's waiting, written now: before a crash closes the app, or before sharing. Taken and written in one go: a line
     * another thread has just taken would be missing here, such as the crash's own.
     */
    @Synchronized
    fun flush() {
        val lines = mutableListOf<String>()
        queue.drainTo(lines)
        write(lines)
    }

    /** Stops writing (the setting turned off). */
    fun stop() {
        running = false
        flush()
    }

    /** Empties the log (it goes on with new lines). */
    @Synchronized
    fun clear() {
        queue.clear()
        now.delete()
        before.delete()
    }

    @Synchronized
    private fun write(lines: List<String>) {
        if (lines.isEmpty()) return
        try {
            now.appendText(lines.joinToString("\n", postfix = "\n"))
            if (now.length() > HALF) {
                before.delete()
                now.renameTo(before)
            }
        } catch (_: Exception) {
            // Storage full or gone: these lines are only in the phone's system log
        }
    }

    companion object {
        private const val NOW = "log.txt"
        private const val BEFORE = "log-1.txt"
        private const val HALF = 512 * 1024L

        private fun folder(context: Context) = File(context.noBackupFilesDir, "debug-log")

        /** Removes the log altogether (the setting turned off). */
        fun delete(context: Context) {
            folder(context).deleteRecursively()
        }

        /**
         * The log as one text file to share through Android's share menu (older lines first), or null when there's
         * nothing in it yet. It starts with which version and phone it's from: the lines that say so are among the
         * first to drop off, and deleting the log takes them too.
         */
        fun share(context: Context): Uri? {
            val dir = folder(context)
            val text = listOf(File(dir, BEFORE), File(dir, NOW)).filter { it.exists() }.joinToString("") { it.readText() }
            if (text.isBlank()) return null
            val out = File(context.cacheDir, "shared").apply { mkdirs() }.let { File(it, "PocketTS-debug-log.txt") }
            out.writeText(header(context) + text)
            return FileProvider.getUriForFile(context, "${context.packageName}.files", out)
        }

        private fun header(context: Context) = """
            |${context.getString(R.string.app_name)} ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), ${AppVersion.from}
            |${context.packageName}
            |${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}
            |
            |
        """.trimMargin()
    }
}
