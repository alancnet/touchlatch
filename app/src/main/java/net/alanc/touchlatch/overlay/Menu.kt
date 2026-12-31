package net.alanc.touchlatch.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager.LayoutParams
import android.view.animation.AccelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import net.alanc.touchlatch.Config
import net.alanc.touchlatch.R
import net.alanc.touchlatch.overlay.Placement.Box

/** The small menu beside the padlock. Choosing something or touching outside closes it. */
class Menu(private val context: Context) {
    class Item(val icon: Int, val label: Int, val color: Int = R.color.on_overlay, val action: () -> Unit)

    private val card = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(R.color.menu_background, CARD_RADIUS_DP)
        elevation = context.dp(MARGIN_DP)
        setPadding(context.px(MARGIN_DP))
    }

    @SuppressLint("ClickableViewAccessibility") // Only watches for touches outside.
    private val root = FrameLayout(context).apply {
        clipToPadding = false
        setPadding(context.px(MARGIN_DP))
        addView(card)
        setOnTouchListener { _, event ->
            // A touch on the padlock isn't outside: the padlock closes the menu itself.
            if (event.actionMasked == MotionEvent.ACTION_OUTSIDE && !onAnchor(event)) hide()
            false
        }
    }
    private val width = context.px(Config.MENU_WIDTH_DP)
    private var anchor = Box(0, 0, 0, 0)

    private val window = OverlayWindow(context, root, width, LayoutParams.WRAP_CONTENT)

    /** Showing, and not on its way out. */
    var isOpen = false
        private set

    fun show(items: List<Item>, anchor: Box) {
        close()
        this.anchor = anchor
        card.removeAllViews()
        items.forEach { card.addView(row(it)) }
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED)
        val spot = Placement.beside(anchor, width, root.measuredHeight, Screen(context).usable, context.px(Config.MENU_GAP_DP))
        if (!window.show(spot.x, spot.y)) return
        isOpen = true
        root.pivotX = spot.pivotX.toFloat()
        root.pivotY = spot.pivotY.toFloat()
        root.alpha = 0f
        root.scaleX = CLOSED_SCALE
        root.scaleY = CLOSED_SCALE
        root.animate().alpha(1f).scaleX(1f).scaleY(1f)
            .setDuration(Config.MENU_OPEN_MS).setInterpolator(OvershootInterpolator(OVERSHOOT)).withEndAction(null)
    }

    fun hide() {
        if (!isOpen) return
        isOpen = false
        window.ignoreTouches()
        root.animate().alpha(0f).scaleX(CLOSED_SCALE).scaleY(CLOSED_SCALE)
            .setDuration(Config.MENU_CLOSE_MS).setInterpolator(AccelerateInterpolator()).withEndAction(window::hide)
    }

    /** Takes it away at once. */
    fun close() {
        isOpen = false
        root.animate().cancel()
        window.hide()
    }

    /** Android gives a touch in another app's window as (0, 0), which is never the padlock. */
    private fun onAnchor(event: MotionEvent) = anchor.contains(event.rawX.toInt(), event.rawY.toInt())

    private fun row(item: Item) = TextView(context).apply {
        val color = context.getColor(item.color)
        val icon = context.icon(item.icon, color)
        val iconSize = context.px(ICON_DP)
        icon.setBounds(0, 0, iconSize, iconSize)
        setCompoundDrawablesRelative(icon, null, null, null)
        compoundDrawablePadding = context.px(ROW_PADDING_DP)
        gravity = Gravity.CENTER_VERTICAL
        minHeight = context.px(ROW_HEIGHT_DP)
        setPadding(context.px(ROW_PADDING_DP), 0, context.px(ROW_PADDING_DP), 0)
        setText(item.label)
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, TEXT_SP)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        background = pressable()
        setOnClickListener {
            hide()
            item.action()
        }
    }

    private fun pressable(): Drawable = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), rounded(R.color.pressed, ROW_RADIUS_DP))
        addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
    }

    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply {
        setColor(context.getColor(color))
        cornerRadius = context.dp(radius)
    }

    private fun View.setPadding(all: Int) = setPadding(all, all, all, all)

    private companion object {
        const val MARGIN_DP = 6f
        const val CARD_RADIUS_DP = 22f
        const val ROW_RADIUS_DP = 16f
        const val ROW_HEIGHT_DP = 46f
        const val ROW_PADDING_DP = 14f
        const val ICON_DP = 22f
        const val TEXT_SP = 16f
        const val CLOSED_SCALE = 0.5f
        const val OVERSHOOT = 1.4f
    }
}
