package com.example.budsbattery.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RefreshSpinTest {

    @Test
    fun `the arrow finishes its turn instead of snapping back`() {
        assertEquals(360f, settleAngle(200f), 0f)
        assertEquals(720f, settleAngle(361f), 0f)
        assertEquals(360f, settleAngle(360f), 0f)
    }

    @Test
    fun `the spin stops once values newer than the tap arrive`() {
        assertTrue(refreshLanded(tappedAtMillis = 1_000L, savedAtMillis = 1_500L))
        assertFalse(refreshLanded(tappedAtMillis = 1_000L, savedAtMillis = 900L))
        assertFalse(refreshLanded(tappedAtMillis = 1_000L, savedAtMillis = null))
    }
}
