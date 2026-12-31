package net.alanc.touchlatch.lock

import net.alanc.touchlatch.fakePreferences
import net.alanc.touchlatch.unlock.PinMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CodeStoreTest {
    private val saved = mutableMapOf<String, Any>()
    private val store = CodeStore(fakePreferences(saved))

    @Before
    fun save() {
        assertFalse(store.isSet)
        assertTrue(store.save(PinMethod, "1234"))
    }

    @Test
    fun `keeps a code`() {
        assertTrue(store.isSet)
        assertEquals(PinMethod, store.method)
        assertTrue(store.matches("1234"))
        assertFalse(store.matches("4321"))
    }

    @Test
    fun `damaged data counts as no code set, and does not crash`() {
        val good = saved.toMap()
        val damage = listOf(
            "salt" to "not base64!", "salt" to "", "salt" to "AAAA", "salt" to 5,
            "hash" to "%%%", "hash" to "", "hash" to "AAAA", "hash" to true,
            "iterations" to 0, "iterations" to -1, "iterations" to Int.MAX_VALUE, "iterations" to "many",
            "method" to "gone", "method" to 1,
        )
        for ((key, value) in damage) {
            saved.putAll(good)
            saved[key] = value
            assertFalse("$key = $value", store.isSet)
            assertNull("$key = $value", store.method)
            assertFalse("$key = $value", store.matches("1234"))
        }
        for (key in good.keys) {
            saved.putAll(good)
            saved.remove(key)
            assertFalse("no $key", store.isSet)
        }
    }

    @Test
    fun `a new code replaces damaged data`() {
        saved["hash"] = "%%%"
        store.save(PinMethod, "5678")
        assertTrue(store.matches("5678"))
    }
}
