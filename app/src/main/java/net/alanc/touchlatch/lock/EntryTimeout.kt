package net.alanc.touchlatch.lock

import android.content.Context
import android.content.SharedPreferences
import net.alanc.touchlatch.Config

/** How long the code entry stays: one of [Config.ENTRY_TIMEOUTS_S], the default until one is chosen. */
class EntryTimeout(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences("entry", Context.MODE_PRIVATE))

    var seconds: Int
        get() = prefs.getInt(SECONDS, Config.DEFAULT_ENTRY_TIMEOUT_S)
            .takeIf { it in Config.ENTRY_TIMEOUTS_S } ?: Config.DEFAULT_ENTRY_TIMEOUT_S
        set(value) = prefs.edit().putInt(SECONDS, value).apply()

    fun millis() = seconds * 1_000L

    private companion object {
        const val SECONDS = "timeout_seconds"
    }
}
