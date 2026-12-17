package com.example.budsbattery.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SteadyLayoutTest {

    @Test
    fun `with nothing known both bud rings stay, so the card keeps its height`() {
        assertTrue(budSlotVisible(hasOwn = false, hasOther = false, waiting = false))
    }

    @Test
    fun `a bud with values shows, and a missing one slides away beside it`() {
        assertTrue(budSlotVisible(hasOwn = true, hasOther = true, waiting = false))
        assertFalse(budSlotVisible(hasOwn = false, hasOther = true, waiting = false))
    }

    @Test
    fun `disconnected noise text fills the same two lines as a mode`() {
        assertEquals("Not connected" to "Connect your buds first", modeLines(label = null, hint = null, connected = false))
        assertEquals("Off" to "Plain sound", modeLines(label = "Off", hint = "Plain sound", connected = true))
    }
}
