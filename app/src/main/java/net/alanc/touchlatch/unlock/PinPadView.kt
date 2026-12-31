package net.alanc.touchlatch.unlock

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import net.alanc.touchlatch.Config
import net.alanc.touchlatch.R
import net.alanc.touchlatch.overlay.dp
import net.alanc.touchlatch.overlay.icon
import kotlin.math.min

/** A number pad of round keys under a row of dots, one for each digit entered. It shrinks to fit a short screen. */
@SuppressLint("ViewConstructor")
class PinPadView(context: Context, private val onCode: (String) -> Unit) : ViewGroup(context), EntryView {
    override val view get() = this

    private val digits = StringBuilder()
    private val fullKey = context.dp(KEY_DP)
    private var key = fullKey
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.on_overlay)
        setShadowLayer(context.dp(SHADOW_DP), 0f, 0f, context.getColor(R.color.glyph_shadow))
    }

    init {
        setWillNotDraw(false)
        setAccessibilityDataSensitive(ACCESSIBILITY_DATA_SENSITIVE_YES)
        for (digit in 1..9) addDigit(digit)
        addView(KeyView(context, null, R.drawable.ic_backspace, context.getString(R.string.delete)) { edit { if (isNotEmpty()) setLength(length - 1) } })
        addDigit(0)
        addView(KeyView(context, null, R.drawable.ic_check, context.getString(R.string.done)) { if (digits.isNotEmpty()) onCode(digits.toString()) })
    }

    override fun reject() {
        shake()
        clear()
    }

    override fun clear() = edit { clear() }

    private fun addDigit(digit: Int) =
        addView(KeyView(context, digit.toString(), null, digit.toString()) { edit { if (length < Config.MAX_PIN_DIGITS) append(digit) } })

    private fun edit(change: StringBuilder.() -> Unit) {
        digits.change()
        invalidate()
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        fun limit(spec: Int) = if (MeasureSpec.getMode(spec) == MeasureSpec.UNSPECIFIED) Float.MAX_VALUE else MeasureSpec.getSize(spec).toFloat()
        key = minOf(fullKey, limit(widthSpec) / WIDTH, limit(heightSpec) / HEIGHT)
        val exactly = MeasureSpec.makeMeasureSpec(key.toInt(), MeasureSpec.EXACTLY)
        for (i in 0 until childCount) getChildAt(i).measure(exactly, exactly)
        setMeasuredDimension((key * WIDTH).toInt(), (key * HEIGHT).toInt())
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        for (i in 0 until childCount) {
            val x = (i % COLUMNS * key * (1 + GAP)).toInt()
            val y = (key * DOTS + i / COLUMNS * key * (1 + GAP)).toInt()
            getChildAt(i).layout(x, y, x + key.toInt(), y + key.toInt())
        }
    }

    override fun onDraw(canvas: Canvas) {
        val step = min(key * DOT_STEP, width.toFloat() / Config.MAX_PIN_DIGITS)
        var x = width / 2f - (digits.length - 1) * step / 2
        repeat(digits.length) {
            canvas.drawCircle(x, key * DOTS / 2, step * DOT_RADIUS, dot)
            x += step
        }
    }

    private companion object {
        const val KEY_DP = 76f
        const val SHADOW_DP = 3f
        const val COLUMNS = 3
        const val ROWS = 4

        // Everything below is in keys.
        const val GAP = 0.2f
        const val DOTS = 0.6f
        const val WIDTH = COLUMNS + (COLUMNS - 1) * GAP
        const val HEIGHT = ROWS + (ROWS - 1) * GAP + DOTS
        const val DOT_STEP = 0.32f
        const val DOT_RADIUS = 0.28f
    }
}

/** A round key with a digit or an icon exactly in its middle. */
@SuppressLint("ViewConstructor")
private class KeyView(context: Context, private val digit: String?, icon: Int?, label: String, onPress: () -> Unit) : View(context) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dp(1f)
        color = context.getColor(R.color.key_edge)
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.on_overlay)
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val icon: Drawable? = icon?.let { context.icon(it, context.getColor(R.color.on_overlay)) }
    private val ink = Rect()

    init {
        contentDescription = label
        setOnClickListener { onPress() }
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val center = width / 2f
        fill.color = context.getColor(if (isPressed) R.color.key_pressed else R.color.key)
        canvas.drawCircle(center, center, center, fill)
        canvas.drawCircle(center, center, center - edge.strokeWidth / 2, edge)
        if (digit != null) {
            // Centered by the digit's own ink: its text box has uneven room around it.
            text.textSize = width * DIGIT_SIZE
            text.getTextBounds(digit, 0, digit.length, ink)
            canvas.drawText(digit, center - ink.exactCenterX(), center - ink.exactCenterY(), text)
        }
        icon?.run {
            val half = (width * ICON_SIZE / 2).toInt()
            setBounds(center.toInt() - half, center.toInt() - half, center.toInt() + half, center.toInt() + half)
            draw(canvas)
        }
    }

    private companion object {
        /** Next to the key's width. */
        const val DIGIT_SIZE = 0.42f
        const val ICON_SIZE = 0.36f
    }
}
