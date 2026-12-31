// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts.proto

import java.io.Closeable
import java.io.InputStream
import java.net.URI
import java.time.Instant
import java.util.Base64
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocketFactory

/**
 * TeamSpeak 6's S3 file transfer: a server can keep its files in S3 storage (an option its owner turns on, with their
 * own storage) and then says `s3` in `virtualserver_capability_extensions`. Its files are then reached through one-time
 * HTTPS addresses the server hands out (`s3ft_getpresignedurl`), not through its file transfer port, and they're kept
 * apart from files sent the old way: neither way sees the other's. [FileTransfer] uses this on such a server.
 *
 * The commands as tsclient-rs (github.com/Dr1mH4X/tsclient-rs) describes them, checked against a 6.0.0-beta15.1 server.
 */
object S3Files {
    const val EXTENSION = "s3"

    /** Whether a server's extension list ("FILETIME,STREAM_P2P,s3") offers S3 file transfer. */
    fun offered(extensions: String?): Boolean =
        extensions.orEmpty().split(',').any { it.trim() == EXTENSION }

    /** A file in a channel's S3 files: [path] from the channel's top ("/PocketTS/a.png"), [time] in milliseconds. */
    data class Item(val path: String, val size: Long, val time: Long)

    /**
     * Where a file lives in S3, from the name the old transfer uses: the same path in a channel; in the server's own
     * files (channel 0) an icon is under /icons, and our avatar ([Pictures.AVATAR_UPLOAD_NAME], which the old transfer
     * names itself) is named by our identity ([ownUid]) as everyone else's is.
     */
    fun key(cid: Int, name: String, ownUid: String): String {
        val path = "/" + name.trimStart('/')
        if (cid != 0) return path
        if (path == Pictures.AVATAR_UPLOAD_NAME) {
            return Pictures.avatarFileNames(ownUid).firstOrNull() ?: throw FileTransfer.Error("No identity for the avatar")
        }
        if (ICON.matches(path)) return "/icons$path"
        return path
    }

    private val ICON = Regex("^/icon_[0-9]+$")

    /** A path S3 takes: from the top, no empty, "." or ".." parts, no control characters. */
    fun checkPath(path: String) {
        val bad = !path.startsWith("/") || path.any { it < ' ' || it == '\u007f' } ||
            path.substring(1).split('/').any { it.isEmpty() || it == "." || it == ".." }
        if (bad) throw FileTransfer.Error("Not a file name the server takes", FileTransfer.INVALID_PATH)
    }

    /** A command with [rows] after the first (S3 commands want a file's details on a row of their own). */
    fun command(name: String, first: List<Pair<String, Any?>>, rows: List<List<Pair<String, Any?>>>): String =
        Commands.build(name, *first.toTypedArray()) +
            rows.joinToString("") { row -> "|" + Commands.build("x", *row.toTypedArray()).removePrefix("x ") }

    // The channel, its password and the return code on the first row; each file on a row of its own (the server
    // gives no address when the file is on the first row)
    fun presign(cid: Int, cpw: String, key: String, verb: String, length: Long, returnCode: String) = command(
        "s3ft_getpresignedurl", listOf("chid" to cid, "chpw" to cpw, "return_code" to returnCode),
        listOf(listOf("key" to key, "verb" to verb, "length" to length)),
    )

    fun deleteMany(cid: Int, cpw: String, keys: List<String>, returnCode: String) = command(
        "s3ft_deletefiles", listOf("chid" to cid, "chpw" to cpw, "return_code" to returnCode),
        keys.map { listOf("chid" to cid, "key" to it) },
    )

    fun renameMany(cid: Int, cpw: String, pairs: List<Pair<String, String>>, returnCode: String) = command(
        "s3ft_renamefiles", listOf("chid" to cid, "chpw" to cpw, "return_code" to returnCode),
        pairs.map { (from, to) -> listOf("chid" to cid, "key_old" to from, "key_new" to to) },
    )

    /** The files in `s3ft_list_files`'s answer (`b64_json`: base64 of `{"contents":[{"key","last_modified","size"}]}`). */
    fun parseList(b64: String): List<Item> {
        if (b64.isBlank()) return emptyList()
        @Suppress("UNCHECKED_CAST")
        val root = try {
            Json.parse(String(Base64.getDecoder().decode(b64.trim()), Charsets.UTF_8)) as? Map<String, Any?>
        } catch (_: Exception) {
            null
        } ?: throw FileTransfer.Error("The server's file list couldn't be read")
        val contents = root["contents"] as? List<*> ?: return emptyList()
        return contents.mapNotNull { e ->
            val m = e as? Map<*, *> ?: return@mapNotNull null
            val key = m["key"]?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val time = m["last_modified"]?.toString()?.let { t -> try { Instant.parse(t).toEpochMilli() } catch (_: Exception) { 0L } } ?: 0L
            Item("/" + key.trimStart('/'), (m["size"] as? Number)?.toLong() ?: 0L, time)
        }
    }

    /**
     * What's in folder [path] ("/" for the top) of a channel whose files are [items]: its files, and its folders (S3
     * has no folders of its own: a folder is the part of a path before a "/"), with [extraFolders] (full paths of
     * folders made here that have no file yet). A folder's time is its newest file's.
     */
    fun entries(items: List<Item>, path: String, extraFolders: Collection<String> = emptyList()): List<FileTransfer.Entry> {
        val prefix = if (path.trim('/').isEmpty()) "/" else "/" + path.trim('/') + "/"
        val files = ArrayList<FileTransfer.Entry>()
        val folders = LinkedHashMap<String, Long>()
        for (item in items) {
            if (!item.path.startsWith(prefix)) continue
            val rest = item.path.substring(prefix.length)
            if (rest.isEmpty()) continue
            val slash = rest.indexOf('/')
            if (slash < 0) files.add(FileTransfer.Entry(rest, folder = false, size = item.size, time = item.time))
            else if (slash > 0) folders.merge(rest.substring(0, slash), item.time, ::maxOf)
        }
        for (f in extraFolders) {
            if (!f.startsWith(prefix)) continue
            val rest = f.substring(prefix.length).trimEnd('/')
            if (rest.isNotEmpty() && '/' !in rest) folders.putIfAbsent(rest, 0L)
        }
        return folders.map { (name, time) -> FileTransfer.Entry(name, folder = true, size = 0, time = time) } + files
    }

    /** A storage answer: [status], [length] (-1 when not told) and the body, which must be closed. */
    class Response(val status: Int, val length: Long, val body: InputStream, private val done: () -> Unit) : Closeable {
        override fun close() {
            try { body.close() } catch (_: Exception) {}
            done()
        }
    }

    /** The storage's side: HTTPS only, and no redirects (an address the server gave goes nowhere else). */
    interface Http {
        fun get(url: String): Response

        /** Sends [size] bytes of [input]; [onPiece] after each piece (it may throw to stop). The storage's status. */
        fun put(url: String, input: InputStream, size: Long, onPiece: (sent: Long) -> Unit): Int
    }

    /** The storage's host, for the log (marked private there) and to check the address. Only https:// is taken. */
    fun host(url: String): String {
        val u = try { URI(url) } catch (_: Exception) { null }
        if (u == null || !u.scheme.equals("https", ignoreCase = true) || u.host.isNullOrEmpty()) {
            throw FileTransfer.Error("The server gave a file address that isn't HTTPS")
        }
        return u.host
    }

    class Https(private val sockets: SSLSocketFactory? = null) : Http {
        private fun open(url: String, method: String): HttpsURLConnection {
            host(url)
            val c = URI(url).toURL().openConnection() as? HttpsURLConnection ?: throw FileTransfer.Error("Not an HTTPS address")
            sockets?.let { c.sslSocketFactory = it }
            c.instanceFollowRedirects = false
            c.useCaches = false
            c.connectTimeout = 10_000
            c.readTimeout = 120_000
            c.requestMethod = method
            return c
        }

        override fun get(url: String): Response {
            val c = open(url, "GET")
            c.setRequestProperty("Accept-Encoding", "identity") // the length is the file's
            val status = c.responseCode
            val body = (if (status in 200..299) c.inputStream else c.errorStream) ?: InputStream.nullInputStream()
            return Response(status, c.contentLengthLong, body) { c.disconnect() }
        }

        override fun put(url: String, input: InputStream, size: Long, onPiece: (sent: Long) -> Unit): Int {
            val c = open(url, "PUT")
            try {
                c.doOutput = true
                c.setFixedLengthStreamingMode(size)
                c.setRequestProperty("Content-Type", "application/octet-stream")
                c.outputStream.use { out ->
                    val buf = ByteArray(65536)
                    var sent = 0L
                    onPiece(0)
                    while (sent < size) {
                        val n = input.read(buf, 0, minOf(buf.size.toLong(), size - sent).toInt())
                        if (n < 0) throw FileTransfer.Error("The file ended early")
                        out.write(buf, 0, n)
                        sent += n
                        onPiece(sent)
                    }
                }
                return c.responseCode.also { if (it !in 200..299) (c.errorStream ?: c.inputStream)?.close() }
            } finally {
                c.disconnect()
            }
        }
    }

    /** Every storage status that isn't success, as the file browser's reasons. */
    fun problem(status: Int): FileTransfer.Error = when (status) {
        404 -> FileTransfer.Error("File not found", FileTransfer.FILE_NOT_FOUND)
        403 -> FileTransfer.Error("The storage refused it", FileTransfer.NO_PERMISSION)
        in 300..399 -> FileTransfer.Error("The storage sent the file elsewhere, which isn't followed")
        else -> FileTransfer.Error("The storage answered $status")
    }
}
