package io.github.korppujauho.pocketts.proto

import kotlin.test.Test
import kotlin.test.assertEquals

/** The figures that other people's clients show about us (the `setconnectioninfo` answer). */
class ConnectionStatsTest {
    private val voice = TsClient.Type.VOICE
    private val whisper = TsClient.Type.VOICE_WHISPER
    private val command = TsClient.Type.COMMAND
    private val ping = TsClient.Type.PING
    private val pong = TsClient.Type.PONG

    @Test
    fun countsEveryClassInOut() {
        val s = ConnectionStats()
        s.outgoing(voice, 100)
        s.outgoing(ping, 0)
        s.incoming(command, 1, 0, 80)
        val c = Commands.parse(s.setConnectionInfo())
        // Every figure counts the UDP and IPv4 headers as part of the datagram
        assertEquals("1", c["connection_packets_sent_speech"])
        assertEquals("128", c["connection_bytes_sent_speech"])
        assertEquals("1", c["connection_packets_sent_keepalive"])
        assertEquals("28", c["connection_bytes_sent_keepalive"])
        assertEquals("1", c["connection_packets_received_control"])
        assertEquals("108", c["connection_bytes_received_control"])
        assertEquals("0", c["connection_packets_received_speech"])
        // Nothing has come back yet, so there is no round trip to tell
        assertEquals(null, c["connection_ping"])
    }

    @Test
    fun theRoundTripSmooths() {
        val s = ConnectionStats()
        s.addRtt(10.0)
        var c = Commands.parse(s.setConnectionInfo())
        assertEquals("10.0000", c["connection_ping"])
        assertEquals("0.0000", c["connection_ping_deviation"])
        // The mean of the last two, and a quarter of the swing, like tsclientlib
        s.addRtt(20.0)
        c = Commands.parse(s.setConnectionInfo())
        assertEquals("15.0000", c["connection_ping"])
        assertEquals("2.5000", c["connection_ping_deviation"])
    }

    @Test
    fun lossComesFromIdGaps() {
        val s = ConnectionStats()
        s.incoming(voice, 1, 0, 100)
        s.incoming(voice, 2, 0, 100)
        s.incoming(whisper, 4, 0, 100) // a different stream, but the same speech class
        s.incoming(voice, 5, 0, 100)   // voice ids 3 and 4 never came
        s.incoming(pong, 7, 0, 0)
        s.incoming(pong, 8, 0, 0)
        s.incoming(pong, 11, 0, 0)     // pong ids 9 and 10 never came
        val c = Commands.parse(s.setConnectionInfo())
        assertEquals("0.3333", c["connection_server2client_packetloss_speech"]) // 2 lost of 6 voice ids
        assertEquals("0.4000", c["connection_server2client_packetloss_keepalive"]) // 2 lost of 5 pong ids
        assertEquals("0.0000", c["connection_server2client_packetloss_control"])
        assertEquals("0.3636", c["connection_server2client_packetloss_total"]) // 4 lost of 11
    }

    @Test
    fun aGapThatReordersCountsNoLoss() {
        val s = ConnectionStats()
        s.incoming(voice, 5, 0, 100)
        s.incoming(voice, 4, 0, 100) // an older one, later: no ids went missing
        assertEquals("0.0000", Commands.parse(s.setConnectionInfo())["connection_server2client_packetloss_speech"])
    }

    @Test
    fun bandwidthBySecondAndMinute() {
        val s = ConnectionStats()
        s.outgoing(voice, 100) // 128 bytes of speech in the first second
        s.secondPassed()
        s.outgoing(ping, 0) // 28 bytes of keepalive in the second second
        s.secondPassed()
        s.outgoing(voice, 100) // the second in progress doesn't count yet
        val c = Commands.parse(s.setConnectionInfo())
        assertEquals("0", c["connection_bandwidth_sent_last_second_speech"])
        assertEquals("28", c["connection_bandwidth_sent_last_second_keepalive"])
        assertEquals("2", c["connection_bandwidth_sent_last_minute_speech"]) // (128 + 0) / 60
        assertEquals("0", c["connection_bandwidth_sent_last_minute_keepalive"])
    }

    @Test
    fun resetStartsOver() {
        val s = ConnectionStats()
        s.outgoing(voice, 100)
        s.addRtt(5.0)
        s.secondPassed()
        s.reset()
        val c = Commands.parse(s.setConnectionInfo())
        assertEquals(null, c["connection_ping"])
        assertEquals("0", c["connection_packets_sent_speech"])
        assertEquals("0", c["connection_bandwidth_sent_last_second_speech"])
    }

    @Test
    fun theAnswerInTheOfficialOrder() {
        val s = ConnectionStats()
        s.addRtt(1.0)
        assertEquals(FIELDS, Commands.parse(s.setConnectionInfo()).params.keys.toList())
        // Without a round trip yet, only the two ping fields are missing
        assertEquals(FIELDS.drop(2), Commands.parse(ConnectionStats().setConnectionInfo()).params.keys.toList())
    }

    private companion object {
        val FIELDS = listOf(
            "connection_ping", "connection_ping_deviation",
            "connection_packets_sent_speech", "connection_packets_sent_keepalive", "connection_packets_sent_control",
            "connection_bytes_sent_speech", "connection_bytes_sent_keepalive", "connection_bytes_sent_control",
            "connection_packets_received_speech", "connection_packets_received_keepalive",
            "connection_packets_received_control",
            "connection_bytes_received_speech", "connection_bytes_received_keepalive",
            "connection_bytes_received_control",
            "connection_server2client_packetloss_speech", "connection_server2client_packetloss_keepalive",
            "connection_server2client_packetloss_control", "connection_server2client_packetloss_total",
            "connection_bandwidth_sent_last_second_speech", "connection_bandwidth_sent_last_second_keepalive",
            "connection_bandwidth_sent_last_second_control",
            "connection_bandwidth_sent_last_minute_speech", "connection_bandwidth_sent_last_minute_keepalive",
            "connection_bandwidth_sent_last_minute_control",
            "connection_bandwidth_received_last_second_speech", "connection_bandwidth_received_last_second_keepalive",
            "connection_bandwidth_received_last_second_control",
            "connection_bandwidth_received_last_minute_speech", "connection_bandwidth_received_last_minute_keepalive",
            "connection_bandwidth_received_last_minute_control",
        )
    }
}
