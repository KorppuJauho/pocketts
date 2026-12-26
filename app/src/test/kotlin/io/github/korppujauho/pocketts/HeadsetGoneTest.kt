package io.github.korppujauho.pocketts

import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Looper
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.AudioDeviceInfoBuilder
import org.robolectric.shadows.ShadowAudioManager
import java.time.Duration

/**
 * A headset that disconnects just as it's asked for: Android lists it, but throws when it's asked for, rather than
 * saying no. The app closed itself (1.10.1, Google Play's crash report); now the voice goes to what's left.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33, 36], shadows = [HeadsetGoneTest.LeavingHeadset::class])
class HeadsetGoneTest {
    /** Android's audio with a device that is still listed but already gone. */
    @Implements(AudioManager::class)
    class LeavingHeadset : ShadowAudioManager() {
        var gone: AudioDeviceInfo? = null
        var asked = 0

        @Implementation(minSdk = 31)
        override fun setCommunicationDevice(device: AudioDeviceInfo): Boolean {
            asked++
            if (device === gone) throw IllegalArgumentException("invalid portID ${device.id}")
            return super.setCommunicationDevice(device)
        }
    }

    private val am = RuntimeEnvironment.getApplication().getSystemService(AudioManager::class.java)
    private val android = Shadow.extract<LeavingHeadset>(am)
    private val headset = AudioDeviceInfoBuilder.newBuilder().setType(AudioDeviceInfo.TYPE_BLUETOOTH_SCO).build()
    private val speaker = AudioDeviceInfoBuilder.newBuilder().setType(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER).build()

    private fun after(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))

    @Test
    fun theLoudspeakerPlaysWhenTheHeadsetLeaves() {
        android.setAvailableCommunicationDevices(listOf(headset, speaker))
        android.gone = headset
        val route = AudioRoute(RuntimeEnvironment.getApplication())
        route.start(earpiece = false, useHeadset = true)
        // Android's list catches up
        android.setAvailableCommunicationDevices(listOf(speaker))
        after(1500)
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, am.communicationDevice?.type)
        route.stop()
    }

    @Test
    fun aHeadsetThatStaysListedIsntAskedForForever() {
        android.setAvailableCommunicationDevices(listOf(headset, speaker))
        android.gone = headset
        val route = AudioRoute(RuntimeEnvironment.getApplication())
        route.start(earpiece = false, useHeadset = true)
        after(60_000)
        assertEquals(5, android.asked) // at once, as Android tells which devices there are, and three more tries
        route.stop()
    }
}
