package net.alanc.touchlatch.unlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PatternPathTest {
    private fun path(vararg dots: Int) = PatternPath().apply { dots.forEach(::add) }

    @Test
    fun `picks up the dot it passes over`() {
        assertEquals(listOf(0, 1, 2), path(0, 2).dots)
        assertEquals(listOf(0, 4, 8), path(0, 8).dots)
        assertEquals(listOf(1, 4, 7), path(1, 7).dots)
    }

    @Test
    fun `does not pick up dots off the line`() = assertEquals(listOf(0, 5, 6), path(0, 5, 6).dots)

    @Test
    fun `visits a dot once and can pass over it again`() = assertEquals(listOf(4, 0, 8), path(4, 0, 4, 8).dots)

    @Test
    fun `order matters`() = assertNotEquals(path(0, 1, 2).code(), path(2, 1, 0).code())

    @Test
    fun `counts a code's dots`() {
        assertEquals(0, PatternPath.length(""))
        assertEquals(1, PatternPath.length(path(3).code()))
        assertEquals(4, PatternPath.length(path(0, 1, 2, 5).code()))
    }
}
