package net.alanc.touchlatch.overlay

import net.alanc.touchlatch.overlay.Placement.Box
import net.alanc.touchlatch.overlay.Placement.Point
import net.alanc.touchlatch.overlay.Placement.Rest
import net.alanc.touchlatch.overlay.Placement.Side
import org.junit.Assert.assertEquals
import org.junit.Test

class PlacementTest {
    private val portrait = Box(0, 100, 1000, 2100)
    private val landscape = Box(100, 0, 2100, 1000)

    @Test
    fun `rests on its side, inside the area`() {
        assertEquals(Point(890, 700), Placement.center(Rest(Side.RIGHT, 0.3f), 80, portrait, 30))
        assertEquals(Point(110, 210), Placement.center(Rest(Side.LEFT, 0f), 80, portrait, 30))
        assertEquals(Point(110, 1990), Placement.center(Rest(Side.LEFT, 1f), 80, portrait, 30))
    }

    @Test
    fun `keeps its side and height through a rotation`() =
        assertEquals(Point(1990, 300), Placement.center(Rest(Side.RIGHT, 0.3f), 80, landscape, 30))

    @Test
    fun `goes to the nearer side, and right from the middle`() {
        assertEquals(Side.LEFT, Placement.rest(Point(499, 500), portrait).side)
        assertEquals(Side.RIGHT, Placement.rest(Point(500, 500), portrait).side)
        assertEquals(0.2f, Placement.rest(Point(0, 500), portrait).y, 0.001f)
    }

    @Test
    fun `the menu opens toward the room there is`() {
        val upperRight = Box(810, 620, 970, 780)
        assertEquals(Placement.MenuSpot(180, 620, 600, 80), Placement.beside(upperRight, 600, 400, portrait, 30))
        val lowerLeft = Box(30, 1800, 190, 1960)
        assertEquals(Placement.MenuSpot(220, 1560, 0, 320), Placement.beside(lowerLeft, 600, 400, portrait, 30))
    }

    @Test
    fun `the menu stays on screen beside a padlock in the middle`() {
        val middle = Box(420, 1000, 580, 1160)
        assertEquals(0, Placement.beside(middle, 600, 400, portrait, 30).x)
    }
}
