package net.alanc.touchlatch.lock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergencyWatchTest {
    private val watch = EmergencyWatch("com.example.dialer")

    private fun openPowerMenu() = watch.onWindow("com.android.systemui", "com.android.systemui.globalactions.Dialog")

    @Test
    fun `active from the power menu through an emergency call`() {
        openPowerMenu()
        assertTrue(watch.isActive)
        watch.onWindow("com.google.android.apps.safetyhub", "EmergencyDialerActivity")
        assertTrue(watch.isActive)
        watch.onWindow("com.example.dialer", "InCallActivity")
        assertTrue(watch.isActive)
    }

    @Test
    fun `ends with any other window`() {
        openPowerMenu()
        watch.onWindow("com.example.video", "Player")
        assertFalse(watch.isActive)
        watch.onWindow("com.google.android.apps.safetyhub", "EmergencyDialerActivity")
        assertFalse(watch.isActive)
    }

    @Test
    fun `other System UI windows do not start it, and end it`() {
        watch.onWindow("com.android.systemui", "com.android.systemui.volume.VolumeDialog")
        assertFalse(watch.isActive)
        openPowerMenu()
        watch.onWindow("com.android.systemui", "android.widget.FrameLayout")
        assertFalse(watch.isActive)
    }
}
