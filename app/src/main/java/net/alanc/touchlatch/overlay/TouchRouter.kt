package net.alanc.touchlatch.overlay

import android.view.MotionEvent

/**
 * While locked, the accessibility service gets every touch before any window does. This hands the ones meant for
 * TouchLatch's own windows to them, and drops the rest.
 */
class TouchRouter(private val entry: EntryOverlay, private val menu: Menu, private val padlock: Padlock) {
    private var target: OverlayWindow? = null

    fun route(event: MotionEvent) {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            val x = event.rawX.toInt()
            val y = event.rawY.toInt()
            // From the top one down.
            target = listOf(entry.window, menu.window, padlock.window).find { it.takesTouchAt(x, y) }
            if (target != menu.window && target != padlock.window) menu.hide()
        }
        target?.takeIf { it.isShown }?.dispatch(event)
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) target = null
    }
}
