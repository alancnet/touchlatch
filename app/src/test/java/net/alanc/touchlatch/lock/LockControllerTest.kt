package net.alanc.touchlatch.lock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockControllerTest {
    private class FakeCode(var code: String?) : CodeChecker {
        override val isSet get() = code != null
        override fun matches(code: String) = code == this.code
    }

    /** A clock moved by hand. */
    private class FakeTimer : Timer {
        private var now = 0L
        private var due = 0L
        private var task: (() -> Unit)? = null

        override fun start(delayMs: Long, task: () -> Unit) {
            due = now + delayMs
            this.task = task
        }

        override fun cancel() {
            task = null
        }

        fun advance(ms: Long) {
            now += ms
            val ready = task?.takeIf { now >= due } ?: return
            task = null
            ready()
        }
    }

    private val code = FakeCode("1234")
    private val timer = FakeTimer()
    private var timeoutMs = 5_000L
    private val seen = mutableListOf<LockState>()
    private val lock = LockController(code, timer, { timeoutMs }, seen::add)

    @Test
    fun `starts unlocked`() = assertEquals(LockState.UNLOCKED, lock.state)

    @Test
    fun `cannot lock without a code`() {
        code.code = null
        assertFalse(lock.lock())
        assertEquals(LockState.UNLOCKED, lock.state)
        assertTrue(seen.isEmpty())
    }

    @Test
    fun `the right code unlocks`() {
        assertTrue(lock.lock())
        lock.beginEntry()
        assertTrue(lock.submit("1234"))
        assertEquals(listOf(LockState.LOCKED, LockState.ENTERING, LockState.UNLOCKED), seen)
    }

    @Test
    fun `a wrong code stays in entry`() {
        lock.lock()
        lock.beginEntry()
        assertFalse(lock.submit("9999"))
        assertEquals(LockState.ENTERING, lock.state)
    }

    @Test
    fun `a code without the entry showing does nothing`() {
        lock.lock()
        assertFalse(lock.submit("1234"))
        assertEquals(LockState.LOCKED, lock.state)
    }

    @Test
    fun `entry closes when its time is up, still locked`() {
        lock.lock()
        lock.beginEntry()
        timer.advance(4_999)
        assertEquals(LockState.ENTERING, lock.state)
        timer.advance(1)
        assertEquals(LockState.LOCKED, lock.state)
        assertFalse(lock.submit("1234"))
    }

    @Test
    fun `a wrong attempt or another tap does not extend the time`() {
        lock.lock()
        lock.beginEntry()
        timer.advance(4_000)
        lock.submit("9999")
        lock.beginEntry()
        timer.advance(1_000)
        assertEquals(LockState.LOCKED, lock.state)
    }

    @Test
    fun `each entry gets its own full time`() {
        lock.lock()
        lock.beginEntry()
        timer.advance(3_000)
        lock.cancelEntry()
        lock.beginEntry()
        timer.advance(4_000)
        assertEquals(LockState.ENTERING, lock.state)
        timer.advance(1_000)
        assertEquals(LockState.LOCKED, lock.state)
    }

    @Test
    fun `a new timeout counts from the next entry`() {
        lock.lock()
        lock.beginEntry()
        timeoutMs = 15_000
        timer.advance(5_000)
        assertEquals(LockState.LOCKED, lock.state)
        lock.beginEntry()
        timer.advance(14_999)
        assertEquals(LockState.ENTERING, lock.state)
        timer.advance(1)
        assertEquals(LockState.LOCKED, lock.state)
    }

    @Test
    fun `an old timeout does not touch a later lock`() {
        lock.lock()
        lock.beginEntry()
        lock.submit("1234")
        lock.lock()
        timer.advance(10_000)
        assertEquals(LockState.LOCKED, lock.state)
        assertEquals(4, seen.size)
    }

    @Test
    fun `entry cannot begin while unlocked`() {
        lock.beginEntry()
        assertEquals(LockState.UNLOCKED, lock.state)
    }

    @Test
    fun `release always unlocks`() {
        lock.lock()
        lock.beginEntry()
        lock.release()
        assertEquals(LockState.UNLOCKED, lock.state)
    }
}
