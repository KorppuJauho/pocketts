package io.github.korppujauho.pocketts.proto

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.util.Base64
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Just enough of a TeamSpeak server to try a connection's bad moments with: the older handshake, acknowledgements and
 * pongs, on this computer. Like the real one it knows a client by its keys, and answers wherever it last heard it.
 */
class PretendServer(
    /** The puzzle goes out this many times, as when the client asked again because the first was slow. */
    private val puzzles: Int = 1,
    /** Answers the connection with this error instead of letting it in. */
    private val refuse: Pair<String, String>? = null,
    /** Goes along to a client's new address only this long after the last time, and hears nothing from there till then. */
    private val followsAfterMs: Long = 0,
) : AutoCloseable {
    val socket = DatagramSocket(0, InetAddress.getLoopbackAddress())
    val port: Int get() = socket.localPort
    private val identity = Identity.generate(0)

    /** Where the client's packets came from, each address once, in order. */
    val heardFrom = CopyOnWriteArrayList<InetSocketAddress>()
    val commands = CopyOnWriteArrayList<Command>()

    /** How many different random numbers the client's answers to the puzzle had. */
    val alphas = CopyOnWriteArrayList<String>()

    /** Says nothing and hears nothing. */
    @Volatile var silent = false

    private var at: InetSocketAddress? = null
    private var followedAt = 0L

    private var iv: ByteArray? = null
    private var outId = 0
    private val signature = ByteArray(8)

    init {
        Thread({
            val buf = ByteArray(4096)
            while (!socket.isClosed) {
                try {
                    val p = DatagramPacket(buf, buf.size)
                    socket.receive(p)
                    val from = p.socketAddress as InetSocketAddress
                    if (!silent) handle(buf.copyOf(p.length), from)
                } catch (_: Exception) {
                }
            }
        }, "pretend-server").apply { isDaemon = true }.start()
    }

    override fun close() = socket.close()

    /** A straggler from the handshake, long after it. */
    fun sendOldPuzzle() = init(puzzle(), heardFrom.last())

    private fun handle(raw: ByteArray, from: InetSocketAddress) {
        if (from != at) {
            val now = System.nanoTime() / 1_000_000
            if (at != null && now - followedAt < followsAfterMs) return
            at = from
            followedAt = now
        }
        if (from !in heardFrom) heardFrom += from
        val id = ((raw[8].toInt() and 0xff) shl 8) or (raw[9].toInt() and 0xff)
        val type = raw[12].toInt() and 0x0f
        val data = raw.copyOfRange(13, raw.size)
        when (type) {
            TsClient.Type.INIT -> when (data[4].toInt()) {
                0 -> init(byteArrayOf(1) + ByteArray(20), from)
                2 -> repeat(puzzles) { init(puzzle(), from) }
                4 -> {
                    val answer = Commands.parse(String(data, 4 + 1 + 64 + 64 + 4 + 100 + 64, data.size - 301, Charsets.UTF_8))
                    alphas.addIfAbsent(answer["alpha"].orEmpty())
                    if (alphas.size == 1 && iv == null) expand(answer, from)
                }
            }
            TsClient.Type.PING -> send(byteArrayOf(raw[8], raw[9]), TsClient.Type.PONG, id, from)
            TsClient.Type.COMMAND -> {
                val kn = Crypto.deriveKeyNonce(false, id, 0, type, iv ?: return)
                val plain = Crypto.eaxDecrypt(kn.key, kn.nonce, raw.copyOfRange(8, 13), data, raw.copyOf(8)) ?: return
                send(byteArrayOf(raw[8], raw[9]), TsClient.Type.ACK, id, from)
                val cmd = Commands.parse(String(plain, Charsets.UTF_8))
                commands += cmd
                if (cmd.name == "clientinit") {
                    if (refuse != null) command("error id=${refuse.first} msg=no extra_msg=${Commands.escape(refuse.second)}", from)
                    else command("initserver virtualserver_name=Example aclid=5", from)
                }
            }
        }
    }

    // x = 2, n = 2^511 + 1, one squaring
    private fun puzzle(): ByteArray {
        val b = ByteBuffer.allocate(233)
        b.put(3)
        b.put(ByteArray(64).also { it[63] = 2 })
        b.put(ByteArray(64).also { it[0] = 0x80.toByte(); it[63] = 1 })
        b.putInt(1)
        return b.array()
    }

    private fun expand(answer: Command, from: InetSocketAddress) {
        val alpha = Base64.getDecoder().decode(answer["alpha"])
        val beta = ByteArray(10) { it.toByte() }
        val shared = identity.sharedSecret(Base64.getDecoder().decode(answer["omega"]))
        val text = Commands.build(
            "initivexpand", "alpha" to answer["alpha"].orEmpty(), "beta" to Base64.getEncoder().encodeToString(beta), "omega" to identity.publicKeyString,
        )
        command(text, from) // still with the keys everyone knows
        iv = ByteArray(20) { i -> (shared[i].toInt() xor (if (i < 10) alpha[i] else beta[i - 10]).toInt()).toByte() }
        Crypto.sha1(iv!!).copyInto(signature, 0, 0, 8)
    }

    fun command(text: String, to: InetSocketAddress = heardFrom.last()) = send(text.toByteArray(), TsClient.Type.COMMAND, outId++, to, TsClient.FLAG_NEWPROTOCOL)

    private fun init(data: ByteArray, to: InetSocketAddress) {
        val raw = Crypto.INIT_MAC + byteArrayOf(0, 101, (TsClient.FLAG_UNENCRYPTED or TsClient.Type.INIT).toByte()) + data
        socket.send(DatagramPacket(raw, raw.size, to))
    }

    private fun send(data: ByteArray, type: Int, id: Int, to: InetSocketAddress, extra: Int = 0) {
        val plain = type == TsClient.Type.PONG
        val header = byteArrayOf((id shr 8).toByte(), id.toByte(), (extra or type or if (plain) TsClient.FLAG_UNENCRYPTED else 0).toByte())
        val raw = if (plain) {
            signature + header + data
        } else {
            val kn = iv?.let { Crypto.deriveKeyNonce(true, id, 0, type, it) } ?: Crypto.KeyNonce(Crypto.DUMMY_KEY, Crypto.DUMMY_NONCE)
            val sealed = Crypto.eaxEncrypt(kn.key, kn.nonce, header, data)
            sealed.mac + header + sealed.ciphertext
        }
        socket.send(DatagramPacket(raw, raw.size, to))
    }
}
