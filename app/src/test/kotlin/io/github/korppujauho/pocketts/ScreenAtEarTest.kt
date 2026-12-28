package io.github.korppujauho.pocketts

import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Looper
import android.os.PowerManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.AudioDeviceInfoBuilder
import org.robolectric.shadows.ShadowPowerManager
import kotlin.concurrent.thread

/**
 * The lock that turns the screen off at the ear, when the sound stops (the session's thread) just as Android or
 * Settings moves the voice (the main thread). Both let go of it and the app closed itself (1.10.0, Google Play's crash
 * report).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33, 36], shadows = [ScreenAtEarTest.WatchedLock::class])
class ScreenAtEarTest {
    /** A lock that lets something else happen between looking whether it's held and acting on it. */
    @Implements(PowerManager.WakeLock::class)
    class WatchedLock : ShadowPowerManager.ShadowWakeLock() {
        @Implementation
        override fun isHeld(): Boolean {
            val held = super.isHeld()
            meanwhile?.let { meanwhile = null; it() }
            return held
        }
    }

    private companion object {
        @Volatile var meanwhile: (() -> Unit)? = null
    }

    private val app = RuntimeEnvironment.getApplication()
    private val earpiece = AudioDeviceInfoBuilder.newBuilder().setType(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE).build()
    private val speaker = AudioDeviceInfoBuilder.newBuilder().setType(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER).build()

    @Before
    fun phone() {
        meanwhile = null
        shadowOf(app.getSystemService(PowerManager::class.java))
            .setIsWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, true)
        shadowOf(app.getSystemService(AudioManager::class.java)).setAvailableCommunicationDevices(listOf(earpiece, speaker))
    }

    /** The sound stops on another thread while [route] is between looking at the lock and acting on it. */
    private fun stopMeanwhile(route: AudioRoute, then: () -> Unit) {
        var stopping: Thread? = null
        meanwhile = {
            // Waits for it to finish, but not forever: it may have to wait for us
            stopping = thread { route.stop() }.also { it.join(500) }
        }
        then()
        assertTrue("the lock was looked at", stopping != null)
        stopping!!.join()
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun theLockIsLetGoOfOnce() {
        val route = AudioRoute(app)
        route.start(earpiece = true, useHeadset = false)
        val lock = ShadowPowerManager.getLatestWakeLock()
        assertTrue(lock.isHeld)
        stopMeanwhile(route) { route.set(earpiece = false, useHeadset = false) }
        assertFalse(lock.isHeld)
    }

    @Test
    fun theLockIsntTakenAfterTheSoundStopped() {
        val route = AudioRoute(app)
        route.start(earpiece = false, useHeadset = false)
        // The lock is made with the route but wasn't taken yet
        stopMeanwhile(route) { route.set(earpiece = true, useHeadset = false) }
        assertFalse(ShadowPowerManager.getLatestWakeLock()?.isHeld == true)
    }
}
