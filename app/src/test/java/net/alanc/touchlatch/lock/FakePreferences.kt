package net.alanc.touchlatch.lock

import android.content.SharedPreferences
import java.lang.reflect.Proxy

/** Preferences that keep their values in [saved]. */
fun fakePreferences(saved: MutableMap<String, Any>): SharedPreferences {
    lateinit var editor: SharedPreferences.Editor
    editor = fake { name, args ->
        if (name.startsWith("put")) saved[args[0] as String] = args[1]!!
        when (name) {
            "commit" -> true
            "apply" -> null
            else -> editor
        }
    }
    return fake { name, args ->
        when (name) {
            "edit" -> editor
            "getString" -> saved[args[0]]?.let { it as String } ?: args[1]
            "getInt" -> saved[args[0]]?.let { it as Int } ?: args[1]
            else -> error("Not faked: $name")
        }
    }
}

private inline fun <reified T> fake(crossinline call: (String, List<Any?>) -> Any?): T =
    Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
        call(method.name, args.orEmpty().toList())
    } as T
