package com.example.budsbattery.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PopupTriggerTest {

    @Test
    fun `opening the case pops the card, like AirPods`() {
        assertTrue(popupOnConnect(wasConnected = false, connected = true))
    }

    // A refresh or a restarted sync while the buds stay connected must not throw the card up again
    @Test
    fun `a sync that restarts while connected stays quiet`() {
        assertFalse(popupOnConnect(wasConnected = true, connected = true))
    }

    @Test
    fun `a disconnect never pops the card`() {
        assertFalse(popupOnConnect(wasConnected = true, connected = false))
    }
}
