package net.alanc.touchlatch.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.telecom.TelecomManager
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager.LayoutParams
import android.view.accessibility.AccessibilityEvent
import net.alanc.touchlatch.Config
import net.alanc.touchlatch.R
import net.alanc.touchlatch.lock.CodeStore
import net.alanc.touchlatch.lock.EmergencyWatch
import net.alanc.touchlatch.lock.HandlerTimer
import net.alanc.touchlatch.lock.LockController
import net.alanc.touchlatch.lock.LockState
import net.alanc.touchlatch.overlay.EntryOverlay
import net.alanc.touchlatch.overlay.Menu
import net.alanc.touchlatch.overlay.OverlayWindow
import net.alanc.touchlatch.overlay.Padlock
import net.alanc.touchlatch.overlay.TouchRouter
import net.alanc.touchlatch.settings.SettingsActivity

/**
 * Shows the padlock and blocks touch while locked, in two layers:
 *
 * - The service asks for every touch before Android acts on it, system gestures included, and gets it instead of the
 *   rest of the system ([configureService]).
 * - A see-through window over the whole screen, the shield, takes any touch that gets past that: Android doesn't let a
 *   service capture touch while a screen reader explores by touch.
 *
 * Android undoes both when this process ends, so a crash never leaves touch blocked.
 *
 * TouchLatch steps aside on the phone's own lock screen, and for the power menu and the emergency calls it leads to, so
 * that unlocking the phone, turning it off and getting help always work.
 */
class TouchLatchService : AccessibilityService() {
    private lateinit var code: CodeStore
    private lateinit var lock: LockController
    private lateinit var shield: OverlayWindow
    private lateinit var padlock: Padlock
    private lateinit var menu: Menu
    private lateinit var entry: EntryOverlay
    private lateinit var touches: TouchRouter
    private lateinit var emergency: EmergencyWatch

    /** The padlock was opened, and not closed since. */
    private var open = false

    /** The screen is off, or on the phone's own lock screen. */
    private var phoneLocked = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            phoneLocked = when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> true
                Intent.ACTION_USER_PRESENT -> false
                else -> getSystemService(KeyguardManager::class.java).isKeyguardLocked
            }
            emergency.reset()
            render()
        }
    }

    override fun onServiceConnected() {
        code = CodeStore(this)
        lock = LockController(code, HandlerTimer(), Config.ENTRY_TIMEOUT_MS) { render() }
        shield = OverlayWindow(this, View(this), LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        padlock = Padlock(this, onTap = ::toggleMenu, onDrag = { menu.hide() })
        menu = Menu(this)
        entry = EntryOverlay(this) { if (!lock.submit(it)) entry.reject() }
        touches = TouchRouter(entry, menu, padlock)
        emergency = EmergencyWatch(getSystemService(TelecomManager::class.java)?.systemDialerPackage)
        // Exported, as USER_PRESENT comes from the System UI app. Android lets no ordinary app send any of the three.
        registerReceiver(
            screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            },
            RECEIVER_EXPORTED,
        )
        instance = this
        if (openWhenConnected) open()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance == this) {
            instance = null
            unregisterReceiver(screenReceiver)
            close()
        }
        return false
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (instance != this) return
        menu.close()
        padlock.settle()
        entry.settle()
    }

    override fun onMotionEvent(event: MotionEvent) = touches.route(event)

    /** A window came to the front. Only its app and class names are looked at, and only while locked. */
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!lock.state.isLocked) return
        emergency.onWindow(event.packageName?.toString().orEmpty(), event.className?.toString().orEmpty())
        render()
    }

    override fun onInterrupt() = Unit

    private fun open() {
        openWhenConnected = false
        open = true
        render()
    }

    private fun close() {
        open = false
        lock.release()
        render()
    }

    private fun toggleMenu() {
        if (menu.isOpen) menu.hide() else menu.show(menuItems(), padlock.box)
    }

    private fun menuItems() = if (lock.state.isLocked) {
        listOf(Menu.Item(R.drawable.ic_lock_open, R.string.unlock) { lock.beginEntry() })
    } else {
        listOf(
            Menu.Item(R.drawable.ic_lock, R.string.lock) { if (!lock.lock()) openSettings() },
            Menu.Item(R.drawable.ic_settings, R.string.settings, action = ::openSettings),
            Menu.Item(R.drawable.ic_close, R.string.close, R.color.danger, ::close),
        )
    }

    private fun openSettings() =
        startActivity(Intent(this, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    /** Makes the windows match the state. A lock that can't show its padlock or its entry is dropped, not kept. */
    private fun render() {
        if (!lock.state.isLocked) emergency.reset()
        val showing = open && !phoneLocked && !emergency.isActive
        if (!showing) lock.cancelEntry()
        val blocking = showing && lock.state.isLocked
        if (!showing) menu.close()
        padlock.locked = lock.state.isLocked

        // The padlock and its menu have to stack above the shield, so they are shown again after it.
        if (blocking && !shield.isShown) {
            padlock.hide()
            shield.show()
        }
        if (!blocking) shield.hide()
        val padlockShown = if (showing) padlock.show() else { padlock.hide(); false }

        val method = code.method
        val entering = showing && lock.state == LockState.ENTERING
        val entryShown = if (entering && method != null) entry.show(method) else { entry.hide(); false }

        configureService(capture = blocking, watchWindows = lock.state.isLocked)
        if (blocking && !padlockShown || entering && !entryShown) lock.release()
    }

    private fun configureService(capture: Boolean, watchWindows: Boolean) {
        val sources = if (capture) TOUCH_SOURCES else 0
        val events = if (watchWindows) AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED else 0
        val info = serviceInfo ?: return
        if (info.motionEventSources == sources && info.eventTypes == events) return
        info.motionEventSources = sources
        info.eventTypes = events
        serviceInfo = info
    }

    companion object {
        private const val TOUCH_SOURCES = InputDevice.SOURCE_TOUCHSCREEN or InputDevice.SOURCE_STYLUS or InputDevice.SOURCE_MOUSE

        private var instance: TouchLatchService? = null
        private var openWhenConnected = false

        val isConnected get() = instance != null
        val isLocked get() = instance?.lock?.state?.isLocked == true

        /** Shows the padlock now, or as soon as the service is turned on. */
        fun openPadlock() {
            openWhenConnected = true
            instance?.open()
        }
    }
}
