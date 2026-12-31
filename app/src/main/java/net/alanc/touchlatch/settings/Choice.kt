package net.alanc.touchlatch.settings

import android.content.Context
import android.content.SharedPreferences
import net.alanc.touchlatch.Config

/** A setting that is one of a few numbers: [default] until another of the [options] is chosen. */
class Choice(
    private val prefs: SharedPreferences,
    private val key: String,
    val options: List<Int>,
    private val default: Int,
) {
    var value: Int
        get() = prefs.getInt(key, default).takeIf { it in options } ?: default
        set(value) = prefs.edit().putInt(key, value).apply()
}

/** The settings besides the unlock code. */
class Choices(prefs: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences("choices", Context.MODE_PRIVATE))

    val entryTimeoutSeconds =
        Choice(prefs, "entry_timeout_seconds", Config.ENTRY_TIMEOUTS_S, Config.DEFAULT_ENTRY_TIMEOUT_S)
    val padlockTransparency =
        Choice(prefs, "padlock_transparency", Config.PADLOCK_TRANSPARENCIES, Config.DEFAULT_PADLOCK_TRANSPARENCY)
}
