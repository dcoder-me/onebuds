package com.example.budsbattery.bt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val T310 = PairedDevice("realme Buds T310", "98:47:44:EB:39:1A")
private val FRIEND = PairedDevice("OnePlus Buds 3", "11:22:33:44:55:66")
private val CAR = PairedDevice("Car Audio", "AA:BB:CC:DD:EE:FF")

class BudsPickTest {

    @Test
    fun `the linked buds win when two buds are connected for audio sharing`() {
        assertEquals(T310, pickBuds(listOf(FRIEND, T310), preferred = "98:47:44:eb:39:1a"))
    }

    @Test
    fun `without a linked address a buds name still beats a car kit`() {
        assertEquals(T310, pickBuds(listOf(CAR, T310), preferred = null))
    }

    @Test
    fun `a linked address that is not connected falls back to the name rule`() {
        assertEquals(FRIEND, pickBuds(listOf(CAR, FRIEND), preferred = T310.address))
    }

    @Test
    fun `nothing connected picks nothing`() {
        assertNull(pickBuds(emptyList(), preferred = T310.address))
    }

    @Test
    fun `others are every connected device except the main buds`() {
        assertEquals(listOf(FRIEND, CAR), otherDevices(listOf(FRIEND, T310, CAR), main = T310))
    }
}

class LinkMoveTest {

    @Test
    fun `the other earbud of the same pair can take over the link`() {
        val otherEarbud = T310.copy(address = "98:47:44:EB:39:1B")
        assertEquals(otherEarbud, linkMoveTarget(T310, listOf(otherEarbud)))
    }

    @Test
    fun `a friend's buds connected for audio sharing never take over the sync`() {
        assertNull(linkMoveTarget(T310, listOf(FRIEND)))
    }

    @Test
    fun `the same buds still connected stay put`() {
        assertEquals(T310, linkMoveTarget(T310, listOf(FRIEND, T310)))
    }
}
