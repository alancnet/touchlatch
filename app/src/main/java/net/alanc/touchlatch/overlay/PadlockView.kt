package net.alanc.touchlatch.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import android.view.View
import android.view.animation.LinearInterpolator
import net.alanc.touchlatch.Config
import net.alanc.touchlatch.R
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin

/**
 * The padlock's drawing: a glossy sphere of slowly turning colors, with a glow and a padlock glyph. Both the glyph and
 * the colors say whether touch is locked.
 */
class PadlockView(context: Context) : View(context) {
    private class Look(val glyph: Int, val colors: IntArray)

    private val open = Look(R.drawable.ic_lock_open, colors(R.color.open_1, R.color.open_2, R.color.open_3))
    private val closed = Look(R.drawable.ic_lock, colors(R.color.closed_1, R.color.closed_2, R.color.closed_3))

    private val diameter = context.dp(Config.PADLOCK_DP)
    private val radius = diameter / 2
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dp(RING_DP)
        color = context.getColor(R.color.padlock_ring)
    }
    private var body = bodyOf(open)
    private var glyph = glyphOf(open)

    private val motion = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = Config.PADLOCK_TURN_MS
        interpolator = LinearInterpolator()
        addUpdateListener { invalidate() }
    }

    var locked = false
        set(value) {
            if (field == value) return
            field = value
            applyLook()
            stir()
        }

    init {
        // Shaders are laid out around (0, 0), the sphere's center.
        val white = context.getColor(R.color.padlock_highlight)
        val black = context.getColor(R.color.padlock_shade)
        highlight.shader = RadialGradient(
            -0.18f * diameter, -0.22f * diameter, 0.99f * diameter,
            intArrayOf(white, withAlpha(white, 0.15f), withAlpha(white, 0f)), floatArrayOf(0f, 0.2f, 0.4f), Shader.TileMode.CLAMP,
        )
        shade.shader = RadialGradient(
            0.2f * diameter, 0.3f * diameter, 1.06f * diameter,
            intArrayOf(black, withAlpha(black, 0f)), floatArrayOf(0f, 0.55f), Shader.TileMode.CLAMP,
        )
        applyLook()
    }

    /** Turns the colors once and breathes, ending where it began. */
    fun stir() {
        if (isAttachedToWindow) motion.start()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        motion.start()
    }

    override fun onDetachedFromWindow() {
        motion.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val at = if (motion.isRunning) motion.animatedFraction else 0f
        canvas.translate(width / 2f, height / 2f)
        canvas.drawCircle(0f, 0f, radius * GLOW, glow)

        val breath = sin(at * BREATHS * PI).toFloat()
        val scale = 1 + BREATH_SIZE * breath * breath
        canvas.save()
        canvas.scale(scale, scale)
        canvas.save()
        canvas.rotate(at * 360)
        canvas.drawBitmap(body, -radius, -radius, bodyPaint)
        canvas.restore()
        canvas.drawCircle(0f, 0f, radius, shade)
        canvas.drawCircle(0f, 0f, radius, highlight)
        canvas.drawCircle(0f, 0f, radius - ring.strokeWidth / 2, ring)
        canvas.restore()
        glyph.draw(canvas)
    }

    private fun applyLook() {
        val look = if (locked) closed else open
        val (first, second) = look.colors
        glow.shader = RadialGradient(
            0f, 0f, radius * GLOW,
            intArrayOf(withAlpha(first, 0.48f), withAlpha(second, 0.18f), withAlpha(second, 0f)), null, Shader.TileMode.CLAMP,
        )
        body = bodyOf(look)
        glyph = glyphOf(look)
        invalidate()
    }

    /** The sphere's colors, painted once: some graphics chips draw a thin line across a live sweep gradient. */
    private fun bodyOf(look: Look): Bitmap {
        val size = ceil(diameter).toInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = SweepGradient(radius, radius, look.colors + look.colors.first(), null)
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { Canvas(it).drawCircle(radius, radius, radius, paint) }
    }

    private fun glyphOf(look: Look) = context.icon(look.glyph, context.getColor(R.color.on_overlay)).apply {
        val half = (diameter * GLYPH / 2).toInt()
        setBounds(-half, -half, half, half)
    }

    private fun colors(vararg ids: Int) = IntArray(ids.size) { context.getColor(ids[it]) }

    private fun withAlpha(color: Int, alpha: Float) =
        Color.argb((alpha * 255).toInt(), Color.red(color), Color.green(color), Color.blue(color))

    private companion object {
        /** The glow's and the glyph's size next to the sphere's. */
        const val GLOW = 1.6f
        const val GLYPH = 0.42f
        const val RING_DP = 1.5f
        const val BREATHS = 2
        const val BREATH_SIZE = 0.06f
    }
}
