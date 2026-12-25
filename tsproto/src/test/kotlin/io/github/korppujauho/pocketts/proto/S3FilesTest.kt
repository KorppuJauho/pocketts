package io.github.korppujauho.pocketts.proto

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.URI
import java.util.Base64
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** S3 file transfer, against a made-up server and storage that answer as a TeamSpeak 6 server with S3 does. */
class S3FilesTest {
    private val uid = Base64.getEncoder().encodeToString(ByteArray(32) { (it * 5).toByte() })

    /** A server with S3 file transfer, and its storage: files kept as "cid:/path". */
    private inner class Fake(s3: Boolean = true) {
        val storage = LinkedHashMap<String, ByteArray>()
        val sent = CopyOnWriteArrayList<Command>()
        var refusePut = false
        val http = object : S3Files.Http {
            override fun get(url: String): S3Files.Response {
                val b = storage[where(url)]
                return if (b == null) S3Files.Response(404, -1, ByteArrayInputStream(ByteArray(0))) {}
                else S3Files.Response(200, b.size.toLong(), ByteArrayInputStream(b)) {}
            }

            override fun put(url: String, input: java.io.InputStream, size: Long, onPiece: (sent: Long) -> Unit): Int {
                val out = ByteArrayOutputStream()
                val buf = ByteArray(4)
                onPiece(0)
                while (out.size() < size) {
                    val n = input.read(buf, 0, minOf(4L, size - out.size()).toInt())
                    out.write(buf, 0, n)
                    onPiece(out.size().toLong())
                }
                storage[where(url)] = out.toByteArray()
                return 200
            }
        }
        val ft = FileTransfer({ handle(it) }, { 7 }, { null }, null, http) {}

        init {
            ft.onCommand(Commands.parse(Commands.build("initserver", "aclid" to 7, "virtualserver_capability_extensions" to if (s3) "FILETIME,STREAM_P2P,s3" else "FILETIME")))
            ft.onCommand(Commands.parse(Commands.build("notifycliententerview", "clid" to 7, "client_unique_identifier" to uid)))
        }

        // "https://bucket.s3.example.com/<server>/<cid>/<path>?X-Amz-Signature=…" → "cid:/path"
        fun where(url: String): String {
            val parts = URI(url).path.split('/', limit = 4) // "", server, cid, path
            return "${parts[2]}:/${parts[3]}"
        }

        private fun reply(name: String, vararg p: Pair<String, Any?>) = ft.onCommand(Commands.parse(Commands.build(name, *p)))
        private fun ok(rc: String?) = reply("error", "id" to 0, "msg" to "ok", "return_code" to rc)

        private fun files(cid: String) = storage.keys.filter { it.startsWith("$cid:") }.map { it.substringAfter(':') }

        fun handle(raw: String) {
            val c = Commands.parse(raw)
            sent.add(c)
            val rc = c["return_code"]
            val cid = c["chid"].orEmpty()
            when (c.name) {
                "s3ft_getpresignedurl" -> {
                    val f = c.groups[1]
                    if (refusePut && f["verb"] == "PUT") return reply("error", "id" to 2049, "msg" to "invalid file permissions", "return_code" to rc)
                    reply("notify_presigned_urls", "return_code" to rc, "url" to "https://pocketts-test.s3.example.com/ABC/$cid${f["key"]}?X-Amz-Signature=x", "key" to f["key"])
                    ok(rc)
                }
                "s3ft_list_files" -> {
                    val json = files(cid).joinToString(",", "{\"contents\":[", "]}") { p ->
                        "{\"key\":\"${p.removePrefix("/")}\",\"last_modified\":\"2026-12-25T11:52:01.149Z\",\"size\":${storage["$cid:$p"]!!.size}}"
                    }
                    val b64 = if (files(cid).isEmpty()) "" else Base64.getEncoder().encodeToString(json.toByteArray())
                    reply("notify_s3ft_file_list", "b64_json" to b64, "return_code" to rc)
                    ok(rc)
                }
                "s3ft_upload_done_notification" -> { reply("notify_s3ft_upload_done", "success" to 1, "return_code" to rc); ok(rc) }
                "s3ft_deletefile" -> { storage.remove("$cid:${c["key"]}"); ok(rc) }
                "s3ft_deletefiles" -> { c.groups.drop(1).forEach { storage.remove("$cid:${it["key"]}") }; ok(rc) }
                "s3ft_renamefile" -> { storage.remove("$cid:${c["key_old"]}")?.let { storage["$cid:${c["key_new"]}"] = it }; ok(rc) }
                "s3ft_renamefiles" -> {
                    c.groups.drop(1).forEach { g -> storage.remove("$cid:${g["key_old"]}")?.let { storage["$cid:${g["key_new"]}"] = it } }
                    ok(rc)
                }
                // The old way, on this server: nothing there
                "ftinitdownload" -> reply("error", "id" to 2051, "msg" to "file not found", "return_code" to rc)
                "ftgetfilelist", "ftcreatedir" -> ok(rc)
            }
        }
    }

    @Test
    fun theServerSaysWhetherItUsesS3() {
        assertTrue(S3Files.offered("FILETIME,STREAM_P2P,s3"))
        assertTrue(S3Files.offered(" s3 "))
        assertFalse(S3Files.offered("FILETIME,STREAM_P2P"))
        assertFalse(S3Files.offered("s3x"))
        assertFalse(S3Files.offered(null))
        assertTrue(Fake().ft.s3)
        assertFalse(Fake(s3 = false).ft.s3)
    }

    @Test
    fun avatarsAndIconsHaveTheirS3Names() {
        assertEquals("/PocketTS/a.png", S3Files.key(5, "/PocketTS/a.png", uid))
        assertEquals("/icons/icon_12345", S3Files.key(0, "/icon_12345", uid))
        assertEquals(Pictures.avatarFileNames(uid).first(), S3Files.key(0, Pictures.AVATAR_UPLOAD_NAME, uid))
        assertTrue(S3Files.key(0, Pictures.AVATAR_UPLOAD_NAME, uid).matches(Regex("^/avatar_[a-p]{64}$")))
        assertEquals("/avatar_abc", S3Files.key(0, "/avatar_abc", uid)) // someone else's, as named
        assertFailsWith<FileTransfer.Error> { S3Files.key(0, Pictures.AVATAR_UPLOAD_NAME, "") }
    }

    @Test
    fun theFileGoesOnARowOfItsOwn() {
        val c = Commands.parse(S3Files.presign(5, "pw", "/a b.txt", "PUT", 3, "ft-1"))
        assertEquals("s3ft_getpresignedurl", c.name)
        assertEquals(mapOf("chid" to "5", "chpw" to "pw", "return_code" to "ft-1"), c.groups[0])
        assertEquals(mapOf("key" to "/a b.txt", "verb" to "PUT", "length" to "3"), c.groups[1])
        val d = Commands.parse(S3Files.deleteMany(5, "", listOf("/x", "/y"), "ft-2"))
        assertEquals(listOf("/x", "/y"), d.groups.drop(1).map { it["key"] })
        assertTrue(d.groups.drop(1).all { it["chid"] == "5" })
    }

    @Test
    fun theListBecomesFilesAndFolders() {
        val json = """{"contents":[{"key":"a.txt","last_modified":"2026-01-02T03:04:05Z","size":12},""" +
            """{"key":"PocketTS/p.png","last_modified":"2026-01-03T00:00:00Z","size":5},{"key":"PocketTS/old/q.png","size":1}]}"""
        val items = S3Files.parseList(Base64.getEncoder().encodeToString(json.toByteArray()))
        assertEquals(listOf("/a.txt", "/PocketTS/p.png", "/PocketTS/old/q.png"), items.map { it.path })
        assertEquals(java.time.Instant.parse("2026-01-02T03:04:05Z").toEpochMilli(), items[0].time)
        assertEquals(0L, items[2].time)

        val top = S3Files.entries(items, "/", listOf("/New"))
        assertEquals(listOf("PocketTS" to true, "New" to true, "a.txt" to false), top.map { it.name to it.folder })
        assertEquals(items[1].time, top.first { it.name == "PocketTS" }.time) // its newest file
        assertEquals(listOf("old" to true, "p.png" to false), S3Files.entries(items, "/PocketTS").map { it.name to it.folder })
        assertEquals(emptyList(), S3Files.entries(items, "/Nothing"))
        assertEquals(emptyList(), S3Files.parseList(""))
        assertFailsWith<FileTransfer.Error> { S3Files.parseList("not base64 json") }
    }

    @Test
    fun onlyHttpsAddressesAndSafePaths() {
        assertEquals("pocketts-test.s3.example.com", S3Files.host("https://pocketts-test.s3.example.com/x?y"))
        assertFailsWith<FileTransfer.Error> { S3Files.host("http://example.com/x") }
        assertFailsWith<FileTransfer.Error> { S3Files.host("file:///etc/passwd") }
        assertFailsWith<FileTransfer.Error> { S3Files.host("not a url") }
        S3Files.checkPath("/PocketTS/a b.png")
        for (bad in listOf("a.txt", "/", "/a//b", "/a/../b", "/./a", "/a\u0001b", "/a/")) {
            assertFailsWith<FileTransfer.Error>(bad) { S3Files.checkPath(bad) }
        }
    }

    @Test
    fun theFileBrowserWorksOnS3() {
        val f = Fake()
        val ft = f.ft
        assertEquals(emptyList(), ft.list(5, "/"))

        // A new folder shows until a file goes into it, and it's a real folder then
        ft.createDirectory(5, "/Pictures")
        assertEquals(listOf("Pictures" to true), ft.list(5, "/").map { it.name to it.folder })
        assertTrue(f.sent.none { it.name == "ftcreatedir" })
        val bytes = "hello s3".toByteArray()
        val seen = ArrayList<Long>()
        ft.upload(5, "/Pictures/a.txt", bytes.inputStream(), bytes.size.toLong(), progress = { done, _ -> seen.add(done) })
        assertContentEquals(bytes, f.storage["5:/Pictures/a.txt"])
        assertEquals(bytes.size.toLong(), seen.last())
        assertTrue(f.sent.any { it.name == "s3ft_upload_done_notification" })
        assertEquals(listOf("a.txt" to 8L), ft.list(5, "/Pictures").map { it.name to it.size })
        assertContentEquals(bytes, ft.download(5, "/Pictures/a.txt", 1000))

        // A name already there is refused unless replacing was asked for
        val e = assertFailsWith<FileTransfer.Error> { ft.upload(5, "/Pictures/a.txt", "x".toByteArray()) }
        assertEquals(FileTransfer.FILE_EXISTS, e.code)
        ft.upload(5, "/Pictures/a.txt", "new".toByteArray(), overwrite = true)
        assertContentEquals("new".toByteArray(), f.storage["5:/Pictures/a.txt"])

        // Too big, or missing
        assertFailsWith<FileTransfer.Error> { ft.download(5, "/Pictures/a.txt", 2) }
        assertEquals(FileTransfer.FILE_NOT_FOUND, assertFailsWith<FileTransfer.Error> { ft.download(5, "/nope.txt", 100) }.code)

        // Renaming a file, then a folder with what's in it
        ft.upload(5, "/Pictures/b.txt", "b".toByteArray())
        ft.rename(5, "/Pictures/a.txt", "/Pictures/c.txt")
        assertEquals(setOf("5:/Pictures/b.txt", "5:/Pictures/c.txt"), f.storage.keys)
        ft.rename(5, "/Pictures", "/Photos")
        assertEquals(setOf("5:/Photos/b.txt", "5:/Photos/c.txt"), f.storage.keys)
        assertEquals(listOf("Photos"), ft.list(5, "/").map { it.name })

        // Deleting a folder deletes what's in it; an empty new folder just goes
        ft.delete(5, "/Photos")
        assertTrue(f.storage.isEmpty())
        ft.createDirectory(5, "/Empty")
        ft.rename(5, "/Empty", "/Still empty")
        assertEquals(listOf("Still empty"), ft.list(5, "/").map { it.name })
        ft.delete(5, "/Still empty")
        assertEquals(emptyList(), ft.list(5, "/"))
        assertEquals(FileTransfer.FILE_NOT_FOUND, assertFailsWith<FileTransfer.Error> { ft.delete(5, "/gone") }.code)
        // Nothing went the old way
        assertTrue(f.sent.none { it.name.startsWith("ft") })
    }

    @Test
    fun avatarsAndIconsOnS3() {
        val f = Fake()
        val avatar = ByteArray(300) { it.toByte() }
        f.ft.upload(0, Pictures.AVATAR_UPLOAD_NAME, avatar, overwrite = true)
        val name = Pictures.avatarFileNames(uid).first()
        assertContentEquals(avatar, f.storage["0:$name"])
        assertContentEquals(avatar, f.ft.download(0, name, Pictures.AVATAR_MAX_BYTES))

        f.storage["0:/icons/icon_4242"] = byteArrayOf(1, 2, 3)
        assertContentEquals(byteArrayOf(1, 2, 3), f.ft.download(0, "/icon_4242", Pictures.ICON_MAX_BYTES))

        // One that isn't in S3 is looked for the old way too (from before the server moved to S3)
        val e = assertFailsWith<FileTransfer.Error> { f.ft.download(0, "/icon_99999", Pictures.ICON_MAX_BYTES) }
        assertEquals(FileTransfer.FILE_NOT_FOUND, e.code)
        assertTrue(f.sent.any { it.name == "ftinitdownload" && it["name"] == "/icon_99999" })
        // A channel's file isn't
        f.sent.clear()
        assertFailsWith<FileTransfer.Error> { f.ft.download(5, "/x.png", 100) }
        assertTrue(f.sent.none { it.name == "ftinitdownload" })
    }

    @Test
    fun refusalsAndCancelling() {
        val f = Fake()
        f.refusePut = true
        val e = assertFailsWith<FileTransfer.Error> { f.ft.upload(5, "/a.txt", "x".toByteArray()) }
        assertEquals(FileTransfer.NO_PERMISSION, e.code) // as the old way says it, for the app's reasons

        f.refusePut = false
        val bytes = ByteArray(40)
        assertFailsWith<FileTransfer.Cancelled> {
            f.ft.upload(5, "/big.bin", bytes.inputStream(), bytes.size.toLong(), progress = { _, _ -> }, cancelled = { true })
        }
        assertFalse(f.storage.containsKey("5:/big.bin"))
        assertTrue(f.sent.none { it.name == "s3ft_upload_done_notification" })
    }
}
