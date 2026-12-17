package com.example.budsbattery.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MAX = 40f

class JellyTest {

    @Test
    fun `no drag means no pull`() {
        assertEquals(0f, rubber(0f, MAX), 0f)
    }

    @Test
    fun `the pull follows the drag direction`() {
        assertTrue(rubber(200f, MAX) > 0f)
        assertTrue(rubber(-200f, MAX) < 0f)
    }

    @Test
    fun `a longer drag pulls further but never past the limit`() {
        val short = rubber(100f, MAX)
        val long = rubber(10_000f, MAX)
        assertTrue(long > short)
        assertTrue(long < MAX)
    }

    @Test
    fun `no room means no pull`() {
        assertEquals(0f, rubber(500f, 0f), 0f)
    }
}

class KnobStretchTest {

    @Test
    fun `a knob at rest keeps its round shape`() {
        assertEquals(0f, knobStretch(0f, 100f), 0f)
    }

    @Test
    fun `a faster knob stretches more up to a cap`() {
        val slow = knobStretch(100f, 100f)
        val fast = knobStretch(100_000f, 100f)
        assertTrue(fast > slow)
        assertEquals(fast, knobStretch(-100_000f, 100f), 0f)
        assertTrue(fast <= 0.45f)
    }
}
