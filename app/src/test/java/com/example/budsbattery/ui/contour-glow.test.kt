package com.example.budsbattery.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContourGlowTest {

    // Measured on the ColorOS shade cards: bright rim on top and bottom, nearly nothing down the sides
    @Test
    fun `the rim lights the top and the bottom edge`() {
        val stops = contourStops(DARK_PALETTE)
        val middle = stops.first { (at, _) -> at == 0.5f }.second.alpha
        assertEquals(0f, stops.first().first)
        assertEquals(1f, stops.last().first)
        assertTrue(stops.first().second.alpha > middle * 3)
        assertTrue(stops.last().second.alpha > middle * 3)
    }

    // The bottom of a shade card glows inward a little, brighter at the edge than above it
    @Test
    fun `the bottom glow fades upward into the card`() {
        val (edge, inside) = bottomGlowColors(DARK_PALETTE)
        assertTrue(edge.alpha > 0f)
        assertEquals(0f, inside.alpha)
    }
}
