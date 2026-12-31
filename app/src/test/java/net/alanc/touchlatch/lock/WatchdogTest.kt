package net.alanc.touchlatch.lock

import net.alanc.touchlatch.lock.Watchdog.Companion.MAX_UNANSWERED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchdogTest {
    private val waiting = mutableListOf<() -> Unit>()
    private val rounds = Watchdog.Rounds { waiting += it }

    private fun answer() {
        waiting.forEach { it() }
        waiting.clear()
    }

    @Test
    fun `a main thread that answers is never stuck`() = repeat(100) {
        assertFalse(rounds.isStuck())
        answer()
    }

    @Test
    fun `stuck only after every round without an answer`() {
        assertFalse(rounds.isStuck())
        repeat(MAX_UNANSWERED - 1) { assertFalse(rounds.isStuck()) }
        assertTrue(rounds.isStuck())
        assertEquals("asks once, not in every round", 1, waiting.size)
    }

    @Test
    fun `an answer in the last moment starts the count over`() {
        repeat(3) {
            repeat(MAX_UNANSWERED) { assertFalse(rounds.isStuck()) }
            answer()
        }
    }
}
