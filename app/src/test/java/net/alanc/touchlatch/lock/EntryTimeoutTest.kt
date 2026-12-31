package net.alanc.touchlatch.lock

import android.content.SharedPreferences
import net.alanc.touchlatch.Config
import org.junit.Assert.assertEquals
import org.junit.Test
import java.lang.reflect.Proxy

class EntryTimeoutTest {
    private val saved = mutableMapOf<String, Any>()

    /** Preferences that keep their values in [saved]. */
    private val prefs = fake<SharedPreferences> { name, args ->
        when (name) {
            "getInt" -> saved[args[0]] ?: args[1]
            "edit" -> editor
            else -> error(name)
        }
    }
    private val editor: SharedPreferences.Editor = fake { name, args ->
        if (name == "putInt") saved[args[0] as String] = args[1]
        if (name == "apply") null else editor
    }

    private inline fun <reified T> fake(crossinline call: (String, List<Any>) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
            call(method.name, args.orEmpty().toList())
        } as T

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
