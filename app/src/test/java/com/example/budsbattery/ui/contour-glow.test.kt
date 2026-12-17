package com.example.budsbattery.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContourGlowTest {

    // Measured on the ColorOS shade: the rim is bright along the top and nearly gone on the sides
    @Test
    fun `the rim is brightest on top and fades down the sides`() {
        val stops = contourStops(DARK_PALETTE)
        assertEquals(0f, stops.first().first)
        assertTrue(stops.first().second.alpha > stops.last().second.alpha * 3)
    }

    @Test
    fun `the fade finishes by the middle of the card`() {
        val stops = contourStops(DARK_PALETTE)
        assertTrue(stops.last().first <= 0.5f)
    }
}
