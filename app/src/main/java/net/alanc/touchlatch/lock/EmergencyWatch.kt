package net.alanc.touchlatch.lock

/**
 * Follows the windows Android opens while touch is locked, to keep out of the way of emergencies: from the moment the
 * power menu shows, for as long as only it, the emergency screens it leads to, or the phone app are in front. The
 * emergency screens and the phone app don't start this by themselves, only the power menu does.
 */
class EmergencyWatch(private val phoneApp: String?) {
    var isActive = false
        private set

    /** A window of [packageName], of the class [className], came to the front. */
    fun onWindow(packageName: String, className: String) {
        isActive = isPowerMenu(packageName, className) ||
            isActive && (packageName in EMERGENCY_APPS || packageName == phoneApp)
    }

    fun reset() {
        isActive = false
    }

    private fun isPowerMenu(packageName: String, className: String) =
        packageName == SYSTEM_UI && POWER_MENU_CLASSES.any { it in className }

    private companion object {
        const val SYSTEM_UI = "com.android.systemui"

        /** Android 16's own class, and the general one that Android 17 gives. */
        val POWER_MENU_CLASSES = listOf(".globalactions.", ".SystemUIDialog")
        val EMERGENCY_APPS = setOf("com.android.phone", "com.android.emergency", "com.google.android.apps.safetyhub")
    }
}
