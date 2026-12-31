// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts.proto

import java.util.Locale
import kotlin.math.abs

/**
 * The connection's network figures, kept the way the official client reports them: when someone views this
 * client's connection info, the server asks for the figures ([TsClient] receives `notifyconnectioninforequest`)
 * and they go out as one `setconnectioninfo` command. From them the other person's client shows our ping and
 * packet loss.
 *
 * The figures come from what the connection does anyway: the ping/pong round trip, the acks of commands that
 * never had to be resent, the packet id gaps of what the server sends, and the size of every datagram in and
 * out. The same accounting tsclientlib keeps (the protocol library under TS6 Droid). Only the connection's
 * thread calls in here, so nothing locks.
 */
internal class ConnectionStats {

    // Speech, keepalive (the pings) and control (commands): the three classes TeamSpeak counts, in and out
    private val totalPackets = LongArray(6)
    private val totalBytes = LongArray(6)

    // Each class's bytes per second, and the last 60 seconds of them for the per-minute figures
    private val seconds = Array(60) { LongArray(6) }
    private var nextSecond = 0
    private val currentSecond = LongArray(6)

    // The round trip in milliseconds, smoothed, and how much it swings (null until something came back)
    private var rtt: Double? = null
    private var rttDev = 0.0

    // What the server sent of each packet type: the newest id, how many ids were lost in the gaps, and how many
    // there should have been. Only the types whose ids mean something are tracked; outgoing voice, incoming
    // commands and outgoing pongs can't be measured this way (as tsclientlib notes too).
    private val lastSeq = LongArray(9) { -1 }
    private val lostIn = LongArray(9)
    private val sentIn = LongArray(9)

    /** A datagram went out, resends included; [type] is the wire's packet type number. */
    fun outgoing(type: Int, bytes: Int) {
        count(classOf(type, incoming = false), bytes)
    }

    /** A datagram came in and decrypted; [id] and [gen] are its packet id and generation. */
    fun incoming(type: Int, id: Int, gen: Long, bytes: Int) {
        count(classOf(type, incoming = true), bytes)
        if (!TRACKED[type]) return
        val seq = gen * 65536 + id
        val last = lastSeq[type]
        if (last < 0) {
            sentIn[type] += 1
        } else {
            val diff = seq - last
            if (diff > 1) lostIn[type] += diff - 1
            sentIn[type] += if (diff > 0) diff else 1
        }
        lastSeq[type] = seq
    }

    /** The round trip of a ping that came back, or of a command acked without ever being resent. */
    fun addRtt(ms: Double) {
        val current = rtt
        if (current == null) {
            rtt = ms
            return
        }
        rttDev = rttDev * 3 / 4 + abs(ms - current) / 4
        rtt = current / 2 + ms / 2
    }

    /** A second of traffic is over (the pinger calls this once a second). */
    fun secondPassed() {
        seconds[nextSecond] = currentSecond.copyOf()
        nextSecond = (nextSecond + 1) % seconds.size
        currentSecond.fill(0)
    }

    /** A new connection starts: nothing of the old one counts. */
    fun reset() {
        totalPackets.fill(0); totalBytes.fill(0); currentSecond.fill(0)
        for (s in seconds) s.fill(0)
        nextSecond = 0
        rtt = null; rttDev = 0.0
        lastSeq.fill(-1); lostIn.fill(0); sentIn.fill(0)
    }

    /** The `setconnectioninfo` line that answers `notifyconnectioninforequest`, in the official field order. */
    fun setConnectionInfo(): String {
        val p = LinkedHashMap<String, Any?>()
        rtt?.let {
            p["connection_ping"] = figure(it)
            p["connection_ping_deviation"] = figure(rttDev)
        }
        for (name in NAMES) p["connection_packets_sent_$name"] = totalPackets[classOf(name, incoming = false)]
        for (name in NAMES) p["connection_bytes_sent_$name"] = totalBytes[classOf(name, incoming = false)]
        for (name in NAMES) p["connection_packets_received_$name"] = totalPackets[classOf(name, incoming = true)]
        for (name in NAMES) p["connection_bytes_received_$name"] = totalBytes[classOf(name, incoming = true)]
        p["connection_server2client_packetloss_speech"] =
            figure(loss(TsClient.Type.VOICE, TsClient.Type.VOICE_WHISPER))
        p["connection_server2client_packetloss_keepalive"] =
            figure(loss(TsClient.Type.PING, TsClient.Type.PONG))
        p["connection_server2client_packetloss_control"] =
            figure(loss(TsClient.Type.ACK, TsClient.Type.ACK_LOW))
        p["connection_server2client_packetloss_total"] = figure(
            loss(
                TsClient.Type.VOICE, TsClient.Type.VOICE_WHISPER,
                TsClient.Type.PING, TsClient.Type.PONG, TsClient.Type.ACK, TsClient.Type.ACK_LOW,
            )
        )
        for (name in NAMES) p["connection_bandwidth_sent_last_second_$name"] = lastSecondBytes(classOf(name, incoming = false))
        for (name in NAMES) p["connection_bandwidth_sent_last_minute_$name"] = minuteBytes(classOf(name, incoming = false)) / 60
        for (name in NAMES) p["connection_bandwidth_received_last_second_$name"] = lastSecondBytes(classOf(name, incoming = true))
        for (name in NAMES) p["connection_bandwidth_received_last_minute_$name"] = minuteBytes(classOf(name, incoming = true)) / 60
        return Commands.build("setconnectioninfo", p)
    }

    // The bytes of one class: the newest finished second, and the minute before it
    private fun lastSecondBytes(c: Int) = seconds[(nextSecond + seconds.size - 1) % seconds.size][c]
    private fun minuteBytes(c: Int) = seconds.sumOf { it[c] }

    private fun count(c: Int, bytes: Int) {
        // The UDP and the IPv4 headers ride along on every datagram, and the official figures count them
        val all = bytes + 28
        totalPackets[c]++
        totalBytes[c] += all
        currentSecond[c] += all
    }

    // The lost ids over all the sent ones of these packet types (0 while nothing has come)
    private fun loss(vararg types: Int): Double {
        val sent = types.sumOf { sentIn[it] }
        if (sent == 0L) return 0.0
        return types.sumOf { lostIn[it] }.toDouble() / sent
    }

    private fun classOf(type: Int, incoming: Boolean) = when (type) {
        TsClient.Type.VOICE, TsClient.Type.VOICE_WHISPER -> if (incoming) IN_SPEECH else OUT_SPEECH
        TsClient.Type.PING, TsClient.Type.PONG -> if (incoming) IN_KEEPALIVE else OUT_KEEPALIVE
        else -> if (incoming) IN_CONTROL else OUT_CONTROL // commands, acks and the handshake
    }

    private fun classOf(name: String, incoming: Boolean) = when (name) {
        "speech" -> if (incoming) IN_SPEECH else OUT_SPEECH
        "keepalive" -> if (incoming) IN_KEEPALIVE else OUT_KEEPALIVE
        else -> if (incoming) IN_CONTROL else OUT_CONTROL
    }

    private fun figure(v: Double) = String.format(Locale.US, "%.4f", v)

    companion object {
        // The wire's packet types whose id gaps say something about loss (voice, whisper, ping, pong, acks)
        private val TRACKED = booleanArrayOf(true, true, false, false, true, true, true, true, false)

        private val NAMES = arrayOf("speech", "keepalive", "control")

        private const val IN_CONTROL = 0
        private const val IN_KEEPALIVE = 1
        private const val IN_SPEECH = 2
        private const val OUT_CONTROL = 3
        private const val OUT_KEEPALIVE = 4
        private const val OUT_SPEECH = 5
    }
}
