package net.alanc.touchlatch.lock

import android.content.Context
import android.content.SharedPreferences
import net.alanc.touchlatch.Config
import net.alanc.touchlatch.unlock.UnlockMethod
import net.alanc.touchlatch.unlock.UnlockMethods
import java.util.Base64

/** What the lock needs to know about the unlock code. */
interface CodeChecker {
    val isSet: Boolean
    fun matches(code: String): Boolean
}

/** The unlock method and the hash of its code, in the app's private storage. */
class CodeStore(private val prefs: SharedPreferences) : CodeChecker {
    constructor(context: Context) : this(context.getSharedPreferences("code", Context.MODE_PRIVATE))

    /** The method the code was set with, or null while there is no code that can be read. */
    val method: UnlockMethod?
        get() = saved()?.first

    override val isSet get() = saved() != null

    override fun matches(code: String) = saved()?.second?.matches(code) ?: false

    /** Saves [code], replacing the one before it. False if it couldn't be written. */
    fun save(method: UnlockMethod, code: String): Boolean {
        val hash = CodeHash.of(code, Config.HASH_ITERATIONS)
        return prefs.edit()
            .putString(METHOD, method.id)
            .putString(SALT, encode(hash.salt))
            .putInt(ITERATIONS, hash.iterations)
            .putString(HASH, encode(hash.hash))
            .commit()
    }

    /** The method and its code's hash. Null if there is none, or if any of it is damaged: that counts as no code set. */
    private fun saved(): Pair<UnlockMethod, CodeHash>? = try {
        val method = UnlockMethods.byId(prefs.getString(METHOD, null))
        val salt = prefs.getString(SALT, null)
        val hash = prefs.getString(HASH, null)
        if (method == null || salt == null || hash == null) null
        else method to CodeHash(decode(salt), prefs.getInt(ITERATIONS, 0), decode(hash))
    } catch (e: IllegalArgumentException) {
        null // Not Base64, or not the parts of a hash.
    } catch (e: ClassCastException) {
        null // Saved as another type.
    }

    private fun encode(bytes: ByteArray) = Base64.getEncoder().encodeToString(bytes)
    private fun decode(text: String) = Base64.getDecoder().decode(text)

    private companion object {
        const val METHOD = "method"
        const val SALT = "salt"
        const val ITERATIONS = "iterations"
        const val HASH = "hash"
    }
}
