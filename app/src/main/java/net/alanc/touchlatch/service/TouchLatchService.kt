package net.alanc.touchlatch.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager.LayoutParams
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import net.alanc.touchlatch.R
import net.alanc.touchlatch.lock.CodeStore
import net.alanc.touchlatch.lock.EmergencyWatch
import net.alanc.touchlatch.lock.HandlerTimer
import net.alanc.touchlatch.lock.LockController
import net.alanc.touchlatch.lock.LockState
import net.alanc.touchlatch.lock.Watchdog
import net.alanc.touchlatch.overlay.EntryOverlay
import net.alanc.touchlatch.overlay.Menu
import net.alanc.touchlatch.overlay.OverlayWindow
import net.alanc.touchlatch.overlay.Padlock
import net.alanc.touchlatch.overlay.ScreenReaderWarning
import net.alanc.touchlatch.overlay.TouchRouter
import net.alanc.touchlatch.settings.Choices
import net.alanc.touchlatch.settings.SettingsActivity

/**
 * Shows the padlock and blocks touch while locked, in two layers:
 *
 * - The service asks for every touch before Android acts on it, system gestures included, and gets it instead of the
 *   rest of the system ([configureService]).
 * - A see-through window over the whole screen, the shield, takes any touch that gets past that: Android doesn't let a
 *   service capture touch while a screen reader explores by touch.
 *
 * Android undoes both when this process ends. A crash ends it at once ([onCreate]), and so does the [watchdog] when the
 * main thread is stuck. A restarted service begins by letting go ([onServiceConnected]). So either one clears the lock.
 *
 * TouchLatch steps aside on the phone's own lock screen, and for the power menu and the system's emergency screens, so that
 * unlocking the phone, turning it off and getting help always work.
 */
class TouchLatchService : AccessibilityService() {
    private lateinit var code: CodeStore
    private lateinit var lock: LockController
    private lateinit var shield: OverlayWindow
    private lateinit var padlock: Padlock
    private lateinit var menu: Menu
    private lateinit var entry: EntryOverlay
    private lateinit var screenReaderWarning: ScreenReaderWarning
    private lateinit var touches: TouchRouter
    private lateinit var emergency: EmergencyWatch

    /** Runs while touch is blocked. Its messages are asynchronous: others can be held up while the screen isn't drawing. */
    private val watchdog = Handler.createAsync(Looper.getMainLooper()).let { main ->
        Watchdog(ask = { main.post(it) }, onStuck = ::endProcess)
    }

    /** The padlock was opened, and not closed since. */
    private var open = false

    /** The screen is off, or on the phone's own lock screen. */
    private var phoneLocked = false

    /** What Android was last told to send here; null until it was told anything. */
    private var reception: Reception? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            phoneLocked = when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> true
                Intent.ACTION_USER_PRESENT -> false
                else -> getSystemService(KeyguardManager::class.java).isKeyguardLocked
            }
            // Not when it comes back on: a window that was in front by then has said so already.
            if (intent.action == Intent.ACTION_SCREEN_OFF) emergency.onScreenOff()
            render()
        }
    }

    /**
     * Ends the process at once when it crashes. Left to Android, a second crash in a row would keep the dead process
     * around behind a "keeps stopping" dialog, still taking every touch. The error is already in the system log by then.
     */
    override fun onCreate() {
        super.onCreate()
        Thread.setDefaultUncaughtExceptionHandler { _, _ -> endProcess() }
    }

    private fun endProcess() = Process.killProcess(Process.myPid())

    override fun onServiceConnected() {
        // First of all: after a crash while locked, Android restarts the service still set to take every touch.
        reception = null
        configureService(capture = false, watchWindows = false)
        code = CodeStore(this)
        val choices = Choices(this)
        lock = LockController(code, HandlerTimer(), { choices.entryTimeoutSeconds.value * 1_000L }) { render() }
        shield = OverlayWindow(this, View(this), LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        padlock = Padlock(this, choices.padlockTransparency, onTap = ::onPadlockTap, onDrag = { menu.hide() })
        menu = Menu(this)
        entry = EntryOverlay(this) { if (!lock.submit(it)) entry.reject() }
        screenReaderWarning = ScreenReaderWarning(this, onConfirm = ::lockNow)
        touches = TouchRouter(entry, padlock)
        emergency = emergencyWatch(this)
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

    /**
     * A window came to the front. Only its app and class names are looked at, and only while locked. The same event with a
     * kind of content change is about a part of a window, often one on its way out behind the others.
     */
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!lock.state.isLocked || event.contentChangeTypes != 0) return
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

    /** Locked, a tap goes straight to the code entry; unlocked, it opens or closes the menu. */
    private fun onPadlockTap() = when {
        lock.state.isLocked -> lock.beginEntry()
        menu.isOpen -> menu.hide()
        else -> menu.show(menuItems(), padlock.box)
    }

    private fun menuItems() = listOf(
        Menu.Item(R.drawable.ic_lock, R.string.lock, action = ::onLockChosen),
        Menu.Item(R.drawable.ic_settings, R.string.settings, action = ::openSettings),
        Menu.Item(R.drawable.ic_close, R.string.close, R.color.danger, ::close),
    )

    private fun onLockChosen() = when {
        !code.isSet -> openSettings()
        getSystemService(AccessibilityManager::class.java).isTouchExplorationEnabled -> screenReaderWarning.show()
        else -> lockNow()
    }

    private fun lockNow() {
        if (!lock.lock()) openSettings()
    }

    private fun openSettings() =
        startActivity(Intent(this, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    /** Makes the windows match the state. A lock that can't show its padlock or its entry is dropped, not kept. */
    private fun render() {
        if (!lock.state.isLocked) emergency.reset()
        val showing = open && !phoneLocked && !emergency.isActive
        if (!showing) lock.cancelEntry()
        val blocking = showing && lock.state.isLocked
        if (blocking) watchdog.start()
        if (!showing) menu.close()
        if (!showing || blocking) screenReaderWarning.close()
        padlock.locked = lock.state.isLocked

        // The padlock has to stack above the shield, so it is shown again after it.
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
        if (!blocking) watchdog.stop()
        if (blocking && !padlockShown || entering && !entryShown) lock.release()
    }

    /**
     * Tells Android what to send here. Compared with what was last sent, never with what [getServiceInfo] says: after a
     * crash that reads as cleared while Android still goes by the old settings.
     */
    private fun configureService(capture: Boolean, watchWindows: Boolean) {
        val wanted = Reception(
            touches = if (capture) TOUCH_SOURCES else 0,
            events = if (watchWindows) AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED else 0,
        )
        if (wanted == reception) return
        val info = serviceInfo ?: return
        info.motionEventSources = wanted.touches
        info.eventTypes = wanted.events
        serviceInfo = info
        reception = wanted
    }

    private data class Reception(val touches: Int, val events: Int)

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

        /** The padlock's transparency was changed. */
        fun refreshPadlock() {
            instance?.padlock?.applyTransparency()
        }
    }
}
