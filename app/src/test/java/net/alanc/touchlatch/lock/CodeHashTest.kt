package net.alanc.touchlatch.lock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeHashTest {
    private val hash = CodeHash.of("1234", 1_000)

    @Test
    fun `matches only its own code`() {
        assertTrue(hash.matches("1234"))
        for (wrong in listOf("", "123", "12345", "4321")) assertFalse(wrong, hash.matches(wrong))
    }

    @Test
    fun `still matches when read back`() =
        assertTrue(CodeHash(hash.salt.clone(), hash.iterations, hash.hash.clone()).matches("1234"))

    @Test
    fun `the same code hashes differently each time`() {
        val other = CodeHash.of("1234", 1_000)
        assertFalse(hash.salt.contentEquals(other.salt))
        assertFalse(hash.hash.contentEquals(other.hash))
    }
}
