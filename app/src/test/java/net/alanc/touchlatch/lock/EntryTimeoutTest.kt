package net.alanc.touchlatch.lock

import net.alanc.touchlatch.Config
import org.junit.Assert.assertEquals
import org.junit.Test

class EntryTimeoutTest {
    private val prefs = fakePreferences(mutableMapOf())

    @Test
    fun `is ten seconds until one is chosen`() {
        assertEquals(10, EntryTimeout(prefs).seconds)
        assertEquals(10_000L, EntryTimeout(prefs).millis())
    }

    @Test
    fun `offers these choices`() = assertEquals(listOf(5, 10, 15, 30), Config.ENTRY_TIMEOUTS_S)

    @Test
    fun `keeps the one chosen`() {
        for (seconds in Config.ENTRY_TIMEOUTS_S) {
            EntryTimeout(prefs).seconds = seconds
            assertEquals(seconds, EntryTimeout(prefs).seconds)
        }
    }

    @Test
    fun `falls back to the default for a value no longer offered`() {
        EntryTimeout(prefs).seconds = 7
        assertEquals(10, EntryTimeout(prefs).seconds)
    }
}
