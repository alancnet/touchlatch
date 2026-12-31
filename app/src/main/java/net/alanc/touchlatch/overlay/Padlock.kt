package net.alanc.touchlatch.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import net.alanc.touchlatch.Config
import net.alanc.touchlatch.R
import net.alanc.touchlatch.overlay.Placement.Box
import net.alanc.touchlatch.overlay.Placement.Point
import net.alanc.touchlatch.overlay.Placement.Rest
import net.alanc.touchlatch.overlay.Placement.Side
import net.alanc.touchlatch.settings.Choice
import kotlin.math.roundToInt

/**
 * The floating padlock: a window with the drawing, which lets touches through, and an invisible one on its middle that
 * takes them, so that the glow never gets in the way of the app below. It can be dragged anywhere, and glides to the
 * nearer side when let go.
 */
class Padlock(
    private val context: Context,
    private val transparency: Choice,
    private val onTap: () -> Unit,
    private val onDrag: () -> Unit,
) {
    private val drawingSize = context.px(Config.PADLOCK_WINDOW_DP)
    private val touchSize = context.px(Config.PADLOCK_TOUCH_DP)
    private val margin = context.px(Config.PADLOCK_MARGIN_DP)

    private val drawing = PadlockView(context)
    private val drawingWindow = OverlayWindow(context, drawing, drawingSize, drawingSize, touchable = false)
    private val touchView = TouchView()

    /** The window that takes the padlock's touches. */
    val window = OverlayWindow(context, touchView, touchSize, touchSize)

    private val spot = context.getSharedPreferences("padlock", Context.MODE_PRIVATE)
    private var rest = Rest(
        if (spot.getBoolean(LEFT, false)) Side.LEFT else Side.RIGHT,
        spot.getFloat(Y, Config.PADLOCK_START_Y),
    )
    private var center = Point(0, 0)
    private var glide: ValueAnimator? = null

    /** The padlock's touch square on the screen. */
    val box: Box
        get() = Box(center.x - touchSize / 2, center.y - touchSize / 2, center.x + touchSize / 2, center.y + touchSize / 2)

    var locked = false
        set(value) {
            field = value
            drawing.locked = value
            touchView.contentDescription = context.getString(if (value) R.string.padlock_locked else R.string.padlock_unlocked)
        }

    init {
        locked = false
    }

    /** Shows it where it was left. False if it can't be shown whole, in which case none of it is. */
    fun show(): Boolean {
        if (window.isShown && drawingWindow.isShown) return true
        center = restingPoint()
        val shown = drawingWindow.show(center.x - drawingSize / 2, center.y - drawingSize / 2) && window.show(box.left, box.top)
        if (!shown) hide() else popIn()
        return shown
    }

    fun hide() {
        glide?.cancel()
        window.hide()
        drawingWindow.hide()
    }

    /** Puts it back in its place, after the screen changed. */
    fun settle() {
        glide?.cancel()
        touchView.abandon()
        moveTo(restingPoint())
    }

    private fun restingPoint() = Placement.center(rest, touchSize / 2, Screen(context).usable, margin)

    private fun moveTo(point: Point) {
        center = point
        drawingWindow.move(center.x - drawingSize / 2, center.y - drawingSize / 2)
        window.move(box.left, box.top)
    }

    /** Takes on the transparency chosen in Settings. Only the drawing does: touches go to a window of their own. */
    fun applyTransparency() {
        drawing.animate().alpha(opacity)
    }

    private val opacity get() = 1 - transparency.value / 100f

    private fun popIn() {
        drawing.alpha = 0f
        drawing.scaleX = 0.5f
        drawing.scaleY = 0.5f
        drawing.animate().alpha(opacity).scaleX(1f).scaleY(1f)
            .setDuration(Config.PADLOCK_GLIDE_MS).setInterpolator(OvershootInterpolator())
    }

    private fun drop() {
        rest = Placement.rest(center, Screen(context).usable)
        spot.edit().putBoolean(LEFT, rest.side == Side.LEFT).putFloat(Y, rest.y).apply()
        glideToRest()
    }

    private fun glideToRest() {
        val from = center
        val to = restingPoint()
        glide = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = Config.PADLOCK_GLIDE_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val at = it.animatedValue as Float
                moveTo(Point(from.x + ((to.x - from.x) * at).roundToInt(), from.y + ((to.y - from.y) * at).roundToInt()))
            }
            start()
        }
    }

    private inner class TouchView : View(context) {
        private val gesture = DragGesture(ViewConfiguration.get(context).scaledTouchSlop)
        private var grabbedAt = Point(0, 0)
        private var abandoned = false

        init {
            isClickable = true // Tells screen readers that they can press it.
        }

        /** Lets go of a touch under way: the screen it began on is gone. */
        fun abandon() {
            abandoned = true
        }

        override fun performClick(): Boolean {
            super.performClick()
            onTap()
            return true
        }

        @SuppressLint("ClickableViewAccessibility") // A tap ends in performClick.
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                abandoned = false
                val gliding = glide?.isRunning == true
                glide?.cancel()
                grabbedAt = center
                gesture.down(event.rawX, event.rawY, gliding)
                drawing.stir()
                return true
            }
            if (abandoned) return true
            when (event.actionMasked) {
                MotionEvent.ACTION_MOVE -> gesture.move(event.rawX, event.rawY)
                MotionEvent.ACTION_UP -> gesture.up(canceled = false)
                MotionEvent.ACTION_CANCEL -> gesture.up(canceled = true)
                else -> return true
            }.forEach(::act)
            return true
        }

        private fun act(action: DragGesture.Action) = when (action) {
            DragGesture.Started -> onDrag()
            is DragGesture.Move -> moveTo(
                Placement.keepInside(
                    Point(grabbedAt.x + action.dx, grabbedAt.y + action.dy), touchSize / 2, Screen(context).usable, margin,
                ),
            )
            DragGesture.Drop -> drop()
            DragGesture.Resume -> glideToRest()
            DragGesture.Tap -> { performClick(); Unit }
        }
    }

    private companion object {
        const val LEFT = "left"
        const val Y = "y"
    }
}
