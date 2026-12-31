package net.alanc.touchlatch.overlay

import kotlin.math.roundToInt

/** Where the padlock and its menu go, on plain screen pixels. `area` is the screen clear of system bars and cutouts. */
object Placement {
    data class Point(val x: Int, val y: Int)

    data class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val centerX get() = (left + right) / 2
        val centerY get() = (top + bottom) / 2
        fun contains(x: Int, y: Int) = x in left until right && y in top until bottom
    }

    enum class Side { LEFT, RIGHT }

    /** The padlock's resting place: a side, and how far down the area (0 to 1), so that it survives a rotation. */
    data class Rest(val side: Side, val y: Float)

    /** The [center] moved, if needed, so that a square [half] pixels each way from it stays [margin] inside [area]. */
    fun keepInside(center: Point, half: Int, area: Box, margin: Int): Point {
        val inset = half + margin
        return Point(
            center.x.coerceIn(area.left + inset, maxOf(area.left + inset, area.right - inset)),
            center.y.coerceIn(area.top + inset, maxOf(area.top + inset, area.bottom - inset)),
        )
    }

    /** The center [rest] means in [area]. */
    fun center(rest: Rest, half: Int, area: Box, margin: Int): Point {
        val x = if (rest.side == Side.LEFT) area.left else area.right
        val y = area.top + (rest.y * (area.bottom - area.top)).roundToInt()
        return keepInside(Point(x, y), half, area, margin)
    }

    /** Where something let go at [center] comes to rest: the nearer side (exactly halfway goes right), same height. */
    fun rest(center: Point, area: Box): Rest {
        val height = (area.bottom - area.top).coerceAtLeast(1)
        val side = if (center.x < area.centerX) Side.LEFT else Side.RIGHT
        return Rest(side, ((center.y - area.top).toFloat() / height).coerceIn(0f, 1f))
    }

    /** A menu's top left corner, and the point in it, nearest the padlock, that it grows from. */
    data class MenuSpot(val x: Int, val y: Int, val pivotX: Int, val pivotY: Int)

    /**
     * A [width] by [height] menu, [gap] beside [anchor] on the side with more room: down from the anchor's top in the
     * upper half of [area], up from its bottom in the lower half.
     */
    fun beside(anchor: Box, width: Int, height: Int, area: Box, gap: Int): MenuSpot {
        val wantedX = if (anchor.centerX < area.centerX) anchor.right + gap else anchor.left - gap - width
        val wantedY = if (anchor.centerY < area.centerY) anchor.top else anchor.bottom - height
        val x = wantedX.coerceIn(area.left, maxOf(area.left, area.right - width))
        val y = wantedY.coerceIn(area.top, maxOf(area.top, area.bottom - height))
        return MenuSpot(x, y, (anchor.centerX - x).coerceIn(0, width), (anchor.centerY - y).coerceIn(0, height))
    }
}
