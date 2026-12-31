package net.alanc.touchlatch.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import net.alanc.touchlatch.overlay.Placement.Box
import net.alanc.touchlatch.overlay.Placement.Point

/**
 * One window over everything on screen, status and navigation bars included. It never takes the keyboard focus, so the
 * app below goes on as if nothing were there.
 *
 * Its type is only open to accessibility services. Windows stack in the order they were first shown.
 */
class OverlayWindow(
    context: Context,
    val view: View,
    width: Int,
    height: Int,
    private val touchable: Boolean = true,
    /** Kept out of screenshots, recordings and casting. */
    secret: Boolean = false,
) {
    private val windows = context.getSystemService(WindowManager::class.java)
    private val params = LayoutParams(
        width,
        height,
        LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_LAYOUT_IN_SCREEN or LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            LayoutParams.FLAG_HARDWARE_ACCELERATED or LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            (if (touchable) 0 else LayoutParams.FLAG_NOT_TOUCHABLE) or (if (secret) LayoutParams.FLAG_SECURE else 0),
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        fitInsetsTypes = 0
        layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }

    var isShown = false
        private set

    private val takesTouches get() = isShown && params.flags and LayoutParams.FLAG_NOT_TOUCHABLE == 0

    /** Shows the window with its top left corner at [x], [y]. False if Android refused it. */
    fun show(x: Int = 0, y: Int = 0): Boolean {
        params.x = x
        params.y = y
        setTouchable(touchable)
        if (isShown) return update()
        return try {
            windows.addView(view, params)
            isShown = true
            true
        } catch (e: RuntimeException) {
            Log.w(TAG, "Could not show a window", e)
            false
        }
    }

    fun move(x: Int, y: Int) {
        params.x = x
        params.y = y
        update()
    }

    /** Lets touches through, for a window on its way out. */
    fun ignoreTouches() {
        setTouchable(false)
        update()
    }

    fun hide() {
        if (!isShown) return
        isShown = false
        try {
            windows.removeViewImmediate(view)
        } catch (e: RuntimeException) {
            Log.w(TAG, "The window was already gone", e)
        }
    }

    /** Whether a touch at this point of the screen is this window's. */
    fun takesTouchAt(x: Int, y: Int): Boolean {
        if (!takesTouches) return false
        return Box(params.x, params.y, params.x + view.width, params.y + view.height).contains(x, y)
    }

    /** Hands the window a touch given in screen coordinates. */
    fun dispatch(screenEvent: MotionEvent) {
        val event = MotionEvent.obtain(screenEvent)
        event.offsetLocation(-params.x.toFloat(), -params.y.toFloat())
        view.dispatchTouchEvent(event)
        event.recycle()
    }

    private fun setTouchable(on: Boolean) {
        params.flags = if (on) params.flags and LayoutParams.FLAG_NOT_TOUCHABLE.inv() else params.flags or LayoutParams.FLAG_NOT_TOUCHABLE
    }

    private fun update(): Boolean {
        if (!isShown) return false
        return try {
            windows.updateViewLayout(view, params)
            true
        } catch (e: RuntimeException) {
            Log.w(TAG, "Could not update a window", e)
            false
        }
    }

    private companion object {
        const val TAG = "OverlayWindow"
    }
}

/** The screen now, and its part clear of the system bars and cutouts (whether or not the bars are showing). */
class Screen(context: Context) {
    private val metrics = context.getSystemService(WindowManager::class.java).maximumWindowMetrics
    val insets: android.graphics.Insets = metrics.windowInsets.getInsetsIgnoringVisibility(
        WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
    )
    val usable = metrics.bounds.let {
        Box(insets.left, insets.top, it.width() - insets.right, it.height() - insets.bottom)
    }
    val size = Point(metrics.bounds.width(), metrics.bounds.height())
}
