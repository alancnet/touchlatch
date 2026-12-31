package net.alanc.touchlatch.unlock

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import android.view.View
import net.alanc.touchlatch.R
import net.alanc.touchlatch.overlay.dp
import kotlin.math.hypot

/** A grid of dots to draw a pattern through: white with a black shadow, on a see-through dark card. */
@SuppressLint("ViewConstructor")
class PatternView(context: Context, private val onCode: (String) -> Unit) : View(context), EntryView {
    override val view get() = this

    private val pattern = PatternPath()
    private var finger: Pair<Float, Float>? = null
    private val line = Path()
    private val dotRadius = context.dp(DOT_RADIUS_DP)

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.on_overlay)
        setShadowLayer(context.dp(SHADOW_DP), 0f, context.dp(1f), context.getColor(R.color.glyph_shadow))
    }
    private val linePaint = Paint(dotPaint).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dp(LINE_DP)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    init {
        contentDescription = context.getString(R.string.pattern_entry)
        setAccessibilityDataSensitive(ACCESSIBILITY_DATA_SENSITIVE_YES)
        background = GradientDrawable().apply {
            setColor(context.getColor(R.color.pattern_card))
            cornerRadius = context.dp(CARD_RADIUS_DP)
        }
    }

    override fun reject() {
        shake()
        clear()
    }

    override fun clear() {
        pattern.clear()
        finger = null
        invalidate()
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        fun fit(spec: Int) = resolveSize(context.dp(SIZE_DP).toInt(), spec)
        val side = minOf(fit(widthSpec), fit(heightSpec))
        setMeasuredDimension(side, side)
    }

    override fun onDraw(canvas: Canvas) {
        if (pattern.dots.isNotEmpty()) {
            line.rewind()
            pattern.dots.forEachIndexed { i, dot ->
                if (i == 0) line.moveTo(centerOf(dot % PatternPath.SIZE), centerOf(dot / PatternPath.SIZE))
                else line.lineTo(centerOf(dot % PatternPath.SIZE), centerOf(dot / PatternPath.SIZE))
            }
            finger?.let { (x, y) -> line.lineTo(x, y) }
            canvas.drawPath(line, linePaint)
        }
        for (dot in 0 until PatternPath.DOTS) {
            val radius = if (dot in pattern.dots) dotRadius * VISITED_SCALE else dotRadius
            canvas.drawCircle(centerOf(dot % PatternPath.SIZE), centerOf(dot / PatternPath.SIZE), radius, dotPaint)
        }
    }

    @SuppressLint("ClickableViewAccessibility") // A pattern is drawn, never clicked.
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                clear()
                parent?.requestDisallowInterceptTouchEvent(true)
                visit(event.x, event.y)
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.historySize) visit(event.getHistoricalX(i), event.getHistoricalY(i))
                visit(event.x, event.y)
            }
            MotionEvent.ACTION_UP -> {
                finger = null
                if (pattern.dots.isNotEmpty()) onCode(pattern.code())
            }
            MotionEvent.ACTION_CANCEL -> clear()
        }
        invalidate()
        return true
    }

    private fun visit(x: Float, y: Float) {
        finger = x to y
        val reach = width / PatternPath.SIZE * REACH
        val near = (0 until PatternPath.DOTS).find {
            hypot(x - centerOf(it % PatternPath.SIZE), y - centerOf(it / PatternPath.SIZE)) < reach
        }
        near?.let(pattern::add)
    }

    /** The middle of a row or column. */
    private fun centerOf(index: Int) = width * (index + 0.5f) / PatternPath.SIZE

    private companion object {
        const val SIZE_DP = 300f
        const val CARD_RADIUS_DP = 28f
        const val DOT_RADIUS_DP = 8f
        const val VISITED_SCALE = 1.5f
        const val LINE_DP = 5f
        const val SHADOW_DP = 4f

        /** How near a dot counts as on it, next to the space between dots. */
        const val REACH = 0.32f
    }
}
