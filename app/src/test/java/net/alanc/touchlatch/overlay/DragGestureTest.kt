package net.alanc.touchlatch.overlay

import net.alanc.touchlatch.overlay.DragGesture.Drop
import net.alanc.touchlatch.overlay.DragGesture.Move
import net.alanc.touchlatch.overlay.DragGesture.Resume
import net.alanc.touchlatch.overlay.DragGesture.Started
import net.alanc.touchlatch.overlay.DragGesture.Tap
import org.junit.Assert.assertEquals
import org.junit.Test

class DragGestureTest {
    private val gesture = DragGesture(slop = 10)

    @Test
    fun `a small wobble is a tap`() {
        gesture.down(100f, 100f, gliding = false)
        assertEquals(emptyList<Any>(), gesture.move(106f, 108f))
        assertEquals(listOf(Tap), gesture.up(canceled = false))
    }

    @Test
    fun `past the slop it drags from the grab point`() {
        gesture.down(100f, 100f, gliding = false)
        assertEquals(listOf(Started, Move(11, 0)), gesture.move(111f, 100f))
        assertEquals(listOf(Move(2, 0)), gesture.move(102f, 100f))
        assertEquals(listOf(Drop), gesture.up(canceled = false))
    }

    @Test
    fun `a tap during a glide lets it finish`() {
        gesture.down(0f, 0f, gliding = true)
        assertEquals(listOf(Resume, Tap), gesture.up(canceled = false))
    }

    @Test
    fun `a canceled touch is not a tap`() {
        gesture.down(0f, 0f, gliding = false)
        assertEquals(emptyList<Any>(), gesture.up(canceled = true))
    }
}
