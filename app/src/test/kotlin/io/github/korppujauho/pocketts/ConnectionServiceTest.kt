package io.github.korppujauho.pocketts

import android.content.Intent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config

/**
 * Android closes an app that starts its foreground service and stops it before the service has said it's in the
 * foreground (1.10.1, Google Play's crash report): a connection that ended at once did that. The service now stops
 * itself once it has.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29, 36])
class ConnectionServiceTest {
    private val app = RuntimeEnvironment.getApplication()
    private val started = mutableListOf<ServiceController<ConnectionService>>()

    private fun start() = ConnectionService.start(app, "example.com", camera = false, projection = false)

    /** Android gives the service what it was started with. */
    private fun ServiceController<ConnectionService>.arrives(id: Int) = apply {
        val intent = shadowOf(app).nextStartedService
        assertNotNull(intent)
        get().onStartCommand(intent, 0, id)
    }

    private fun service() = Robolectric.buildService(ConnectionService::class.java, Intent()).create().also { started += it }

    @After
    fun leaveNothing() = started.forEach { it.destroy() }

    @Test
    fun stoppedBeforeItIsUp() {
        start()
        ConnectionService.stop(app)
        assertNull("stopped before it was in the foreground", shadowOf(app).nextStoppedService)
        val s = service().arrives(1)
        assertEquals(1, shadowOf(s.get()).lastForegroundNotificationId) // it said so first
        assertTrue(shadowOf(s.get()).isForegroundStopped)
        assertTrue(shadowOf(s.get()).isStoppedBySelf)
    }

    @Test
    fun stoppedOnceUp() {
        start()
        val s = service().arrives(1)
        assertFalse(shadowOf(s.get()).isStoppedBySelf)
        ConnectionService.stop(app)
        assertEquals(ConnectionService::class.java.name, shadowOf(app).nextStoppedService?.component?.className)
    }

    /** Connected again before the first start arrived: the service stays for the new connection. */
    @Test
    fun startedAgainAfterStopping() {
        start()
        ConnectionService.stop(app)
        start()
        val s = service().arrives(1).arrives(2)
        assertFalse(shadowOf(s.get()).isStoppedBySelf)
        ConnectionService.stop(app)
        assertNotNull(shadowOf(app).nextStoppedService)
    }

    /** An update on its way to a running service (its text or kinds) counts too. */
    @Test
    fun stoppedWhileAnUpdateIsOnItsWay() {
        start()
        val s = service().arrives(1)
        start()
        ConnectionService.stop(app)
        assertNull(shadowOf(app).nextStoppedService)
        s.arrives(2)
        assertTrue(shadowOf(s.get()).isStoppedBySelf)
    }
}
