package net.alanc.touchlatch.lock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergencyWatchTest {
    private val watch = EmergencyWatch(PHONE_APP, setOf(SAFETY, "com.android.phone"), setOf("com.example.maker/com.example.maker.Sos"))

    private fun powerMenu() = watch.onWindow(SYSTEM_UI, "com.android.systemui.globalactions.Dialog")
    private fun dialer() = watch.onWindow(SAFETY, "$SAFETY.emergencydialer.ui.EmergencyDialerActivity")
    private fun shade() = watch.onWindow(SYSTEM_UI, "android.widget.FrameLayout")
    private fun video() = watch.onWindow("com.example.video", "Player")
    private fun phone() = watch.onWindow(PHONE_APP, "InCallActivity")

    @Test
    fun `active from the power menu through an emergency call`() {
        for (open in listOf(::powerMenu, ::dialer, ::phone)) {
            open()
            assertTrue(watch.isActive)
        }
        video()
        assertFalse(watch.isActive)
    }

    @Test
    fun `an emergency screen starts it however it opened`() {
        dialer()
        assertTrue(watch.isActive)
        video()
        assertFalse(watch.isActive)
        watch.onWindow("com.android.phone", "com.android.phone.EmergencyDialer")
        assertTrue(watch.isActive)
        video()
        watch.onWindow("com.example.maker", "com.example.maker.Sos")
        assertTrue(watch.isActive)
    }

    @Test
    fun `the notification shade does not end it over an emergency screen`() {
        dialer()
        shade()
        assertTrue(watch.isActive)
        video()
        assertFalse(watch.isActive)
    }

    @Test
    fun `the emergency dialer counts again when it returns`() {
        dialer()
        video()
        dialer()
        assertTrue(watch.isActive)
    }

    @Test
    fun `the phone app counts again when it returns, but only after an emergency screen`() {
        phone()
        assertFalse(watch.isActive)
        dialer()
        phone()
        video()
        assertFalse(watch.isActive)
        phone()
        assertTrue(watch.isActive)
        watch.onScreenOff()
        assertFalse(watch.isActive)
        phone()
        assertTrue(watch.isActive)
        watch.reset()
        phone()
        assertFalse(watch.isActive)
    }

    @Test
    fun `an ordinary app can not pass for an emergency screen`() {
        watch.onWindow("com.example.game", "$SAFETY.emergencydialer.ui.EmergencyDialerActivity")
        assertFalse(watch.isActive)
        watch.onWindow("com.example.game", "com.android.systemui.globalactions.Dialog")
        assertFalse(watch.isActive)
        // An app that took the name of an emergency app this phone doesn't have.
        val without = EmergencyWatch(PHONE_APP, emptySet(), emptySet())
        without.onWindow(SAFETY, "$SAFETY.emergencydialer.ui.EmergencyDialerActivity")
        assertFalse(without.isActive)
        without.onWindow(SYSTEM_UI, "com.android.systemui.globalactions.Dialog")
        without.onWindow(SAFETY, "$SAFETY.emergencydialer.ui.EmergencyDialerActivity")
        assertFalse(without.isActive)
    }

    @Test
    fun `the settings of the emergency apps do not start it, and end it`() {
        watch.onWindow("com.android.phone", "com.android.phone.CallFeaturesSetting")
        assertFalse(watch.isActive)
        watch.onWindow(SAFETY, "$SAFETY.emergencysos.settings.EmergencySosSettingsActivity")
        assertFalse(watch.isActive)
        dialer()
        watch.onWindow(SAFETY, "android.app.AlertDialog")
        assertTrue(watch.isActive)
        watch.onWindow("com.android.phone", "com.android.phone.CallFeaturesSetting")
        assertFalse(watch.isActive)
    }

    @Test
    fun `other System UI windows do not start it, and end the power menu`() {
        watch.onWindow(SYSTEM_UI, "com.android.systemui.volume.VolumeDialog")
        assertFalse(watch.isActive)
        powerMenu()
        shade()
        assertFalse(watch.isActive)
    }

    private companion object {
        const val PHONE_APP = "com.example.dialer"
        const val SYSTEM_UI = "com.android.systemui"
        const val SAFETY = "com.google.android.apps.safetyhub"
    }
}
