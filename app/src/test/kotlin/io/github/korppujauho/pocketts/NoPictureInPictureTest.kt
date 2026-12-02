package io.github.korppujauho.pocketts

import android.content.pm.PackageManager
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** A device without small windows (issue #178's network radio): they aren't asked for, so nothing fails there. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29]) // Android 10: on 11 Robolectric can't give the activity's display to the test builds' frame log
class NoPictureInPictureTest {
    @Test
    fun notAskedFor() {
        shadowOf(RuntimeEnvironment.getApplication().packageManager).setSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE, false)
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.updatePip()
        activity.enterPip()
        assertFalse(activity.isInPictureInPictureMode)
        // The radio's log had "Small window: ... Device doesn't support picture-in-picture mode" each time
        assertFalse(org.robolectric.shadows.ShadowLog.getLogsForTag("PocketTS").any { it.msg.startsWith("Small window") })
    }
}
