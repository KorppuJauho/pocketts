package io.github.korppujauho.pocketts

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.TimeUnit

/** Leaving while the server's address is still being looked up: the app stays disconnected once it's found. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LeaveWhileConnectingTest {
    private fun <T> field(name: String): T {
        @Suppress("UNCHECKED_CAST")
        return Session::class.java.getDeclaredField(name).apply { isAccessible = true }.get(Session) as T
    }

    private val worker: ExecutorService get() = field("worker")
    private val client: Any? get() = field("client")

    // A server that never answers, so a connection to it stays "connecting"
    private val server = DatagramSocket(0, java.net.InetAddress.getLoopbackAddress())
    private val lookup = CountDownLatch(1) // the look-up, taking its time

    private fun connect() =
        Session.connect(RuntimeEnvironment.getApplication(), "127.0.0.1:${server.localPort}", "Jamie", "")

    /** The look-up ends, and what follows it has been done. */
    private fun found() {
        lookup.countDown()
        worker.submit {}.get(30, TimeUnit.SECONDS)
    }

    @Before
    fun slowLookup() {
        worker.execute { lookup.await(30, TimeUnit.SECONDS) }
    }

    @After
    fun leave() {
        lookup.countDown()
        Session.disconnect()
        val end = System.nanoTime() + 10_000_000_000
        while (client != null && System.nanoTime() < end) Thread.sleep(20)
        server.close()
    }

    @Test
    fun leavingStaysLeft() {
        connect()
        assertEquals(Session.Phase.CONNECTING, Session.state.value.phase)
        Session.disconnect()
        assertEquals(Session.Phase.IDLE, Session.state.value.phase)
        found()
        assertNull("connected though we left", client)
        assertEquals(Session.Phase.IDLE, Session.state.value.phase)
    }

    /** Left and connected again meanwhile: the new connection is made, and only that. */
    @Test
    fun connectingAgain() {
        connect()
        Session.disconnect()
        connect()
        found()
        assertNotNull(client)
        assertEquals(Session.Phase.CONNECTING, Session.state.value.phase)
        // Who knocks on the server's door: one connection, so one port (it knocks again and again)
        val ports = mutableSetOf<Int>()
        server.soTimeout = 1500
        runCatching {
            repeat(3) { ports += DatagramPacket(ByteArray(2048), 2048).also { server.receive(it) }.port }
        }
        assertEquals(1, ports.size)
    }
}
