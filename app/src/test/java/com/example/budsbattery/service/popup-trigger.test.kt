package com.example.budsbattery.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PopupTriggerTest {

    @Test
    fun `opening the case pops the card, like AirPods`() {
        assertTrue(popupOnConnect(wasConnected = false, connected = true, appOpen = false))
    }

    // A refresh or a restarted sync while the buds stay connected must not throw the card up again
    @Test
    fun `a sync that restarts while connected stays quiet`() {
        assertFalse(popupOnConnect(wasConnected = true, connected = true, appOpen = false))
    }

    @Test
    fun `a disconnect never pops the card`() {
        assertFalse(popupOnConnect(wasConnected = true, connected = false, appOpen = false))
    }

    // The app already shows the same values, so a card on top would only cover it
    @Test
    fun `no card while the app is open`() {
        assertFalse(popupOnConnect(wasConnected = false, connected = true, appOpen = true))
    }
}
