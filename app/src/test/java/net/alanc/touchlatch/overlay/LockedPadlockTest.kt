package net.alanc.touchlatch.overlay

import net.alanc.touchlatch.lock.CodeChecker
import net.alanc.touchlatch.lock.LockController
import net.alanc.touchlatch.lock.LockState
import net.alanc.touchlatch.lock.Timer
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** While locked, a tap on the padlock asks for the code and a drag only moves it. */
class LockedPadlockTest {
    private val anyCode = object : CodeChecker {
        override val isSet = true
        override fun matches(code: String) = true
    }
    private val noTimer = object : Timer {
        override fun start(delayMs: Long, task: () -> Unit) = Unit
        override fun cancel() = Unit
    }
    private val lock = LockController(anyCode, noTimer, { 5_000 }) {}
    private val gesture = DragGesture(slop = 10)

    private fun touch(toX: Float) {
        gesture.down(0f, 0f, gliding = false)
        (gesture.move(toX, 0f) + gesture.up(canceled = false)).forEach { if (it == DragGesture.Tap) lock.beginEntry() }
    }

    @Before
    fun lock() {
        lock.lock()
    }

    @Test
    fun `a tap opens the code entry`() {
        touch(toX = 5f)
        assertEquals(LockState.ENTERING, lock.state)
    }

    @Test
    fun `a drag does not`() {
        touch(toX = 200f)
        assertEquals(LockState.LOCKED, lock.state)
    }
}
