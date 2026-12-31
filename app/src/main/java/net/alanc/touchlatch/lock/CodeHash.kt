package net.alanc.touchlatch.lock

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** A code's salted PBKDF2 hash: all that is ever kept of it. */
class CodeHash(val salt: ByteArray, val iterations: Int, val hash: ByteArray) {
    init {
        require(salt.size == SALT_BYTES && hash.size == HASH_BITS / 8 && iterations in 1..MAX_ITERATIONS) { "Not a code's hash" }
    }

    fun matches(code: String): Boolean = MessageDigest.isEqual(hash, derive(code, salt, iterations))

    companion object {
        private const val SALT_BYTES = 16
        private const val HASH_BITS = 256

        /** Anything above is damage, and would take forever to check. */
        private const val MAX_ITERATIONS = 1_000_000

        fun of(code: String, iterations: Int): CodeHash {
            val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
            return CodeHash(salt, iterations, derive(code, salt, iterations))
        }

        private fun derive(code: String, salt: ByteArray, iterations: Int): ByteArray {
            val spec = PBEKeySpec(code.toCharArray(), salt, iterations, HASH_BITS)
            try {
                return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
        }
    }
}
