package net.alanc.touchlatch.overlay

import android.content.Context
import android.graphics.drawable.Drawable
import kotlin.math.roundToInt

fun Context.dp(value: Float): Float = value * resources.displayMetrics.density
fun Context.px(value: Float): Int = dp(value).roundToInt()

/** The icon [id], drawn in [color]. */
fun Context.icon(id: Int, color: Int): Drawable = getDrawable(id)!!.mutate().apply { setTint(color) }
