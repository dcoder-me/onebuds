package com.example.budsbattery.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class CollapsingTitleTest {

    @Test
    fun `at the top the title is full size and has not moved`() {
        assertEquals(0f, titleProgress(scrollPx = 0f, collapsePx = 200f), 0f)
        assertEquals(1f, titleScale(0f), 0f)
    }

    @Test
    fun `halfway through the collapse it is halfway to the bar`() {
        assertEquals(0.5f, titleProgress(scrollPx = 100f, collapsePx = 200f), 0.001f)
    }

    @Test
    fun `past the collapse it rests in the bar at the Messages app size`() {
        assertEquals(1f, titleProgress(scrollPx = 900f, collapsePx = 200f), 0f)
        assertEquals(0.77f, titleScale(1f), 0.001f)
    }
}
