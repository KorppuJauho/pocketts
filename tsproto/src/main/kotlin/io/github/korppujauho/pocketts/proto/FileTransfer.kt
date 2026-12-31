// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts.proto

import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ExecutionException
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicInteger

/**
 * TeamSpeak's file browser: folders, uploads and downloads (pictures in the chat, icons, avatars), as WebTS does it.
 * The request goes over the connection (ftinitupload / ftinitdownload); the server answers with a key and a port, and
 * the bytes go over a TCP connection to that port: first the key, then the file.
 *
 * A TeamSpeak 6 server that keeps its files in S3 storage says so when we connect; then every call goes the S3 way
 * instead ([S3Files]), through HTTPS addresses the server hands out, as the TeamSpeak app does. Only the server's own
 * files (avatars, icons) are also looked for the old way, for those sent before the server moved to S3.
 *
 * The calls block, so they belong on a background thread (never the connection's). Feed every command to [onCommand].
 */
class FileTransfer internal constructor(
    private val send: (String) -> Unit,
    private val ownClientId: () -> Int,
    private val serverAddress: () -> java.net.InetAddress?,
    private val portOverride: Int?,
    private val http: S3Files.Http,
    private val log: (String) -> Unit,
) {
    constructor(
        client: TsClient,
        /** Where the bytes go: normally the server's own address, and the port it names unless [portOverride] is set. */
        portOverride: Int? = null,
        /** The storage's side, on a server with S3 file transfer. */
        http: S3Files.Http = S3Files.Https(),
        log: (String) -> Unit = {},
    ) : this(client::sendCommand, { client.clientId }, { client.serverAddress }, portOverride, http, log)

    class Error(message: String, val code: Int = 0) : Exception(message)

    companion object {
        const val FILE_EXISTS = 2050
        const val FILE_NOT_FOUND = 2051
        const val WRONG_PASSWORD = 781
        const val NO_PERMISSION = 2568
        const val INVALID_PATH = 2054 // e.g. deleting a name that isn't there
        private const val FILE_PERMISSIONS = 2049 // S3: "invalid file permissions", no right to send or replace
        private const val EMPTY = 1281 // "database empty result set": an empty folder
        private const val BATCH = 100 // files per S3 command when a whole folder is deleted or renamed
        private const val ANSWER_MS = 15_000L
        private const val TRANSFER_MS = 120_000
    }

    private class Waiter(val pick: (Command) -> Any?, val result: CompletableFuture<Any?>)

    private val waiters = CopyOnWriteArrayList<Waiter>()
    private val counter = AtomicInteger(0)
    private val slots = Semaphore(4) // a few at once, like WebTS

    private fun nextId() = counter.updateAndGet { (it % 65535) + 1 }

    /** Whether this server keeps its files in S3 storage (it said so when we connected). */
    @Volatile var s3 = false
        private set

    @Volatile private var ownUid = ""
    @Volatile private var storageLogged = false

    // S3 has no empty folders (a folder is only part of its files' paths): one made here is shown, for this connection,
    // until a file goes into it. Channel and full path.
    private val newFolders: MutableSet<Pair<Int, String>> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    /** Every command from the server (any thread). */
    fun onCommand(cmd: Command) {
        when (cmd.name) {
            "initserver" -> {
                s3 = S3Files.offered(cmd["virtualserver_capability_extensions"])
                if (s3) log("This server keeps its files in S3 storage")
            }
            "notifycliententerview" -> for (g in cmd.groups) {
                if (g["clid"] == "${ownClientId()}") g["client_unique_identifier"]?.let { ownUid = it }
            }
        }
        for (w in waiters) {
            try {
                val v = w.pick(cmd) ?: continue
                w.result.complete(v)
            } catch (e: Exception) {
                w.result.completeExceptionally(e)
            }
        }
    }

    fun onDisconnected() {
        for (w in waiters) w.result.completeExceptionally(Error("The connection closed"))
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> await(command: String, pick: (Command) -> T?): T {
        val w = Waiter(pick, CompletableFuture())
        waiters.add(w)
        try {
            send(command)
            return w.result.get(ANSWER_MS, TimeUnit.MILLISECONDS) as T
        } catch (e: TimeoutException) {
            throw Error("TeamSpeak didn't answer")
        } catch (e: ExecutionException) {
            throw (e.cause as? Error) ?: Error(e.cause?.message ?: "failed")
        } finally {
            waiters.remove(w)
        }
    }

    private fun answer(cmd: Command, returnCode: String): Pair<Int, String>? {
        if (cmd.name != "error" || cmd["return_code"] != returnCode) return null
        return (cmd["id"]?.toIntOrNull() ?: 0) to cmd["msg"].orEmpty()
    }

    /** A file or folder in a channel's files; [time] in milliseconds (0 when the server gave none). */
    data class Entry(val name: String, val folder: Boolean, val size: Long, val time: Long)

    /**
     * What's in a folder of channel [cid]'s files ([path] "/" for the top). An empty folder is an empty list (the server
     * says "empty result set"); a missing one, a wrong password or no permission is an [Error] with the server's code.
     * [cpw] is the channel's password hashed, as when joining.
     */
    fun list(cid: Int, path: String, cpw: String = ""): List<Entry> {
        if (s3) return S3Files.entries(s3Items(cid, cpw), path, newFolders.filter { it.first == cid }.map { it.second })
        val rc = "ft-${nextId()}"
        val found = ArrayList<Entry>()
        var ours = false // the list's lines come in batches; the first says which folder it is
        await(Commands.build("ftgetfilelist", "cid" to cid, "cpw" to cpw, "path" to path, "return_code" to rc)) { c ->
            when (c.name) {
                "notifyfilelist" -> {
                    val first = c.groups.firstOrNull()
                    if (first?.get("cid") != null) ours = first["cid"] == "$cid" && first["path"] == path
                    if (ours) for (g in c.groups) entry(g)?.let { found.add(it) }
                    null
                }
                "notifyfilelistfinished" -> if (c["cid"] == "$cid" && c["path"] == path) true else null
                else -> answer(c, rc)?.let { (id, msg) ->
                    when (id) {
                        0 -> null // the list itself ends with notifyfilelistfinished
                        EMPTY -> true
                        else -> throw Error(msg.ifEmpty { "refused" }, id)
                    }
                }
            }
        }
        return found
    }

    private fun entry(g: Map<String, String>): Entry? {
        val name = g["name"]?.takeIf { it.isNotEmpty() } ?: return null
        // TeamSpeak 6 gives milliseconds, TeamSpeak 3 seconds
        val time = g["datetime"]?.toLongOrNull()?.let { if (it > 100_000_000_000L) it else it * 1000 } ?: 0
        return Entry(name, folder = g["type"] == "0", size = g["size"]?.toLongOrNull() ?: 0, time = time)
    }

    /** A folder in a channel's files ("/PocketTS"); one that already exists is fine. */
    fun createDirectory(cid: Int, dirname: String, cpw: String = "") {
        if (s3) {
            val path = "/" + dirname.trim('/')
            S3Files.checkPath(path)
            newFolders.add(cid to path)
            return
        }
        val rc = "ft-${nextId()}"
        val (id, msg) = await(Commands.build("ftcreatedir", "cid" to cid, "cpw" to cpw, "dirname" to dirname, "return_code" to rc)) { answer(it, rc) }
        if (id != 0 && id != FILE_EXISTS) throw Error(msg.ifEmpty { "refused" }, id)
    }

    private class Start(val serverftfid: String, val key: String, val port: Int, val size: Long)

    private fun start(command: String, params: List<Pair<String, Any?>>, started: String): Start {
        val ftid = nextId()
        val rc = "ft-${nextId()}"
        val cmd = Commands.build(command, *(listOf("clientftfid" to ftid) + params + ("return_code" to rc)).toTypedArray())
        return await(cmd) { c ->
            val p = c.params
            when {
                c.name == started && p["clientftfid"]?.toIntOrNull() == ftid -> {
                    val port = p["port"]?.toIntOrNull() ?: 0
                    val key = p["ftkey"].orEmpty()
                    if (key.isEmpty() || port !in 1..65535) throw Error("TeamSpeak gave no transfer address")
                    Start(p["serverftfid"].orEmpty(), key, port, p["size"]?.toLongOrNull() ?: 0)
                }
                c.name == "notifystatusfiletransfer" && p["clientftfid"]?.toIntOrNull() == ftid ->
                    throw Error(p["msg"].orEmpty().ifEmpty { "refused" }, p["status"]?.toIntOrNull() ?: 0)
                else -> answer(c, rc)?.let { (id, msg) -> if (id != 0) throw Error(msg.ifEmpty { "refused" }, id) else null }
            }
        }
    }

    private fun socket(port: Int): Socket {
        val host = serverAddress() ?: throw Error("Not connected")
        return Socket().apply {
            connect(InetSocketAddress(host, portOverride ?: port), 10_000)
            soTimeout = TRANSFER_MS
        }
    }

    /** Downloads [name] (a full path) from channel [cid]'s files; refused before reading when over [maxBytes]. */
    fun download(cid: Int, name: String, maxBytes: Long, cpw: String = ""): ByteArray {
        val out = ByteArrayOutputStream()
        download(cid, name, out, cpw, maxBytes)
        return out.toByteArray()
    }

    class Cancelled : Exception("Cancelled")

    /**
     * Downloads [name] (a full path) from channel [cid]'s files into [out] as it comes, telling [progress] the bytes so
     * far and the size. Refused before reading when over [maxBytes]; [cancelled] stops it ([Cancelled]) between pieces.
     * Returns the size.
     */
    fun download(
        cid: Int, name: String, out: java.io.OutputStream, cpw: String = "", maxBytes: Long = Long.MAX_VALUE,
        progress: (done: Long, size: Long) -> Unit = { _, _ -> }, cancelled: () -> Boolean = { false },
    ): Long {
        if (s3) {
            try {
                return s3Download(cid, name, out, cpw, maxBytes, progress, cancelled)
            } catch (e: Error) {
                // An avatar or icon from before the server moved to S3 is still where the old way put it
                if (cid != 0 || e.code != FILE_NOT_FOUND) throw e
            }
        }
        slots.acquire()
        try {
            val s = start("ftinitdownload", listOf("name" to name, "cid" to cid, "cpw" to cpw, "seekpos" to 0), "notifystartdownload")
            fun stop() {
                if (s.serverftfid.isNotEmpty()) send(Commands.build("ftstop", "serverftfid" to s.serverftfid, "delete" to 0))
            }
            if (s.size > maxBytes) {
                stop()
                throw Error("The file is too big")
            }
            if (s.size == 0L) return 0
            socket(s.port).use { sock ->
                sock.getOutputStream().apply { write(s.key.toByteArray(Charsets.US_ASCII)); flush() }
                val input = sock.getInputStream()
                val buf = ByteArray(65536)
                var done = 0L
                progress(0, s.size)
                while (done < s.size) {
                    if (cancelled()) {
                        stop()
                        throw Cancelled()
                    }
                    val n = input.read(buf, 0, minOf(buf.size.toLong(), s.size - done).toInt())
                    if (n < 0) throw Error("The download connection closed early")
                    out.write(buf, 0, n)
                    done += n
                    progress(done, s.size)
                }
                return s.size
            }
        } finally {
            slots.release()
        }
    }

    /** Uploads [data] as [name] (a full path) into channel [cid]'s files (channel 0: the server's own, e.g. "/avatar"). */
    fun upload(cid: Int, name: String, data: ByteArray, cpw: String = "", overwrite: Boolean = false) =
        upload(cid, name, data.inputStream(), data.size.toLong(), cpw, overwrite)

    /**
     * Uploads [size] bytes from [input] as [name] (a full path) into channel [cid]'s files, telling [progress] the bytes
     * sent so far. A name already there is refused ([FILE_EXISTS]) unless [overwrite]; [cancelled] stops it
     * ([Cancelled]) between pieces, and the server drops the part it got.
     */
    fun upload(
        cid: Int, name: String, input: java.io.InputStream, size: Long, cpw: String = "", overwrite: Boolean = false,
        progress: (done: Long, size: Long) -> Unit = { _, _ -> }, cancelled: () -> Boolean = { false },
    ) {
        if (s3) return s3Upload(cid, name, input, size, cpw, overwrite, progress, cancelled)
        slots.acquire()
        try {
            val s = start(
                "ftinitupload",
                listOf("name" to name, "cid" to cid, "cpw" to cpw, "size" to size, "overwrite" to if (overwrite) 1 else 0, "resume" to 0),
                "notifystartupload",
            )
            socket(s.port).use { sock ->
                val out = sock.getOutputStream()
                out.write(s.key.toByteArray(Charsets.US_ASCII))
                val buf = ByteArray(65536)
                var done = 0L
                progress(0, size)
                while (done < size) {
                    if (cancelled()) {
                        if (s.serverftfid.isNotEmpty()) send(Commands.build("ftstop", "serverftfid" to s.serverftfid, "delete" to 1))
                        throw Cancelled()
                    }
                    val n = input.read(buf, 0, minOf(buf.size.toLong(), size - done).toInt())
                    if (n < 0) throw Error("The file ended early")
                    out.write(buf, 0, n)
                    done += n
                    progress(done, size)
                }
                out.flush()
                sock.shutdownOutput()
                // Wait for the server to close its side (it has everything then)
                try {
                    while (sock.getInputStream().read() >= 0) Unit
                } catch (_: Exception) {
                }
            }
        } finally {
            slots.release()
        }
    }

    /** Deletes [name] (a full path) from channel [cid]'s files; a folder goes with everything in it. */
    fun delete(cid: Int, name: String, cpw: String = "") {
        if (s3) return s3Delete(cid, name, cpw)
        val rc = "ft-${nextId()}"
        val (id, msg) = await(Commands.build("ftdeletefile", "cid" to cid, "cpw" to cpw, "name" to name, "return_code" to rc)) { answer(it, rc) }
        if (id != 0) throw Error(msg.ifEmpty { "refused" }, id)
    }

    /**
     * Renames (or moves, with another folder in [to]) [from] to [to], both full paths in channel [cid]'s files. The
     * server replaces a file already called [to] without a word: check first.
     */
    fun rename(cid: Int, from: String, to: String, cpw: String = "") {
        if (s3) return s3Rename(cid, from, to, cpw)
        val rc = "ft-${nextId()}"
        val cmd = Commands.build("ftrenamefile", "cid" to cid, "cpw" to cpw, "tcid" to cid, "tcpw" to cpw, "oldname" to from, "newname" to to, "return_code" to rc)
        val (id, msg) = await(cmd) { answer(it, rc) }
        if (id != 0) throw Error(msg.ifEmpty { "refused" }, id)
    }

    // ====== The S3 way ======

    // The server's answer to an S3 command, with its permission refusals as the old way's (the app's reasons follow)
    private fun s3Refusal(id: Int, msg: String) =
        Error(msg.ifEmpty { "refused" }, if (id == FILE_PERMISSIONS) NO_PERMISSION else id)

    /** Sends an S3 command; done when the server's last word comes. */
    private fun s3Done(cmd: String, rc: String) {
        await(cmd) { c ->
            if (c["return_code"] != rc) return@await null
            when {
                c.name == "error" -> {
                    val id = c["id"]?.toIntOrNull() ?: 0
                    if (id != 0) throw s3Refusal(id, c["msg"].orEmpty()) else true
                }
                // An upload's confirmation says whether it went
                c["success"] != null -> if (c["success"] == "1") true else throw Error("The server didn't take the file")
                else -> null
            }
        }
    }

    /** Every file in channel [cid]'s S3 files. */
    private fun s3Items(cid: Int, cpw: String): List<S3Files.Item> {
        val rc = "ft-${nextId()}"
        return await(Commands.build("s3ft_list_files", "chid" to cid, "chpw" to cpw, "return_code" to rc)) { c ->
            if (c["return_code"] != rc) return@await null
            when {
                c.name == "error" -> {
                    val id = c["id"]?.toIntOrNull() ?: 0
                    // No list at all: nothing there
                    if (id == 0 || id == EMPTY) emptyList() else throw s3Refusal(id, c["msg"].orEmpty())
                }
                c["b64_json"] != null -> S3Files.parseList(c["b64_json"]!!)
                else -> null
            }
        }
    }

    /** A one-time address for [key] in channel [cid]'s S3 files: GET to fetch it, PUT (with its [length]) to send it. */
    private fun s3Address(cid: Int, cpw: String, key: String, verb: String, length: Long): String {
        S3Files.checkPath(key)
        val rc = "ft-${nextId()}"
        val url: String = await(S3Files.presign(cid, cpw, key, verb, length, rc)) { c ->
            if (c["return_code"] != rc) return@await null
            when {
                c.name == "error" -> {
                    val id = c["id"]?.toIntOrNull() ?: 0
                    if (id != 0) throw s3Refusal(id, c["msg"].orEmpty()) else throw Error("TeamSpeak gave no file address")
                }
                else -> c.groups.firstNotNullOfOrNull { it["url"]?.takeIf { u -> u.isNotEmpty() } }
            }
        }
        val host = S3Files.host(url)
        if (!storageLogged) {
            storageLogged = true
            log("Files go through S3 storage at ${LogPrivacy.server(host)}")
        }
        return url
    }

    private fun s3Download(
        cid: Int, name: String, out: java.io.OutputStream, cpw: String, maxBytes: Long,
        progress: (done: Long, size: Long) -> Unit, cancelled: () -> Boolean,
    ): Long {
        slots.acquire()
        try {
            val url = s3Address(cid, cpw, S3Files.key(cid, name, ownUid), "GET", 0)
            http.get(url).use { r ->
                if (r.status !in 200..299) throw S3Files.problem(r.status)
                if (r.length > maxBytes) throw Error("The file is too big")
                val size = r.length.coerceAtLeast(0)
                val buf = ByteArray(65536)
                var done = 0L
                progress(0, size)
                while (true) {
                    if (cancelled()) throw Cancelled()
                    val n = r.body.read(buf)
                    if (n < 0) break
                    done += n
                    if (done > maxBytes) throw Error("The file is too big")
                    out.write(buf, 0, n)
                    progress(done, maxOf(size, done))
                }
                if (r.length >= 0 && done != r.length) throw Error("The download connection closed early")
                return done
            }
        } finally {
            slots.release()
        }
    }

    private fun s3Upload(
        cid: Int, name: String, input: java.io.InputStream, size: Long, cpw: String, overwrite: Boolean,
        progress: (done: Long, size: Long) -> Unit, cancelled: () -> Boolean,
    ) {
        val key = S3Files.key(cid, name, ownUid)
        // The storage would replace a file without a word: a name already there is refused, as the old way does
        if (!overwrite && s3Items(cid, cpw).any { it.path == key }) throw Error("The file already exists", FILE_EXISTS)
        slots.acquire()
        try {
            val url = s3Address(cid, cpw, key, "PUT", size)
            val status = http.put(url, input, size) { sent ->
                if (cancelled()) throw Cancelled() // the storage keeps nothing of a send that stops halfway
                progress(sent, size)
            }
            if (status !in 200..299) throw S3Files.problem(status)
        } finally {
            slots.release()
        }
        // The server lists the file once told
        val rc = "ft-${nextId()}"
        s3Done(Commands.build("s3ft_upload_done_notification", "chid" to cid, "chpw" to cpw, "return_code" to rc), rc)
        newFolders.removeAll { it.first == cid && key.startsWith(it.second + "/") }
    }

    // The files in folder [path] and below (a folder is the start of its files' paths)
    private fun inside(items: List<S3Files.Item>, path: String) = items.map { it.path }.filter { it.startsWith("$path/") }

    private fun forgetFolders(cid: Int, path: String): Boolean =
        newFolders.removeAll { it.first == cid && (it.second == path || it.second.startsWith("$path/")) }

    private fun s3Delete(cid: Int, name: String, cpw: String) {
        val key = S3Files.key(cid, name, ownUid)
        val items = s3Items(cid, cpw)
        val all = inside(items, key) + items.filter { it.path == key }.map { it.path }
        val forgot = forgetFolders(cid, key)
        if (all.isEmpty()) {
            if (forgot) return
            throw Error("File not found", FILE_NOT_FOUND)
        }
        if (all.size == 1 && all[0] == key) {
            val rc = "ft-${nextId()}"
            return s3Done(Commands.build("s3ft_deletefile", "chid" to cid, "chpw" to cpw, "key" to key, "return_code" to rc), rc)
        }
        for (part in all.chunked(BATCH)) {
            val rc = "ft-${nextId()}"
            s3Done(S3Files.deleteMany(cid, cpw, part, rc), rc)
        }
    }

    private fun s3Rename(cid: Int, from: String, to: String, cpw: String) {
        val old = S3Files.key(cid, from, ownUid)
        val new = S3Files.key(cid, to, ownUid)
        S3Files.checkPath(new)
        val items = s3Items(cid, cpw)
        // A folder made here and still empty: only its name here changes
        val made = newFolders.filter { it.first == cid && (it.second == old || it.second.startsWith("$old/")) }
        for (f in made) {
            newFolders.remove(f)
            newFolders.add(cid to new + f.second.removePrefix(old))
        }
        val files = inside(items, old)
        if (files.isEmpty()) {
            if (items.none { it.path == old }) {
                if (made.isNotEmpty()) return
                throw Error("File not found", FILE_NOT_FOUND)
            }
            val rc = "ft-${nextId()}"
            return s3Done(Commands.build("s3ft_renamefile", "chid" to cid, "chpw" to cpw, "key_old" to old, "key_new" to new, "return_code" to rc), rc)
        }
        for (part in files.chunked(BATCH)) {
            val rc = "ft-${nextId()}"
            s3Done(S3Files.renameMany(cid, cpw, part.map { it to new + it.removePrefix(old) }, rc), rc)
        }
    }
}
