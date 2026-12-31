package net.alanc.touchlatch.lock

import android.content.Context
import android.util.Base64
import net.alanc.touchlatch.Config
import net.alanc.touchlatch.unlock.UnlockMethod
import net.alanc.touchlatch.unlock.UnlockMethods

/** What the lock needs to know about the unlock code. */
interface CodeChecker {
    val isSet: Boolean
    fun matches(code: String): Boolean
}

/** The unlock method and the hash of its code, in the app's private storage. */
class CodeStore(context: Context) : CodeChecker {
    private val prefs = context.getSharedPreferences("code", Context.MODE_PRIVATE)

    /** The method the code was set with, or null while there is no code. */
    val method: UnlockMethod?
        get() = UnlockMethods.byId(prefs.getString(METHOD, null))

    override val isSet get() = method != null && read() != null

    override fun matches(code: String) = read()?.matches(code) ?: false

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

    private fun read(): CodeHash? {
        val salt = prefs.getString(SALT, null) ?: return null
        val hash = prefs.getString(HASH, null) ?: return null
        return CodeHash(decode(salt), prefs.getInt(ITERATIONS, Config.HASH_ITERATIONS), decode(hash))
    }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(text: String) = Base64.decode(text, Base64.NO_WRAP)

    private companion object {
        const val METHOD = "method"
        const val SALT = "salt"
        const val ITERATIONS = "iterations"
        const val HASH = "hash"
    }
}
