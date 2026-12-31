package net.alanc.touchlatch.lock

/**
 * Follows the windows that come to the front while touch is locked, to keep out of the way of emergencies. It is active
 * while the power menu or one of the system's emergency screens is in front, however it got there. From there it stays
 * active through the rest of the emergency apps (but not their settings), through the phone app, where the call goes on,
 * and under System UI's own windows, such as the notification shade. Any other window ends it.
 *
 * Android makes sure that an app can only give its own package name, but it can give any class name. So every match is
 * on a package that belongs to the system, and an ordinary app can't pass for one.
 */
class EmergencyWatch(
    private val phoneApp: String?,
    /** Which of [EMERGENCY_APPS] are really the system's here, and not another app that took the name. */
    private val emergencyApps: Set<String>,
    /** This phone's own emergency dialers, as [screen] names. */
    private val dialers: Set<String>,
) {
    private enum class Front { POWER_MENU, EMERGENCY, OTHER }

    private var front = Front.OTHER

    /** An emergency screen led to the phone app, maybe for a call, so the phone app now counts whenever it returns. */
    private var calling = false

    val isActive get() = front != Front.OTHER

    /** A window of [packageName], of the class [className], came to the front. */
    fun onWindow(packageName: String, className: String) {
        front = when {
            packageName == SYSTEM_UI -> when {
                POWER_MENU_CLASSES.any { it in className } -> Front.POWER_MENU
                // The notification shade and the like, over an emergency screen. That tells when it is in front again.
                front == Front.EMERGENCY -> Front.EMERGENCY
                else -> Front.OTHER
            }
            isEmergencyScreen(packageName, className) -> Front.EMERGENCY
            isActive && packageName in emergencyApps && !className.contains("setting", ignoreCase = true) -> Front.EMERGENCY
            packageName == phoneApp && (isActive || calling) -> {
                calling = true
                Front.EMERGENCY
            }
            else -> Front.OTHER
        }
    }

    /** The screen went off: whatever was in front will say so if it comes back. */
    fun onScreenOff() {
        front = Front.OTHER
    }

    fun reset() {
        front = Front.OTHER
        calling = false
    }

    private fun isEmergencyScreen(packageName: String, className: String): Boolean {
        val screen = screen(packageName, className)
        return screen in dialers || packageName in emergencyApps && EMERGENCY_SCREENS.any(screen::startsWith)
    }

    companion object {
        private const val SYSTEM_UI = "com.android.systemui"

        /** Android 16's own class, and the general one that Android 17 gives. */
        private val POWER_MENU_CLASSES = listOf(".globalactions.", ".SystemUIDialog")

        /** The emergency screens known by name; one that ends in a dot stands for all in that part of the app. */
        private val EMERGENCY_SCREENS = listOf(
            screen("com.android.phone", "com.android.phone.EmergencyDialer"),
            screen("com.android.phone", "com.android.phone.EmergencyCallbackModeExitDialog"),
            screen("com.android.server.telecom", "com.android.server.telecom.EmergencyCallActivity"),
            screen("com.android.emergency", "com.android.emergency.action."),
            screen("com.google.android.apps.safetyhub", "com.google.android.apps.safetyhub.emergencydialer.ui."),
            screen("com.google.android.apps.safetyhub", "com.google.android.apps.safetyhub.emergencysos.ui."),
            screen("com.google.android.apps.safetyhub", "com.google.android.apps.safetyhub.emergencyrecording.ui."),
            screen("com.google.android.apps.safetyhub", "com.google.android.apps.safetyhub.carcrash.CarCrashActivity"),
        )

        /** The apps those screens belong to. */
        val EMERGENCY_APPS = EMERGENCY_SCREENS.map { it.substringBefore('/') }.toSet()

        fun screen(packageName: String, className: String) = "$packageName/$className"
    }
}
