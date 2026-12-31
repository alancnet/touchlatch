package net.alanc.touchlatch.settings

import net.alanc.touchlatch.fakePreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChoicesTest {
    private val saved = mutableMapOf<String, Any>()

    /** Read anew each time, as after a restart. */
    private val timeout get() = Choices(fakePreferences(saved)).entryTimeoutSeconds
    private val transparency get() = Choices(fakePreferences(saved)).padlockTransparency

    @Test
    fun `the timeout is ten seconds until one is chosen`() {
        assertEquals(listOf(5, 10, 15, 30), timeout.options)
        assertEquals(10, timeout.value)
    }

    @Test
    fun `the padlock is solid until a transparency is chosen, and never invisible`() {
        assertEquals(0, transparency.value)
        assertTrue(transparency.options.all { it in 0..75 })
    }

    @Test
    fun `each choice is kept`() {
        for (seconds in timeout.options) {
            timeout.value = seconds
            assertEquals(seconds, timeout.value)
        }
        for (percent in transparency.options) {
            transparency.value = percent
            assertEquals(percent, transparency.value)
        }
        assertEquals(timeout.options.last(), timeout.value)
    }

    @Test
    fun `falls back to the default for a value not offered`() {
        timeout.value = 7
        transparency.value = 100
        assertEquals(10, timeout.value)
        assertEquals(0, transparency.value)
    }
}
