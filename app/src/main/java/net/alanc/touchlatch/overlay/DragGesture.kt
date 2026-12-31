package net.alanc.touchlatch.overlay

/**
 * Tells a tap from a drag, on plain screen pixels. A touch that goes further than [slop] is a drag; one released
 * before that is a tap. A touch that stopped a glide and didn't become a drag lets the glide finish.
 */
class DragGesture(private val slop: Int) {
    sealed interface Action
    data object Started : Action

    /** Put the padlock this far from where it was when the touch began. */
    data class Move(val dx: Int, val dy: Int) : Action
    data object Tap : Action

    /** Let go after a drag. */
    data object Drop : Action

    /** Go on with the glide the touch stopped. */
    data object Resume : Action

    var dragging = false
        private set
    private var downX = 0f
    private var downY = 0f
    private var stoppedGlide = false

    fun down(x: Float, y: Float, gliding: Boolean) {
        downX = x
        downY = y
        dragging = false
        stoppedGlide = gliding
    }

    fun move(x: Float, y: Float): List<Action> {
        val dx = x - downX
        val dy = y - downY
        if (!dragging && dx * dx + dy * dy <= slop.toFloat() * slop) return emptyList()
        val move = Move(dx.toInt(), dy.toInt())
        if (dragging) return listOf(move)
        dragging = true
        return listOf(Started, move)
    }

    /** The finger came up, or ([canceled]) the gesture was taken away. */
    fun up(canceled: Boolean): List<Action> {
        val actions = if (dragging) listOf(Drop) else listOfNotNull(Resume.takeIf { stoppedGlide }, Tap.takeIf { !canceled })
        dragging = false
        stoppedGlide = false
        return actions
    }
}
