package io.github.korppujauho.pocketts.proto

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A slow handshake whose puzzle comes more than once, and what an ended connection leaves behind. */
class HandshakeTwiceTest {
    private class Person(port: Int) : TsClient.Listener, AutoCloseable {
        @Volatile var ended = false
        val client = TsClient(this)

        init {
            client.connect(TsClient.Options("127.0.0.1", port, Identity.generate(0), "Jamie"))
        }

        override fun onCommand(cmd: Command) {}
        override fun onDisconnected(reason: String?) { ended = true }
        val on: Boolean get() = client.state == TsClient.State.CONNECTED
        override fun close() = client.disconnect()
    }

    private fun wait(seconds: Int, done: () -> Boolean): Boolean {
        val end = System.nanoTime() + seconds * 1_000_000_000L
        while (System.nanoTime() < end) {
            if (done()) return true
            Thread.sleep(20)
        }
        return done()
    }

    /** The answer the server took and the keys made here must have the same random number in them. */
    @Test
    fun aPuzzleThatComesTwiceIsAnsweredTheSame() {
        repeat(5) {
            PretendServer(puzzles = 3).use { server ->
                Person(server.port).use { jamie ->
                    assertTrue(wait(10) { jamie.on || jamie.ended })
                    assertTrue(jamie.on, "ended with ${jamie.client.end}")
                    assertEquals(1, server.alphas.size)
                }
            }
        }
    }

    @Test
    fun aLatePuzzleDoesntDisturbAConnection() {
        PretendServer().use { server ->
            Person(server.port).use { jamie ->
                assertTrue(wait(10) { jamie.on })
                server.sendOldPuzzle()
                Thread.sleep(500)
                jamie.client.sendCommand("hello")
                assertTrue(wait(5) { server.commands.any { it.name == "hello" } })
                assertTrue(jamie.on)
            }
        }
    }

    @Test
    fun aConnectionThatEndedLeavesNoThread() {
        val before = Thread.getAllStackTraces().keys.toSet()
        fun left() = Thread.getAllStackTraces().keys.filter { it !in before && it.isAlive && it.name.startsWith("ts-") }
        val people = (1..3).map {
            PretendServer().use { server ->
                Person(server.port).also { jamie ->
                    assertTrue(wait(10) { jamie.on })
                    jamie.close()
                    assertTrue(wait(5) { jamie.ended })
                }
            }
        }
        assertTrue(wait(10) { left().isEmpty() }, "${left().map { it.name }}")
        // Asked something afterwards, it still answers
        val asked = CountDownLatch(1)
        people[0].client.post { asked.countDown() }
        assertTrue(asked.await(2, TimeUnit.SECONDS))
    }
}
